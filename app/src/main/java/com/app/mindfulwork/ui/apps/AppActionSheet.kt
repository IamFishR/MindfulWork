package com.app.mindfulwork.ui.apps

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Launch
import androidx.compose.material.icons.outlined.AddHome
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.mindfulwork.data.InstalledApp
import com.app.mindfulwork.ui.components.FrostedLayer
import com.app.mindfulwork.ui.theme.GeistSans
import com.app.mindfulwork.ui.theme.LocalGeistColors

@Composable
fun AppActionSheet(
    app: InstalledApp,
    onHome: Boolean,
    pinned: Boolean,
    canUninstall: Boolean,
    onOpen: () -> Unit,
    onToggleHome: () -> Unit,
    onTogglePin: () -> Unit,
    onAppInfo: () -> Unit,
    onUninstall: () -> Unit,
    onDismiss: () -> Unit,
    frost: ImageBitmap? = null,
    onSetLimit: (() -> Unit)? = null,
    onHide: (() -> Unit)? = null,
    onViewUsage: (() -> Unit)? = null
) {
    val colors = LocalGeistColors.current
    val sheetShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    val sheet: @Composable BoxScope.() -> Unit = {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() },
                    onClick = onDismiss
                )
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .clip(sheetShape)
                .background(colors.background.copy(alpha = 0.18f))
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() },
                    onClick = {}
                )
                .navigationBarsPadding()
                .padding(bottom = 16.dp)
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(top = 10.dp, bottom = 8.dp)
                    .width(36.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(colors.textMuted.copy(alpha = 0.45f))
            )
            Text(
                text = app.label,
                color = colors.textPrimary,
                fontFamily = GeistSans,
                fontWeight = FontWeight.SemiBold,
                fontSize = 18.sp,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
            )
            SheetRow("Open", Icons.AutoMirrored.Outlined.Launch, colors.textPrimary, onOpen)
            if (onSetLimit != null) {
                SheetRow("Set limit", Icons.Outlined.Timer, colors.textPrimary, onSetLimit)
            }
            if (onHide != null && onHome) {
                SheetRow("Hide", Icons.Outlined.VisibilityOff, colors.textPrimary, onHide)
            } else {
                SheetRow(
                    if (onHome) "Remove from Home" else "Add to Home",
                    if (onHome) Icons.Outlined.Home else Icons.Outlined.AddHome,
                    colors.textPrimary,
                    onToggleHome
                )
            }
            if (onViewUsage != null) {
                SheetRow("View usage", Icons.Outlined.BarChart, colors.textPrimary, onViewUsage)
            }
            SheetRow(
                if (pinned) "Unpin" else "Pin to top",
                if (pinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                colors.textPrimary,
                onTogglePin
            )
            SheetRow("App info", Icons.Outlined.Info, colors.textPrimary, onAppInfo)
            if (canUninstall) {
                SheetRow("Uninstall", Icons.Outlined.DeleteOutline, colors.error, onUninstall)
            }
        }
    }
    if (frost != null) {
        FrostedLayer(snapshot = frost, tintAlpha = 0.12f, content = sheet)
    } else {
        Box(
            Modifier
                .fillMaxSize()
                .background(colors.background.copy(alpha = 0.88f))
        ) { sheet() }
    }
}

@Composable
private fun SheetRow(
    label: String,
    icon: ImageVector,
    color: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.width(14.dp))
        Text(
            text = label,
            color = color,
            fontFamily = GeistSans,
            fontWeight = FontWeight.Medium,
            fontSize = 16.sp
        )
    }
}
