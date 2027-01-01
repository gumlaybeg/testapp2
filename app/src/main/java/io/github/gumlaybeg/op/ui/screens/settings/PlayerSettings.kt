package io.github.gumlaybeg.op.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import io.github.gumlaybeg.op.LocalPlayerAwareWindowInsets
import io.github.gumlaybeg.op.R
import io.github.gumlaybeg.op.constants.AudioNormalizationKey
import io.github.gumlaybeg.op.constants.AudioQuality
import io.github.gumlaybeg.op.constants.AudioQualityKey
import io.github.gumlaybeg.op.constants.AutoLoadMoreKey
import io.github.gumlaybeg.op.constants.AutoSkipNextOnErrorKey
import io.github.gumlaybeg.op.constants.PersistentQueueKey
import io.github.gumlaybeg.op.constants.SimilarContent
import io.github.gumlaybeg.op.constants.SkipSilenceKey
import io.github.gumlaybeg.op.constants.StopMusicOnTaskClearKey
import io.github.gumlaybeg.op.ui.component.EnumListPreference
import io.github.gumlaybeg.op.ui.component.MochiGroupedCard
import io.github.gumlaybeg.op.ui.component.MochiScreenTitleBar
import io.github.gumlaybeg.op.ui.component.SwitchPreference
import io.github.gumlaybeg.op.utils.rememberEnumPreference
import io.github.gumlaybeg.op.utils.rememberPreference
import ui.feice.mochi.basic.MochiHorizontalDivider
import ui.feice.mochi.list.MochiListDefaults
import ui.feice.mochi.navigation.MochiTitleBarDefaults
import ui.feice.mochi.theme.MochiDefaults
import ui.feice.mochi.theme.MochiTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerSettings(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
) {
    val scrollState = rememberScrollState()
    val (audioQuality, onAudioQualityChange) = rememberEnumPreference(
        AudioQualityKey,
        defaultValue = AudioQuality.AUTO
    )
    val (persistentQueue, onPersistentQueueChange) = rememberPreference(
        PersistentQueueKey,
        defaultValue = true
    )
    val (skipSilence, onSkipSilenceChange) = rememberPreference(
        SkipSilenceKey,
        defaultValue = false
    )
    val (audioNormalization, onAudioNormalizationChange) = rememberPreference(
        AudioNormalizationKey,
        defaultValue = true
    )
    val (autoLoadMore, onAutoLoadMoreChange) = rememberPreference(
        AutoLoadMoreKey,
        defaultValue = true
    )
    val (similarContentEnabled, similarContentEnabledChange) = rememberPreference(
        key = SimilarContent,
        defaultValue = true
    )
    val (autoSkipNextOnError, onAutoSkipNextOnErrorChange) = rememberPreference(
        AutoSkipNextOnErrorKey,
        defaultValue = false
    )
    val (stopMusicOnTaskClear, onStopMusicOnTaskClearChange) = rememberPreference(
        StopMusicOnTaskClearKey,
        defaultValue = false
    )

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val barProgress = remember(scrollState) { { (scrollState.value / 72f).coerceIn(0f, 1f) } }
    val dividerColor = MochiTheme.colorScheme.outlineVariant.copy(
        alpha = if (MochiTheme.colorScheme.isDark) 0.32f else 0.5f,
    )
    val dividerStart = MochiListDefaults.RowPadding + MochiListDefaults.SymbolWidth + MochiListDefaults.SymbolGap

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MochiDefaults.groupedBackground()),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(
                    LocalPlayerAwareWindowInsets.current.only(
                        WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom
                    )
                )
                .verticalScroll(scrollState),
        ) {
            Spacer(Modifier.height(statusBarTop + MochiTitleBarDefaults.Height + 12.dp))

            MochiGroupedCard(header = stringResource(R.string.player), showDividers = false) {
                Column {
                    EnumListPreference(
                        title = { Text(stringResource(R.string.audio_quality)) },
                        icon = { Icon(painterResource(R.drawable.graphic_eq), null) },
                        selectedValue = audioQuality,
                        onValueSelected = onAudioQualityChange,
                        valueText = {
                            when (it) {
                                AudioQuality.AUTO -> stringResource(R.string.audio_quality_auto)
                                AudioQuality.HIGH -> stringResource(R.string.audio_quality_high)
                                AudioQuality.LOW -> stringResource(R.string.audio_quality_low)
                            }
                        },
                    )
                    MochiHorizontalDivider(modifier = Modifier.padding(start = dividerStart), thickness = 0.5.dp, color = dividerColor)
                    SwitchPreference(
                        title = { Text(stringResource(R.string.skip_silence)) },
                        icon = { Icon(painterResource(R.drawable.fast_forward), null) },
                        checked = skipSilence,
                        onCheckedChange = onSkipSilenceChange,
                    )
                    MochiHorizontalDivider(modifier = Modifier.padding(start = dividerStart), thickness = 0.5.dp, color = dividerColor)
                    SwitchPreference(
                        title = { Text(stringResource(R.string.audio_normalization)) },
                        icon = { Icon(painterResource(R.drawable.volume_up), null) },
                        checked = audioNormalization,
                        onCheckedChange = onAudioNormalizationChange,
                    )
                }
            }

            Spacer(Modifier.height(MochiListDefaults.SectionSpacing))

            MochiGroupedCard(header = stringResource(R.string.queue), showDividers = false) {
                Column {
                    SwitchPreference(
                        title = { Text(stringResource(R.string.persistent_queue)) },
                        description = stringResource(R.string.persistent_queue_desc),
                        icon = { Icon(painterResource(R.drawable.queue_music), null) },
                        checked = persistentQueue,
                        onCheckedChange = onPersistentQueueChange,
                    )
                    MochiHorizontalDivider(modifier = Modifier.padding(start = dividerStart), thickness = 0.5.dp, color = dividerColor)
                    SwitchPreference(
                        title = { Text(stringResource(R.string.auto_load_more)) },
                        description = stringResource(R.string.auto_load_more_desc),
                        icon = { Icon(painterResource(R.drawable.playlist_add), null) },
                        checked = autoLoadMore,
                        onCheckedChange = onAutoLoadMoreChange,
                    )
                    MochiHorizontalDivider(modifier = Modifier.padding(start = dividerStart), thickness = 0.5.dp, color = dividerColor)
                    SwitchPreference(
                        title = { Text(stringResource(R.string.enable_similar_content)) },
                        description = stringResource(R.string.similar_content_desc),
                        icon = { Icon(painterResource(R.drawable.similar), null) },
                        checked = similarContentEnabled,
                        onCheckedChange = similarContentEnabledChange,
                    )
                    MochiHorizontalDivider(modifier = Modifier.padding(start = dividerStart), thickness = 0.5.dp, color = dividerColor)
                    SwitchPreference(
                        title = { Text(stringResource(R.string.auto_skip_next_on_error)) },
                        description = stringResource(R.string.auto_skip_next_on_error_desc),
                        icon = { Icon(painterResource(R.drawable.skip_next), null) },
                        checked = autoSkipNextOnError,
                        onCheckedChange = onAutoSkipNextOnErrorChange,
                    )
                }
            }

            Spacer(Modifier.height(MochiListDefaults.SectionSpacing))

            MochiGroupedCard(header = stringResource(R.string.misc), showDividers = false) {
                SwitchPreference(
                    title = { Text(stringResource(R.string.stop_music_on_task_clear)) },
                    icon = { Icon(painterResource(R.drawable.clear_all), null) },
                    checked = stopMusicOnTaskClear,
                    onCheckedChange = onStopMusicOnTaskClearChange,
                )
            }

            Spacer(Modifier.height(32.dp))
        }

        MochiScreenTitleBar(
            title = stringResource(R.string.player_and_audio),
            onBack = { navController.navigateUp() },
            backgroundProgress = barProgress,
            modifier = Modifier.align(Alignment.TopCenter),
        )
    }
}
