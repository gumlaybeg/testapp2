package io.github.gumlaybeg.op.ui.screens.settings

import android.annotation.SuppressLint
import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import androidx.navigation.NavController
import coil.compose.AsyncImage
import coil.request.ImageRequest
import io.github.gumlaybeg.op.BuildConfig
import io.github.gumlaybeg.op.LocalPlayerAwareWindowInsets
import io.github.gumlaybeg.op.R
import io.github.gumlaybeg.op.constants.AccountEmailKey
import io.github.gumlaybeg.op.constants.AccountNameKey
import io.github.gumlaybeg.op.constants.InnerTubeCookieKey
import io.github.gumlaybeg.op.innertube.utils.parseCookieString
import io.github.gumlaybeg.op.ui.component.AvatarPreferenceManager
import io.github.gumlaybeg.op.ui.component.AvatarSelection
import io.github.gumlaybeg.op.ui.component.ChangelogScreen
import io.github.gumlaybeg.op.ui.component.MochiDisclosureChevron
import io.github.gumlaybeg.op.ui.component.MochiScreenTitleBar
import io.github.gumlaybeg.op.ui.component.MochiTileColors
import io.github.gumlaybeg.op.ui.component.SettingsCategory
import io.github.gumlaybeg.op.ui.component.SettingsCategoryItem
import io.github.gumlaybeg.op.utils.rememberPreference
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import ui.feice.mochi.basic.MochiButton
import ui.feice.mochi.basic.MochiButtonStyle
import ui.feice.mochi.basic.MochiDialog
import ui.feice.mochi.basic.MochiDialogAction
import ui.feice.mochi.basic.MochiDialogActionRole
import ui.feice.mochi.basic.MochiProgressRing
import ui.feice.mochi.basic.MochiSearchBar
import ui.feice.mochi.basic.MochiSurface
import ui.feice.mochi.effect.glow.mochiPressIndication
import ui.feice.mochi.list.MochiListCard
import ui.feice.mochi.list.MochiListDefaults
import ui.feice.mochi.list.MochiListIconTile
import ui.feice.mochi.list.MochiListSectionFooter
import ui.feice.mochi.navigation.MochiTitleBarDefaults
import ui.feice.mochi.shape.G2RoundedShape
import ui.feice.mochi.theme.MochiDefaults
import ui.feice.mochi.theme.MochiTheme
import java.io.File
import java.net.URL

@SuppressLint("ObsoleteSdkInt")
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
fun getAppVersion(context: Context): String {
    return try {
        val packageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getPackageInfo(
                context.packageName,
                PackageManager.PackageInfoFlags.of(0)
            )
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(
                context.packageName,
                0
            )
        }
        packageInfo.versionName ?: "Unknown"
    } catch (e: PackageManager.NameNotFoundException) {
        "Unknown"
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
fun VersionCard(uriHandler: UriHandler) {
    val context = LocalContext.current
    val appVersion = remember { getAppVersion(context) }

    SettingsCategory(
        title = stringResource(R.string.app_info),
        items = listOf(
            SettingsCategoryItem(
                icon = painterResource(R.drawable.info),
                iconContainerColor = MochiTileColors.Slate,
                title = { Text(stringResource(R.string.Version)) },
                trailingContent = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = appVersion,
                            style = MochiTheme.textStyles.body,
                            color = MochiTheme.colorScheme.onSurfaceVariant,
                            fontFamily = FontFamily.Monospace,
                        )
                        MochiDisclosureChevron()
                    }
                },
                onClick = { uriHandler.openUri("https://github.com/Arturo254/OpenTune/releases/latest") },
            )
        ),
    )
}

@Composable
fun UpdateCard(latestVersion: String = "") {
    var showUpdateCard by remember { mutableStateOf(false) }
    var currentLatestVersion by remember { mutableStateOf(latestVersion) }
    var showDownloadDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val newVersion = checkForUpdates()
        if (newVersion != null && isNewerVersion(newVersion, BuildConfig.VERSION_NAME)) {
            showUpdateCard = true
            currentLatestVersion = newVersion
        }
    }

    if (showDownloadDialog) {
        UpdateDownloadDialog(
            latestVersion = currentLatestVersion,
            onDismiss = { showDownloadDialog = false }
        )
    }

    if (showUpdateCard) {
        val newVersion = stringResource(R.string.NewVersion)
        val tapToUpdate = stringResource(R.string.tap_to_update)
        val warn = stringResource(R.string.warn)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = MochiDefaults.PageHorizontalPadding)
                .testTag("update_available_card"),
        ) {
            MochiListCard(showDividers = false) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = mochiPressIndication(),
                            onClick = { showDownloadDialog = true },
                        )
                        .padding(horizontal = MochiListDefaults.RowPadding, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MochiListIconTile(
                        containerColor = MochiTileColors.Green,
                        contentColor = Color.White,
                        size = MochiListDefaults.LeadingSize,
                        cornerRadius = MochiListDefaults.LeadingCorner,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.download),
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(17.dp),
                        )
                    }

                    Spacer(Modifier.width(MochiListDefaults.LeadingGap))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "$newVersion: $currentLatestVersion",
                            style = MochiTheme.textStyles.body.copy(fontWeight = FontWeight.SemiBold),
                            color = MochiTheme.colorScheme.onSurface,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = tapToUpdate,
                            style = MochiTheme.textStyles.footnote,
                            color = MochiTheme.colorScheme.primary,
                        )
                    }

                    Spacer(Modifier.width(8.dp))
                    MochiDisclosureChevron()
                }
            }
            MochiListSectionFooter(text = warn, color = MochiTheme.colorScheme.error)
        }
    }
}

@Composable
fun UpdateDownloadDialog(
    latestVersion: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var downloadProgress by remember { mutableStateOf(0f) }
    var downloadStatus by remember { mutableStateOf(DownloadStatus.NOT_STARTED) }
    var downloadedApkUri by remember { mutableStateOf<Uri?>(null) }
    val downloadScope = rememberCoroutineScope()

    val installPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            if (context.packageManager.canRequestPackageInstalls() && downloadedApkUri != null) {
                installApk(context, downloadedApkUri!!)
            }
        }
    }

    Dialog(onDismissRequest = {
        if (downloadStatus != DownloadStatus.DOWNLOADING) {
            onDismiss()
        }
    }) {
        MochiSurface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            shape = G2RoundedShape(26.dp),
            color = MochiDefaults.groupedContainer(),
            contentColor = MochiTheme.colorScheme.onSurface,
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = stringResource(id = R.string.update_version, latestVersion),
                    style = MochiTheme.textStyles.navTitle,
                    color = MochiTheme.colorScheme.onSurface,
                )

                Spacer(modifier = Modifier.height(14.dp))

                when (downloadStatus) {
                    DownloadStatus.NOT_STARTED -> {
                        Text(
                            text = stringResource(R.string.download_question),
                            style = MochiTheme.textStyles.subhead,
                            color = MochiTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End)
                        ) {
                            MochiButton(
                                onClick = onDismiss,
                                style = MochiButtonStyle.Text,
                            ) {
                                Text(stringResource(R.string.cancel))
                            }
                            MochiButton(
                                onClick = {
                                    downloadStatus = DownloadStatus.DOWNLOADING
                                    downloadScope.launch {
                                        downloadedApkUri =
                                            downloadApk(context, latestVersion) { progress ->
                                                downloadProgress = progress
                                                if (progress >= 1f) {
                                                    downloadStatus = DownloadStatus.COMPLETED
                                                }
                                            }
                                    }
                                },
                                style = MochiButtonStyle.Filled,
                            ) {
                                Text(stringResource(R.string.download))
                            }
                        }
                    }

                    DownloadStatus.DOWNLOADING -> {
                        Text(
                            text = stringResource(R.string.downloadingup),
                            style = MochiTheme.textStyles.subhead,
                            color = MochiTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        LinearProgressIndicator(
                            progress = { downloadProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(G2RoundedShape(8.dp)),
                            color = MochiTheme.colorScheme.primary,
                            trackColor = MochiDefaults.fill(),
                        )
                        Text(
                            text = "${(downloadProgress * 100).toInt()}%",
                            style = MochiTheme.textStyles.footnote,
                            color = MochiTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }

                    DownloadStatus.COMPLETED -> {
                        Text(
                            text = stringResource(R.string.download_completed),
                            style = MochiTheme.textStyles.subhead,
                            color = MochiTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End)
                        ) {
                            MochiButton(
                                onClick = onDismiss,
                                style = MochiButtonStyle.Text,
                            ) {
                                Text(stringResource(R.string.close))
                            }
                            MochiButton(
                                onClick = {
                                    if (downloadedApkUri != null) {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                            if (!context.packageManager.canRequestPackageInstalls()) {
                                                val intent =
                                                    Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES)
                                                        .setData("package:${context.packageName}".toUri())

                                                installPermissionLauncher.launch(intent)
                                            } else {
                                                installApk(context, downloadedApkUri!!)
                                            }
                                        } else {
                                            installApk(context, downloadedApkUri!!)
                                        }
                                    }
                                },
                                style = MochiButtonStyle.Filled,
                            ) {
                                Text(stringResource(R.string.install))
                            }
                        }
                    }

                    DownloadStatus.ERROR -> {
                        Text(
                            text = stringResource(R.string.download_errorup),
                            style = MochiTheme.textStyles.subhead,
                            color = MochiTheme.colorScheme.error,
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        MochiButton(
                            onClick = onDismiss,
                            style = MochiButtonStyle.Tonal,
                        ) {
                            Text(stringResource(R.string.close))
                        }
                    }
                }
            }
        }
    }
}

enum class DownloadStatus {
    NOT_STARTED,
    DOWNLOADING,
    COMPLETED,
    ERROR
}

suspend fun downloadApk(
    context: Context,
    version: String,
    onProgressUpdate: (Float) -> Unit
): Uri? = withContext(Dispatchers.IO) {
    try {
        val apkUrl =
            "https://github.com/Arturo254/OpenTune/releases/download/$version/app-release.apk"

        val downloadDir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
        val apkFile = File(downloadDir, "app-release-$version.apk")

        if (apkFile.exists()) {
            apkFile.delete()
        }

        val request = DownloadManager.Request(apkUrl.toUri())
            .setTitle("Downloading update v$version")
            .setDescription("Downloading update...")
            .setDestinationUri(Uri.fromFile(apkFile))
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE)

        val downloadManager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val downloadId = downloadManager.enqueue(request)

        var isDownloading = true
        while (isDownloading) {
            val query = DownloadManager.Query().setFilterById(downloadId)
            val cursor = downloadManager.query(query)

            if (cursor.moveToFirst()) {
                val statusColumn = cursor.getColumnIndex(DownloadManager.COLUMN_STATUS)
                val bytesDownloadedColumn =
                    cursor.getColumnIndex(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)
                val bytesTotalColumn =
                    cursor.getColumnIndex(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)

                if (statusColumn != -1 && bytesDownloadedColumn != -1 && bytesTotalColumn != -1) {
                    val status = cursor.getInt(statusColumn)
                    val bytesDownloaded = cursor.getLong(bytesDownloadedColumn)
                    val bytesTotal = cursor.getLong(bytesTotalColumn)

                    when (status) {
                        DownloadManager.STATUS_SUCCESSFUL -> {
                            isDownloading = false
                            onProgressUpdate(1f)
                        }

                        DownloadManager.STATUS_FAILED -> {
                            isDownloading = false
                            onProgressUpdate(0f)
                            return@withContext null
                        }

                        else -> {
                            if (bytesTotal > 0) {
                                val progress = bytesDownloaded.toFloat() / bytesTotal.toFloat()
                                onProgressUpdate(progress)
                            }
                        }
                    }
                }
            }
            cursor.close()
            delay(100)
        }

        return@withContext FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
    } catch (e: Exception) {
        e.printStackTrace()
        return@withContext null
    }
}

fun installApk(context: Context, apkUri: Uri) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val pm = context.packageManager
        val isAllowed = pm.canRequestPackageInstalls()
        if (!isAllowed) {
            val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES)
                .setData("package:${context.packageName}".toUri())
            context.startActivity(intent)
            return
        }
    }

    val installIntent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(apkUri, "application/vnd.android.package-archive")
        flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK
    }

    context.startActivity(installIntent)
}

suspend fun checkForUpdates(): String? = withContext(Dispatchers.IO) {
    try {
        val url = URL("https://api.github.com/repos/Arturo254/OpenTune/releases/latest")
        val connection = url.openConnection()
        connection.connect()
        val json = connection.getInputStream().bufferedReader().use { it.readText() }
        val jsonObject = JSONObject(json)
        return@withContext jsonObject.getString("tag_name")
    } catch (e: Exception) {
        e.printStackTrace()
        return@withContext null
    }
}

fun isNewerVersion(remoteVersion: String, currentVersion: String): Boolean {
    val remote = remoteVersion.removePrefix("v").split(".").map { it.toIntOrNull() ?: 0 }
    val current = currentVersion.removePrefix("v").split(".").map { it.toIntOrNull() ?: 0 }

    for (i in 0 until maxOf(remote.size, current.size)) {
        val r = remote.getOrNull(i) ?: 0
        val c = current.getOrNull(i) ?: 0
        if (r > c) return true
        if (r < c) return false
    }
    return false
}

private data class IndexedSettingRow(
    val label: String,
    val item: SettingsCategoryItem,
)

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    latestVersion: Long,
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
) {
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current
    val scrollState = rememberScrollState()
    var showTranslateDialog by remember { mutableStateOf(false) }
    var showChangelogSheet by remember { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    val avatarManager = remember { AvatarPreferenceManager(context) }
    val currentSelection by avatarManager.getAvatarSelection.collectAsState(initial = AvatarSelection.Default)
    val accountName by rememberPreference(AccountNameKey, "")
    val accountEmail by rememberPreference(AccountEmailKey, "")
    val innerTubeCookie by rememberPreference(InnerTubeCookieKey, "")
    val isLoggedIn = remember(innerTubeCookie) {
        "SAPISID" in parseCookieString(innerTubeCookie)
    }

    val appearanceLabel = stringResource(R.string.appearance)
    val contentLabel = stringResource(R.string.content)
    val playerLabel = stringResource(R.string.player_and_audio)
    val storageLabel = stringResource(R.string.storage)
    val privacyLabel = stringResource(R.string.privacy)
    val backupLabel = stringResource(R.string.backup_restore)
    val aboutLabel = stringResource(R.string.about)
    val debugLogsLabel = stringResource(R.string.debug_logs_title)
    val translateLabel = stringResource(R.string.Translate)
    val changelogLabel = stringResource(R.string.Changelog)
    val donateLabel = stringResource(R.string.Donate)
    val telegramLabel = stringResource(R.string.Telegramchanel)
    val accountLabel = stringResource(R.string.account)

    val preferencesGroup = listOf(
        IndexedSettingRow(
            label = appearanceLabel,
            item = SettingsCategoryItem(
                icon = painterResource(R.drawable.palette),
                iconContainerColor = MochiTileColors.Indigo,
                title = { Text(appearanceLabel) },
                onClick = { navController.navigate("settings/appearance") },
            ),
        ),
        IndexedSettingRow(
            label = contentLabel,
            item = SettingsCategoryItem(
                icon = painterResource(R.drawable.language),
                iconContainerColor = MochiTileColors.Blue,
                title = { Text(contentLabel) },
                onClick = { navController.navigate("settings/content") },
            ),
        ),
        IndexedSettingRow(
            label = playerLabel,
            item = SettingsCategoryItem(
                icon = painterResource(R.drawable.play),
                iconContainerColor = MochiTileColors.Pink,
                title = { Text(playerLabel) },
                onClick = { navController.navigate("settings/player") },
            ),
        ),
    )

    val dataGroup = listOf(
        IndexedSettingRow(
            label = storageLabel,
            item = SettingsCategoryItem(
                icon = painterResource(R.drawable.storage),
                iconContainerColor = MochiTileColors.Slate,
                title = { Text(storageLabel) },
                onClick = { navController.navigate("settings/storage") },
            ),
        ),
        IndexedSettingRow(
            label = privacyLabel,
            item = SettingsCategoryItem(
                icon = painterResource(R.drawable.security),
                iconContainerColor = MochiTileColors.Green,
                title = { Text(privacyLabel) },
                onClick = { navController.navigate("settings/privacy") },
            ),
        ),
        IndexedSettingRow(
            label = backupLabel,
            item = SettingsCategoryItem(
                icon = painterResource(R.drawable.restore),
                iconContainerColor = MochiTileColors.Teal,
                title = { Text(backupLabel) },
                onClick = { navController.navigate("settings/backup_restore") },
            ),
        ),
    )

    val supportGroup = listOf(
        IndexedSettingRow(
            label = aboutLabel,
            item = SettingsCategoryItem(
                icon = painterResource(R.drawable.info),
                iconContainerColor = MochiTileColors.Slate,
                title = { Text(aboutLabel) },
                onClick = { navController.navigate("settings/about") },
            ),
        ),
        IndexedSettingRow(
            label = debugLogsLabel,
            item = SettingsCategoryItem(
                icon = painterResource(R.drawable.info),
                iconContainerColor = MochiTileColors.Orange,
                title = { Text(debugLogsLabel) },
                onClick = { navController.navigate("settings/debug_logs") },
            ),
        ),
        IndexedSettingRow(
            label = translateLabel,
            item = SettingsCategoryItem(
                icon = painterResource(R.drawable.translate),
                iconContainerColor = MochiTileColors.Cyan,
                title = { Text(translateLabel) },
                onClick = { showTranslateDialog = true },
            ),
        ),
    )

    val communityGroup = listOf(
        IndexedSettingRow(
            label = changelogLabel,
            item = SettingsCategoryItem(
                icon = painterResource(R.drawable.schedule),
                iconContainerColor = MochiTileColors.Purple,
                title = { Text(changelogLabel) },
                onClick = { showChangelogSheet = true },
            ),
        ),
        IndexedSettingRow(
            label = donateLabel,
            item = SettingsCategoryItem(
                icon = painterResource(R.drawable.paypal),
                iconContainerColor = MochiTileColors.Pink,
                title = { Text(donateLabel) },
                isHighlighted = true,
                onClick = { uriHandler.openUri("https://www.paypal.com/paypalme/opentune") },
            ),
        ),
        IndexedSettingRow(
            label = telegramLabel,
            item = SettingsCategoryItem(
                icon = painterResource(R.drawable.telegram),
                iconContainerColor = MochiTileColors.Blue,
                title = { Text(telegramLabel) },
                onClick = { uriHandler.openUri("https://t.me/opentune_updates") },
            ),
        ),
    )

    val accountRow = IndexedSettingRow(
        label = accountLabel,
        item = SettingsCategoryItem(
            icon = painterResource(R.drawable.person),
            iconContainerColor = MochiTileColors.Blue,
            title = { Text(accountLabel) },
            onClick = { navController.navigate("settings/account") },
        ),
    )

    val trimmedQuery = searchQuery.trim()
    val filteredRows = remember(
        trimmedQuery,
        accountRow,
        preferencesGroup,
        dataGroup,
        supportGroup,
        communityGroup,
    ) {
        if (trimmedQuery.isEmpty()) {
            emptyList()
        } else {
            val allRows = buildList {
                add(accountRow)
                addAll(preferencesGroup)
                addAll(dataGroup)
                addAll(supportGroup)
                addAll(communityGroup)
            }
            allRows.filter { it.label.contains(trimmedQuery, ignoreCase = true) }
        }
    }

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val barProgress = remember(scrollState) {
        { (scrollState.value / 72f).coerceIn(0f, 1f) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MochiDefaults.groupedBackground())
            .testTag("settings_screen"),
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
            Spacer(Modifier.height(statusBarTop + MochiTitleBarDefaults.Height + 8.dp))

            // Native Mochi Search Bar for filtering settings rows
            MochiSearchBar(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                placeholder = stringResource(R.string.search),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = MochiDefaults.PageHorizontalPadding)
                    .testTag("settings_search_bar"),
            )

            Spacer(Modifier.height(20.dp))

            if (trimmedQuery.isNotEmpty()) {
                if (filteredRows.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 32.dp, vertical = 48.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.no_results_found),
                            style = MochiTheme.textStyles.subhead,
                            color = MochiTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    SettingsCategory(items = filteredRows.map { it.item })
                }
            } else {
                // Sleek horizontal Mochi/iOS-style Account & Profile card
                MochiProfileRowCard(
                    isLoggedIn = isLoggedIn,
                    accountName = accountName,
                    accountEmail = accountEmail,
                    currentSelection = currentSelection,
                    onClick = { navController.navigate("settings/account") },
                )

                Spacer(Modifier.height(MochiListDefaults.SectionSpacing))

                SettingsCategory(
                    title = stringResource(R.string.general_settings),
                    items = preferencesGroup.map { it.item },
                )

                Spacer(Modifier.height(MochiListDefaults.SectionSpacing))

                SettingsCategory(
                    items = dataGroup.map { it.item },
                )

                Spacer(Modifier.height(MochiListDefaults.SectionSpacing))

                SettingsCategory(
                    items = supportGroup.map { it.item },
                )

                Spacer(Modifier.height(MochiListDefaults.SectionSpacing))

                SettingsCategory(
                    title = stringResource(R.string.community),
                    items = communityGroup.map { it.item },
                )

                Spacer(Modifier.height(MochiListDefaults.SectionSpacing))

                UpdateCard()

                VersionCard(uriHandler)
            }

            Spacer(Modifier.height(32.dp))
        }

        // Native Mochi compact title bar with scroll-edge fade/blur and pill back button
        MochiScreenTitleBar(
            title = stringResource(R.string.settings),
            onBack = { navController.navigateUp() },
            titleProgress = { 1f },
            backgroundProgress = barProgress,
            modifier = Modifier.align(Alignment.TopCenter),
        )
    }

    MochiDialog(
        visible = showTranslateDialog,
        onDismissRequest = { showTranslateDialog = false },
        title = stringResource(R.string.Redirección),
        message = stringResource(R.string.poeditor_redirect),
        actions = persistentListOf(
            MochiDialogAction(stringResource(R.string.cancel), MochiDialogActionRole.Cancel) {
                showTranslateDialog = false
            },
            MochiDialogAction("OK", MochiDialogActionRole.Default) {
                showTranslateDialog = false
                uriHandler.openUri("https://poeditor.com/join/project/208BwCVazA")
            },
        ),
    )

    if (showChangelogSheet) {
        ModalBottomSheet(
            onDismissRequest = { showChangelogSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            shape = G2RoundedShape(28.dp),
            containerColor = MochiDefaults.sheetBackground(),
            contentColor = MochiTheme.colorScheme.onSurface,
            dragHandle = {
                Surface(
                    modifier = Modifier
                        .padding(vertical = 12.dp)
                        .width(36.dp)
                        .height(4.dp),
                    shape = RoundedCornerShape(2.dp),
                    color = MochiTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                ) {}
            }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                ChangelogScreen()
                Spacer(Modifier.height(32.dp))
            }
        }
    }
}

@Composable
private fun MochiProfileRowCard(
    isLoggedIn: Boolean,
    accountName: String,
    accountEmail: String,
    currentSelection: AvatarSelection,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    val appName = stringResource(R.string.app_name)
    val accountSubtitle = if (isLoggedIn) {
        accountEmail.takeIf { it.isNotBlank() } ?: stringResource(R.string.account)
    } else {
        "${stringResource(R.string.login)} · v${BuildConfig.VERSION_NAME}"
    }
    val displayTitle = if (isLoggedIn) {
        accountName.replace("@", "").takeIf { it.isNotBlank() } ?: appName
    } else {
        appName
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = MochiDefaults.PageHorizontalPadding)
            .testTag("settings_profile_hero"),
    ) {
        MochiListCard(showDividers = false) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = mochiPressIndication(),
                        onClick = onClick,
                    )
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (isLoggedIn) {
                    var imageLoadError by remember { mutableStateOf(false) }
                    var isImageLoading by remember { mutableStateOf(false) }

                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(MochiDefaults.fill()),
                        contentAlignment = Alignment.Center,
                    ) {
                        when {
                            currentSelection is AvatarSelection.Custom && !imageLoadError -> {
                                AsyncImage(
                                    model = ImageRequest.Builder(context)
                                        .data(currentSelection.uri.toUri())
                                        .crossfade(true)
                                        .listener(
                                            onStart = { isImageLoading = true },
                                            onSuccess = { _, _ ->
                                                isImageLoading = false
                                                imageLoadError = false
                                            },
                                            onError = { _, _ ->
                                                isImageLoading = false
                                                imageLoadError = true
                                            }
                                        )
                                        .build(),
                                    contentDescription = displayTitle,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape),
                                    contentScale = ContentScale.Crop,
                                )
                                if (isImageLoading) {
                                    MochiProgressRing(
                                        progress = null,
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp,
                                        color = MochiTheme.colorScheme.primary,
                                    )
                                }
                            }

                            currentSelection is AvatarSelection.DiceBear && !imageLoadError -> {
                                AsyncImage(
                                    model = ImageRequest.Builder(context)
                                        .data(currentSelection.url)
                                        .crossfade(true)
                                        .listener(
                                            onStart = { isImageLoading = true },
                                            onSuccess = { _, _ ->
                                                isImageLoading = false
                                                imageLoadError = false
                                            },
                                            onError = { _, _ ->
                                                isImageLoading = false
                                                imageLoadError = true
                                            }
                                        )
                                        .build(),
                                    contentDescription = displayTitle,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape),
                                    contentScale = ContentScale.Crop,
                                )
                                if (isImageLoading) {
                                    MochiProgressRing(
                                        progress = null,
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp,
                                        color = MochiTheme.colorScheme.primary,
                                    )
                                }
                            }

                            else -> {
                                val initials = remember(accountName) {
                                    val cleanName = accountName.replace("@", "").trim()
                                    when {
                                        cleanName.isEmpty() -> "?"
                                        cleanName.contains(" ") -> {
                                            val parts = cleanName.split(" ")
                                            "${parts.first().firstOrNull()?.uppercase() ?: ""}${
                                                parts.last().firstOrNull()?.uppercase() ?: ""
                                            }"
                                        }
                                        else -> cleanName.take(2).uppercase()
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.linearGradient(
                                                colors = listOf(
                                                    MochiTileColors.Blue,
                                                    MochiTileColors.Indigo,
                                                ),
                                                start = Offset(0f, 0f),
                                                end = Offset(100f, 100f),
                                            )
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = initials,
                                        color = Color.White,
                                        style = MochiTheme.textStyles.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    )
                                }
                            }
                        }
                    }
                } else {
                    MochiListIconTile(
                        containerColor = MochiTheme.colorScheme.primary,
                        contentColor = Color.White,
                        size = 54.dp,
                        cornerRadius = 14.dp,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.opentune_monochrome),
                            contentDescription = appName,
                            tint = Color.White,
                            modifier = Modifier.size(30.dp),
                        )
                    }
                }

                Spacer(Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    AnimatedContent(
                        targetState = displayTitle,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "profile_name",
                    ) { name ->
                        Text(
                            text = name,
                            style = MochiTheme.textStyles.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = MochiTheme.colorScheme.onSurface,
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = accountSubtitle,
                        style = MochiTheme.textStyles.footnote,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MochiTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Spacer(Modifier.width(8.dp))
                MochiDisclosureChevron()
            }
        }
    }
}