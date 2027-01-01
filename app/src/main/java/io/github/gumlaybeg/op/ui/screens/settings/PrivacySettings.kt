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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import io.github.gumlaybeg.op.LocalDatabase
import io.github.gumlaybeg.op.LocalPlayerAwareWindowInsets
import io.github.gumlaybeg.op.R
import io.github.gumlaybeg.op.constants.DisableScreenshotKey
import io.github.gumlaybeg.op.constants.PauseListenHistoryKey
import io.github.gumlaybeg.op.constants.PauseSearchHistoryKey
import io.github.gumlaybeg.op.ui.component.MochiGroupedCard
import io.github.gumlaybeg.op.ui.component.MochiScreenTitleBar
import io.github.gumlaybeg.op.ui.component.PreferenceEntry
import io.github.gumlaybeg.op.ui.component.SwitchPreference
import io.github.gumlaybeg.op.utils.rememberPreference
import kotlinx.collections.immutable.persistentListOf
import ui.feice.mochi.basic.MochiDialog
import ui.feice.mochi.basic.MochiDialogAction
import ui.feice.mochi.basic.MochiDialogActionRole
import ui.feice.mochi.basic.MochiHorizontalDivider
import ui.feice.mochi.list.MochiListDefaults
import ui.feice.mochi.navigation.MochiTitleBarDefaults
import ui.feice.mochi.theme.MochiDefaults
import ui.feice.mochi.theme.MochiTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivacySettings(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
) {
    val database = LocalDatabase.current
    val scrollState = rememberScrollState()
    val (pauseListenHistory, onPauseListenHistoryChange) = rememberPreference(
        key = PauseListenHistoryKey,
        defaultValue = false
    )
    val (pauseSearchHistory, onPauseSearchHistoryChange) = rememberPreference(
        key = PauseSearchHistoryKey,
        defaultValue = false
    )
    val (disableScreenshot, onDisableScreenshotChange) = rememberPreference(
        key = DisableScreenshotKey,
        defaultValue = false
    )

    var showClearListenHistoryDialog by remember { mutableStateOf(false) }
    var showClearSearchHistoryDialog by remember { mutableStateOf(false) }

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

            MochiGroupedCard(header = stringResource(R.string.listen_history), showDividers = false) {
                Column {
                    SwitchPreference(
                        title = { Text(stringResource(R.string.pause_listen_history)) },
                        icon = { Icon(painterResource(R.drawable.history), null) },
                        checked = pauseListenHistory,
                        onCheckedChange = onPauseListenHistoryChange,
                    )
                    MochiHorizontalDivider(modifier = Modifier.padding(start = dividerStart), thickness = 0.5.dp, color = dividerColor)
                    PreferenceEntry(
                        title = { Text(stringResource(R.string.clear_listen_history), color = MochiTheme.colorScheme.error) },
                        icon = { Icon(painterResource(R.drawable.delete_history), null, tint = MochiTheme.colorScheme.error) },
                        onClick = { showClearListenHistoryDialog = true },
                    )
                }
            }

            Spacer(Modifier.height(MochiListDefaults.SectionSpacing))

            MochiGroupedCard(header = stringResource(R.string.search_history), showDividers = false) {
                Column {
                    SwitchPreference(
                        title = { Text(stringResource(R.string.pause_search_history)) },
                        icon = { Icon(painterResource(R.drawable.search_off), null) },
                        checked = pauseSearchHistory,
                        onCheckedChange = onPauseSearchHistoryChange,
                    )
                    MochiHorizontalDivider(modifier = Modifier.padding(start = dividerStart), thickness = 0.5.dp, color = dividerColor)
                    PreferenceEntry(
                        title = { Text(stringResource(R.string.clear_search_history), color = MochiTheme.colorScheme.error) },
                        icon = { Icon(painterResource(R.drawable.clear_all), null, tint = MochiTheme.colorScheme.error) },
                        onClick = { showClearSearchHistoryDialog = true },
                    )
                }
            }

            Spacer(Modifier.height(MochiListDefaults.SectionSpacing))

            MochiGroupedCard(header = stringResource(R.string.misc), showDividers = false) {
                SwitchPreference(
                    title = { Text(stringResource(R.string.disable_screenshot)) },
                    description = stringResource(R.string.disable_screenshot_desc),
                    icon = { Icon(painterResource(R.drawable.screenshot), null) },
                    checked = disableScreenshot,
                    onCheckedChange = onDisableScreenshotChange,
                )
            }

            Spacer(Modifier.height(32.dp))
        }

        MochiScreenTitleBar(
            title = stringResource(R.string.privacy),
            onBack = { navController.navigateUp() },
            backgroundProgress = barProgress,
            modifier = Modifier.align(Alignment.TopCenter),
        )
    }

    MochiDialog(
        visible = showClearListenHistoryDialog,
        onDismissRequest = { showClearListenHistoryDialog = false },
        title = stringResource(R.string.clear_listen_history),
        message = stringResource(R.string.clear_listen_history_confirm),
        actions = persistentListOf(
            MochiDialogAction(stringResource(android.R.string.cancel), MochiDialogActionRole.Cancel) {
                showClearListenHistoryDialog = false
            },
            MochiDialogAction(stringResource(android.R.string.ok), MochiDialogActionRole.Destructive) {
                showClearListenHistoryDialog = false
                database.query { clearListenHistory() }
            },
        ),
    )

    MochiDialog(
        visible = showClearSearchHistoryDialog,
        onDismissRequest = { showClearSearchHistoryDialog = false },
        title = stringResource(R.string.clear_search_history),
        message = stringResource(R.string.clear_search_history_confirm),
        actions = persistentListOf(
            MochiDialogAction(stringResource(android.R.string.cancel), MochiDialogActionRole.Cancel) {
                showClearSearchHistoryDialog = false
            },
            MochiDialogAction(stringResource(android.R.string.ok), MochiDialogActionRole.Destructive) {
                showClearSearchHistoryDialog = false
                database.query { clearSearchHistory() }
            },
        ),
    )
}