package io.github.gumlaybeg.op.ui.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.unit.dp
import ui.feice.mochi.effect.glow.mochiPressIndication
import ui.feice.mochi.list.MochiListDefaults
import ui.feice.mochi.list.MochiListIconTile
import ui.feice.mochi.list.MochiListLeadingStyle
import ui.feice.mochi.list.MochiListRow
import ui.feice.mochi.list.MochiListSection
import ui.feice.mochi.theme.MochiTheme

/**
 * Native Mochi grouped settings section using [MochiListSection] and [MochiListRow]
 * so dividers, press highlights, chevrons, and G2 card geometry match Mochi Compose natively.
 */
@Composable
fun SettingsCategory(
    title: String? = null,
    items: List<SettingsCategoryItem>,
    modifier: Modifier = Modifier,
) {
    MochiListSection(
        header = title,
        modifier = modifier,
    ) {
        items.forEach { item ->
            val tileColor = item.iconContainerColor
                ?: if (item.isHighlighted) MochiTileColors.Pink else MochiTheme.colorScheme.primary
            val leadingIcon: (@Composable () -> Unit)? = item.icon?.let { icon ->
                {
                    if (item.showBadge) {
                        BadgedBox(
                            badge = { Badge(containerColor = MochiTheme.colorScheme.error) },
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
                }
            }

            if (item.titleText != null) {
                MochiListRow(
                    title = item.titleText,
                    subtitle = item.descriptionText,
                    value = item.valueText,
                    leading = leadingIcon,
                    leadingStyle = if (leadingIcon != null) MochiListLeadingStyle.Tile else MochiListLeadingStyle.Symbol,
                    trailing = item.trailingContent,
                    chevron = item.onClick != null && item.showChevron && item.trailingContent == null,
                    destructive = item.destructive,
                    onClick = item.onClick,
                )
            } else {
                val interactionSource = remember { MutableInteractionSource() }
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
                    if (leadingIcon != null) {
                        leadingIcon()
                        Spacer(modifier = Modifier.width(MochiListDefaults.LeadingGap))
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        ProvideTextStyle(
                            MochiTheme.textStyles.body.copy(color = MochiTheme.colorScheme.onSurface)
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
            }
        }
    }
}

/** Data class for a native Mochi settings item row. */
data class SettingsCategoryItem(
    val icon: Painter? = null,
    val title: @Composable () -> Unit = {},
    val titleText: String? = null,
    val description: (@Composable () -> Unit)? = null,
    val descriptionText: String? = null,
    val valueText: String? = null,
    val trailingContent: (@Composable () -> Unit)? = null,
    val showBadge: Boolean = false,
    val isHighlighted: Boolean = false,
    val destructive: Boolean = false,
    val iconContainerColor: Color? = null,
    val showChevron: Boolean = true,
    val onClick: (() -> Unit)? = null,
)
