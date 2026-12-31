package io.github.gumlaybeg.op.innertube

import com.metrolist.innertubex.InnerTube as XInnerTube
import com.metrolist.innertubex.cipher.PlayerConfigRepository
import com.metrolist.innertubex.cipher.RemotePlayerConfigStore
import com.metrolist.innertubex.cipher.YouTubeCipherService
import com.metrolist.innertubex.extraction.YtConfigParserImpl
import com.metrolist.innertubex.models.YouTubeClient.Companion.WEB
import com.metrolist.innertubex.models.YouTubeClient.Companion.WEB_REMIX
import com.metrolist.innertubex.models.response.AccountMenuResponse
import com.metrolist.innertubex.models.response.CreatePlaylistResponse
import com.metrolist.innertubex.models.response.GetQueueResponse
import com.metrolist.innertubex.models.response.GetSearchSuggestionsResponse
import com.metrolist.innertubex.pages.AlbumItem as XAlbumItem
import com.metrolist.innertubex.pages.ArtistItem as XArtistItem
import com.metrolist.innertubex.pages.BrowseLink as XBrowseLink
import com.metrolist.innertubex.pages.PageContinuation
import com.metrolist.innertubex.pages.PlaylistItem as XPlaylistItem
import com.metrolist.innertubex.pages.SearchFilter as XSearchFilter
import com.metrolist.innertubex.pages.SongItem as XSongItem
import com.metrolist.innertubex.pages.albumPage
import com.metrolist.innertubex.pages.artistPage
import com.metrolist.innertubex.pages.browsePage
import com.metrolist.innertubex.pages.home as xHome
import com.metrolist.innertubex.pages.lyrics as xLyrics
import com.metrolist.innertubex.pages.moodsAndGenres
import com.metrolist.innertubex.pages.moreItems
import com.metrolist.innertubex.pages.moreQueue
import com.metrolist.innertubex.pages.moreSearchResults
import com.metrolist.innertubex.pages.moreSections
import com.metrolist.innertubex.pages.playlistPage
import com.metrolist.innertubex.pages.searchPage
import com.metrolist.innertubex.pages.watchQueue
import com.metrolist.innertubex.transcriptCues
import io.github.gumlaybeg.op.innertube.models.AccountInfo
import io.github.gumlaybeg.op.innertube.models.Album
import io.github.gumlaybeg.op.innertube.models.AlbumItem
import io.github.gumlaybeg.op.innertube.models.Artist
import io.github.gumlaybeg.op.innertube.models.ArtistItem
import io.github.gumlaybeg.op.innertube.models.BrowseEndpoint
import io.github.gumlaybeg.op.innertube.models.PlayerResponse
import io.github.gumlaybeg.op.innertube.models.PlaylistItem
import io.github.gumlaybeg.op.innertube.models.SearchSuggestions
import io.github.gumlaybeg.op.innertube.models.SongItem
import io.github.gumlaybeg.op.innertube.models.WatchEndpoint
import io.github.gumlaybeg.op.innertube.models.YTItem
import io.github.gumlaybeg.op.innertube.models.YouTubeClient
import io.github.gumlaybeg.op.innertube.models.YouTubeLocale
import io.github.gumlaybeg.op.innertube.pages.AlbumPage
import io.github.gumlaybeg.op.innertube.pages.ArtistItemsContinuationPage
import io.github.gumlaybeg.op.innertube.pages.ArtistItemsPage
import io.github.gumlaybeg.op.innertube.pages.ArtistPage
import io.github.gumlaybeg.op.innertube.pages.ArtistSection
import io.github.gumlaybeg.op.innertube.pages.BrowseResult
import io.github.gumlaybeg.op.innertube.pages.ExplorePage
import io.github.gumlaybeg.op.innertube.pages.HistoryPage
import io.github.gumlaybeg.op.innertube.pages.HomePage
import io.github.gumlaybeg.op.innertube.pages.LibraryContinuationPage
import io.github.gumlaybeg.op.innertube.pages.LibraryPage
import io.github.gumlaybeg.op.innertube.pages.MoodAndGenres
import io.github.gumlaybeg.op.innertube.pages.NextResult
import io.github.gumlaybeg.op.innertube.pages.PlaylistContinuationPage
import io.github.gumlaybeg.op.innertube.pages.PlaylistPage
import io.github.gumlaybeg.op.innertube.pages.RelatedPage
import io.github.gumlaybeg.op.innertube.pages.SearchResult
import io.github.gumlaybeg.op.innertube.pages.SearchSummary
import io.github.gumlaybeg.op.innertube.pages.SearchSummaryPage
import io.github.gumlaybeg.op.innertube.pages.toAppAlbumItem
import io.github.gumlaybeg.op.innertube.pages.toAppArtistItem
import io.github.gumlaybeg.op.innertube.pages.toAppBrowseEndpoint
import io.github.gumlaybeg.op.innertube.pages.toAppPlaylistItem
import io.github.gumlaybeg.op.innertube.pages.toAppSongItem
import io.github.gumlaybeg.op.innertube.pages.toAppYTItemOrNull
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.compression.ContentEncoding
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.net.Proxy
import kotlin.random.Random

/**
 * Application facade backed entirely by InnerTubeX (com.metrolist.innertubex).
 */
object YouTube {
    private fun buildHttpClient(proxy: Proxy?): HttpClient = HttpClient(OkHttp) {
        engine {
            this.proxy = proxy
        }
        install(ContentNegotiation) {
            json(
                Json {
                    ignoreUnknownKeys = true
                    isLenient = true
                }
            )
        }
        install(ContentEncoding) {
            gzip()
            deflate()
        }
    }

    @Volatile
    private var _proxy: Proxy? = null

    @Volatile
    private var httpClient: HttpClient = buildHttpClient(null)

    @Volatile
    private var innerTube: XInnerTube = XInnerTube(httpClient)

    @Volatile
    private var configStore: RemotePlayerConfigStore =
        RemotePlayerConfigStore(httpClient, PlayerConfigRepository.disabled())

    @Volatile
    var cipherService: YouTubeCipherService = YouTubeCipherService(httpClient, configStore)
        private set

    @Volatile
    var ytConfigParser: YtConfigParserImpl = YtConfigParserImpl(
        httpClient = httpClient,
        innerTube = innerTube,
        remotePlayerConfigStore = configStore,
        cipherService = cipherService,
    )
        private set

    val client: XInnerTube
        get() = innerTube

    var locale: YouTubeLocale
        get() = innerTube.locale
        set(value) {
            innerTube.locale = value
        }

    var visitorData: String?
        get() = innerTube.visitorData
        set(value) {
            innerTube.visitorData = value
        }

    var dataSyncId: String?
        get() = innerTube.dataSyncId
        set(value) {
            innerTube.dataSyncId = value
        }

    var cookie: String?
        get() = innerTube.cookie
        set(value) {
            innerTube.cookie = value
        }

    var useLoginForBrowse: Boolean
        get() = innerTube.useLoginForBrowse
        set(value) {
            innerTube.useLoginForBrowse = value
        }

    var proxy: Proxy?
        get() = _proxy
        set(value) {
            if (_proxy == value) return
            val prevLocale = innerTube.locale
            val prevVisitor = innerTube.visitorData
            val prevDataSync = innerTube.dataSyncId
            val prevCookie = innerTube.cookie
            val prevUseLogin = innerTube.useLoginForBrowse
            val oldInnerTube = innerTube
            val oldHttp = httpClient

            _proxy = value
            val newHttp = buildHttpClient(value)
            val newInnerTube = XInnerTube(newHttp).apply {
                locale = prevLocale
                visitorData = prevVisitor
                dataSyncId = prevDataSync
                cookie = prevCookie
                useLoginForBrowse = prevUseLogin
            }
            val newConfigStore = RemotePlayerConfigStore(newHttp, PlayerConfigRepository.disabled())
            val newCipher = YouTubeCipherService(newHttp, newConfigStore)
            val newParser = YtConfigParserImpl(
                httpClient = newHttp,
                innerTube = newInnerTube,
                remotePlayerConfigStore = newConfigStore,
                cipherService = newCipher,
            )

            httpClient = newHttp
            innerTube = newInnerTube
            configStore = newConfigStore
            cipherService = newCipher
            ytConfigParser = newParser

            runCatching { oldInnerTube.close() }
            runCatching { oldHttp.close() }
        }

    suspend fun searchSuggestions(query: String): Result<SearchSuggestions> = runCatching {
        val response = innerTube.getSearchSuggestions(WEB_REMIX, query)
            .body<GetSearchSuggestionsResponse>()
        val sections = response.contents.orEmpty()
        val queries = sections.getOrNull(0)
            ?.get("searchSuggestionsSectionRenderer")?.jsonObject
            ?.get("contents")?.jsonArray
            ?.mapNotNull { el ->
                el.jsonObject["searchSuggestionRenderer"]?.jsonObject
                    ?.get("suggestion")?.jsonObject
                    ?.get("runs")?.jsonArray
                    ?.joinToString("") { it.jsonObject["text"]?.jsonPrimitive?.contentOrNull.orEmpty() }
                    ?.takeIf { it.isNotBlank() }
            }.orEmpty()
        val recommendedItems = sections.getOrNull(1)
            ?.get("searchSuggestionsSectionRenderer")?.jsonObject
            ?.get("contents")?.jsonArray
            ?.mapNotNull { el -> parseSearchSuggestionItem(el.jsonObject) }
            .orEmpty()
        SearchSuggestions(
            queries = queries,
            recommendedItems = recommendedItems,
        )
    }

    suspend fun searchSummary(query: String): Result<SearchSummaryPage> = runCatching {
        val page = innerTube.searchPage(query, null)
        SearchSummaryPage(
            summaries = page.sections.mapNotNull { section ->
                val items = section.items.mapNotNull { it.toAppYTItemOrNull() }.distinctBy { it.id }
                if (items.isEmpty()) null
                else SearchSummary(title = section.title.orEmpty().ifBlank { "Results" }, items = items)
            }
        )
    }

    suspend fun search(query: String, filter: SearchFilter): Result<SearchResult> = runCatching {
        val xFilter = filter.toXSearchFilter()
        val page = innerTube.searchPage(query, xFilter)
        SearchResult(
            items = page.items.mapNotNull { it.toAppYTItemOrNull() },
            continuation = page.continuation?.token,
        )
    }

    suspend fun searchContinuation(continuation: String): Result<SearchResult> = runCatching {
        val page = innerTube.moreSearchResults(PageContinuation(continuation))
        SearchResult(
            items = page.items.mapNotNull { it.toAppYTItemOrNull() },
            continuation = page.continuation?.token,
        )
    }

    suspend fun album(browseId: String, withSongs: Boolean = true): Result<AlbumPage> = runCatching {
        val page = innerTube.albumPage(browseId) ?: error("Album not found")
        val albumItem = page.album.toAppAlbumItem()
        val songs = if (withSongs) {
            val baseSongs = page.songs.map { it.toAppSongItem() }.toMutableList()
            var cont = page.songsContinuation
            while (cont != null) {
                val more = innerTube.moreItems(cont)
                baseSongs += more.items.mapNotNull { (it as? XSongItem)?.toAppSongItem() }
                cont = more.continuation
            }
            baseSongs
        } else {
            emptyList()
        }
        val otherVersions = page.sections
            .flatMap { it.items }
            .mapNotNull { (it as? XAlbumItem)?.toAppAlbumItem() }
        AlbumPage(
            album = albumItem,
            songs = songs,
            otherVersions = otherVersions,
        )
    }

    suspend fun albumSongs(playlistId: String): Result<List<SongItem>> = runCatching {
        val page = innerTube.playlistPage("VL$playlistId") ?: error("Playlist not found")
        val songs = page.items.items.mapNotNull { (it as? XSongItem)?.toAppSongItem() }.toMutableList()
        var cont = page.items.continuation
        while (cont != null) {
            val more = innerTube.moreItems(cont)
            songs += more.items.mapNotNull { (it as? XSongItem)?.toAppSongItem() }
            cont = more.continuation
        }
        songs
    }

    suspend fun artist(browseId: String): Result<ArtistPage> = runCatching {
        val page = innerTube.artistPage(browseId) ?: error("Artist not found")
        ArtistPage(
            artist = page.artist.toAppArtistItem(),
            sections = page.sections.mapNotNull { section ->
                val items = section.items.mapNotNull { it.toAppYTItemOrNull() }
                if (items.isEmpty()) null
                else ArtistSection(
                    title = section.title.orEmpty(),
                    items = items,
                    moreEndpoint = section.more?.toAppBrowseEndpoint(),
                )
            },
            description = page.description,
        )
    }

    suspend fun artistItems(endpoint: BrowseEndpoint): Result<ArtistItemsPage> = runCatching {
        val page = innerTube.browsePage(endpoint.browseId, endpoint.params)
        val firstSection = page.sections.firstOrNull()
        ArtistItemsPage(
            title = page.title.orEmpty().ifBlank { firstSection?.title.orEmpty() },
            items = page.sections.flatMap { section -> section.items.mapNotNull { it.toAppYTItemOrNull() } },
            continuation = firstSection?.continuation?.token ?: page.continuation?.token,
        )
    }

    suspend fun artistItemsContinuation(continuation: String): Result<ArtistItemsContinuationPage> = runCatching {
        val page = innerTube.moreItems(PageContinuation(continuation))
        ArtistItemsContinuationPage(
            items = page.items.mapNotNull { it.toAppYTItemOrNull() },
            continuation = page.continuation?.token,
        )
    }

    suspend fun playlist(playlistId: String): Result<PlaylistPage> = runCatching {
        val normalizedId = playlistId.removePrefix("VL")
        val page = innerTube.playlistPage(normalizedId, setLogin = true) ?: error("Playlist not found")
        PlaylistPage(
            playlist = page.playlist.toAppPlaylistItem(),
            songs = page.items.items.mapNotNull { (it as? XSongItem)?.toAppSongItem() },
            songsContinuation = page.items.continuation?.token,
            continuation = page.sections.firstOrNull()?.continuation?.token,
        )
    }

    suspend fun playlistContinuation(continuation: String): Result<PlaylistContinuationPage> = runCatching {
        val page = innerTube.moreItems(PageContinuation(continuation), setLogin = true)
        PlaylistContinuationPage(
            songs = page.items.mapNotNull { (it as? XSongItem)?.toAppSongItem() },
            continuation = page.continuation?.token,
        )
    }

    suspend fun home(): Result<HomePage> = runCatching {
        var page = innerTube.xHome()
        val sections = page.sections.mapNotNull { section ->
            val items = section.items.mapNotNull { it.toAppYTItemOrNull() }
            if (items.isEmpty()) null
            else HomePage.Section(
                title = section.title.orEmpty(),
                label = null,
                thumbnail = null,
                endpoint = section.more?.toAppBrowseEndpoint(),
                items = items,
            )
        }.toMutableList()
        var cont = page.continuation
        var maxPages = 3
        while (cont != null && maxPages-- > 0) {
            page = innerTube.moreSections(cont)
            sections += page.sections.mapNotNull { section ->
                val items = section.items.mapNotNull { it.toAppYTItemOrNull() }
                if (items.isEmpty()) null
                else HomePage.Section(
                    title = section.title.orEmpty(),
                    label = null,
                    thumbnail = null,
                    endpoint = section.more?.toAppBrowseEndpoint(),
                    items = items,
                )
            }
            cont = page.continuation
        }
        HomePage(sections)
    }

    suspend fun explore(): Result<ExplorePage> = runCatching {
        val newReleases = newReleaseAlbums().getOrDefault(emptyList())
        val moods = moodAndGenres().getOrDefault(emptyList()).flatMap { it.items }
        ExplorePage(
            newReleaseAlbums = newReleases,
            moodAndGenres = moods,
        )
    }

    suspend fun newReleaseAlbums(): Result<List<AlbumItem>> = runCatching {
        val page = innerTube.browsePage("FEmusic_new_releases_albums")
        page.sections.flatMap { it.items }.mapNotNull { (it as? XAlbumItem)?.toAppAlbumItem() }
    }

    suspend fun moodAndGenres(): Result<List<MoodAndGenres>> = runCatching {
        val page = innerTube.moodsAndGenres()
        page.sections.mapNotNull { section ->
            val links = section.items.mapNotNull { item ->
                (item as? XBrowseLink)?.let { link ->
                    MoodAndGenres.Item(
                        title = link.title,
                        stripeColor = link.color ?: 0xFF6750A4,
                        endpoint = link.toAppBrowseEndpoint(),
                    )
                }
            }
            if (links.isEmpty()) null
            else MoodAndGenres(title = section.title.orEmpty(), items = links)
        }
    }

    suspend fun browse(browseId: String, params: String?): Result<BrowseResult> = runCatching {
        val page = innerTube.browsePage(browseId, params)
        BrowseResult(
            title = page.title?.ifBlank { null },
            items = page.sections.mapNotNull { section ->
                val items = section.items.mapNotNull { it.toAppYTItemOrNull() }
                if (items.isEmpty()) null
                else BrowseResult.Item(title = section.title?.ifBlank { null }, items = items)
            },
        )
    }

    suspend fun library(browseId: String, tabIndex: Int = 0): Result<LibraryPage> = runCatching {
        val page = innerTube.browsePage(browseId = browseId, setLogin = true)
        val section = page.sections.getOrNull(tabIndex) ?: page.sections.firstOrNull()
        LibraryPage(
            items = page.sections.flatMap { it.items }.mapNotNull { it.toAppYTItemOrNull() },
            continuation = section?.continuation?.token ?: page.continuation?.token,
        )
    }

    suspend fun libraryContinuation(continuation: String): Result<LibraryContinuationPage> = runCatching {
        val page = innerTube.moreItems(PageContinuation(continuation), setLogin = true)
        LibraryContinuationPage(
            items = page.items.mapNotNull { it.toAppYTItemOrNull() },
            continuation = page.continuation?.token,
        )
    }

    suspend fun libraryRecentActivity(): Result<LibraryPage> = runCatching {
        val page = innerTube.moreItems(
            PageContinuation(LibraryFilter.FILTER_RECENT_ACTIVITY.value),
            setLogin = true,
        )
        LibraryPage(
            items = page.items.mapNotNull { it.toAppYTItemOrNull() },
            continuation = null,
        )
    }

    suspend fun musicHistory(): Result<HistoryPage> = runCatching {
        val page = innerTube.browsePage(browseId = "FEmusic_history", setLogin = true)
        HistoryPage(
            sections = page.sections.mapNotNull { section ->
                val songs = section.items.mapNotNull { (it as? XSongItem)?.toAppSongItem() }
                if (songs.isEmpty()) null
                else HistoryPage.HistorySection(title = section.title.orEmpty(), songs = songs)
            }
        )
    }

    suspend fun likeVideo(videoId: String, like: Boolean) = runCatching {
        if (like) innerTube.likeVideo(WEB_REMIX, videoId)
        else innerTube.unlikeVideo(WEB_REMIX, videoId)
    }

    suspend fun likePlaylist(playlistId: String, like: Boolean) = runCatching {
        if (like) innerTube.likePlaylist(WEB_REMIX, playlistId)
        else innerTube.unlikePlaylist(WEB_REMIX, playlistId)
    }

    suspend fun subscribeChannel(channelId: String, subscribe: Boolean) = runCatching {
        if (subscribe) innerTube.subscribeChannel(WEB_REMIX, channelId)
        else innerTube.unsubscribeChannel(WEB_REMIX, channelId)
    }

    suspend fun getChannelId(browseId: String): String {
        artist(browseId).onSuccess {
            return it.artist.channelId ?: browseId
        }
        return ""
    }

    suspend fun addToPlaylist(playlistId: String, videoId: String) = runCatching {
        innerTube.addToPlaylist(WEB_REMIX, playlistId, videoId)
    }

    suspend fun addPlaylistToPlaylist(playlistId: String, addPlaylistId: String) = runCatching {
        innerTube.addPlaylistToPlaylist(WEB_REMIX, playlistId, addPlaylistId)
    }

    suspend fun removeFromPlaylist(playlistId: String, videoId: String, setVideoId: String) = runCatching {
        innerTube.removePlaylistSong(WEB_REMIX, playlistId, setVideoId, videoId)
    }

    suspend fun moveSongPlaylist(playlistId: String, setVideoId: String, successorSetVideoId: String) = runCatching {
        innerTube.movePlaylistSong(WEB_REMIX, playlistId, setVideoId, successorSetVideoId)
    }

    fun createPlaylist(title: String): String = runBlocking {
        innerTube.createPlaylist(WEB_REMIX, title).body<CreatePlaylistResponse>().playlistId
    }

    suspend fun renamePlaylist(playlistId: String, name: String) = runCatching {
        innerTube.renamePlaylist(WEB_REMIX, playlistId, name)
    }

    suspend fun deletePlaylist(playlistId: String) = runCatching {
        innerTube.deletePlaylist(WEB_REMIX, playlistId)
    }

    suspend fun player(
        videoId: String,
        playlistId: String? = null,
        client: YouTubeClient,
        signatureTimestamp: Int? = null,
    ): Result<PlayerResponse> = runCatching {
        innerTube.player(client, videoId, playlistId, signatureTimestamp).body<PlayerResponse>()
    }

    suspend fun registerPlayback(playlistId: String? = null, playbackTracking: String) = runCatching {
        val chars = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789-_"
        val cpn = (1..16).map { chars[Random.Default.nextInt(chars.length)] }.joinToString("")
        val playbackUrl = playbackTracking.replace("https://s.youtube.com", "https://music.youtube.com")
        innerTube.registerPlayback(
            client = WEB_REMIX,
            url = playbackUrl,
            cpn = cpn,
            playlistId = playlistId,
        )
    }

    suspend fun next(endpoint: WatchEndpoint, continuation: String? = null): Result<NextResult> = runCatching {
        if (continuation != null) {
            val page = innerTube.moreQueue(PageContinuation(continuation), endpoint.playlistId)
            NextResult(
                items = page.items.map { it.toAppSongItem() },
                continuation = page.continuation?.token,
                endpoint = endpoint,
            )
        } else {
            val queue = innerTube.watchQueue(
                videoId = endpoint.videoId,
                playlistId = endpoint.playlistId,
                params = endpoint.params,
            )
            NextResult(
                items = queue.items.items.map { it.toAppSongItem() },
                currentIndex = queue.currentIndex,
                lyricsEndpoint = queue.lyricsBrowseId?.let { BrowseEndpoint(browseId = it) },
                relatedEndpoint = queue.relatedBrowseId?.let { BrowseEndpoint(browseId = it) },
                continuation = queue.items.continuation?.token,
                endpoint = endpoint,
            )
        }
    }

    suspend fun lyrics(endpoint: BrowseEndpoint): Result<String?> = runCatching {
        innerTube.xLyrics(endpoint.browseId)?.text
    }

    suspend fun related(endpoint: BrowseEndpoint): Result<RelatedPage> = runCatching {
        val page = innerTube.browsePage(endpoint.browseId, endpoint.params)
        val songs = mutableListOf<SongItem>()
        val albums = mutableListOf<AlbumItem>()
        val artists = mutableListOf<ArtistItem>()
        val playlists = mutableListOf<PlaylistItem>()
        page.sections.flatMap { it.items }.forEach { item ->
            when (item) {
                is XSongItem -> songs.add(item.toAppSongItem())
                is XAlbumItem -> albums.add(item.toAppAlbumItem())
                is XArtistItem -> artists.add(item.toAppArtistItem())
                is XPlaylistItem -> playlists.add(item.toAppPlaylistItem())
                else -> {}
            }
        }
        RelatedPage(songs, albums, artists, playlists)
    }

    suspend fun queue(videoIds: List<String>? = null, playlistId: String? = null): Result<List<SongItem>> = runCatching {
        if (videoIds != null) {
            assert(videoIds.size <= MAX_GET_QUEUE_SIZE)
        }
        val response = innerTube.getQueue(WEB_REMIX, videoIds, playlistId).body<GetQueueResponse>()
        response.queueDatas.orEmpty().mapNotNull { data ->
            val renderer = data.content?.get("playlistPanelVideoRenderer")?.jsonObject ?: return@mapNotNull null
            parsePlaylistPanelVideo(renderer)
        }
    }

    suspend fun transcript(videoId: String): Result<String> = runCatching {
        val cues = innerTube.transcriptCues(WEB, videoId)
        cues.joinToString(separator = "\n") { cue ->
            val time = cue.startMs
            val text = cue.text.trim('♪').trim()
            "[%02d:%02d.%03d]$text".format(time / 60000, (time / 1000) % 60, time % 1000)
        }
    }

    suspend fun visitorData(): Result<String> = runCatching {
        innerTube.fetchFreshVisitorData() ?: error("Empty visitorData from InnerTubeX")
    }

    suspend fun accountInfo(): Result<AccountInfo> = runCatching {
        innerTube.accountMenu(WEB_REMIX).body<AccountMenuResponse>()
            .actions.firstOrNull()
            ?.openPopupAction?.popup?.multiPageMenuRenderer
            ?.header?.activeAccountHeaderRenderer
            ?.toAccountInfo()
            ?: error("Could not parse account info")
    }

    private fun parseSearchSuggestionItem(obj: JsonObject): YTItem? {
        val renderer = obj["musicResponsiveListItemRenderer"]?.jsonObject ?: return null
        val thumbnail = renderer["thumbnail"]?.jsonObject
            ?.get("musicThumbnailRenderer")?.jsonObject
            ?.get("thumbnail")?.jsonObject
            ?.get("thumbnails")?.jsonArray
            ?.lastOrNull()?.jsonObject
            ?.get("url")?.jsonPrimitive?.contentOrNull.orEmpty()
        val flexColumns = renderer["flexColumns"]?.jsonArray ?: return null
        val title = flexColumns.getOrNull(0)?.jsonObject
            ?.get("musicResponsiveListItemFlexColumnRenderer")?.jsonObject
            ?.get("text")?.jsonObject
            ?.get("runs")?.jsonArray
            ?.firstOrNull()?.jsonObject
            ?.get("text")?.jsonPrimitive?.contentOrNull ?: return null
        val videoId = renderer["playlistItemData"]?.jsonObject
            ?.get("videoId")?.jsonPrimitive?.contentOrNull
        if (videoId != null) {
            val subtitleRuns = flexColumns.getOrNull(1)?.jsonObject
                ?.get("musicResponsiveListItemFlexColumnRenderer")?.jsonObject
                ?.get("text")?.jsonObject
                ?.get("runs")?.jsonArray.orEmpty()
            val artists = subtitleRuns.mapNotNull { run ->
                val runObj = run.jsonObject
                val text = runObj["text"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                val browseId = runObj["navigationEndpoint"]?.jsonObject
                    ?.get("browseEndpoint")?.jsonObject
                    ?.get("browseId")?.jsonPrimitive?.contentOrNull
                if (browseId != null || (text != " • " && text != " & " && text != ", ")) {
                    Artist(name = text, id = browseId)
                } else null
            }
            return SongItem(
                id = videoId,
                title = title,
                artists = artists,
                thumbnail = thumbnail,
                endpoint = WatchEndpoint(videoId = videoId),
            )
        }
        val browseEndpoint = renderer["navigationEndpoint"]?.jsonObject
            ?.get("browseEndpoint")?.jsonObject
        val browseId = browseEndpoint?.get("browseId")?.jsonPrimitive?.contentOrNull ?: return null
        return when {
            browseId.startsWith("UC") -> ArtistItem(
                id = browseId,
                title = title,
                thumbnail = thumbnail,
                channelId = browseId,
                shuffleEndpoint = null,
                radioEndpoint = null,
            )
            browseId.startsWith("MPREb_") -> AlbumItem(
                browseId = browseId,
                playlistId = browseId,
                title = title,
                artists = null,
                thumbnail = thumbnail,
            )
            else -> PlaylistItem(
                id = browseId.removePrefix("VL"),
                title = title,
                author = null,
                songCountText = null,
                thumbnail = thumbnail,
                playEndpoint = WatchEndpoint(playlistId = browseId.removePrefix("VL")),
                shuffleEndpoint = null,
                radioEndpoint = null,
            )
        }
    }

    private fun parsePlaylistPanelVideo(renderer: JsonObject): SongItem? {
        val videoId = renderer["videoId"]?.jsonPrimitive?.contentOrNull ?: return null
        val title = renderer["title"]?.jsonObject
            ?.get("runs")?.jsonArray
            ?.firstOrNull()?.jsonObject
            ?.get("text")?.jsonPrimitive?.contentOrNull ?: return null
        val thumbnail = renderer["thumbnail"]?.jsonObject
            ?.get("thumbnails")?.jsonArray
            ?.lastOrNull()?.jsonObject
            ?.get("url")?.jsonPrimitive?.contentOrNull.orEmpty()
        val bylineRuns = renderer["longBylineText"]?.jsonObject
            ?.get("runs")?.jsonArray
            ?: renderer["shortBylineText"]?.jsonObject?.get("runs")?.jsonArray
            ?: JsonArray(emptyList())
        val artists = bylineRuns.mapNotNull { el ->
            val obj = el.jsonObject
            val text = obj["text"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
            val browseId = obj["navigationEndpoint"]?.jsonObject
                ?.get("browseEndpoint")?.jsonObject
                ?.get("browseId")?.jsonPrimitive?.contentOrNull
            if (browseId != null && !browseId.startsWith("MPREb_")) {
                Artist(name = text, id = browseId)
            } else null
        }.ifEmpty {
            bylineRuns.firstOrNull()?.jsonObject?.get("text")?.jsonPrimitive?.contentOrNull
                ?.let { listOf(Artist(name = it, id = null)) }.orEmpty()
        }
        val album = bylineRuns.firstOrNull { el ->
            el.jsonObject["navigationEndpoint"]?.jsonObject
                ?.get("browseEndpoint")?.jsonObject
                ?.get("browseId")?.jsonPrimitive?.contentOrNull
                ?.startsWith("MPREb_") == true
        }?.jsonObject?.let { obj ->
            val name = obj["text"]?.jsonPrimitive?.contentOrNull ?: return@let null
            val id = obj["navigationEndpoint"]?.jsonObject
                ?.get("browseEndpoint")?.jsonObject
                ?.get("browseId")?.jsonPrimitive?.contentOrNull ?: return@let null
            Album(name = name, id = id)
        }
        val lengthText = renderer["lengthText"]?.jsonObject
            ?.get("runs")?.jsonArray
            ?.firstOrNull()?.jsonObject
            ?.get("text")?.jsonPrimitive?.contentOrNull
        val duration = lengthText?.split(":")?.mapNotNull { it.toIntOrNull() }?.let { parts ->
            when (parts.size) {
                2 -> parts[0] * 60 + parts[1]
                3 -> parts[0] * 3600 + parts[1] * 60 + parts[2]
                else -> null
            }
        }
        val setVideoId = renderer["playlistSetVideoId"]?.jsonPrimitive?.contentOrNull
        return SongItem(
            id = videoId,
            title = title,
            artists = artists,
            album = album,
            duration = duration,
            setVideoId = setVideoId,
            thumbnail = thumbnail,
            endpoint = WatchEndpoint(videoId = videoId, playlistSetVideoId = setVideoId),
        )
    }

    @JvmInline
    value class SearchFilter(val value: String) {
        internal fun toXSearchFilter(): XSearchFilter? = when (this) {
            FILTER_SONG -> XSearchFilter.SONGS
            FILTER_VIDEO -> XSearchFilter.VIDEOS
            FILTER_ALBUM -> XSearchFilter.ALBUMS
            FILTER_ARTIST -> XSearchFilter.ARTISTS
            FILTER_FEATURED_PLAYLIST -> XSearchFilter.FEATURED_PLAYLISTS
            FILTER_COMMUNITY_PLAYLIST -> XSearchFilter.COMMUNITY_PLAYLISTS
            else -> null
        }

        companion object {
            val FILTER_SONG = SearchFilter(XSearchFilter.SONGS.params)
            val FILTER_VIDEO = SearchFilter(XSearchFilter.VIDEOS.params)
            val FILTER_ALBUM = SearchFilter(XSearchFilter.ALBUMS.params)
            val FILTER_ARTIST = SearchFilter(XSearchFilter.ARTISTS.params)
            val FILTER_FEATURED_PLAYLIST = SearchFilter(XSearchFilter.FEATURED_PLAYLISTS.params)
            val FILTER_COMMUNITY_PLAYLIST = SearchFilter(XSearchFilter.COMMUNITY_PLAYLISTS.params)
        }
    }

    @JvmInline
    value class LibraryFilter(val value: String) {
        companion object {
            val FILTER_RECENT_ACTIVITY = LibraryFilter("4qmFsgIrEhdGRW11c2ljX2xpYnJhcnlfbGFuZGluZxoQZ2dNR0tnUUlCaEFCb0FZQg%3D%3D")
            val FILTER_RECENTLY_PLAYED = LibraryFilter("4qmFsgIrEhdGRW11c2ljX2xpYnJhcnlfbGFuZGluZxoQZ2dNR0tnUUlCUkFCb0FZQg%3D%3D")
            val FILTER_PLAYLISTS_ALPHABETICAL = LibraryFilter("4qmFsgIrEhdGRW11c2ljX2xpa2VkX3BsYXlsaXN0cxoQZ2dNR0tnUUlBUkFBb0FZQg%3D%3D")
            val FILTER_PLAYLISTS_RECENTLY_SAVED = LibraryFilter("4qmFsgIrEhdGRW11c2ljX2xpa2VkX3BsYXlsaXN0cxoQZ2dNR0tnUUlBQkFCb0FZQg%3D%3D")
        }
    }

    const val MAX_GET_QUEUE_SIZE = 1000
}
