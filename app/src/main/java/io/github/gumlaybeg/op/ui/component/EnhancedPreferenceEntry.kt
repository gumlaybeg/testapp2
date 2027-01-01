package io.github.gumlaybeg.op.ui.component

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.gumlaybeg.op.R
import kotlinx.collections.immutable.persistentListOf
import ui.feice.mochi.basic.MochiDialog
import ui.feice.mochi.basic.MochiDialogAction
import ui.feice.mochi.basic.MochiDialogActionRole
import ui.feice.mochi.basic.MochiHorizontalDivider
import ui.feice.mochi.basic.MochiRadioButton
import ui.feice.mochi.effect.glow.mochiPressIndication
import ui.feice.mochi.shape.G2RoundedShape
import ui.feice.mochi.theme.MochiTheme

/** Enhanced preference entry styled with Mochi Compose continuous corners and glow indication. */
@Composable
fun EnhancedPreferenceEntry(
    title: String,
    icon: Int,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    iconTint: Color = MochiTheme.colorScheme.primary,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val rowShape = remember { G2RoundedShape(14.dp) }
    val iconShape = remember { G2RoundedShape(12.dp) }
    val interactionSource = remember { MutableInteractionSource() }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(rowShape)
            .clickable(
                interactionSource = interactionSource,
                indication = mochiPressIndication(shape = rowShape),
                enabled = enabled,
                onClick = onClick,
            )
            .alpha(if (enabled) 1f else 0.45f)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(iconShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            iconTint.copy(alpha = 0.2f),
                            iconTint.copy(alpha = 0.08f)
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(22.dp)
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 14.dp)
        ) {
            Text(
                text = title,
                style = MochiTheme.textStyles.body,
                color = MochiTheme.colorScheme.onSurface
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MochiTheme.textStyles.footnote,
                    color = MochiTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Icon(
            painter = painterResource(R.drawable.chevron_right),
            contentDescription = null,
            tint = MochiTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** Enhanced list preference using MochiDialog and MochiRadioButton. */
@Composable
fun <T> EnhancedListPreference(
    title: String,
    icon: Int,
    values: List<T>,
    selectedValue: T,
    valueText: @Composable (T) -> String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onValueSelected: (T) -> Unit,
) {
    var showDialog by remember { mutableStateOf(false) }

    EnhancedPreferenceEntry(
        title = title,
        subtitle = subtitle ?: valueText(selectedValue),
        icon = icon,
        modifier = modifier,
        onClick = { showDialog = true },
    )

    val closeLabel = stringResource(R.string.close)
    MochiDialog(
        visible = showDialog,
        onDismissRequest = { showDialog = false },
        title = title,
        actions = persistentListOf(
            MochiDialogAction(closeLabel, MochiDialogActionRole.Cancel) {
                showDialog = false
            }
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize()
        ) {
            values.forEachIndexed { index, value ->
                val isSelected = value == selectedValue
                val itemShape = remember { G2RoundedShape(12.dp) }
                val interactionSource = remember { MutableInteractionSource() }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(itemShape)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = mochiPressIndication(shape = itemShape),
                        ) {
                            onValueSelected(value)
                            showDialog = false
                        }
                        .padding(vertical = 10.dp, horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MochiRadioButton(
                        selected = isSelected,
                        onClick = {
                            onValueSelected(value)
                            showDialog = false
                        }
                    )
                    Text(
                        text = valueText(value),
                        style = MochiTheme.textStyles.body,
                        color = if (isSelected) {
                            MochiTheme.colorScheme.primary
                        } else {
                            MochiTheme.colorScheme.onSurface
                        }
                    )
                }
                if (index < values.lastIndex) {
                    MochiHorizontalDivider(
                        modifier = Modifier.padding(horizontal = 8.dp),
                        thickness = 0.5.dp,
                        color = MochiTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                    )
                }
            }
        }
    }
}

/** Enhanced Icon Button with Mochi press glow indication and 48dp touch target. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AnimatedIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onLongClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    Surface(
        shape = CircleShape,
        color = Color.Transparent,
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .then(
                if (onLongClick != null) {
                    Modifier.combinedClickable(
                        interactionSource = interactionSource,
                        indication = mochiPressIndication(shape = CircleShape),
                        onClick = onClick,
                        onLongClick = onLongClick,
                        enabled = enabled
                    )
                } else {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = mochiPressIndication(shape = CircleShape),
                        onClick = onClick,
                        enabled = enabled
                    )
                }
            )
    ) {
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            content()
        }
    }
}
