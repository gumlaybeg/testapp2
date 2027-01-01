package io.github.gumlaybeg.op.utils

import android.net.ConnectivityManager
import androidx.media3.common.PlaybackException
import io.github.gumlaybeg.op.constants.AudioQuality
import io.github.gumlaybeg.op.innertube.NewPipeExtractor
import io.github.gumlaybeg.op.innertube.YouTube
import io.github.gumlaybeg.op.innertube.models.YouTubeClient
import io.github.gumlaybeg.op.innertube.models.YouTubeClient.Companion.ANDROID_CREATOR
import io.github.gumlaybeg.op.innertube.models.YouTubeClient.Companion.ANDROID_VR_NO_AUTH
import io.github.gumlaybeg.op.innertube.models.YouTubeClient.Companion.IOS
import io.github.gumlaybeg.op.innertube.models.YouTubeClient.Companion.MWEB
import io.github.gumlaybeg.op.innertube.models.YouTubeClient.Companion.TVHTML5_SIMPLY_EMBEDDED_PLAYER
import io.github.gumlaybeg.op.innertube.models.YouTubeClient.Companion.WEB
import io.github.gumlaybeg.op.innertube.models.YouTubeClient.Companion.WEB_REMIX
import io.github.gumlaybeg.op.innertube.models.response.PlayerResponse
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import timber.log.Timber
import com.metrolist.innertubex.models.response.PlayerResponse.StreamingData.Format as XFormat

object YTPlayerUtils {
    private const val logTag = "YTPlayerUtils"

    private val bridgeJson = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        isLenient = true
    }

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

                val resolvedUrl = resolveStreamUrlOrNull(rawFormat, videoId) ?: continue
                val expiresIn = streamPlayerResponse.streamingData?.expiresInSeconds ?: continue

                format = rawFormat.copy(url = resolvedUrl)
                streamUrl = resolvedUrl
                streamExpiresInSeconds = expiresIn

                if (clientIndex == STREAM_FALLBACK_CLIENTS.size - 1 || validateStatus(resolvedUrl)) {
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

    private suspend fun getSignatureTimestampOrNull(videoId: String): Int? {
        val fromInnerTubeX = runCatching {
            YouTube.ytConfigParser.fetchConfig(videoId, false).signatureTimestamp
        }.onFailure {
            Timber.tag(logTag).w(it, "InnerTubeX signature timestamp failed, falling back to NewPipeExtractor")
        }.getOrNull()

        if (fromInnerTubeX != null) return fromInnerTubeX

        return NewPipeExtractor.getSignatureTimestamp(videoId)
            .onFailure {
                Timber.tag(logTag).e(it, "NewPipeExtractor signature timestamp fallback also failed")
                reportException(it)
            }
            .getOrNull()
    }

    private suspend fun resolveStreamUrlOrNull(
        format: PlayerResponse.StreamingData.Format,
        videoId: String,
    ): String? {
        // Primary: InnerTubeX cipher service
        val fromInnerTubeX = runCatching {
            val encoded = bridgeJson.encodeToString(
                PlayerResponse.StreamingData.Format.serializer(),
                format,
            )
            val xFormat = bridgeJson.decodeFromString(XFormat.serializer(), encoded)
            YouTube.cipherService.processFormats(videoId, listOf(xFormat)).firstOrNull()?.url
        }.onFailure {
            Timber.tag(logTag).w(it, "InnerTubeX cipher resolution failed, falling back to NewPipeExtractor")
        }.getOrNull()

        if (!fromInnerTubeX.isNullOrBlank()) return fromInnerTubeX

        // Fallback: NewPipeExtractor
        val fromNewPipe = runCatching {
            NewPipeExtractor.getStreamUrl(format, videoId)
        }.onFailure {
            Timber.tag(logTag).e(it, "NewPipeExtractor stream URL fallback failed")
            reportException(it)
        }.getOrNull()

        return fromNewPipe ?: format.url
    }
}