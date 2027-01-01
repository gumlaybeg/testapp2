package io.github.gumlaybeg.op.utils

import android.net.ConnectivityManager
import com.metrolist.innertubex.extraction.ContentHints
import com.metrolist.innertubex.extraction.ExtractedStream
import com.metrolist.innertubex.extraction.StreamResolveException
import io.github.gumlaybeg.op.constants.AudioQuality
import io.github.gumlaybeg.op.innertube.NewPipeExtractor
import io.github.gumlaybeg.op.innertube.YouTube
import io.github.gumlaybeg.op.innertube.models.Thumbnail
import io.github.gumlaybeg.op.innertube.models.Thumbnails
import io.github.gumlaybeg.op.innertube.models.YouTubeClient.Companion.WEB_REMIX
import io.github.gumlaybeg.op.innertube.models.response.PlayerResponse
import kotlinx.coroutines.CancellationException
import timber.log.Timber
import kotlin.time.ExperimentalTime
import com.metrolist.innertubex.extraction.AudioQuality as XAudioQuality

object YTPlayerUtils {
    private const val logTag = "YTPlayerUtils"
    private const val DEFAULT_EXPIRES_SECONDS = 3600

    private val AUDIO_ONLY_HINTS: ContentHints = ContentHints().withStreamCapabilities(
        allowHls = false,
        allowSabr = false,
        allowBoundedRange = true,
        allowProgressive = true,
        allowWebmVideo = false,
    )

    data class PlaybackData(
        val audioConfig: PlayerResponse.PlayerConfig.AudioConfig?,
        val videoDetails: PlayerResponse.VideoDetails?,
        val format: PlayerResponse.StreamingData.Format,
        val streamUrl: String,
        val streamExpiresInSeconds: Int,
        val headers: Map<String, String> = emptyMap(),
        val clientName: String? = null,
    )

    @OptIn(ExperimentalTime::class)
    suspend fun playerResponseForPlayback(
        videoId: String,
        playlistId: String? = null,
        audioQuality: AudioQuality,
        connectivityManager: ConnectivityManager,
    ): Result<PlaybackData> = try {
        val isLoggedIn = YouTube.cookie != null
        Timber.tag(logTag).d(
            "Resolving playback for $videoId via InnerTubeX automatic clients (session=${if (isLoggedIn) "Logged in" else "Guest"}, quality=$audioQuality)"
        )

        val xQuality = mapAudioQuality(audioQuality, connectivityManager)

        val extracted: ExtractedStream? = try {
            YouTube.streamExtractor.extract(
                videoId,
                AUDIO_ONLY_HINTS,
                emptySet(),
                xQuality,
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: InterruptedException) {
            throw e
        } catch (e: Throwable) {
            if (e is StreamResolveException) {
                val diagSummary = e.diagnostics?.attempts
                    ?.joinToString(" | ") { "${it.clientName}(${it.profileId}): ${it.outcome}" }
                    .orEmpty()
                Timber.tag(logTag).w(
                    e,
                    "InnerTubeX streamExtractor failed for $videoId (reason=${e.reason}): $diagSummary"
                )
            } else {
                Timber.tag(logTag).w(e, "InnerTubeX streamExtractor threw for $videoId")
            }

            // Secondary fallback: NewPipeExtractor
            val fallbackData = resolveViaNewPipeFallback(videoId, audioQuality, connectivityManager)
            if (fallbackData != null) {
                return Result.success(fallbackData)
            }
            throw e
        }

        if (extracted == null || extracted.audioUrl.isBlank()) {
            val fallbackData = resolveViaNewPipeFallback(videoId, audioQuality, connectivityManager)
            if (fallbackData != null) {
                return Result.success(fallbackData)
            }
            throw IllegalStateException("InnerTubeX returned empty stream for $videoId (client=${extracted?.clientName})")
        }

        val attempts = extracted.streamDiagnostics?.attempts
            ?.joinToString(" | ") { "${it.clientName}: ${it.outcome}" }
            .orEmpty()
        Timber.tag(logTag).i(
            "Resolved playable stream for $videoId via InnerTubeX client=${extracted.clientName} profile=${extracted.profileId} itag=${extracted.itag} mime=${extracted.mimeType} headers=${extracted.headers.keys}${if (attempts.isNotBlank()) " [attempts: $attempts]" else ""}"
        )

        val expiresInSeconds = runCatching {
            val expiresAt = extracted.expiresAt ?: return@runCatching DEFAULT_EXPIRES_SECONDS
            val diffSec = (expiresAt.toEpochMilliseconds() - System.currentTimeMillis()) / 1000L
            diffSec.coerceIn(60L, 6 * 3600L).toInt()
        }.getOrDefault(DEFAULT_EXPIRES_SECONDS)

        Result.success(extracted.toPlaybackData(expiresInSeconds))
    } catch (e: CancellationException) {
        throw e
    } catch (e: InterruptedException) {
        throw e
    } catch (e: Throwable) {
        Result.failure(e)
    }

    suspend fun playerResponseForMetadata(
        videoId: String,
        playlistId: String? = null,
    ): Result<PlayerResponse> {
        return YouTube.player(videoId, playlistId, client = WEB_REMIX)
            .onSuccess { Timber.tag(logTag).d("Successfully fetched metadata for $videoId") }
            .onFailure { Timber.tag(logTag).e(it, "Failed to fetch metadata for $videoId") }
    }

    private fun mapAudioQuality(
        audioQuality: AudioQuality,
        connectivityManager: ConnectivityManager,
    ): XAudioQuality = when (audioQuality) {
        AudioQuality.AUTO -> if (connectivityManager.isActiveNetworkMetered) XAudioQuality.LOW else XAudioQuality.HIGH
        AudioQuality.HIGH -> XAudioQuality.HIGH
        AudioQuality.LOW -> XAudioQuality.LOW
    }

    private fun ExtractedStream.toPlaybackData(expiresInSeconds: Int): PlaybackData {
        val baseMime = mimeType?.ifBlank { "audio/mp4" } ?: "audio/mp4"
        val codecValue = codecs
        val fullMimeType = buildString {
            append(baseMime)
            if (!codecValue.isNullOrBlank() && !baseMime.contains("codecs=")) {
                append("; codecs=\"")
                append(codecValue)
                append("\"")
            }
        }

        val format = PlayerResponse.StreamingData.Format(
            itag = itag,
            url = audioUrl,
            mimeType = fullMimeType,
            bitrate = bitrate ?: 128_000,
            width = null,
            height = null,
            contentLength = contentLengthBytes,
            quality = "tiny",
            fps = null,
            qualityLabel = null,
            averageBitrate = bitrate,
            audioQuality = "AUDIO_QUALITY_MEDIUM",
            approxDurationMs = mediaMetadata?.durationSeconds?.let { (it * 1000L).toString() },
            audioSampleRate = sampleRate,
            audioChannels = null,
            loudnessDb = loudnessDb,
            lastModified = null,
            signatureCipher = null,
            cipher = null,
            audioTrack = null,
        )

        val audioConfig = (perceptualLoudnessDb ?: loudnessDb)?.let { db ->
            PlayerResponse.PlayerConfig.AudioConfig(
                loudnessDb = db,
                perceptualLoudnessDb = perceptualLoudnessDb,
            )
        }

        val details = mediaMetadata?.let { meta ->
            PlayerResponse.VideoDetails(
                videoId = videoId,
                title = meta.title,
                author = meta.author,
                channelId = meta.channelId.orEmpty(),
                lengthSeconds = meta.durationSeconds?.toString().orEmpty(),
                musicVideoType = meta.musicVideoType,
                viewCount = meta.viewCount,
                thumbnail = Thumbnails(
                    thumbnails = meta.thumbnails.map { t ->
                        Thumbnail(url = t.url, width = t.width, height = t.height)
                    }
                ),
            )
        }

        return PlaybackData(
            audioConfig = audioConfig,
            videoDetails = details,
            format = format,
            streamUrl = audioUrl,
            streamExpiresInSeconds = expiresInSeconds,
            headers = headers,
            clientName = clientName,
        )
    }

    private fun resolveViaNewPipeFallback(
        videoId: String,
        audioQuality: AudioQuality,
        connectivityManager: ConnectivityManager,
    ): PlaybackData? = runCatching {
        val streams = NewPipeExtractor.newPipePlayer(videoId)
        if (streams.isEmpty()) return null

        val preferredItags = when (audioQuality) {
            AudioQuality.LOW -> listOf(249, 139, 250, 140, 251)
            AudioQuality.HIGH -> listOf(251, 140, 250, 249, 139)
            AudioQuality.AUTO -> if (connectivityManager.isActiveNetworkMetered) {
                listOf(249, 139, 250, 140, 251)
            } else {
                listOf(251, 140, 250, 249, 139)
            }
        }

        val chosen = preferredItags
            .firstNotNullOfOrNull { target -> streams.firstOrNull { it.first == target && it.second.isNotBlank() } }
            ?: streams.firstOrNull { it.first in listOf(251, 250, 249, 140, 139, 171) && it.second.isNotBlank() }
            ?: return null

        val (itag, url) = chosen
        val mimeType = when (itag) {
            251, 250, 249, 171 -> "audio/webm; codecs=\"opus\""
            else -> "audio/mp4; codecs=\"mp4a.40.2\""
        }
        val bitrate = when (itag) {
            251 -> 160_000
            140 -> 128_000
            250 -> 70_000
            249, 139 -> 48_000
            else -> 128_000
        }

        Timber.tag(logTag).i("Resolved playable stream for $videoId via NewPipeExtractor fallback (itag=$itag)")

        PlaybackData(
            audioConfig = null,
            videoDetails = null,
            format = PlayerResponse.StreamingData.Format(
                itag = itag,
                url = url,
                mimeType = mimeType,
                bitrate = bitrate,
                width = null,
                height = null,
                contentLength = null,
                quality = "tiny",
                fps = null,
                qualityLabel = null,
                averageBitrate = bitrate,
                audioQuality = "AUDIO_QUALITY_MEDIUM",
                approxDurationMs = null,
                audioSampleRate = null,
                audioChannels = null,
                loudnessDb = null,
                lastModified = null,
                signatureCipher = null,
                cipher = null,
                audioTrack = null,
            ),
            streamUrl = url,
            streamExpiresInSeconds = DEFAULT_EXPIRES_SECONDS,
            headers = emptyMap(),
            clientName = "NEWPIPE",
        )
    }.onFailure {
        Timber.tag(logTag).e(it, "NewPipeExtractor fallback failed for $videoId")
        reportException(it, tag = logTag, category = AppLogCategory.PLAYBACK)
    }.getOrNull()
}