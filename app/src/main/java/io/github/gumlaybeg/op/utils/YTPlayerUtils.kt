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
        Timber.tag(logTag).d("Signature timestamp for $videoId: $signatureTimestamp")

        val isLoggedIn = YouTube.cookie != null
        Timber.tag(logTag)
            .d("Session status for $videoId: ${if (isLoggedIn) "Logged in" else "Guest"}")

        val attemptNotes = mutableListOf<String>()
        val mainPlayerResponse =
            YouTube.player(videoId, playlistId, MAIN_CLIENT, signatureTimestamp)
                .onFailure {
                    Timber.tag(logTag).e(it, "MAIN_CLIENT (${MAIN_CLIENT.clientName}) player() failed for $videoId")
                    attemptNotes += "${MAIN_CLIENT.clientName}: ${it.javaClass.simpleName}: ${it.message}"
                }
                .getOrThrow()

        val audioConfig = mainPlayerResponse.playerConfig?.audioConfig
        val videoDetails = mainPlayerResponse.videoDetails
        var format: PlayerResponse.StreamingData.Format? = null
        var streamUrl: String? = null
        var streamExpiresInSeconds: Int? = null
        var streamPlayerResponse: PlayerResponse? = null

        for (clientIndex in (-1 until STREAM_FALLBACK_CLIENTS.size)) {
            val client: YouTubeClient
            if (clientIndex == -1) {
                client = MAIN_CLIENT
                streamPlayerResponse = mainPlayerResponse
            } else {
                client = STREAM_FALLBACK_CLIENTS[clientIndex]
                if (client.loginRequired && !isLoggedIn && YouTube.cookie == null) {
                    attemptNotes += "${client.clientName}: skipped (login required)"
                    continue
                }
                streamPlayerResponse =
                    YouTube.player(videoId, playlistId, client, signatureTimestamp)
                        .onFailure {
                            Timber.tag(logTag).w(it, "Fallback ${client.clientName} player() failed for $videoId")
                            attemptNotes += "${client.clientName}: ${it.javaClass.simpleName}: ${it.message}"
                        }
                        .getOrNull()
            }

            if (streamPlayerResponse?.playabilityStatus?.status == "OK") {
                val rawFormat = findFormat(
                    streamPlayerResponse,
                    audioQuality,
                    connectivityManager,
                )
                if (rawFormat == null) {
                    attemptNotes += "${client.clientName}: no audio format"
                    continue
                }

                val resolvedUrl = resolveStreamUrlOrNull(rawFormat, videoId, client.clientName)
                if (resolvedUrl.isNullOrBlank()) {
                    attemptNotes += "${client.clientName}: itag ${rawFormat.itag} cipher/url unresolved"
                    continue
                }
                val expiresIn = streamPlayerResponse.streamingData?.expiresInSeconds
                if (expiresIn == null) {
                    attemptNotes += "${client.clientName}: missing expiresInSeconds"
                    continue
                }

                format = rawFormat.copy(url = resolvedUrl)
                streamUrl = resolvedUrl
                streamExpiresInSeconds = expiresIn

                val isLastClient = clientIndex == STREAM_FALLBACK_CLIENTS.size - 1
                val valid = if (isLastClient) true else validateStatus(resolvedUrl, client.clientName, videoId)
                if (valid) {
                    Timber.tag(logTag).i("Resolved playable stream for $videoId via ${client.clientName} (itag=${rawFormat.itag})")
                    break
                } else {
                    attemptNotes += "${client.clientName}: stream HEAD validation failed"
                }
            } else {
                val status = streamPlayerResponse?.playabilityStatus?.status ?: "null"
                val reason = streamPlayerResponse?.playabilityStatus?.reason
                attemptNotes += "${client.clientName}: $status${reason?.let { " ($it)" }.orEmpty()}"
                Timber.tag(logTag)
                    .w("Client ${client.clientName} not OK for $videoId: status=$status, reason=$reason")
            }
        }

        if (streamPlayerResponse == null) {
            val summary = attemptNotes.joinToString(" | ").ifBlank { "no player response" }
            throw Exception("Bad stream player response ($videoId): $summary")
        }

        if (streamPlayerResponse.playabilityStatus.status != "OK") {
            val status = streamPlayerResponse.playabilityStatus.status
            val reason = streamPlayerResponse.playabilityStatus.reason
            throw PlaybackException(
                reason?.takeIf { it.isNotBlank() } ?: "Unplayable ($status)",
                null,
                PlaybackException.ERROR_CODE_REMOTE_ERROR,
            )
        }

        val finalFormat = format ?: throw Exception(
            "Could not find format ($videoId): ${attemptNotes.joinToString(" | ")}"
        )
        val finalUrl = streamUrl ?: throw Exception(
            "Could not find stream url ($videoId): ${attemptNotes.joinToString(" | ")}"
        )
        val finalExpires = streamExpiresInSeconds ?: throw Exception(
            "Missing stream expire time ($videoId)"
        )

        PlaybackData(
            audioConfig = audioConfig,
            videoDetails = videoDetails,
            format = finalFormat,
            streamUrl = finalUrl,
            streamExpiresInSeconds = finalExpires,
        )
    }

    suspend fun playerResponseForMetadata(
        videoId: String,
        playlistId: String? = null,
    ): Result<PlayerResponse> {
        return YouTube.player(videoId, playlistId, client = MAIN_CLIENT)
            .onSuccess { Timber.tag(logTag).d("Successfully fetched metadata for $videoId") }
            .onFailure { Timber.tag(logTag).e(it, "Failed to fetch metadata for $videoId") }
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

    private fun validateStatus(url: String, clientName: String, videoId: String): Boolean {
        try {
            val requestBuilder = okhttp3.Request.Builder()
                .head()
                .url(url)
            httpClient.newCall(requestBuilder.build()).execute().use { response ->
                if (!response.isSuccessful) {
                    Timber.tag(logTag).w("HEAD validation failed for $videoId [$clientName]: HTTP ${response.code} ${response.message}")
                }
                return response.isSuccessful
            }
        } catch (e: Exception) {
            Timber.tag(logTag).e(e, "Stream URL validation exception for $videoId [$clientName]")
            reportException(e, tag = logTag, category = AppLogCategory.PLAYBACK)
        }
        return false
    }

    private suspend fun getSignatureTimestampOrNull(videoId: String): Int? {
        val fromInnerTubeX = runCatching {
            YouTube.ytConfigParser.fetchConfig(videoId, false).signatureTimestamp
        }.onFailure {
            Timber.tag(logTag).w(it, "InnerTubeX signature timestamp failed for $videoId, falling back to NewPipeExtractor")
        }.getOrNull()

        if (fromInnerTubeX != null) return fromInnerTubeX

        return NewPipeExtractor.getSignatureTimestamp(videoId)
            .onFailure {
                Timber.tag(logTag).e(it, "NewPipeExtractor signature timestamp fallback also failed for $videoId")
                reportException(it, tag = logTag, category = AppLogCategory.PLAYBACK)
            }
            .getOrNull()
    }

    private suspend fun resolveStreamUrlOrNull(
        format: PlayerResponse.StreamingData.Format,
        videoId: String,
        clientName: String,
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
            Timber.tag(logTag).w(it, "InnerTubeX cipher failed for $videoId [$clientName, itag=${format.itag}], trying NewPipeExtractor")
        }.getOrNull()

        if (!fromInnerTubeX.isNullOrBlank()) return fromInnerTubeX

        // Fallback: NewPipeExtractor
        val fromNewPipe = runCatching {
            NewPipeExtractor.getStreamUrl(format, videoId)
        }.onFailure {
            Timber.tag(logTag).e(it, "NewPipeExtractor stream URL fallback failed for $videoId [$clientName, itag=${format.itag}]")
            reportException(it, tag = logTag, category = AppLogCategory.PLAYBACK)
        }.getOrNull()

        if (!fromNewPipe.isNullOrBlank()) {
            Timber.tag(logTag).i("Resolved stream URL for $videoId [$clientName] via NewPipeExtractor fallback")
            return fromNewPipe
        }

        return format.url
    }
}