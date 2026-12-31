package io.github.gumlaybeg.op.innertube.models

import com.metrolist.innertubex.models.AccountInfo as XAccountInfo
import com.metrolist.innertubex.models.BrowseEndpoint as XBrowseEndpoint
import com.metrolist.innertubex.models.WatchEndpoint as XWatchEndpoint
import com.metrolist.innertubex.models.YouTubeClient as XYouTubeClient
import com.metrolist.innertubex.models.YouTubeLocale as XYouTubeLocale
import com.metrolist.innertubex.models.response.PlayerResponse as XPlayerResponse

typealias YouTubeClient = XYouTubeClient
typealias YouTubeLocale = XYouTubeLocale
typealias PlayerResponse = XPlayerResponse
typealias AccountInfo = XAccountInfo

data class WatchEndpoint(
    val videoId: String? = null,
    val playlistId: String? = null,
    val playlistSetVideoId: String? = null,
    val index: Int? = null,
    val params: String? = null,
) {
    fun toInnerTubeX(): XWatchEndpoint = XWatchEndpoint(
        videoId = videoId.orEmpty(),
        playlistId = playlistId,
        index = index,
        params = params,
    )
}

data class BrowseEndpoint(
    val browseId: String,
    val params: String? = null,
) {
    val isArtistEndpoint: Boolean
        get() = browseId.startsWith("UC")

    fun toInnerTubeX(): XBrowseEndpoint = XBrowseEndpoint(
        browseId = browseId,
        params = params,
    )
}

sealed class YTItem {
    abstract val id: String
    abstract val title: String
    abstract val thumbnail: String
    abstract val explicit: Boolean
    abstract val shareLink: String
}

data class Artist(
    val name: String,
    val id: String?,
)

data class Album(
    val name: String,
    val id: String,
)

data class SongItem(
    override val id: String,
    override val title: String,
    val artists: List<Artist>,
    val album: Album? = null,
    val duration: Int? = null,
    val setVideoId: String? = null,
    override val thumbnail: String,
    override val explicit: Boolean = false,
    val endpoint: WatchEndpoint? = null,
) : YTItem() {
    override val shareLink: String
        get() = "https://music.youtube.com/watch?v=$id"
}

data class AlbumItem(
    val browseId: String,
    val playlistId: String,
    override val id: String = browseId,
    override val title: String,
    val artists: List<Artist>?,
    val year: Int? = null,
    override val thumbnail: String,
    override val explicit: Boolean = false,
) : YTItem() {
    override val shareLink: String
        get() = "https://music.youtube.com/playlist?list=$playlistId"
}

data class PlaylistItem(
    override val id: String,
    override val title: String,
    var author: Artist?,
    val songCountText: String?,
    override val thumbnail: String,
    val playEndpoint: WatchEndpoint?,
    val shuffleEndpoint: WatchEndpoint?,
    val radioEndpoint: WatchEndpoint?,
    val isEditable: Boolean = false,
) : YTItem() {
    override val explicit: Boolean
        get() = false
    override val shareLink: String
        get() = "https://music.youtube.com/playlist?list=$id"
}

data class ArtistItem(
    override val id: String,
    override val title: String,
    override val thumbnail: String,
    val channelId: String? = null,
    val shuffleEndpoint: WatchEndpoint?,
    val radioEndpoint: WatchEndpoint?,
) : YTItem() {
    override val explicit: Boolean
        get() = false
    override val shareLink: String
        get() = "https://music.youtube.com/channel/$id"
}

data class SearchSuggestions(
    val queries: List<String>,
    val recommendedItems: List<YTItem>,
)

fun <T : YTItem> List<T>.filterExplicit(enabled: Boolean = true): List<T> =
    if (enabled) filter { !it.explicit } else this
