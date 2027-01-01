package io.github.gumlaybeg.op.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.unit.dp
import ui.feice.mochi.basic.MochiHorizontalDivider
import ui.feice.mochi.effect.glow.mochiPressIndication
import ui.feice.mochi.list.MochiListCard
import ui.feice.mochi.list.MochiListDefaults
import ui.feice.mochi.list.MochiListIconTile
import ui.feice.mochi.list.MochiListSectionHeader
import ui.feice.mochi.theme.MochiDefaults
import ui.feice.mochi.theme.MochiTheme

/**
 * Native Mochi grouped settings section with muted `navTitle` header,
 * `26.dp` G2 continuous-corner card, `28.dp` solid colored icon tiles,
 * `0.5.dp` inset hairlines, and subtle disclosure chevrons.
 */
@Composable
fun SettingsCategory(
    title: String? = null,
    items: List<SettingsCategoryItem>,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = MochiDefaults.PageHorizontalPadding),
    ) {
        title?.let {
            MochiListSectionHeader(text = it)
        }

        MochiListCard(
            showDividers = false,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                items.forEachIndexed { index, item ->
                    MochiSettingsItemRow(
                        item = item,
                        showDivider = index < items.size - 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun MochiSettingsItemRow(
    item: SettingsCategoryItem,
    showDivider: Boolean,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val hasLeading = item.icon != null
    val dividerStart = if (hasLeading) {
        MochiListDefaults.RowPadding + MochiListDefaults.LeadingSize + MochiListDefaults.LeadingGap
    } else {
        MochiListDefaults.TextRowPadding
    }
    val tileColor = item.iconContainerColor
        ?: if (item.isHighlighted) MochiTileColors.Pink else MochiTheme.colorScheme.primary

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = MochiListDefaults.RowMinHeight)
                .clickable(
                    interactionSource = interactionSource,
                    indication = mochiPressIndication(),
                    enabled = item.onClick != null,
                    onClick = { item.onClick?.invoke() },
                )
                .padding(
                    horizontal = MochiListDefaults.RowPadding,
                    vertical = 12.dp,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            item.icon?.let { icon ->
                if (item.showBadge) {
                    BadgedBox(
                        badge = {
                            Badge(containerColor = MochiTheme.colorScheme.error)
                        },
                    ) {
                        MochiListIconTile(
                            containerColor = tileColor,
                            contentColor = Color.White,
                            size = MochiListDefaults.LeadingSize,
                            cornerRadius = MochiListDefaults.LeadingCorner,
                        ) {
                            Icon(
                                painter = icon,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(17.dp),
                            )
                        }
                    }
                } else {
                    MochiListIconTile(
                        containerColor = tileColor,
                        contentColor = Color.White,
                        size = MochiListDefaults.LeadingSize,
                        cornerRadius = MochiListDefaults.LeadingCorner,
                    ) {
                        Icon(
                            painter = icon,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.width(MochiListDefaults.LeadingGap))
            }

            Column(modifier = Modifier.weight(1f)) {
                ProvideTextStyle(
                    MochiTheme.textStyles.body.copy(
                        color = if (item.isHighlighted) {
                            MochiTheme.colorScheme.onSurface
                        } else {
                            MochiTheme.colorScheme.onSurface
                        }
                    )
                ) {
                    item.title()
                }

                item.description?.let { desc ->
                    Spacer(modifier = Modifier.height(2.dp))
                    ProvideTextStyle(
                        MochiTheme.textStyles.footnote.copy(
                            color = MochiTheme.colorScheme.onSurfaceVariant,
                        )
                    ) {
                        desc()
                    }
                }
            }

            item.trailingContent?.let { trailing ->
                Spacer(modifier = Modifier.width(8.dp))
                trailing()
            } ?: if (item.onClick != null && item.showChevron) {
                Spacer(modifier = Modifier.width(8.dp))
                MochiDisclosureChevron()
            } else Unit
        }

        if (showDivider) {
            MochiHorizontalDivider(
                modifier = Modifier.padding(start = dividerStart),
                thickness = 0.5.dp,
                color = MochiTheme.colorScheme.outlineVariant.copy(
                    alpha = if (MochiTheme.colorScheme.isDark) 0.32f else 0.5f,
                ),
            )
        }
    }
}

/** Data class for a native Mochi settings item row. */
data class SettingsCategoryItem(
    val icon: Painter? = null,
    val title: @Composable () -> Unit,
    val description: (@Composable () -> Unit)? = null,
    val trailingContent: (@Composable () -> Unit)? = null,
    val showBadge: Boolean = false,
    val isHighlighted: Boolean = false,
    val iconContainerColor: Color? = null,
    val showChevron: Boolean = true,
    val onClick: (() -> Unit)? = null,
)
