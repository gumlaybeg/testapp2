package io.github.gumlaybeg.op.ui.screens.search

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import io.github.gumlaybeg.op.LocalPlayerAwareWindowInsets
import io.github.gumlaybeg.op.LocalPlayerConnection
import io.github.gumlaybeg.op.R
import io.github.gumlaybeg.op.constants.AppBarHeight
import io.github.gumlaybeg.op.constants.SearchFilterHeight
import io.github.gumlaybeg.op.extensions.togglePlayPause
import io.github.gumlaybeg.op.innertube.YouTube.SearchFilter.Companion.FILTER_ALBUM
import io.github.gumlaybeg.op.innertube.YouTube.SearchFilter.Companion.FILTER_ARTIST
import io.github.gumlaybeg.op.innertube.YouTube.SearchFilter.Companion.FILTER_COMMUNITY_PLAYLIST
import io.github.gumlaybeg.op.innertube.YouTube.SearchFilter.Companion.FILTER_FEATURED_PLAYLIST
import io.github.gumlaybeg.op.innertube.YouTube.SearchFilter.Companion.FILTER_SONG
import io.github.gumlaybeg.op.innertube.YouTube.SearchFilter.Companion.FILTER_VIDEO
import io.github.gumlaybeg.op.innertube.models.AlbumItem
import io.github.gumlaybeg.op.innertube.models.ArtistItem
import io.github.gumlaybeg.op.innertube.models.PlaylistItem
import io.github.gumlaybeg.op.innertube.models.SongItem
import io.github.gumlaybeg.op.innertube.models.WatchEndpoint
import io.github.gumlaybeg.op.innertube.models.YTItem
import io.github.gumlaybeg.op.models.toMediaMetadata
import io.github.gumlaybeg.op.playback.queues.YouTubeQueue
import io.github.gumlaybeg.op.ui.component.ChipsRow
import io.github.gumlaybeg.op.ui.component.EmptyPlaceholder
import io.github.gumlaybeg.op.ui.component.LocalMenuState
import io.github.gumlaybeg.op.ui.component.MochiGroupedCard
import io.github.gumlaybeg.op.ui.component.YouTubeListItem
import io.github.gumlaybeg.op.ui.component.shimmer.ListItemPlaceHolder
import io.github.gumlaybeg.op.ui.component.shimmer.ShimmerHost
import io.github.gumlaybeg.op.ui.menu.YouTubeAlbumMenu
import io.github.gumlaybeg.op.ui.menu.YouTubeArtistMenu
import io.github.gumlaybeg.op.ui.menu.YouTubePlaylistMenu
import io.github.gumlaybeg.op.ui.menu.YouTubeSongMenu
import io.github.gumlaybeg.op.viewmodels.OnlineSearchViewModel
import kotlinx.coroutines.launch
import ui.feice.mochi.basic.MochiHorizontalDivider
import ui.feice.mochi.list.MochiListCard
import ui.feice.mochi.list.MochiListDefaults
import ui.feice.mochi.theme.MochiDefaults
import ui.feice.mochi.theme.MochiTheme

/**
 * Native Mochi online search results screen: grouped `26.dp` cards on `groupedBackground()`,
 * translucent Mochi filter strip, muted `navTitle` summary headers, and `0.5.dp` inset hairlines.
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun OnlineSearchResult(
    navController: NavController,
    viewModel: OnlineSearchViewModel = hiltViewModel(),
) {
    val menuState = LocalMenuState.current
    val playerConnection = LocalPlayerConnection.current ?: return
    val haptic = LocalHapticFeedback.current
    val isPlaying by playerConnection.isPlaying.collectAsState()
    val mediaMetadata by playerConnection.mediaMetadata.collectAsState()

    val coroutineScope = rememberCoroutineScope()
    val lazyListState = rememberLazyListState()

    val searchFilter by viewModel.filter.collectAsState()
    val searchSummary = viewModel.summaryPage
    val itemsPage by remember(searchFilter) {
        derivedStateOf {
            searchFilter?.value?.let {
                viewModel.viewStateMap[it]
            }
        }
    }

    LaunchedEffect(lazyListState) {
        snapshotFlow {
            lazyListState.layoutInfo.visibleItemsInfo.any { it.key == "loading" }
        }.collect { shouldLoadMore ->
            if (!shouldLoadMore) return@collect
            viewModel.loadMore()
        }
    }

    val dividerColor = MochiListDefaults.colors().divider

    val ytItemRow: @Composable (YTItem) -> Unit = { item: YTItem ->
        val longClick = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            menuState.show {
                when (item) {
                    is SongItem -> YouTubeSongMenu(
                        song = item,
                        navController = navController,
                        onDismiss = menuState::dismiss,
                    )
                    is AlbumItem -> YouTubeAlbumMenu(
                        albumItem = item,
                        navController = navController,
                        onDismiss = menuState::dismiss,
                    )
                    is ArtistItem -> YouTubeArtistMenu(
                        artist = item,
                        onDismiss = menuState::dismiss,
                    )
                    is PlaylistItem -> YouTubePlaylistMenu(
                        playlist = item,
                        coroutineScope = coroutineScope,
                        onDismiss = menuState::dismiss,
                    )
                }
            }
        }
        YouTubeListItem(
            item = item,
            isActive = when (item) {
                is SongItem -> mediaMetadata?.id == item.id
                is AlbumItem -> mediaMetadata?.album?.id == item.id
                else -> false
            },
            isPlaying = isPlaying,
            trailingContent = {
                IconButton(onClick = longClick) {
                    Icon(
                        painter = painterResource(R.drawable.more_vert),
                        contentDescription = stringResource(R.string.more_options),
                    )
                }
            },
            modifier = Modifier.combinedClickable(
                onClick = {
                    when (item) {
                        is SongItem -> {
                            if (item.id == mediaMetadata?.id) {
                                playerConnection.player.togglePlayPause()
                            } else {
                                playerConnection.playQueue(
                                    YouTubeQueue(
                                        WatchEndpoint(videoId = item.id),
                                        item.toMediaMetadata(),
                                    )
                                )
                            }
                        }
                        is AlbumItem -> navController.navigate("album/${item.id}")
                        is ArtistItem -> navController.navigate("artist/${item.id}")
                        is PlaylistItem -> navController.navigate("online_playlist/${item.id}")
                    }
                },
                onLongClick = longClick,
            ),
        )
    }

    LazyColumn(
        state = lazyListState,
        flingBehavior = ui.feice.mochi.effect.overscroll.MochiScrollDefaults.flingBehavior(),
        contentPadding = LocalPlayerAwareWindowInsets.current
            .add(WindowInsets(top = SearchFilterHeight + 12.dp, bottom = 24.dp))
            .add(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
            .asPaddingValues(),
        verticalArrangement = Arrangement.spacedBy(MochiListDefaults.SectionSpacing),
        modifier = Modifier
            .fillMaxSize()
            .background(MochiDefaults.groupedBackground())
            .testTag("online_search_results_list"),
    ) {
        if (searchFilter == null) {
            searchSummary?.summaries?.forEach { summary ->
                item(key = "summary_${summary.title}") {
                    MochiGroupedCard(
                        header = summary.title,
                        showDividers = false,
                        modifier = Modifier.padding(horizontal = MochiDefaults.PageHorizontalPadding),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            summary.items.forEachIndexed { index, item ->
                                ytItemRow(item)
                                if (index < summary.items.lastIndex) {
                                    MochiHorizontalDivider(
                                        modifier = Modifier.padding(start = 72.dp),
                                        thickness = 0.5.dp,
                                        color = dividerColor,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (searchSummary?.summaries?.isEmpty() == true) {
                item(key = "empty_summary") {
                    EmptyPlaceholder(
                        icon = R.drawable.search,
                        text = stringResource(R.string.no_results_found),
                    )
                }
            }
        } else {
            val filteredItems = itemsPage?.items.orEmpty().distinctBy { it.id }
            if (filteredItems.isNotEmpty()) {
                item(key = "filtered_card") {
                    MochiListCard(
                        showDividers = false,
                        modifier = Modifier.padding(horizontal = MochiDefaults.PageHorizontalPadding),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            filteredItems.forEachIndexed { index, item ->
                                ytItemRow(item)
                                if (index < filteredItems.lastIndex) {
                                    MochiHorizontalDivider(
                                        modifier = Modifier.padding(start = 72.dp),
                                        thickness = 0.5.dp,
                                        color = dividerColor,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (itemsPage?.continuation != null) {
                item(key = "loading") {
                    ShimmerHost {
                        repeat(3) {
                            ListItemPlaceHolder()
                        }
                    }
                }
            }

            if (itemsPage?.items?.isEmpty() == true) {
                item(key = "empty_filtered") {
                    EmptyPlaceholder(
                        icon = R.drawable.search,
                        text = stringResource(R.string.no_results_found),
                    )
                }
            }
        }

        if (searchFilter == null && searchSummary == null || searchFilter != null && itemsPage == null) {
            item(key = "initial_shimmer") {
                ShimmerHost {
                    repeat(8) {
                        ListItemPlaceHolder()
                    }
                }
            }
        }
    }

    // Translucent grouped filter strip floating smoothly below the Mochi search capsule
    Column(
        modifier = Modifier
            .background(MochiDefaults.groupedBackground().copy(alpha = 0.94f))
            .windowInsetsPadding(
                WindowInsets.safeDrawing
                    .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)
                    .add(WindowInsets(top = AppBarHeight))
            )
            .fillMaxWidth()
            .padding(vertical = 4.dp),
    ) {
        ChipsRow(
            chips = listOf(
                null to stringResource(R.string.filter_all),
                FILTER_SONG to stringResource(R.string.filter_songs),
                FILTER_VIDEO to stringResource(R.string.filter_videos),
                FILTER_ALBUM to stringResource(R.string.filter_albums),
                FILTER_ARTIST to stringResource(R.string.filter_artists),
                FILTER_COMMUNITY_PLAYLIST to stringResource(R.string.filter_community_playlists),
                FILTER_FEATURED_PLAYLIST to stringResource(R.string.filter_featured_playlists),
            ),
            currentValue = searchFilter,
            onValueUpdate = {
                if (viewModel.filter.value != it) {
                    viewModel.filter.value = it
                }
                coroutineScope.launch {
                    lazyListState.animateScrollToItem(0)
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}