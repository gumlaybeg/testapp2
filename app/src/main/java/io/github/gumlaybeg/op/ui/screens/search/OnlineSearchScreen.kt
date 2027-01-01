package io.github.gumlaybeg.op.ui.screens.search

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import io.github.gumlaybeg.op.LocalDatabase
import io.github.gumlaybeg.op.LocalPlayerConnection
import io.github.gumlaybeg.op.R
import io.github.gumlaybeg.op.extensions.togglePlayPause
import io.github.gumlaybeg.op.innertube.models.AlbumItem
import io.github.gumlaybeg.op.innertube.models.ArtistItem
import io.github.gumlaybeg.op.innertube.models.PlaylistItem
import io.github.gumlaybeg.op.innertube.models.SongItem
import io.github.gumlaybeg.op.innertube.models.WatchEndpoint
import io.github.gumlaybeg.op.models.toMediaMetadata
import io.github.gumlaybeg.op.playback.queues.YouTubeQueue
import io.github.gumlaybeg.op.ui.component.LocalMenuState
import io.github.gumlaybeg.op.ui.component.MochiGroupedCard
import io.github.gumlaybeg.op.ui.component.YouTubeListItem
import io.github.gumlaybeg.op.ui.menu.YouTubeAlbumMenu
import io.github.gumlaybeg.op.ui.menu.YouTubeArtistMenu
import io.github.gumlaybeg.op.ui.menu.YouTubePlaylistMenu
import io.github.gumlaybeg.op.ui.menu.YouTubeSongMenu
import io.github.gumlaybeg.op.viewmodels.OnlineSearchSuggestionViewModel
import kotlinx.coroutines.flow.drop
import ui.feice.mochi.basic.MochiHorizontalDivider
import ui.feice.mochi.effect.glow.mochiPressIndication
import ui.feice.mochi.list.MochiListDefaults
import ui.feice.mochi.theme.MochiDefaults
import ui.feice.mochi.theme.MochiTheme

/**
 * Native Mochi online search overlay: grouped `26.dp` cards on `groupedBackground()`
 * for Recent Searches, Suggestions, and Instant Results with `0.5.dp` inset hairlines.
 */
@OptIn(
    ExperimentalFoundationApi::class,
    ExperimentalComposeUiApi::class,
    ExperimentalMaterial3Api::class,
)
@Composable
fun OnlineSearchScreen(
    query: String,
    onQueryChange: (TextFieldValue) -> Unit,
    navController: NavController,
    onSearch: (String) -> Unit,
    onDismiss: () -> Unit,
    viewModel: OnlineSearchSuggestionViewModel = hiltViewModel(),
) {
    val database = LocalDatabase.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val menuState = LocalMenuState.current
    val playerConnection = LocalPlayerConnection.current ?: return
    val haptic = LocalHapticFeedback.current
    val isPlaying by playerConnection.isPlaying.collectAsState()
    val mediaMetadata by playerConnection.mediaMetadata.collectAsState()

    val coroutineScope = rememberCoroutineScope()
    val viewState by viewModel.viewState.collectAsState()
    val lazyListState = rememberLazyListState()

    LaunchedEffect(Unit) {
        snapshotFlow { lazyListState.firstVisibleItemScrollOffset }
            .drop(1)
            .collect { keyboardController?.hide() }
    }

    LaunchedEffect(query) {
        viewModel.query.value = query
    }

    val bottomPadding = WindowInsets.systemBars
        .only(WindowInsetsSides.Bottom)
        .asPaddingValues()
        .calculateBottomPadding()
    val dividerColor = MochiListDefaults.colors().divider

    LazyColumn(
        state = lazyListState,
        flingBehavior = ui.feice.mochi.effect.overscroll.MochiScrollDefaults.flingBehavior(),
        contentPadding = PaddingValues(
            start = MochiDefaults.PageHorizontalPadding,
            end = MochiDefaults.PageHorizontalPadding,
            top = 8.dp,
            bottom = bottomPadding + 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(MochiListDefaults.SectionSpacing),
        modifier = Modifier
            .fillMaxSize()
            .background(MochiDefaults.groupedBackground())
            .testTag("online_search_list"),
    ) {
        if (viewState.history.isNotEmpty()) {
            item(key = "section_history") {
                MochiGroupedCard(
                    header = stringResource(R.string.SearchHistory),
                    showDividers = false,
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        viewState.history.forEachIndexed { index, history ->
                            SuggestionItem(
                                query = history.query,
                                online = false,
                                onClick = {
                                    onSearch(history.query)
                                    onDismiss()
                                },
                                onDelete = {
                                    database.query { delete(history) }
                                },
                                onFillTextField = {
                                    onQueryChange(
                                        TextFieldValue(
                                            text = history.query,
                                            selection = TextRange(history.query.length),
                                        ),
                                    )
                                },
                            )
                            if (index < viewState.history.lastIndex) {
                                MochiHorizontalDivider(
                                    modifier = Modifier.padding(start = 52.dp),
                                    thickness = 0.5.dp,
                                    color = dividerColor,
                                )
                            }
                        }
                    }
                }
            }
        }

        if (viewState.suggestions.isNotEmpty()) {
            item(key = "section_suggestions") {
                MochiGroupedCard(
                    header = stringResource(R.string.Sujestions),
                    showDividers = false,
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        viewState.suggestions.forEachIndexed { index, suggestion ->
                            SuggestionItem(
                                query = suggestion,
                                online = true,
                                onClick = {
                                    onSearch(suggestion)
                                    onDismiss()
                                },
                                onFillTextField = {
                                    onQueryChange(
                                        TextFieldValue(
                                            text = suggestion,
                                            selection = TextRange(suggestion.length),
                                        ),
                                    )
                                },
                            )
                            if (index < viewState.suggestions.lastIndex) {
                                MochiHorizontalDivider(
                                    modifier = Modifier.padding(start = 52.dp),
                                    thickness = 0.5.dp,
                                    color = dividerColor,
                                )
                            }
                        }
                    }
                }
            }
        }

        if (viewState.items.isNotEmpty()) {
            item(key = "section_results") {
                MochiGroupedCard(
                    header = stringResource(R.string.SearchResutls),
                    showDividers = false,
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        viewState.items.forEachIndexed { index, item ->
                            YouTubeListItem(
                                item = item,
                                isActive = when (item) {
                                    is SongItem -> mediaMetadata?.id == item.id
                                    is AlbumItem -> mediaMetadata?.album?.id == item.id
                                    else -> false
                                },
                                isPlaying = isPlaying,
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
                                                        ),
                                                    )
                                                    onDismiss()
                                                }
                                            }
                                            is AlbumItem -> {
                                                navController.navigate("album/${item.id}")
                                                onDismiss()
                                            }
                                            is ArtistItem -> {
                                                navController.navigate("artist/${item.id}")
                                                onDismiss()
                                            }
                                            is PlaylistItem -> {
                                                navController.navigate("online_playlist/${item.id}")
                                                onDismiss()
                                            }
                                        }
                                    },
                                    onLongClick = {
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
                                    },
                                ),
                            )
                            if (index < viewState.items.lastIndex) {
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

        if (viewState.history.isEmpty() && viewState.suggestions.isEmpty() && viewState.items.isEmpty()) {
            item(key = "empty_prompt") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 32.dp, vertical = 64.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            painter = painterResource(R.drawable.search),
                            contentDescription = null,
                            modifier = Modifier.size(40.dp),
                            tint = MochiTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = stringResource(R.string.search_yt_music),
                            style = MochiTheme.textStyles.subhead,
                            color = MochiTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

/** Flat native Mochi grouped list row for search history and query suggestions. */
@Composable
fun SuggestionItem(
    modifier: Modifier = Modifier,
    query: String,
    online: Boolean,
    onClick: () -> Unit,
    onDelete: () -> Unit = {},
    onFillTextField: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = MochiListDefaults.RowMinHeight)
            .clickable(
                interactionSource = interactionSource,
                indication = mochiPressIndication(),
                onClick = onClick,
            )
            .padding(start = 16.dp, end = 4.dp),
    ) {
        Icon(
            painter = painterResource(if (online) R.drawable.search else R.drawable.history),
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = MochiTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(Modifier.width(16.dp))

        Text(
            text = query,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
            style = MochiTheme.textStyles.body,
            color = MochiTheme.colorScheme.onSurface,
        )

        if (!online) {
            IconButton(onClick = onDelete) {
                Icon(
                    painter = painterResource(R.drawable.close),
                    contentDescription = stringResource(R.string.delete),
                    modifier = Modifier.size(18.dp),
                    tint = MochiTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        IconButton(onClick = onFillTextField) {
            Icon(
                painter = painterResource(R.drawable.arrow_top_left),
                contentDescription = stringResource(R.string.search),
                modifier = Modifier.size(18.dp),
                tint = MochiTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
