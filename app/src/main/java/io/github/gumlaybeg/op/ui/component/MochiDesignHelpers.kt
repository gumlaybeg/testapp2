package io.github.gumlaybeg.op.ui.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.systemBars
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.gumlaybeg.op.LocalPlayerAwareWindowInsets
import ui.feice.mochi.list.MochiListCard
import ui.feice.mochi.list.MochiListDefaults
import ui.feice.mochi.list.MochiListIconTile
import ui.feice.mochi.list.MochiListSection
import ui.feice.mochi.list.MochiListSectionFooter
import ui.feice.mochi.list.MochiListSectionHeader
import ui.feice.mochi.navigation.MochiBackButton
import ui.feice.mochi.navigation.MochiTitleBar
import ui.feice.mochi.theme.MochiDefaults
import ui.feice.mochi.theme.MochiTheme

/** Tasteful solid tile colors matching Mochi Compose / iOS Settings iconography. */
object MochiTileColors {
    val Blue = Color(0xFF007AFF)
    val Indigo = Color(0xFF5856D6)
    val Purple = Color(0xFFAF52DE)
    val Pink = Color(0xFFFF2D55)
    val Red = Color(0xFFFF3B30)
    val Orange = Color(0xFFFF9500)
    val Amber = Color(0xFFF59E0B)
    val Green = Color(0xFF34C759)
    val Teal = Color(0xFF30B0C7)
    val Cyan = Color(0xFF32ADE6)
    val Slate = Color(0xFF8E8E93)
}

/**
 * Native Mochi compact navigation title bar for Settings sub-screens and secondary pages.
 * Renders Mochi's centered `navTitle`, scroll-edge background, and pill back button.
 */
@Composable
fun MochiScreenTitleBar(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    background: Color = MochiDefaults.groupedBackground(),
    titleProgress: () -> Float = { 1f },
    backgroundProgress: () -> Float = titleProgress,
    actions: (@Composable RowScope.() -> Unit)? = null,
) {
    MochiTitleBar(
        title = title,
        subtitle = subtitle,
        modifier = modifier,
        background = background,
        titleProgress = titleProgress,
        backgroundProgress = backgroundProgress,
        navigationIcon = {
            MochiBackButton(onClick = onBack)
        },
        actions = actions,
    )
}

/**
 * Extra bottom clearance needed inside Mochi title scaffolds when the app's bottom
 * bar or MiniPlayer is visible (subtracts system navigation bars, which Mochi
 * scaffolds already reserve internally).
 */
@Composable
fun rememberExtraBottomPadding(): Dp {
    val playerBottom = LocalPlayerAwareWindowInsets.current.asPaddingValues().calculateBottomPadding()
    val systemBottom = WindowInsets.systemBars.asPaddingValues().calculateBottomPadding()
    return (playerBottom - systemBottom).coerceAtLeast(0.dp)
}

/**
 * Native Mochi grouped card container with optional header and footer aligned to
 * [MochiListDefaults.RowPadding] (`16.dp`) and `26.dp` G2 continuous corners.
 */
@Composable
fun MochiGroupedCard(
    modifier: Modifier = Modifier,
    header: String? = null,
    footer: String? = null,
    showDividers: Boolean = true,
    content: @Composable () -> Unit,
) {
    if (showDividers) {
        MochiListSection(
            header = header,
            footer = footer,
            modifier = modifier,
            content = content,
        )
    } else {
        Column(modifier = modifier.fillMaxWidth()) {
            if (header != null) {
                MochiListSectionHeader(text = header)
            }
            MochiListCard(
                showDividers = false,
                content = content,
            )
            if (footer != null) {
                MochiListSectionFooter(text = footer)
            }
        }
    }
}

/** Solid rounded-square (`28.dp`, `6.25.dp` G2 corner) icon badge matching Mochi Settings rows. */
@Composable
fun MochiSettingsIconTile(
    painter: Painter,
    containerColor: Color,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
) {
    MochiListIconTile(
        containerColor = containerColor,
        contentColor = Color.White,
        size = MochiListDefaults.LeadingSize,
        cornerRadius = MochiListDefaults.LeadingCorner,
        modifier = modifier,
    ) {
        Icon(
            painter = painter,
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size(17.dp),
        )
    }
}

/** Subtle disclosure chevron drawn to match Mochi Compose's native `MochiListRow(chevron = true)`. */
@Composable
fun MochiDisclosureChevron(
    modifier: Modifier = Modifier,
    color: Color = MochiTheme.colorScheme.onSurfaceVariant.copy(alpha = if (MochiTheme.colorScheme.isDark) 0.52f else 0.42f),
) {
    Spacer(
        modifier
            .size(width = 8.dp, height = 14.dp)
            .drawWithCache {
                val stroke = Stroke(
                    width = 2.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                )
                val path = Path().apply {
                    moveTo(size.width * 0.2f, size.height * 0.14f)
                    lineTo(size.width * 0.8f, size.height * 0.5f)
                    lineTo(size.width * 0.2f, size.height * 0.86f)
                }
                onDrawBehind {
                    drawPath(path = path, color = color, style = stroke)
                }
            }
    )
}
