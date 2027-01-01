package io.github.gumlaybeg.op.ui.screens.search

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import io.github.gumlaybeg.op.LocalPlayerConnection
import io.github.gumlaybeg.op.R
import io.github.gumlaybeg.op.db.entities.Album
import io.github.gumlaybeg.op.db.entities.Artist
import io.github.gumlaybeg.op.db.entities.Playlist
import io.github.gumlaybeg.op.db.entities.Song
import io.github.gumlaybeg.op.extensions.toMediaItem
import io.github.gumlaybeg.op.extensions.togglePlayPause
import io.github.gumlaybeg.op.playback.queues.ListQueue
import io.github.gumlaybeg.op.ui.component.AlbumListItem
import io.github.gumlaybeg.op.ui.component.ArtistListItem
import io.github.gumlaybeg.op.ui.component.ChipsRow
import io.github.gumlaybeg.op.ui.component.EmptyPlaceholder
import io.github.gumlaybeg.op.ui.component.LocalMenuState
import io.github.gumlaybeg.op.ui.component.MochiDisclosureChevron
import io.github.gumlaybeg.op.ui.component.PlaylistListItem
import io.github.gumlaybeg.op.ui.component.SongListItem
import io.github.gumlaybeg.op.ui.menu.SongMenu
import io.github.gumlaybeg.op.viewmodels.LocalFilter
import io.github.gumlaybeg.op.viewmodels.LocalSearchViewModel
import kotlinx.coroutines.flow.drop
import ui.feice.mochi.basic.MochiHorizontalDivider
import ui.feice.mochi.list.MochiListCard
import ui.feice.mochi.list.MochiListDefaults
import ui.feice.mochi.theme.MochiDefaults
import ui.feice.mochi.theme.MochiTheme

/**
 * Native Mochi local library search screen: grouped `26.dp` cards per category
 * on `groupedBackground()` with tappable muted `navTitle` headers and `0.5.dp` inset hairlines.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LocalSearchScreen(
    query: String,
    navController: NavController,
    onDismiss: () -> Unit,
    isFromCache: Boolean = false,
    pureBlack: Boolean,
    viewModel: LocalSearchViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val menuState = LocalMenuState.current
    val playerConnection = LocalPlayerConnection.current ?: return

    val isPlaying by playerConnection.isPlaying.collectAsState()
    val mediaMetadata by playerConnection.mediaMetadata.collectAsState()

    val searchFilter by viewModel.filter.collectAsState()
    val result by viewModel.result.collectAsState()
    val lazyListState = rememberLazyListState()

    LaunchedEffect(Unit) {
        snapshotFlow { lazyListState.firstVisibleItemScrollOffset }
            .drop(1)
            .collect { keyboardController?.hide() }
    }

    LaunchedEffect(query) {
        viewModel.query.value = query
    }

    val dividerColor = MochiListDefaults.colors().divider

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(if (pureBlack) Color.Black else MochiDefaults.groupedBackground())
            .testTag("local_search_screen"),
    ) {
        ChipsRow(
            chips = listOf(
                LocalFilter.ALL to stringResource(R.string.filter_all),
                LocalFilter.SONG to stringResource(R.string.filter_songs),
                LocalFilter.ALBUM to stringResource(R.string.filter_albums),
                LocalFilter.ARTIST to stringResource(R.string.filter_artists),
                LocalFilter.PLAYLIST to stringResource(R.string.filter_playlists),
            ),
            currentValue = searchFilter,
            onValueUpdate = { viewModel.filter.value = it },
            modifier = Modifier.padding(top = 6.dp, bottom = 6.dp),
        )

        LazyColumn(
            state = lazyListState,
            flingBehavior = ui.feice.mochi.effect.overscroll.MochiScrollDefaults.flingBehavior(),
            contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(MochiListDefaults.SectionSpacing),
            modifier = Modifier.weight(1f),
        ) {
            result.map.forEach { (filter, items) ->
                item(key = "section_${filter.name}") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = MochiDefaults.PageHorizontalPadding),
                    ) {
                        if (result.filter == LocalFilter.ALL) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = { viewModel.filter.value = filter },
                                    )
                                    .padding(
                                        horizontal = MochiListDefaults.TextRowPadding,
                                    )
                                    .padding(bottom = MochiListDefaults.HeaderGap),
                            ) {
                                Text(
                                    text = stringResource(
                                        when (filter) {
                                            LocalFilter.SONG -> R.string.filter_songs
                                            LocalFilter.ALBUM -> R.string.filter_albums
                                            LocalFilter.ARTIST -> R.string.filter_artists
                                            LocalFilter.PLAYLIST -> R.string.filter_playlists
                                            LocalFilter.ALL -> error("")
                                        }
                                    ),
                                    style = MochiTheme.textStyles.navTitle,
                                    color = MochiTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Spacer(Modifier.width(8.dp))
                                MochiDisclosureChevron()
                            }
                        }

                        MochiListCard(showDividers = false) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                items.forEachIndexed { index, item ->
                                    when (item) {
                                        is Song -> SongListItem(
                                            song = item,
                                            showInLibraryIcon = true,
                                            isActive = item.id == mediaMetadata?.id,
                                            isPlaying = isPlaying,
                                            trailingContent = {
                                                IconButton(
                                                    onClick = {
                                                        menuState.show {
                                                            SongMenu(
                                                                originalSong = item,
                                                                navController = navController,
                                                                onDismiss = {
                                                                    onDismiss()
                                                                    menuState.dismiss()
                                                                },
                                                                isFromCache = isFromCache,
                                                            )
                                                        }
                                                    },
                                                ) {
                                                    Icon(
                                                        painter = painterResource(R.drawable.more_vert),
                                                        contentDescription = stringResource(R.string.more_options),
                                                    )
                                                }
                                            },
                                            modifier = Modifier.combinedClickable(
                                                onClick = {
                                                    if (item.id == mediaMetadata?.id) {
                                                        playerConnection.player.togglePlayPause()
                                                    } else {
                                                        val songs = result.map
                                                            .getOrDefault(LocalFilter.SONG, emptyList())
                                                            .filterIsInstance<Song>()
                                                            .map { it.toMediaItem() }
                                                        playerConnection.playQueue(
                                                            ListQueue(
                                                                title = context.getString(R.string.queue_searched_songs),
                                                                items = songs,
                                                                startIndex = songs.indexOfFirst { it.mediaId == item.id },
                                                            )
                                                        )
                                                    }
                                                },
                                                onLongClick = {
                                                    menuState.show {
                                                        SongMenu(
                                                            originalSong = item,
                                                            navController = navController,
                                                            onDismiss = {
                                                                onDismiss()
                                                                menuState.dismiss()
                                                            },
                                                            isFromCache = isFromCache,
                                                        )
                                                    }
                                                },
                                            ),
                                        )

                                        is Album -> AlbumListItem(
                                            album = item,
                                            isActive = item.id == mediaMetadata?.album?.id,
                                            isPlaying = isPlaying,
                                            modifier = Modifier.clickable {
                                                onDismiss()
                                                navController.navigate("album/${item.id}")
                                            },
                                        )

                                        is Artist -> ArtistListItem(
                                            artist = item,
                                            modifier = Modifier.clickable {
                                                onDismiss()
                                                navController.navigate("artist/${item.id}")
                                            },
                                        )

                                        is Playlist -> PlaylistListItem(
                                            playlist = item,
                                            modifier = Modifier.clickable {
                                                onDismiss()
                                                navController.navigate("local_playlist/${item.id}")
                                            },
                                        )
                                    }

                                    if (index < items.lastIndex) {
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
            }

            if (result.query.isNotEmpty() && result.map.isEmpty()) {
                item(key = "no_result") {
                    EmptyPlaceholder(
                        icon = R.drawable.search,
                        text = stringResource(R.string.no_results_found),
                    )
                }
            }
        }
    }
}