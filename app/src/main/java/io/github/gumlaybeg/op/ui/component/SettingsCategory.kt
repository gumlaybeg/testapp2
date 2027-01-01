package io.github.gumlaybeg.op.ui.component

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.unit.dp
import ui.feice.mochi.basic.MochiHorizontalDivider
import ui.feice.mochi.effect.glow.mochiPressIndication
import ui.feice.mochi.list.MochiListCard
import ui.feice.mochi.shape.G2RoundedShape
import ui.feice.mochi.theme.MochiTheme

@Composable
fun SettingsCategory(
    title: String? = null,
    items: List<SettingsCategoryItem>
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        title?.let {
            Text(
                text = it,
                style = MochiTheme.textStyles.footnote,
                color = MochiTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 12.dp, bottom = 8.dp, top = 8.dp)
            )
        }

        MochiListCard(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize()
        ) {
            Column {
                items.forEachIndexed { index, item ->
                    MochiSettingsItemRow(
                        item = item,
                        showDivider = index < items.size - 1
                    )
                }
            }
        }
    }
}

/** Individual settings item row styled with Mochi Compose continuous corners and glow feedback. */
@Composable
private fun MochiSettingsItemRow(
    item: SettingsCategoryItem,
    showDivider: Boolean
) {
    val rowShape = remember { G2RoundedShape(12.dp) }
    val iconShape = remember { G2RoundedShape(12.dp) }
    val interactionSource = remember { MutableInteractionSource() }

    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(rowShape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = mochiPressIndication(shape = rowShape),
                    enabled = item.onClick != null,
                    onClick = { item.onClick?.invoke() }
                )
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            item.icon?.let { icon ->
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(iconShape)
                        .background(
                            if (item.isHighlighted) {
                                MochiTheme.colorScheme.primaryContainer
                            } else {
                                MochiTheme.colorScheme.primary.copy(alpha = 0.12f)
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    val iconTint = if (item.isHighlighted) {
                        MochiTheme.colorScheme.onPrimaryContainer
                    } else {
                        MochiTheme.colorScheme.primary
                    }
                    if (item.showBadge) {
                        BadgedBox(
                            badge = {
                                Badge(
                                    containerColor = MochiTheme.colorScheme.error
                                )
                            }
                        ) {
                            Icon(
                                painter = icon,
                                contentDescription = null,
                                tint = iconTint,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    } else {
                        Icon(
                            painter = icon,
                            contentDescription = null,
                            tint = iconTint,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(14.dp))
            }

            Column(
                modifier = Modifier.weight(1f)
            ) {
                ProvideTextStyle(
                    MochiTheme.textStyles.body.copy(
                        color = MochiTheme.colorScheme.onSurface
                    )
                ) {
                    item.title()
                }

                item.description?.let { desc ->
                    Spacer(modifier = Modifier.height(2.dp))
                    ProvideTextStyle(
                        MochiTheme.textStyles.footnote.copy(
                            color = MochiTheme.colorScheme.onSurfaceVariant
                        )
                    ) {
                        desc()
                    }
                }
            }

            item.trailingContent?.let { trailing ->
                Spacer(modifier = Modifier.width(8.dp))
                trailing()
            }
        }

        if (showDivider) {
            MochiHorizontalDivider(
                modifier = Modifier.padding(
                    start = if (item.icon != null) 68.dp else 16.dp,
                    end = 16.dp
                ),
                thickness = 0.5.dp,
                color = MochiTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
            )
        }
    }
}

/** Data class for settings item */
data class SettingsCategoryItem(
    val icon: Painter? = null,
    val title: @Composable () -> Unit,
    val description: (@Composable () -> Unit)? = null,
    val trailingContent: (@Composable () -> Unit)? = null,
    val showBadge: Boolean = false,
    val isHighlighted: Boolean = false,
    val onClick: (() -> Unit)? = null
)
