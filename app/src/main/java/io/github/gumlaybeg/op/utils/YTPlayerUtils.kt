package io.github.gumlaybeg.op.utils

import android.net.ConnectivityManager
import androidx.media3.common.PlaybackException
import io.github.gumlaybeg.op.constants.AudioQuality
import io.github.gumlaybeg.op.innertube.YouTube
import com.metrolist.innertubex.models.YouTubeClient
import com.metrolist.innertubex.models.YouTubeClient.Companion.ANDROID_CREATOR
import com.metrolist.innertubex.models.YouTubeClient.Companion.ANDROID_VR_NO_AUTH
import com.metrolist.innertubex.models.YouTubeClient.Companion.IOS
import com.metrolist.innertubex.models.YouTubeClient.Companion.MWEB
import com.metrolist.innertubex.models.YouTubeClient.Companion.TVHTML5_SIMPLY_EMBEDDED_PLAYER
import com.metrolist.innertubex.models.YouTubeClient.Companion.WEB
import com.metrolist.innertubex.models.YouTubeClient.Companion.WEB_REMIX
import com.metrolist.innertubex.models.response.PlayerResponse
import okhttp3.OkHttpClient
import timber.log.Timber

object YTPlayerUtils {
    private const val logTag = "YTPlayerUtils"

    private val httpClient = OkHttpClient.Builder()
        .proxy(YouTube.proxy)
        .build()

    private val MAIN_CLIENT: YouTubeClient = WEB_REMIX

    private val STREAM_FALLBACK_CLIENTS: Array<YouTubeClient> = arrayOf(
        ANDROID_VR_NO_AUTH,
        TVHTML5_SIMPLY_EMBEDDED_PLAYER,
        IOS,
        WEB,
        ANDROID_CREATOR,
        MWEB,
    )

    data class PlaybackData(
        val audioConfig: PlayerResponse.PlayerConfig.AudioConfig?,
        val videoDetails: PlayerResponse.VideoDetails?,
        val format: PlayerResponse.StreamingData.Format,
        val streamUrl: String,
        val streamExpiresInSeconds: Int,
    )

    suspend fun playerResponseForPlayback(
        videoId: String,
        playlistId: String? = null,
        audioQuality: AudioQuality,
        connectivityManager: ConnectivityManager,
    ): Result<PlaybackData> = runCatching {
        Timber.tag(logTag)
            .d("Fetching player response for videoId: $videoId, playlistId: $playlistId")

        val signatureTimestamp = getSignatureTimestampOrNull(videoId)
        Timber.tag(logTag).d("Signature timestamp: $signatureTimestamp")

        val isLoggedIn = YouTube.cookie != null
        Timber.tag(logTag)
            .d("Session authentication status: ${if (isLoggedIn) "Logged in" else "Not logged in"}")

        val mainPlayerResponse =
            YouTube.player(videoId, playlistId, MAIN_CLIENT, signatureTimestamp).getOrThrow()
        val audioConfig = mainPlayerResponse.playerConfig?.audioConfig
        val videoDetails = mainPlayerResponse.videoDetails
        var format: PlayerResponse.StreamingData.Format? = null
        var streamUrl: String? = null
        var streamExpiresInSeconds: Int? = null
        var streamPlayerResponse: PlayerResponse? = null

        for (clientIndex in (-1 until STREAM_FALLBACK_CLIENTS.size)) {
            format = null
            streamUrl = null
            streamExpiresInSeconds = null

            val client: YouTubeClient
            if (clientIndex == -1) {
                client = MAIN_CLIENT
                streamPlayerResponse = mainPlayerResponse
            } else {
                client = STREAM_FALLBACK_CLIENTS[clientIndex]
                if (client.loginRequired && !isLoggedIn && YouTube.cookie == null) {
                    continue
                }
                streamPlayerResponse =
                    YouTube.player(videoId, playlistId, client, signatureTimestamp).getOrNull()
            }

            if (streamPlayerResponse?.playabilityStatus?.status == "OK") {
                val rawFormat = findFormat(
                    streamPlayerResponse,
                    audioQuality,
                    connectivityManager,
                ) ?: continue

                val resolvedFormat = resolveFormatOrNull(rawFormat, videoId) ?: continue
                val url = resolvedFormat.url ?: continue
                val expiresIn = streamPlayerResponse.streamingData?.expiresInSeconds ?: continue

                format = resolvedFormat
                streamUrl = url
                streamExpiresInSeconds = expiresIn

                if (clientIndex == STREAM_FALLBACK_CLIENTS.size - 1 || validateStatus(url)) {
                    break
                }
            } else {
                Timber.tag(logTag)
                    .d("Player response status not OK: ${streamPlayerResponse?.playabilityStatus?.status}, reason: ${streamPlayerResponse?.playabilityStatus?.reason}")
            }
        }

        if (streamPlayerResponse == null) {
            throw Exception("Bad stream player response")
        }

        if (streamPlayerResponse.playabilityStatus.status != "OK") {
            throw PlaybackException(
                streamPlayerResponse.playabilityStatus.reason,
                null,
                PlaybackException.ERROR_CODE_REMOTE_ERROR,
            )
        }

        PlaybackData(
            audioConfig = audioConfig,
            videoDetails = videoDetails,
            format = format ?: throw Exception("Could not find format"),
            streamUrl = streamUrl ?: throw Exception("Could not find stream url"),
            streamExpiresInSeconds = streamExpiresInSeconds
                ?: throw Exception("Missing stream expire time"),
        )
    }

    suspend fun playerResponseForMetadata(
        videoId: String,
        playlistId: String? = null,
    ): Result<PlayerResponse> {
        return YouTube.player(videoId, playlistId, client = MAIN_CLIENT)
            .onSuccess { Timber.tag(logTag).d("Successfully fetched metadata") }
            .onFailure { Timber.tag(logTag).e(it, "Failed to fetch metadata") }
    }

    private fun findFormat(
        playerResponse: PlayerResponse,
        audioQuality: AudioQuality,
        connectivityManager: ConnectivityManager,
    ): PlayerResponse.StreamingData.Format? {
        return playerResponse.streamingData?.adaptiveFormats
            ?.filter { it.isAudio }
            ?.maxByOrNull {
                it.bitrate * when (audioQuality) {
                    AudioQuality.AUTO -> if (connectivityManager.isActiveNetworkMetered) -1 else 1
                    AudioQuality.HIGH -> 1
                    AudioQuality.LOW -> -1
                } + (if (it.mimeType.startsWith("audio/webm")) 10240 else 0)
            }
    }

    private fun validateStatus(url: String): Boolean {
        try {
            val requestBuilder = okhttp3.Request.Builder()
                .head()
                .url(url)
            httpClient.newCall(requestBuilder.build()).execute().use { response ->
                return response.isSuccessful
            }
        } catch (e: Exception) {
            Timber.tag(logTag).e(e, "Stream URL validation failed with exception")
            reportException(e)
        }
        return false
    }

    private suspend fun getSignatureTimestampOrNull(videoId: String): Int? =
        runCatching {
            YouTube.ytConfigParser.fetchConfig(videoId, false).signatureTimestamp
        }.onFailure {
            Timber.tag(logTag).e(it, "Failed to get signature timestamp via InnerTubeX")
            reportException(it)
        }.getOrNull()

    private suspend fun resolveFormatOrNull(
        format: PlayerResponse.StreamingData.Format,
        videoId: String,
    ): PlayerResponse.StreamingData.Format? =
        runCatching {
            YouTube.cipherService.processFormats(videoId, listOf(format)).firstOrNull()
        }.onFailure {
            Timber.tag(logTag).e(it, "Failed to resolve stream URL via InnerTubeX cipher")
            reportException(it)
        }.getOrNull()
}