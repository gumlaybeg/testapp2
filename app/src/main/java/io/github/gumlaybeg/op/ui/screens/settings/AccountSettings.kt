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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import io.github.gumlaybeg.op.App.Companion.forgetAccount
import io.github.gumlaybeg.op.LocalPlayerAwareWindowInsets
import io.github.gumlaybeg.op.R
import io.github.gumlaybeg.op.constants.AccountChannelHandleKey
import io.github.gumlaybeg.op.constants.AccountEmailKey
import io.github.gumlaybeg.op.constants.AccountNameKey
import io.github.gumlaybeg.op.constants.DataSyncIdKey
import io.github.gumlaybeg.op.constants.InnerTubeCookieKey
import io.github.gumlaybeg.op.constants.UseLoginForBrowse
import io.github.gumlaybeg.op.constants.VisitorDataKey
import io.github.gumlaybeg.op.constants.YtmSyncKey
import io.github.gumlaybeg.op.innertube.YouTube
import io.github.gumlaybeg.op.innertube.utils.parseCookieString
import io.github.gumlaybeg.op.ui.component.InfoLabel
import io.github.gumlaybeg.op.ui.component.MochiGroupedCard
import io.github.gumlaybeg.op.ui.component.MochiScreenTitleBar
import io.github.gumlaybeg.op.ui.component.PreferenceEntry
import io.github.gumlaybeg.op.ui.component.SwitchPreference
import io.github.gumlaybeg.op.ui.component.TextFieldDialog
import io.github.gumlaybeg.op.utils.rememberPreference
import ui.feice.mochi.basic.MochiButton
import ui.feice.mochi.basic.MochiButtonStyle
import ui.feice.mochi.basic.MochiHorizontalDivider
import ui.feice.mochi.list.MochiListDefaults
import ui.feice.mochi.navigation.MochiTitleBarDefaults
import ui.feice.mochi.theme.MochiDefaults
import ui.feice.mochi.theme.MochiTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountSettings(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()

    val (accountName, onAccountNameChange) = rememberPreference(AccountNameKey, "")
    val (accountEmail, onAccountEmailChange) = rememberPreference(AccountEmailKey, "")
    val (accountChannelHandle, onAccountChannelHandleChange) = rememberPreference(
        AccountChannelHandleKey,
        ""
    )
    val (innerTubeCookie, onInnerTubeCookieChange) = rememberPreference(InnerTubeCookieKey, "")
    val (visitorData, onVisitorDataChange) = rememberPreference(VisitorDataKey, "")
    val (dataSyncId, onDataSyncIdChange) = rememberPreference(DataSyncIdKey, "")

    val isLoggedIn = remember(innerTubeCookie) {
        innerTubeCookie.isNotEmpty() && "SAPISID" in parseCookieString(innerTubeCookie)
    }

    val getAccountDisplayName =
        remember(accountName, accountEmail, accountChannelHandle, isLoggedIn) {
            when {
                !isLoggedIn -> ""
                accountName.isNotBlank() -> accountName
                accountEmail.isNotBlank() -> accountEmail.substringBefore("@")
                accountChannelHandle.isNotBlank() -> accountChannelHandle
                else -> "Usuario sin nombre"
            }
        }

    val getAccountDescription = remember(accountEmail, accountChannelHandle, isLoggedIn) {
        when {
            !isLoggedIn -> null
            accountEmail.isNotBlank() -> accountEmail
            accountChannelHandle.isNotBlank() -> accountChannelHandle
            else -> null
        }
    }

    val (useLoginForBrowse, onUseLoginForBrowseChange) = rememberPreference(UseLoginForBrowse, true)
    val (ytmSync, onYtmSyncChange) = rememberPreference(YtmSyncKey, defaultValue = true)

    var showToken by remember { mutableStateOf(false) }
    var showTokenEditor by remember { mutableStateOf(false) }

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

            MochiGroupedCard(header = stringResource(R.string.google), showDividers = false) {
                Column {
                    PreferenceEntry(
                        title = {
                            Text(
                                if (isLoggedIn) {
                                    getAccountDisplayName.takeIf { it.isNotBlank() }
                                        ?: stringResource(R.string.login)
                                } else {
                                    stringResource(R.string.login)
                                }
                            )
                        },
                        description = if (isLoggedIn) getAccountDescription else null,
                        icon = { Icon(painterResource(R.drawable.login), null) },
                        trailingContent = if (isLoggedIn) {
                            {
                                MochiButton(
                                    onClick = {
                                        onInnerTubeCookieChange("")
                                        onAccountNameChange("")
                                        onAccountEmailChange("")
                                        onAccountChannelHandleChange("")
                                        onVisitorDataChange("")
                                        onDataSyncIdChange("")
                                        forgetAccount(context)
                                    },
                                    style = MochiButtonStyle.Tonal,
                                ) {
                                    Text(stringResource(R.string.logout))
                                }
                            }
                        } else null,
                        onClick = { if (!isLoggedIn) navController.navigate("login") },
                    )

                    MochiHorizontalDivider(
                        modifier = Modifier.padding(start = dividerStart),
                        thickness = 0.5.dp,
                        color = dividerColor,
                    )

                    PreferenceEntry(
                        title = {
                            if (!isLoggedIn) {
                                Text(stringResource(R.string.advanced_login))
                            } else if (showToken) {
                                Text(stringResource(R.string.token_shown))
                            } else {
                                Text(stringResource(R.string.token_hidden))
                            }
                        },
                        icon = { Icon(painterResource(R.drawable.token), null) },
                        onClick = {
                            if (!isLoggedIn) {
                                showTokenEditor = true
                            } else if (!showToken) {
                                showToken = true
                            } else {
                                showTokenEditor = true
                            }
                        },
                    )

                    if (isLoggedIn) {
                        MochiHorizontalDivider(
                            modifier = Modifier.padding(start = dividerStart),
                            thickness = 0.5.dp,
                            color = dividerColor,
                        )
                        SwitchPreference(
                            title = { Text(stringResource(R.string.use_login_for_browse)) },
                            description = stringResource(R.string.use_login_for_browse_desc),
                            icon = { Icon(painterResource(R.drawable.person), null) },
                            checked = useLoginForBrowse,
                            onCheckedChange = {
                                YouTube.useLoginForBrowse = it
                                onUseLoginForBrowseChange(it)
                            },
                        )

                        MochiHorizontalDivider(
                            modifier = Modifier.padding(start = dividerStart),
                            thickness = 0.5.dp,
                            color = dividerColor,
                        )
                        SwitchPreference(
                            title = { Text(stringResource(R.string.ytm_sync)) },
                            icon = { Icon(painterResource(R.drawable.cached), null) },
                            checked = ytmSync,
                            onCheckedChange = onYtmSyncChange,
                            isEnabled = isLoggedIn,
                        )
                    }
                }
            }

            Spacer(Modifier.height(MochiListDefaults.SectionSpacing))

            MochiGroupedCard(header = stringResource(R.string.discord), showDividers = false) {
                PreferenceEntry(
                    title = { Text(stringResource(R.string.discord_integration)) },
                    icon = { Icon(painterResource(R.drawable.discord), null) },
                    onClick = { navController.navigate("settings/discord") },
                )
            }

            Spacer(Modifier.height(32.dp))
        }

        MochiScreenTitleBar(
            title = stringResource(R.string.account),
            onBack = { navController.navigateUp() },
            backgroundProgress = barProgress,
            modifier = Modifier.align(Alignment.TopCenter),
        )
    }

    if (showTokenEditor) {
        val text =
            "***INNERTUBE COOKIE*** =${innerTubeCookie}\n\n***VISITOR DATA*** =${visitorData}\n\n***DATASYNC ID*** =${dataSyncId}\n\n***ACCOUNT NAME*** =${accountName}\n\n***ACCOUNT EMAIL*** =${accountEmail}\n\n***ACCOUNT CHANNEL HANDLE*** =${accountChannelHandle}"
        TextFieldDialog(
            modifier = Modifier,
            initialTextFieldValue = TextFieldValue(text),
            onDone = { data ->
                data.split("\n").forEach {
                    when {
                        it.startsWith("***INNERTUBE COOKIE*** =") -> {
                            onInnerTubeCookieChange(it.substringAfter("***INNERTUBE COOKIE*** =").trim())
                        }
                        it.startsWith("***VISITOR DATA*** =") -> {
                            onVisitorDataChange(it.substringAfter("***VISITOR DATA*** =").trim())
                        }
                        it.startsWith("***DATASYNC ID*** =") -> {
                            onDataSyncIdChange(it.substringAfter("***DATASYNC ID*** =").trim())
                        }
                        it.startsWith("***ACCOUNT NAME*** =") -> {
                            onAccountNameChange(it.substringAfter("***ACCOUNT NAME*** =").trim())
                        }
                        it.startsWith("***ACCOUNT EMAIL*** =") -> {
                            onAccountEmailChange(it.substringAfter("***ACCOUNT EMAIL*** =").trim())
                        }
                        it.startsWith("***ACCOUNT CHANNEL HANDLE*** =") -> {
                            onAccountChannelHandleChange(it.substringAfter("***ACCOUNT CHANNEL HANDLE*** =").trim())
                        }
                    }
                }
            },
            onDismiss = { showTokenEditor = false },
            singleLine = false,
            maxLines = 20,
            isInputValid = { input ->
                input.isNotEmpty() &&
                    try {
                        val cookieLine = input.lines()
                            .find { it.startsWith("***INNERTUBE COOKIE*** =") }
                        if (cookieLine != null) {
                            val cookie = cookieLine.substringAfter("***INNERTUBE COOKIE*** =").trim()
                            cookie.isEmpty() || "SAPISID" in parseCookieString(cookie)
                        } else {
                            false
                        }
                    } catch (e: Exception) {
                        false
                    }
            },
            extraContent = {
                InfoLabel(text = stringResource(R.string.token_adv_login_description))
            },
        )
    }
}