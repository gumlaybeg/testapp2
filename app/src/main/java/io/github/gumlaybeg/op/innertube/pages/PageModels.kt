package io.github.gumlaybeg.op.innertube.pages

import com.metrolist.innertubex.pages.AlbumItem as XAlbumItem
import com.metrolist.innertubex.pages.ArtistItem as XArtistItem
import com.metrolist.innertubex.pages.BrowseLink as XBrowseLink
import com.metrolist.innertubex.pages.PlaylistItem as XPlaylistItem
import com.metrolist.innertubex.pages.SongItem as XSongItem
import com.metrolist.innertubex.pages.YTItem as XYTItem
import io.github.gumlaybeg.op.innertube.models.Album
import io.github.gumlaybeg.op.innertube.models.AlbumItem
import io.github.gumlaybeg.op.innertube.models.Artist
import io.github.gumlaybeg.op.innertube.models.ArtistItem
import io.github.gumlaybeg.op.innertube.models.BrowseEndpoint
import io.github.gumlaybeg.op.innertube.models.PlaylistItem
import io.github.gumlaybeg.op.innertube.models.SongItem
import io.github.gumlaybeg.op.innertube.models.WatchEndpoint
import io.github.gumlaybeg.op.innertube.models.YTItem

data class AlbumPage(
    val album: AlbumItem,
    val songs: List<SongItem>,
    val otherVersions: List<AlbumItem>,
)

data class ArtistSection(
    val title: String,
    val items: List<YTItem>,
    val moreEndpoint: BrowseEndpoint?,
)

data class ArtistPage(
    val artist: ArtistItem,
    val sections: List<ArtistSection>,
    val description: String?,
)

data class ArtistItemsPage(
    val title: String,
    val items: List<YTItem>,
    val continuation: String?,
)

data class ArtistItemsContinuationPage(
    val items: List<YTItem>,
    val continuation: String?,
)

data class BrowseResult(
    val title: String?,
    val items: List<Item>,
) {
    data class Item(
        val title: String?,
        val items: List<YTItem>,
    )

    fun filterExplicit(enabled: Boolean = true): BrowseResult =
        if (enabled) copy(
            items = items.map {
                it.copy(items = it.items.filter { item -> !item.explicit })
            }
        ) else this
}

data class MoodAndGenres(
    val title: String,
    val items: List<Item>,
) {
    data class Item(
        val title: String,
        val stripeColor: Long,
        val endpoint: BrowseEndpoint,
    )
}

data class ExplorePage(
    val newReleaseAlbums: List<AlbumItem>,
    val moodAndGenres: List<MoodAndGenres.Item>,
)

data class HistoryPage(
    val sections: List<HistorySection>?,
) {
    data class HistorySection(
        val title: String,
        val songs: List<SongItem>,
    )
}

data class HomePage(
    val sections: List<Section>,
) {
    data class Section(
        val title: String,
        val label: String?,
        val thumbnail: String?,
        val endpoint: BrowseEndpoint?,
        val items: List<YTItem>,
    )
}

data class LibraryPage(
    val items: List<YTItem>,
    val continuation: String?,
)

data class LibraryContinuationPage(
    val items: List<YTItem>,
    val continuation: String?,
)

data class NextResult(
    val title: String? = null,
    val items: List<SongItem>,
    val currentIndex: Int? = null,
    val lyricsEndpoint: BrowseEndpoint? = null,
    val relatedEndpoint: BrowseEndpoint? = null,
    val continuation: String?,
    val endpoint: WatchEndpoint,
)

data class PlaylistPage(
    val playlist: PlaylistItem,
    val songs: List<SongItem>,
    val songsContinuation: String?,
    val continuation: String?,
)

data class PlaylistContinuationPage(
    val songs: List<SongItem>,
    val continuation: String?,
)

data class RelatedPage(
    val songs: List<SongItem>,
    val albums: List<AlbumItem>,
    val artists: List<ArtistItem>,
    val playlists: List<PlaylistItem>,
)

data class SearchResult(
    val items: List<YTItem>,
    val continuation: String? = null,
)

data class SearchSummary(
    val title: String,
    val items: List<YTItem>,
)

data class SearchSummaryPage(
    val summaries: List<SearchSummary>,
) {
    fun filterExplicit(enabled: Boolean = true): SearchSummaryPage =
        if (enabled) copy(
            summaries = summaries.map {
                it.copy(items = it.items.filter { item -> !item.explicit })
            }
        ) else this
}

internal fun XSongItem.toAppSongItem(): SongItem = SongItem(
    id = id,
    title = title,
    artists = artists.map { Artist(name = it.name, id = it.id) },
    album = album?.let { ref ->
        ref.id?.let { albumId -> Album(name = ref.name, id = albumId) }
    },
    duration = durationSeconds,
    setVideoId = playlistSetVideoId,
    thumbnail = thumbnail.orEmpty(),
    explicit = explicit,
    endpoint = WatchEndpoint(videoId = id, playlistSetVideoId = playlistSetVideoId),
)

internal fun XAlbumItem.toAppAlbumItem(): AlbumItem {
    val resolvedPlaylistId = playlistId ?: id
    return AlbumItem(
        browseId = id,
        playlistId = resolvedPlaylistId,
        id = id,
        title = title,
        artists = artists.map { Artist(name = it.name, id = it.id) }.ifEmpty { null },
        year = year,
        thumbnail = thumbnail.orEmpty(),
        explicit = explicit,
    )
}

internal fun XArtistItem.toAppArtistItem(): ArtistItem = ArtistItem(
    id = id,
    title = title,
    thumbnail = thumbnail.orEmpty(),
    channelId = id,
    shuffleEndpoint = WatchEndpoint(playlistId = "VL$id"),
    radioEndpoint = null,
)

internal fun XPlaylistItem.toAppPlaylistItem(): PlaylistItem {
    val resolvedId = playlistId ?: id
    val normalizedId = resolvedId.removePrefix("VL")
    return PlaylistItem(
        id = normalizedId,
        title = title,
        author = author?.let { Artist(name = it.name, id = it.id) },
        songCountText = subtitle,
        thumbnail = thumbnail.orEmpty(),
        playEndpoint = WatchEndpoint(playlistId = normalizedId),
        shuffleEndpoint = WatchEndpoint(playlistId = normalizedId, params = "wAEB8gECKAE%3D"),
        radioEndpoint = WatchEndpoint(playlistId = "RDAMPL$normalizedId"),
        isEditable = false,
    )
}

internal fun XYTItem.toAppYTItemOrNull(): YTItem? = when (this) {
    is XSongItem -> toAppSongItem()
    is XAlbumItem -> toAppAlbumItem()
    is XArtistItem -> toAppArtistItem()
    is XPlaylistItem -> toAppPlaylistItem()
    else -> null
}

internal fun XBrowseLink.toAppBrowseEndpoint(): BrowseEndpoint = BrowseEndpoint(
    browseId = id,
    params = params,
)
