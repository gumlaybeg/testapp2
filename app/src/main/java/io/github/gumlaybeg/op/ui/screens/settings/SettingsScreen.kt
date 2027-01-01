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
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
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
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import androidx.navigation.NavController
import coil.compose.AsyncImage
import coil.request.ImageRequest
import io.github.gumlaybeg.op.BuildConfig
import io.github.gumlaybeg.op.LocalPlayerAwareWindowInsets
import io.github.gumlaybeg.op.R
import io.github.gumlaybeg.op.constants.AccountNameKey
import io.github.gumlaybeg.op.constants.InnerTubeCookieKey
import io.github.gumlaybeg.op.innertube.utils.parseCookieString
import io.github.gumlaybeg.op.ui.component.AvatarPreferenceManager
import io.github.gumlaybeg.op.ui.component.AvatarSelection
import io.github.gumlaybeg.op.ui.component.ChangelogScreen
import io.github.gumlaybeg.op.ui.component.IconButton
import io.github.gumlaybeg.op.ui.component.SettingsCategory
import io.github.gumlaybeg.op.ui.component.SettingsCategoryItem
import io.github.gumlaybeg.op.ui.utils.backToMain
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
import ui.feice.mochi.basic.MochiSurface
import ui.feice.mochi.shape.G2RoundedShape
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

    Spacer(Modifier.height(16.dp))

    SettingsCategory(
        title = stringResource(R.string.app_info),
        items = listOf(
            SettingsCategoryItem(
                icon = painterResource(R.drawable.info),
                title = {
                    Column {
                        Text(
                            text = stringResource(R.string.Version),
                            style = MochiTheme.textStyles.body,
                            color = MochiTheme.colorScheme.onSurface
                        )
                        Text(
                            text = appVersion,
                            style = MochiTheme.textStyles.footnote,
                            color = MochiTheme.colorScheme.onSurfaceVariant,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                },
                trailingContent = {
                    Icon(
                        painter = painterResource(R.drawable.arrow_forward),
                        contentDescription = null,
                        tint = MochiTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                },
                onClick = { uriHandler.openUri("https://github.com/Arturo254/OpenTune/releases/latest") }
            )
        )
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
        Spacer(Modifier.height(16.dp))
        MochiSurface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("update_available_card"),
            shape = G2RoundedShape(28.dp),
            color = MochiTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
            contentColor = MochiTheme.colorScheme.onPrimaryContainer,
            onClick = { showDownloadDialog = true },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val newVersion = stringResource(R.string.NewVersion)
                val tapToUpdate = stringResource(R.string.tap_to_update)
                val warn = stringResource(R.string.warn)

                Text(
                    text = "$newVersion: $currentLatestVersion",
                    style = MochiTheme.textStyles.titleMedium.copy(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = MochiTheme.colorScheme.onPrimaryContainer,
                )

                Text(
                    text = warn,
                    style = MochiTheme.textStyles.footnote,
                    color = MochiTheme.colorScheme.error,
                )

                Text(
                    text = tapToUpdate,
                    style = MochiTheme.textStyles.subhead.copy(fontWeight = FontWeight.Medium),
                    color = MochiTheme.colorScheme.primary,
                )
            }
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
            shape = G2RoundedShape(28.dp),
            color = MochiTheme.colorScheme.surfaceContainerHigh,
            contentColor = MochiTheme.colorScheme.onSurface,
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = stringResource(id = R.string.update_version, latestVersion),
                    style = MochiTheme.textStyles.headlineSmall,
                    color = MochiTheme.colorScheme.onSurface,
                )

                Spacer(modifier = Modifier.height(16.dp))

                when (downloadStatus) {
                    DownloadStatus.NOT_STARTED -> {
                        Text(
                            text = stringResource(R.string.download_question),
                            style = MochiTheme.textStyles.body,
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
                            style = MochiTheme.textStyles.body,
                            color = MochiTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        LinearProgressIndicator(
                            progress = { downloadProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(G2RoundedShape(8.dp)),
                            color = MochiTheme.colorScheme.primary,
                            trackColor = MochiTheme.colorScheme.surfaceContainerHighest,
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
                            style = MochiTheme.textStyles.body,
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
                            style = MochiTheme.textStyles.body,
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

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    latestVersion: Long,
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
) {
    val uriHandler = LocalUriHandler.current
    var showTranslateDialog by remember { mutableStateOf(false) }
    var showChangelogSheet by remember { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .background(MochiTheme.colorScheme.background)
            .windowInsetsPadding(LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
            .verticalScroll(rememberScrollState())
    ) {
        Spacer(
            Modifier.windowInsetsPadding(
                LocalPlayerAwareWindowInsets.current.only(
                    WindowInsetsSides.Top
                )
            )
        )
        val context = LocalContext.current
        val avatarManager = remember { AvatarPreferenceManager(context) }
        val currentSelection by avatarManager.getAvatarSelection.collectAsState(initial = AvatarSelection.Default)
        val accountName by rememberPreference(AccountNameKey, "")
        val innerTubeCookie by rememberPreference(InnerTubeCookieKey, "")
        val isLoggedIn = remember(innerTubeCookie) {
            "SAPISID" in parseCookieString(innerTubeCookie)
        }

        // Mochi Hero Card
        MochiSurface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp)
                .testTag("settings_profile_hero"),
            shape = G2RoundedShape(28.dp),
            color = MochiTheme.colorScheme.surfaceContainer,
            contentColor = MochiTheme.colorScheme.onSurface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                MochiTheme.colorScheme.primaryContainer.copy(alpha = 0.28f),
                                MochiTheme.colorScheme.surfaceContainer.copy(alpha = 0f),
                            )
                        )
                    )
                    .padding(vertical = 26.dp, horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (isLoggedIn) {
                    var imageLoadError by remember { mutableStateOf(false) }
                    var isImageLoading by remember { mutableStateOf(false) }

                    Box(contentAlignment = Alignment.Center) {
                        Box(
                            modifier = Modifier
                                .size(92.dp)
                                .clip(CircleShape)
                                .background(MochiTheme.colorScheme.surfaceVariant)
                                .border(
                                    width = 3.dp,
                                    brush = Brush.linearGradient(
                                        colors = listOf(
                                            MochiTheme.colorScheme.primary.copy(alpha = 0.7f),
                                            MochiTheme.colorScheme.tertiary.copy(alpha = 0.45f)
                                        )
                                    ),
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            when {
                                currentSelection is AvatarSelection.Custom && !imageLoadError -> {
                                    AsyncImage(
                                        model = ImageRequest.Builder(LocalContext.current)
                                            .data((currentSelection as AvatarSelection.Custom).uri.toUri())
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
                                        contentDescription = accountName,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(CircleShape),
                                        contentScale = ContentScale.Crop
                                    )

                                    if (isImageLoading) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(MochiTheme.colorScheme.surface.copy(alpha = 0.85f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            MochiProgressRing(
                                                progress = null,
                                                modifier = Modifier.size(24.dp),
                                                strokeWidth = 2.5.dp,
                                                color = MochiTheme.colorScheme.primary,
                                            )
                                        }
                                    }
                                }

                                currentSelection is AvatarSelection.DiceBear && !imageLoadError -> {
                                    AsyncImage(
                                        model = ImageRequest.Builder(LocalContext.current)
                                            .data((currentSelection as AvatarSelection.DiceBear).url)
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
                                        contentDescription = accountName,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(CircleShape),
                                        contentScale = ContentScale.Crop
                                    )

                                    if (isImageLoading) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(MochiTheme.colorScheme.surface.copy(alpha = 0.85f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            MochiProgressRing(
                                                progress = null,
                                                modifier = Modifier.size(24.dp),
                                                strokeWidth = 2.5.dp,
                                                color = MochiTheme.colorScheme.primary,
                                            )
                                        }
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
                                                brush = Brush.linearGradient(
                                                    colors = listOf(
                                                        MochiTheme.colorScheme.primary,
                                                        MochiTheme.colorScheme.tertiary
                                                    ),
                                                    start = Offset(0f, 0f),
                                                    end = Offset(120f, 120f)
                                                )
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = initials,
                                            color = MochiTheme.colorScheme.onPrimary,
                                            style = MochiTheme.textStyles.headlineMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .offset(x = 31.dp, y = 31.dp)
                                .clip(CircleShape)
                                .background(MochiTheme.colorScheme.surfaceContainer)
                                .padding(3.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                                    .background(MochiTheme.colorScheme.primary)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    AnimatedContent(
                        targetState = accountName.replace("@", "").takeIf { it.isNotBlank() } ?: "",
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "username"
                    ) { name ->
                        Text(
                            text = name,
                            style = MochiTheme.textStyles.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = MochiTheme.colorScheme.onSurface
                        )
                    }
                } else {
                    val appName = stringResource(R.string.app_name)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(76.dp)
                                .clip(G2RoundedShape(24.dp))
                                .background(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            MochiTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                            MochiTheme.colorScheme.primary.copy(alpha = 0.14f)
                                        )
                                    )
                                )
                                .border(
                                    width = 1.dp,
                                    color = MochiTheme.colorScheme.primary.copy(alpha = 0.25f),
                                    shape = G2RoundedShape(24.dp)
                                )
                                .padding(18.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.opentune_monochrome),
                                contentDescription = appName,
                                modifier = Modifier.fillMaxSize(),
                                tint = MochiTheme.colorScheme.primary
                            )
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = appName,
                                style = MochiTheme.textStyles.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                color = MochiTheme.colorScheme.onSurface
                            )

                            Text(
                                text = "v${BuildConfig.VERSION_NAME}",
                                style = MochiTheme.textStyles.footnote,
                                fontFamily = FontFamily.Monospace,
                                color = MochiTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        SettingsCategory(
            title = stringResource(R.string.general_settings),
            items = listOf(
                SettingsCategoryItem(
                    icon = painterResource(R.drawable.palette),
                    title = { Text(stringResource(R.string.appearance)) },
                    onClick = { navController.navigate("settings/appearance") }
                ),
                SettingsCategoryItem(
                    icon = painterResource(R.drawable.person),
                    title = { Text(stringResource(R.string.account)) },
                    onClick = { navController.navigate("settings/account") }
                ),
                SettingsCategoryItem(
                    icon = painterResource(R.drawable.language),
                    title = { Text(stringResource(R.string.content)) },
                    onClick = { navController.navigate("settings/content") }
                ),
                SettingsCategoryItem(
                    icon = painterResource(R.drawable.play),
                    title = { Text(stringResource(R.string.player_and_audio)) },
                    onClick = { navController.navigate("settings/player") }
                ),
                SettingsCategoryItem(
                    icon = painterResource(R.drawable.storage),
                    title = { Text(stringResource(R.string.storage)) },
                    onClick = { navController.navigate("settings/storage") }
                ),
                SettingsCategoryItem(
                    icon = painterResource(R.drawable.security),
                    title = { Text(stringResource(R.string.privacy)) },
                    onClick = { navController.navigate("settings/privacy") }
                ),
                SettingsCategoryItem(
                    icon = painterResource(R.drawable.restore),
                    title = { Text(stringResource(R.string.backup_restore)) },
                    onClick = { navController.navigate("settings/backup_restore") }
                ),
                SettingsCategoryItem(
                    icon = painterResource(R.drawable.info),
                    title = { Text(stringResource(R.string.about)) },
                    onClick = { navController.navigate("settings/about") }
                ),
                SettingsCategoryItem(
                    icon = painterResource(R.drawable.info),
                    title = { Text(stringResource(R.string.debug_logs_title)) },
                    onClick = { navController.navigate("settings/debug_logs") }
                ),
                SettingsCategoryItem(
                    icon = painterResource(R.drawable.translate),
                    title = { Text(stringResource(R.string.Translate)) },
                    onClick = { showTranslateDialog = true }
                )
            )
        )

        Spacer(Modifier.height(14.dp))

        SettingsCategory(
            title = stringResource(R.string.community),
            items = listOf(
                SettingsCategoryItem(
                    icon = painterResource(R.drawable.schedule),
                    title = { Text(stringResource(R.string.Changelog)) },
                    onClick = { showChangelogSheet = true }
                ),
                SettingsCategoryItem(
                    icon = painterResource(R.drawable.paypal),
                    title = { Text(stringResource(R.string.Donate)) },
                    isHighlighted = true,
                    onClick = { uriHandler.openUri("https://www.paypal.com/paypalme/opentune") }
                ),
                SettingsCategoryItem(
                    icon = painterResource(R.drawable.telegram),
                    title = { Text(stringResource(R.string.Telegramchanel)) },
                    onClick = { uriHandler.openUri("https://t.me/opentune_updates") }
                )
            )
        )

        UpdateCard()

        VersionCard(uriHandler)

        Spacer(Modifier.height(24.dp))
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
            containerColor = MochiTheme.colorScheme.surfaceContainer,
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

    TopAppBar(
        title = {
            Text(
                text = stringResource(R.string.settings),
                style = MochiTheme.textStyles.navTitle,
            )
        },
        modifier = Modifier
            .clip(RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp)),
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MochiTheme.colorScheme.surface.copy(alpha = 0.94f),
            scrolledContainerColor = MochiTheme.colorScheme.surfaceContainer,
            titleContentColor = MochiTheme.colorScheme.onSurface,
        ),
        navigationIcon = {
            IconButton(
                onClick = navController::navigateUp,
                onLongClick = navController::backToMain,
            ) {
                Icon(
                    painterResource(R.drawable.arrow_back),
                    contentDescription = stringResource(R.string.back),
                )
            }
        },
        scrollBehavior = scrollBehavior
    )
}