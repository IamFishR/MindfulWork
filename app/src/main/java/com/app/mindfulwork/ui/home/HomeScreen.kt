package com.app.mindfulwork.ui.home

import android.graphics.drawable.Drawable
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.app.mindfulwork.data.BuiltinQuickAction
import com.app.mindfulwork.data.InstalledApp
import com.app.mindfulwork.data.Quote
import com.app.mindfulwork.data.ResolvedQuickSlot
import com.app.mindfulwork.ui.apps.AppActionSheet
import com.app.mindfulwork.ui.components.swipeDownFromTop
import com.app.mindfulwork.ui.components.swipeHorizontally
import com.app.mindfulwork.ui.theme.GeistSans
import com.app.mindfulwork.ui.theme.LocalGeistColors
import com.app.mindfulwork.ui.theme.QuoteSerif
import com.app.mindfulwork.util.formatHomeDate
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

@Composable
fun HomeScreen(
    quote: Quote,
    apps: List<InstalledApp>,
    hideIcons: Boolean,
    isPinned: (InstalledApp) -> Boolean,
    canUninstall: (InstalledApp) -> Boolean,
    onLaunch: (InstalledApp) -> Unit,
    onToggleHome: (InstalledApp) -> Unit,
    onTogglePin: (InstalledApp) -> Unit,
    onAppInfo: (InstalledApp) -> Unit,
    onUninstall: (InstalledApp) -> Unit,
    quickSlots: List<ResolvedQuickSlot>,
    onQuickSlot: (ResolvedQuickSlot) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAllApps: () -> Unit,
    onExpandNotifications: () -> Unit
) {
    val colors = LocalGeistColors.current
    var actionsFor by remember { mutableStateOf<InstalledApp?>(null) }
    val now by produceState(initialValue = LocalTime.now()) {
        while (true) {
            value = LocalTime.now()
            delay(1_000)
        }
    }
    val time = now.format(DateTimeFormatter.ofPattern("H:mm"))
    val date = formatHomeDate(LocalDate.now())

    Box(
        modifier = Modifier
            .fillMaxSize()
            .swipeDownFromTop(onExpandNotifications)
            .swipeHorizontally(
                enabled = actionsFor == null,
                onSwipeLeft = onOpenAllApps
            )
    ) {
        Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .pointerInput(Unit) {
                            detectTapGestures(onLongPress = { onOpenSettings() })
                        }
                        .padding(horizontal = 28.dp)
                ) {
                    Spacer(Modifier.height(40.dp))
                    Text(
                        text = "\"${quote.text}\"",
                        color = colors.textPrimary,
                        fontFamily = QuoteSerif,
                        fontStyle = FontStyle.Italic,
                        fontWeight = FontWeight.Normal,
                        fontSize = 22.sp,
                        lineHeight = 28.sp,
                        letterSpacing = (-0.2).sp
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "— ${quote.author.uppercase()}",
                        color = colors.textSecondary,
                        fontFamily = GeistSans,
                        fontWeight = FontWeight.Normal,
                        fontSize = 10.sp,
                        letterSpacing = 1.1.sp
                    )

                    Spacer(Modifier.height(32.dp))
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                    ) {
                        if (apps.isEmpty()) {
                            Text(
                                text = "Long-press an app in All apps to pin it here.",
                                color = colors.textMuted,
                                fontFamily = GeistSans,
                                fontSize = 13.sp,
                                modifier = Modifier
                                    .clickable(
                                        indication = null,
                                        interactionSource = remember { MutableInteractionSource() },
                                        onClick = onOpenAllApps
                                    )
                                    .padding(vertical = 12.dp)
                            )
                        }
                        apps.forEach { app ->
                            HomeAppRow(
                                label = app.label,
                                icon = app.icon,
                                hideIcons = hideIcons,
                                pinned = isPinned(app),
                                onClick = { onLaunch(app) },
                                onLongClick = { actionsFor = app }
                            )
                        }
                        HomeAppRow(
                            label = "All apps",
                            icon = null,
                            hideIcons = true,
                            muted = true,
                            onClick = onOpenAllApps
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp, top = 8.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = time,
                                color = colors.textPrimary,
                                fontFamily = GeistSans,
                                fontWeight = FontWeight.Thin,
                                fontSize = 48.sp,
                                letterSpacing = (-1.4).sp,
                                lineHeight = 48.sp
                            )
                            Text(
                                text = date,
                                color = colors.textSecondary,
                                fontFamily = GeistSans,
                                fontWeight = FontWeight.Normal,
                                fontSize = 10.sp,
                                letterSpacing = 1.0.sp
                            )
                        }
                        QuickAppsDock(
                            slots = quickSlots,
                            onClick = onQuickSlot,
                            onLongClick = { app -> actionsFor = app }
                        )
                    }
                }
        actionsFor?.let { app ->
            AppActionSheet(
                app = app,
                onHome = true,
                pinned = isPinned(app),
                canUninstall = canUninstall(app),
                onOpen = {
                    onLaunch(app)
                    actionsFor = null
                },
                onToggleHome = {
                    onToggleHome(app)
                    actionsFor = null
                },
                onTogglePin = {
                    onTogglePin(app)
                    actionsFor = null
                },
                onAppInfo = {
                    onAppInfo(app)
                    actionsFor = null
                },
                onUninstall = {
                    onUninstall(app)
                    actionsFor = null
                },
                onDismiss = { actionsFor = null }
            )
        }
    }
}

@Composable
private fun QuickAppsDock(
    slots: List<ResolvedQuickSlot>,
    onClick: (ResolvedQuickSlot) -> Unit,
    onLongClick: (InstalledApp) -> Unit
) {
    Row(verticalAlignment = Alignment.Bottom) {
        slots.forEachIndexed { index, slot ->
            if (index > 0) Spacer(Modifier.width(16.dp))
            QuickAppIcon(
                slot = slot,
                onClick = { onClick(slot) },
                onLongClick = {
                    val app = (slot as? ResolvedQuickSlot.AppSlot)?.app
                    if (app != null) onLongClick(app)
                }
            )
        }
    }
}

@Composable
private fun QuickAppIcon(
    slot: ResolvedQuickSlot,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val colors = LocalGeistColors.current
    val role = when (slot) {
        is ResolvedQuickSlot.BuiltinSlot -> slot.action
        is ResolvedQuickSlot.AppSlot -> slot.roleIcon
    }
    val appIcon = (slot as? ResolvedQuickSlot.AppSlot)?.app?.icon
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.pointerInput(slot, onClick, onLongClick) {
            detectTapGestures(
                onTap = { onClick() },
                onLongPress = { onLongClick() }
            )
        }
    ) {
        when {
            role != null -> Icon(
                imageVector = builtinQuickIcon(role),
                contentDescription = slot.label,
                tint = colors.textPrimary,
                modifier = Modifier.size(18.dp)
            )
            appIcon != null -> {
                val bmp = remember(appIcon) { appIcon.toBitmap() }
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = slot.label,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(18.dp)
                )
            }
            else -> Box(
                modifier = Modifier.size(18.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = slotInitials(slot.label),
                    color = colors.textPrimary,
                    fontFamily = GeistSans,
                    fontWeight = FontWeight.Medium,
                    fontSize = 10.sp
                )
            }
        }
        Spacer(Modifier.height(5.dp))
        Box(Modifier.width(18.dp).height(1.5.dp))
    }
}

private fun builtinQuickIcon(action: BuiltinQuickAction): ImageVector = when (action) {
    BuiltinQuickAction.Dial -> Icons.Outlined.Phone
    BuiltinQuickAction.Camera -> Icons.Outlined.PhotoCamera
    BuiltinQuickAction.SystemSettings,
    BuiltinQuickAction.LauncherSettings -> Icons.Outlined.Settings
    BuiltinQuickAction.UsageInsights -> Icons.Outlined.BarChart
}

private fun slotInitials(label: String): String {
    val words = label.split(' ').filter { it.isNotBlank() }
    val raw = when {
        words.size >= 2 -> "${words[0].first()}${words[1].first()}"
        label.length >= 2 -> label.take(2)
        else -> label
    }
    return raw.uppercase()
}

@Composable
private fun HomeAppRow(
    label: String,
    icon: Drawable?,
    hideIcons: Boolean,
    muted: Boolean = false,
    pinned: Boolean = false,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null
) {
    val colors = LocalGeistColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pointerInput(onClick, onLongClick) {
                detectTapGestures(
                    onTap = { onClick() },
                    onLongPress = { onLongClick?.invoke() }
                )
            }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Start
    ) {
        if (!hideIcons && icon != null) {
            val bmp = remember(icon) { icon.toBitmap() }
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .padding(end = 10.dp)
                    .size(18.dp)
            )
        }
        Text(
            text = label,
            color = if (muted) colors.textMuted else colors.textPrimary,
            fontFamily = GeistSans,
            fontWeight = FontWeight.Normal,
            fontSize = 15.sp
        )
        if (pinned) {
            Spacer(Modifier.width(8.dp))
            Icon(
                imageVector = Icons.Outlined.PushPin,
                contentDescription = "Pinned",
                tint = colors.textMuted,
                modifier = Modifier.size(12.dp)
            )
        }
    }
}
