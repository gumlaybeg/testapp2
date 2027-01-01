package io.github.gumlaybeg.op.ui.screens.artist

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.util.Log
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastForEach
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.valentinilk.shimmer.shimmer
import io.github.gumlaybeg.op.LocalDatabase
import io.github.gumlaybeg.op.LocalPlayerAwareWindowInsets
import io.github.gumlaybeg.op.LocalPlayerConnection
import io.github.gumlaybeg.op.R
import io.github.gumlaybeg.op.constants.AppBarHeight
import io.github.gumlaybeg.op.db.entities.ArtistEntity
import io.github.gumlaybeg.op.extensions.togglePlayPause
import io.github.gumlaybeg.op.innertube.models.AlbumItem
import io.github.gumlaybeg.op.innertube.models.ArtistItem
import io.github.gumlaybeg.op.innertube.models.PlaylistItem
import io.github.gumlaybeg.op.innertube.models.SongItem
import io.github.gumlaybeg.op.innertube.models.WatchEndpoint
import io.github.gumlaybeg.op.models.toMediaMetadata
import io.github.gumlaybeg.op.playback.queues.YouTubeQueue
import io.github.gumlaybeg.op.ui.component.LocalMenuState
import io.github.gumlaybeg.op.ui.component.SongListItem
import io.github.gumlaybeg.op.ui.component.YouTubeGridItem
import io.github.gumlaybeg.op.ui.component.YouTubeListItem
import io.github.gumlaybeg.op.ui.component.shimmer.ListItemPlaceHolder
import io.github.gumlaybeg.op.ui.component.shimmer.ShimmerHost
import io.github.gumlaybeg.op.ui.component.shimmer.TextPlaceholder
import io.github.gumlaybeg.op.ui.menu.SongMenu
import io.github.gumlaybeg.op.ui.menu.YouTubeAlbumMenu
import io.github.gumlaybeg.op.ui.menu.YouTubeArtistMenu
import io.github.gumlaybeg.op.ui.menu.YouTubePlaylistMenu
import io.github.gumlaybeg.op.ui.menu.YouTubeSongMenu
import io.github.gumlaybeg.op.ui.utils.backToMain
import io.github.gumlaybeg.op.ui.utils.resize
import io.github.gumlaybeg.op.viewmodels.ArtistViewModel

@OptIn(
    ExperimentalFoundationApi::class,
    ExperimentalMaterial3Api::class,
    ExperimentalLayoutApi::class,
)
@Composable
fun ArtistScreen(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
    viewModel: ArtistViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val database = LocalDatabase.current
    val menuState = LocalMenuState.current
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
    val playerConnection = LocalPlayerConnection.current ?: return
    val isPlaying by playerConnection.isPlaying.collectAsState()
    val mediaMetadata by playerConnection.mediaMetadata.collectAsState()
    val artistPage = viewModel.artistPage
    val libraryArtist by viewModel.libraryArtist.collectAsState()
    val librarySongs by viewModel.librarySongs.collectAsState()

    val lazyListState = rememberLazyListState()
    var isDescriptionExpanded by remember { mutableStateOf(false) }

    val transparentAppBar by remember {
        derivedStateOf {
            lazyListState.firstVisibleItemIndex == 0 && lazyListState.firstVisibleItemScrollOffset < 180
        }
    }

    val topBarContainerColor by animateColorAsState(
        targetValue = if (transparentAppBar) Color.Transparent else MaterialTheme.colorScheme.surfaceContainer,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "artist_topbar_bg",
    )

    val isSubscribed = libraryArtist?.artist?.bookmarkedAt != null

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = lazyListState,
            contentPadding = LocalPlayerAwareWindowInsets.current
                .add(
                    WindowInsets(
                        top = -WindowInsets.systemBars.asPaddingValues()
                            .calculateTopPadding() - AppBarHeight
                    )
                )
                .asPaddingValues(),
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface),
        ) {
            if (artistPage != null) {
                item(key = "expressive_header") {
                    ArtistExpressiveHeader(
                        artist = artistPage.artist,
                        monthlyListenerCount = artistPage.monthlyListenerCount,
                        subscriberCountText = artistPage.subscriberCountText,
                        isSubscribed = isSubscribed,
                        onToggleSubscribe = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            database.transaction {
                                val existing = libraryArtist?.artist
                                if (existing != null) {
                                    update(existing.toggleLike())
                                } else {
                                    artistPage.artist.let {
                                        insert(
                                            ArtistEntity(
                                                id = it.id,
                                                name = it.title,
                                                channelId = it.channelId,
                                                thumbnailUrl = it.thumbnail,
                                            ).toggleLike()
                                        )
                                    }
                                }
                            }
                        },
                        onPlay = artistPage.artist.playEndpoint?.let { endpoint ->
                            {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                playerConnection.playQueue(YouTubeQueue(endpoint))
                            }
                        },
                        onShuffle = artistPage.artist.shuffleEndpoint?.let { endpoint ->
                            {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                playerConnection.playQueue(YouTubeQueue(endpoint))
                            }
                        },
                        onRadio = artistPage.artist.radioEndpoint?.let { endpoint ->
                            {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                playerConnection.playQueue(YouTubeQueue(endpoint))
                            }
                        },
                        onShare = {
                            val link = artistPage.artist.shareLink
                            val clipboard =
                                context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText(artistPage.artist.title, link))
                            Toast.makeText(context, R.string.link_copied, Toast.LENGTH_SHORT).show()
                        },
                    )
                }

                // Expandable About / Description card
                val description = artistPage.description?.trim()
                if (!description.isNullOrEmpty()) {
                    item(key = "about_card") {
                        ExpressiveAboutCard(
                            description = description,
                            expanded = isDescriptionExpanded,
                            onToggle = { isDescriptionExpanded = !isDescriptionExpanded },
                            modifier = Modifier
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                                .testTag("artist_about_card"),
                        )
                    }
                }

                // From your library
                if (librarySongs.isNotEmpty()) {
                    item(key = "library_header") {
                        ExpressiveSectionHeader(
                            title = stringResource(R.string.from_your_library),
                            onClick = {
                                navController.navigate("artist/${viewModel.artistId}/songs")
                            },
                            testTag = "artist_library_see_all",
                        )
                    }

                    itemsIndexed(
                        items = librarySongs,
                        key = { _, song -> "local_${song.id}" },
                    ) { index, song ->
                        val shape = segmentedItemShape(index, librarySongs.size)
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = shape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 1.5.dp)
                                .clip(shape)
                                .combinedClickable(
                                    onClick = {
                                        if (song.id == mediaMetadata?.id) {
                                            playerConnection.player.togglePlayPause()
                                        } else {
                                            playerConnection.playQueue(
                                                YouTubeQueue(
                                                    WatchEndpoint(videoId = song.id),
                                                    song.toMediaMetadata(),
                                                ),
                                            )
                                        }
                                    },
                                    onLongClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        menuState.show {
                                            SongMenu(
                                                originalSong = song,
                                                navController = navController,
                                                onDismiss = menuState::dismiss,
                                            )
                                        }
                                    },
                                )
                                .animateItem(),
                        ) {
                            SongListItem(
                                song = song,
                                showInLibraryIcon = true,
                                isActive = song.id == mediaMetadata?.id,
                                isPlaying = isPlaying,
                                trailingContent = {
                                    IconButton(
                                        onClick = {
                                            menuState.show {
                                                SongMenu(
                                                    originalSong = song,
                                                    navController = navController,
                                                    onDismiss = menuState::dismiss,
                                                )
                                            }
                                        },
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.MoreVert,
                                            contentDescription = stringResource(R.string.more_options),
                                        )
                                    }
                                },
                            )
                        }
                    }
                }

                // Remote artist sections
                artistPage.sections.fastForEach { section ->
                    if (section.items.isNotEmpty()) {
                        item(key = "header_${section.title}") {
                            ExpressiveSectionHeader(
                                title = section.title,
                                onClick = section.moreEndpoint?.let {
                                    {
                                        navController.navigate(
                                            "artist/${viewModel.artistId}/items?browseId=${it.browseId}?params=${it.params}",
                                        )
                                    }
                                },
                                testTag = "artist_section_more_${section.title}",
                            )
                        }
                    }

                    if ((section.items.firstOrNull() as? SongItem)?.album != null) {
                        val songs = section.items.filterIsInstance<SongItem>()
                        itemsIndexed(
                            items = songs,
                            key = { _, song -> "sec_${section.title}_${song.id}" },
                        ) { index, song ->
                            val shape = segmentedItemShape(index, songs.size)
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                shape = shape,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 1.5.dp)
                                    .clip(shape)
                                    .combinedClickable(
                                        onClick = {
                                            if (song.id == mediaMetadata?.id) {
                                                playerConnection.player.togglePlayPause()
                                            } else {
                                                playerConnection.playQueue(
                                                    YouTubeQueue(
                                                        WatchEndpoint(videoId = song.id),
                                                        song.toMediaMetadata(),
                                                    ),
                                                )
                                            }
                                        },
                                        onLongClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            menuState.show {
                                                YouTubeSongMenu(
                                                    song = song,
                                                    navController = navController,
                                                    onDismiss = menuState::dismiss,
                                                )
                                            }
                                        },
                                    )
                                    .animateItem(),
                            ) {
                                YouTubeListItem(
                                    item = song,
                                    isActive = mediaMetadata?.id == song.id,
                                    isPlaying = isPlaying,
                                    trailingContent = {
                                        IconButton(
                                            onClick = {
                                                menuState.show {
                                                    YouTubeSongMenu(
                                                        song = song,
                                                        navController = navController,
                                                        onDismiss = menuState::dismiss,
                                                    )
                                                }
                                            },
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.MoreVert,
                                                contentDescription = stringResource(R.string.more_options),
                                            )
                                        }
                                    },
                                )
                            }
                        }
                    } else if (section.items.isNotEmpty()) {
                        item(key = "row_${section.title}") {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                items(
                                    items = section.items,
                                    key = { "grid_${section.title}_${it.id}" },
                                ) { item ->
                                    YouTubeGridItem(
                                        item = item,
                                        isActive = when (item) {
                                            is SongItem -> mediaMetadata?.id == item.id
                                            is AlbumItem -> mediaMetadata?.album?.id == item.id
                                            else -> false
                                        },
                                        isPlaying = isPlaying,
                                        coroutineScope = coroutineScope,
                                        modifier = Modifier
                                            .combinedClickable(
                                                onClick = {
                                                    when (item) {
                                                        is SongItem -> playerConnection.playQueue(
                                                            YouTubeQueue(
                                                                WatchEndpoint(videoId = item.id),
                                                                item.toMediaMetadata(),
                                                            ),
                                                        )
                                                        is AlbumItem -> {
                                                            runCatching {
                                                                if (item.id.isNotEmpty()) {
                                                                    navController.navigate("album/${item.id}")
                                                                }
                                                            }.onFailure {
                                                                Log.e("ArtistScreen", "Navigation error to album: ${item.id}", it)
                                                            }
                                                        }
                                                        is ArtistItem -> {
                                                            runCatching {
                                                                if (item.id.isNotEmpty()) {
                                                                    navController.navigate("artist/${item.id}")
                                                                }
                                                            }.onFailure {
                                                                Log.e("ArtistScreen", "Navigation error to artist: ${item.id}", it)
                                                            }
                                                        }
                                                        is PlaylistItem -> {
                                                            runCatching {
                                                                if (item.id.isNotEmpty()) {
                                                                    navController.navigate("online_playlist/${item.id}")
                                                                }
                                                            }.onFailure {
                                                                Log.e("ArtistScreen", "Navigation error to playlist: ${item.id}", it)
                                                            }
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
                                            )
                                            .animateItem(),
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "bottom_spacer") {
                    Spacer(modifier = Modifier.height(24.dp))
                }
            } else {
                item(key = "expressive_shimmer") {
                    ArtistExpressiveShimmer()
                }
            }
        }

        // Collapsing expressive TopAppBar
        TopAppBar(
            title = {
                AnimatedVisibility(
                    visible = !transparentAppBar,
                    enter = fadeIn(),
                    exit = fadeOut(),
                ) {
                    Text(
                        text = artistPage?.artist?.title.orEmpty(),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            },
            navigationIcon = {
                val navBgColor by animateColorAsState(
                    targetValue = if (transparentAppBar) {
                        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.78f)
                    } else {
                        Color.Transparent
                    },
                    label = "artist_nav_bg",
                )
                Box(
                    modifier = Modifier
                        .padding(start = 8.dp)
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(navBgColor)
                        .combinedClickable(
                            onClick = navController::navigateUp,
                            onLongClick = navController::backToMain,
                        )
                        .testTag("artist_back_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.crash_back),
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = topBarContainerColor,
                scrolledContainerColor = topBarContainerColor,
            ),
            scrollBehavior = scrollBehavior,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ArtistExpressiveHeader(
    artist: ArtistItem,
    monthlyListenerCount: String?,
    subscriberCountText: String?,
    isSubscribed: Boolean,
    onToggleSubscribe: () -> Unit,
    onPlay: (() -> Unit)?,
    onShuffle: (() -> Unit)?,
    onRadio: (() -> Unit)?,
    onShare: () -> Unit,
) {
    val surface = MaterialTheme.colorScheme.surface
    val scrim = MaterialTheme.colorScheme.scrim

    val subscribeCorner by animateDpAsState(
        targetValue = if (isSubscribed) 16.dp else 28.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "subscribe_corner",
    )
    val subscribeContainerColor by animateColorAsState(
        targetValue = if (isSubscribed) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.primary
        },
        label = "subscribe_container",
    )
    val subscribeContentColor by animateColorAsState(
        targetValue = if (isSubscribed) {
            MaterialTheme.colorScheme.onSecondaryContainer
        } else {
            MaterialTheme.colorScheme.onPrimary
        },
        label = "subscribe_content",
    )

    Column(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(400.dp),
        ) {
            // Full-bleed hero artwork or tonal fallback
            val heroUrl = artist.thumbnail?.resize(1200, 1000)
            if (heroUrl != null) {
                AsyncImage(
                    model = heroUrl,
                    contentDescription = artist.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                        modifier = Modifier.size(96.dp),
                    )
                }
            }

            // Smooth tonal gradient scrim blending into surface
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to scrim.copy(alpha = 0.28f),
                                0.35f to scrim.copy(alpha = 0.12f),
                                0.72f to surface.copy(alpha = 0.85f),
                                1.0f to surface,
                            )
                        )
                    ),
            )

            // Artist identity block anchored at bottom of hero
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Expressive rounded-squircle artist portrait
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shadowElevation = 6.dp,
                    modifier = Modifier.size(88.dp),
                ) {
                    val avatarUrl = artist.thumbnail?.resize(256, 256)
                    if (avatarUrl != null) {
                        AsyncImage(
                            model = avatarUrl,
                            contentDescription = artist.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(40.dp),
                            )
                        }
                    }
                }

                Text(
                    text = artist.title,
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.5).sp,
                        lineHeight = 42.sp,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                // Tonal audience metric pills
                val pills = listOfNotNull(
                    monthlyListenerCount?.takeIf { it.isNotBlank() },
                    subscriberCountText?.takeIf { it.isNotBlank() },
                )
                if (pills.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        pills.forEach { label ->
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.9f),
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Expressive action bar: connected Play/Shuffle split group + morphing Subscribe pill + Radio + Share
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Connected Play / Shuffle group
            if (onPlay != null && onShuffle != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    Surface(
                        onClick = onPlay,
                        shape = RoundedCornerShape(
                            topStart = 28.dp,
                            bottomStart = 28.dp,
                            topEnd = 10.dp,
                            bottomEnd = 10.dp,
                        ),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("artist_play_button"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(start = 18.dp, end = 14.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = stringResource(R.string.play),
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.play),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }

                    Surface(
                        onClick = onShuffle,
                        shape = RoundedCornerShape(
                            topStart = 10.dp,
                            bottomStart = 10.dp,
                            topEnd = 28.dp,
                            bottomEnd = 28.dp,
                        ),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier
                            .size(width = 52.dp, height = 52.dp)
                            .testTag("artist_shuffle_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Shuffle,
                                contentDescription = stringResource(R.string.shuffle),
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }
            } else if (onPlay != null || onShuffle != null) {
                val action = onPlay ?: onShuffle!!
                val isPlayAction = onPlay != null
                FilledTonalButton(
                    onClick = action,
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    modifier = Modifier
                        .height(52.dp)
                        .testTag(if (isPlayAction) "artist_play_button" else "artist_shuffle_button"),
                ) {
                    Icon(
                        imageVector = if (isPlayAction) Icons.Rounded.PlayArrow else Icons.Rounded.Shuffle,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(if (isPlayAction) R.string.play else R.string.shuffle),
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            // Morphing Subscribe pill button
            Surface(
                onClick = onToggleSubscribe,
                shape = RoundedCornerShape(subscribeCorner),
                color = subscribeContainerColor,
                contentColor = subscribeContentColor,
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .testTag("artist_subscribe_button"),
            ) {
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 14.dp),
                ) {
                    Icon(
                        imageVector = if (isSubscribed) {
                            Icons.Rounded.Check
                        } else {
                            Icons.Rounded.NotificationsActive
                        },
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(
                            if (isSubscribed) R.string.subscribed else R.string.subscribe
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Radio button
            if (onRadio != null) {
                FilledIconButton(
                    onClick = onRadio,
                    shape = CircleShape,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                    ),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("artist_radio_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Radio,
                        contentDescription = stringResource(R.string.radio),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            // Share button
            FilledTonalIconButton(
                onClick = onShare,
                shape = CircleShape,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("artist_share_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Link,
                    contentDescription = stringResource(R.string.share),
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun ExpressiveAboutCard(
    description: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "about_chevron",
    )

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(28.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .clickable(onClick = onToggle)
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                )
            ),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(R.string.about),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    imageVector = Icons.Rounded.ExpandMore,
                    contentDescription = stringResource(
                        if (expanded) R.string.artist_show_less else R.string.artist_read_more
                    ),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.rotate(rotation),
                )
            }

            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = if (expanded) Int.MAX_VALUE else 3,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 20.sp,
            )
        }
    }
}

@Composable
private fun ExpressiveSectionHeader(
    title: String,
    onClick: (() -> Unit)?,
    testTag: String,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 12.dp, top = 24.dp, bottom = 10.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )

        if (onClick != null) {
            Surface(
                onClick = onClick,
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier
                    .height(48.dp)
                    .padding(vertical = 6.dp)
                    .testTag(testTag),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 14.dp),
                ) {
                    Text(
                        text = stringResource(R.string.artist_see_all),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

private fun segmentedItemShape(index: Int, total: Int): RoundedCornerShape {
    val large = 24.dp
    val small = 6.dp
    return when {
        total <= 1 -> RoundedCornerShape(large)
        index == 0 -> RoundedCornerShape(
            topStart = large,
            topEnd = large,
            bottomStart = small,
            bottomEnd = small,
        )
        index == total - 1 -> RoundedCornerShape(
            topStart = small,
            topEnd = small,
            bottomStart = large,
            bottomEnd = large,
        )
        else -> RoundedCornerShape(small)
    }
}

@Composable
private fun ArtistExpressiveShimmer() {
    ShimmerHost {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(380.dp)
                    .shimmer()
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
            ) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(88.dp)
                            .clip(RoundedCornerShape(28.dp))
                            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f)),
                    )
                    TextPlaceholder(
                        height = 40.dp,
                        modifier = Modifier.width(220.dp),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .size(width = 110.dp, height = 28.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)),
                        )
                        Box(
                            modifier = Modifier
                                .size(width = 96.dp, height = 28.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)),
                        )
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 136.dp, height = 52.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)),
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)),
                )
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)),
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            repeat(6) {
                ListItemPlaceHolder()
            }
        }
    }
}