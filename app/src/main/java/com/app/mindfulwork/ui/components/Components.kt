package com.app.mindfulwork.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.mindfulwork.ui.theme.GeistSans
import com.app.mindfulwork.ui.theme.LocalGeistColors
import kotlin.math.roundToInt

@Composable
fun ScreenHeader(
    title: String,
    onBack: () -> Unit
) {
    val colors = LocalGeistColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 8.dp)
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() },
                onClick = onBack
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
            contentDescription = "Back",
            tint = colors.textPrimary,
            modifier = Modifier.size(28.dp)
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = title,
            color = colors.textPrimary,
            fontFamily = GeistSans,
            fontWeight = FontWeight.SemiBold,
            fontSize = 22.sp,
            letterSpacing = (-0.4).sp,
            lineHeight = 28.sp,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun SectionLabel(text: String) {
    val colors = LocalGeistColors.current
    Text(
        text = text.uppercase(),
        color = colors.textMuted,
        fontFamily = GeistSans,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        letterSpacing = 1.4.sp,
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
    )
}

@Composable
fun GeistToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = LocalGeistColors.current
    val offset by animateDpAsState(if (checked) 20.dp else 2.dp, label = "toggle")
    Box(
        modifier = Modifier
            .size(width = 46.dp, height = 28.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (checked) colors.textPrimary else colors.toggleOff)
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() }
            ) { onCheckedChange(!checked) }
    ) {
        Box(
            modifier = Modifier
                .padding(2.dp)
                .offset(x = offset)
                .size(24.dp)
                .clip(CircleShape)
                .background(colors.background)
        )
    }
}

@Composable
fun SettingsRow(
    title: String,
    subtitle: String,
    onClick: (() -> Unit)? = null,
    trailing: @Composable (() -> Unit)? = null
) {
    val colors = LocalGeistColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = onClick != null, onClick = { onClick?.invoke() })
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = colors.textPrimary,
                fontFamily = GeistSans,
                fontWeight = FontWeight.Medium,
                fontSize = 16.sp,
                lineHeight = 22.sp
            )
            if (subtitle.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = colors.textMuted,
                    fontFamily = GeistSans,
                    fontWeight = FontWeight.Normal,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
            }
        }
        trailing?.invoke()
    }
}

@Composable
fun Hairline(modifier: Modifier = Modifier) {
    val colors = LocalGeistColors.current
    Box(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .height(1.dp)
            .background(colors.border)
    )
}

@Composable
fun SearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String
) {
    val colors = LocalGeistColors.current
    androidx.compose.foundation.text.BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = androidx.compose.ui.text.TextStyle(
            color = colors.textPrimary,
            fontFamily = GeistSans,
            fontSize = 16.sp
        ),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 8.dp)
            .border(1.dp, colors.border, RoundedCornerShape(12.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        decorationBox = { inner ->
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    color = colors.textMuted,
                    fontFamily = GeistSans,
                    fontSize = 16.sp
                )
            }
            inner()
        }
    )
}

@Composable
fun GeistSlider(
    title: String,
    subtitle: String,
    value: Int,
    onValueChange: (Int) -> Unit
) {
    val colors = LocalGeistColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = colors.textPrimary,
                    fontFamily = GeistSans,
                    fontWeight = FontWeight.Medium,
                    fontSize = 16.sp
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = colors.textMuted,
                    fontFamily = GeistSans,
                    fontWeight = FontWeight.Normal,
                    fontSize = 13.sp
                )
            }
            Text(
                text = "$value%",
                color = colors.textPrimary,
                fontFamily = GeistSans,
                fontWeight = FontWeight.Medium,
                fontSize = 16.sp
            )
        }
        Slider(
            value = value / 100f,
            onValueChange = { onValueChange((it * 100f).roundToInt().coerceIn(0, 100)) },
            colors = SliderDefaults.colors(
                thumbColor = colors.textPrimary,
                activeTrackColor = colors.textPrimary,
                inactiveTrackColor = colors.border,
                activeTickColor = colors.textPrimary,
                inactiveTickColor = colors.border
            )
        )
    }
}

enum class LauncherTab { Home, Stats, Settings }

@Composable
fun LauncherDock(
    selected: LauncherTab,
    onSelect: (LauncherTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.Bottom
    ) {
        DockItem(
            label = "Home",
            selected = selected == LauncherTab.Home,
            outlined = Icons.Outlined.Home,
            filled = Icons.Filled.Home,
            onClick = { onSelect(LauncherTab.Home) }
        )
        Spacer(Modifier.width(16.dp))
        DockItem(
            label = "Stats",
            selected = selected == LauncherTab.Stats,
            outlined = Icons.Outlined.BarChart,
            filled = Icons.Filled.BarChart,
            onClick = { onSelect(LauncherTab.Stats) }
        )
        Spacer(Modifier.width(16.dp))
        DockItem(
            label = "Settings",
            selected = selected == LauncherTab.Settings,
            outlined = Icons.Outlined.Settings,
            filled = Icons.Filled.Settings,
            onClick = { onSelect(LauncherTab.Settings) }
        )
    }
}

@Composable
private fun DockItem(
    label: String,
    selected: Boolean,
    outlined: ImageVector,
    filled: ImageVector,
    onClick: () -> Unit
) {
    val colors = LocalGeistColors.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable(
            indication = null,
            interactionSource = remember { MutableInteractionSource() },
            onClick = onClick
        )
    ) {
        Icon(
            imageVector = if (selected) filled else outlined,
            contentDescription = label,
            tint = colors.textPrimary,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.height(5.dp))
        Box(
            Modifier
                .width(18.dp)
                .height(1.5.dp)
                .then(
                    if (selected) Modifier.background(colors.textPrimary) else Modifier
                )
        )
    }
}
