package com.app.mindfulwork.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.mindfulwork.BuildConfig
import com.app.mindfulwork.data.AppSettings
import com.app.mindfulwork.data.ThemeMode
import com.app.mindfulwork.ui.components.GeistSlider
import com.app.mindfulwork.ui.components.GeistToggle
import com.app.mindfulwork.ui.components.Hairline
import com.app.mindfulwork.ui.components.LauncherDock
import com.app.mindfulwork.ui.components.LauncherTab
import com.app.mindfulwork.ui.components.ScreenHeader
import com.app.mindfulwork.ui.components.SectionLabel
import com.app.mindfulwork.ui.components.SettingsRow
import com.app.mindfulwork.ui.theme.GeistSans
import com.app.mindfulwork.ui.theme.LocalGeistColors
import com.app.mindfulwork.util.formatDuration

@Composable
fun SettingsScreen(
    settings: AppSettings,
    isDefaultHome: Boolean,
    onBack: () -> Unit,
    onEditAppList: () -> Unit,
    quickAppsSubtitle: String,
    onEditQuickApps: () -> Unit,
    onHideIcons: (Boolean) -> Unit,
    onMonochrome: (Boolean) -> Unit,
    onWallpaperOpacity: (Int) -> Unit,
    onDailyLimit: (Int) -> Unit,
    onBatchNotifications: (Boolean) -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onSetAsHome: () -> Unit,
    onThemeMode: (ThemeMode) -> Unit,
    onOpenHome: () -> Unit,
    onOpenStats: () -> Unit,
    onReset: (String?) -> Boolean,
    onQuickSetup: () -> Unit = {},
    parentalSubtitle: String = "Off. This phone is for you.",
    onParentalControl: () -> Unit = {}
) {
    val colors = LocalGeistColors.current
    var showReset by remember { mutableStateOf(false) }
    var showLimit by remember { mutableStateOf(false) }
    var showTheme by remember { mutableStateOf(false) }
    var resetPin by remember { mutableStateOf("") }
    var resetError by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        ScreenHeader(title = "Settings", onBack = onBack)
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
            Spacer(Modifier.height(12.dp))
            SectionLabel("Launcher")
            SettingsRow(
                title = "Default Home screen",
                subtitle = if (isDefaultHome) {
                    "MindfulWork is your launcher"
                } else {
                    "Required so Home opens this screen"
                },
                onClick = if (isDefaultHome) null else onSetAsHome,
                trailing = {
                    Text(
                        text = if (isDefaultHome) "On" else "Set",
                        color = colors.textPrimary,
                        fontFamily = GeistSans,
                        fontWeight = FontWeight.Medium,
                        fontSize = 16.sp
                    )
                }
            )
            Spacer(Modifier.height(8.dp))
            Hairline()
            Spacer(Modifier.height(16.dp))
            SectionLabel("Parental control")
            SettingsRow(
                title = "Parental control",
                subtitle = parentalSubtitle,
                onClick = onParentalControl,
                trailing = {
                    Icon(
                        imageVector = Icons.Outlined.ChevronRight,
                        contentDescription = null,
                        tint = colors.textMuted
                    )
                }
            )
            Spacer(Modifier.height(8.dp))
            Hairline()
            Spacer(Modifier.height(16.dp))
            SectionLabel("Personalization")
            SettingsRow(
                title = "Quick setup",
                subtitle = "Home apps, one limit, and a theme",
                onClick = onQuickSetup,
                trailing = {
                    Icon(
                        imageVector = Icons.Outlined.ChevronRight,
                        contentDescription = null,
                        tint = colors.textMuted
                    )
                }
            )
            SettingsRow(
                title = "Edit App List",
                subtitle = "Select which apps appear on Home",
                onClick = onEditAppList,
                trailing = {
                    Icon(
                        imageVector = Icons.Outlined.ChevronRight,
                        contentDescription = null,
                        tint = colors.textMuted
                    )
                }
            )
            SettingsRow(
                title = "Bottom icons",
                subtitle = quickAppsSubtitle,
                onClick = onEditQuickApps,
                trailing = {
                    Icon(
                        imageVector = Icons.Outlined.ChevronRight,
                        contentDescription = null,
                        tint = colors.textMuted
                    )
                }
            )
            SettingsRow(
                title = "Hide App Icons",
                subtitle = "Maintains a text-only interface",
                trailing = { GeistToggle(checked = settings.hideIcons, onCheckedChange = onHideIcons) }
            )
            SettingsRow(
                title = "Monochrome Mode",
                subtitle = "Remove all colors from the UI",
                trailing = { GeistToggle(checked = settings.monochrome, onCheckedChange = onMonochrome) }
            )
            SettingsRow(
                title = "Appearance",
                subtitle = settings.themeMode.name,
                onClick = { showTheme = true },
                trailing = {
                    Text(
                        text = settings.themeMode.name,
                        color = colors.textPrimary,
                        fontFamily = GeistSans,
                        fontWeight = FontWeight.Medium,
                        fontSize = 16.sp
                    )
                }
            )
            GeistSlider(
                title = "Wallpaper opacity",
                subtitle = "Dim the wallpaper behind Home. 100 is solid. 0 keeps it clear.",
                value = settings.wallpaperOpacity,
                onValueChange = onWallpaperOpacity
            )
            Spacer(Modifier.height(8.dp))
            Hairline()
            Spacer(Modifier.height(16.dp))
            SectionLabel("Focus Controls")
            SettingsRow(
                title = "Daily Usage Limit",
                subtitle = "Global screen time allowance",
                onClick = { showLimit = true },
                trailing = {
                    Text(
                        text = formatDuration(settings.dailyLimitMinutes),
                        color = colors.textPrimary,
                        fontFamily = GeistSans,
                        fontWeight = FontWeight.Medium,
                        fontSize = 16.sp
                    )
                }
            )
            SettingsRow(
                title = "Batch Notifications",
                subtitle = "Deliver alerts every 2 hours",
                onClick = onOpenNotificationAccess,
                trailing = {
                    GeistToggle(
                        checked = settings.batchNotifications,
                        onCheckedChange = { enabled ->
                            onBatchNotifications(enabled)
                            if (enabled) onOpenNotificationAccess()
                        }
                    )
                }
            )

            Spacer(Modifier.height(8.dp))
            Hairline()
            SettingsRow(
                title = "Reset All Settings",
                subtitle = "",
                onClick = { showReset = true },
                trailing = {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = null,
                        tint = colors.textPrimary
                    )
                }
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp, top = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "MindfulWork v${BuildConfig.VERSION_NAME}",
                color = colors.textMuted,
                fontFamily = GeistSans,
                fontSize = 13.sp
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 28.dp, end = 28.dp, bottom = 12.dp),
            contentAlignment = Alignment.CenterEnd
        ) {
            LauncherDock(
                selected = LauncherTab.Settings,
                onSelect = { tab ->
                    when (tab) {
                        LauncherTab.Home -> onOpenHome()
                        LauncherTab.Stats -> onOpenStats()
                        LauncherTab.Settings -> Unit
                    }
                }
            )
        }
    }

    if (showReset) {
        val parentalOn = settings.parentalOn
        AlertDialog(
            onDismissRequest = {
                showReset = false
                resetPin = ""
                resetError = null
            },
            title = { Text("Reset all settings?", fontFamily = GeistSans) },
            text = {
                Column {
                    Text(
                        text = if (parentalOn) {
                            "Home apps, limits, appearance, and parental control return to defaults. Enter the parent PIN. Without it, Reset cannot change parental data."
                        } else {
                            "Home apps, limits, and appearance return to defaults."
                        },
                        fontFamily = GeistSans
                    )
                    if (parentalOn) {
                        Spacer(Modifier.height(12.dp))
                        OutlinedTextField(
                            value = resetPin,
                            onValueChange = {
                                resetPin = it.filter(Char::isDigit).take(6)
                                resetError = null
                            },
                            label = { Text("Parent PIN", fontFamily = GeistSans) },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            singleLine = true
                        )
                        if (!resetError.isNullOrBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(resetError!!, color = colors.error, fontFamily = GeistSans, fontSize = 13.sp)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val ok = onReset(if (parentalOn) resetPin else null)
                    if (ok) {
                        showReset = false
                        resetPin = ""
                        resetError = null
                    } else {
                        resetError = "Wrong PIN. Parental control was not changed."
                    }
                }) { Text("Reset", fontFamily = GeistSans) }
            },
            dismissButton = {
                TextButton(onClick = {
                    showReset = false
                    resetPin = ""
                    resetError = null
                }) { Text("Cancel", fontFamily = GeistSans) }
            }
        )
    }

    if (showLimit) {
        LimitDialog(
            initial = settings.dailyLimitMinutes,
            onDismiss = { showLimit = false },
            onConfirm = {
                onDailyLimit(it)
                showLimit = false
            }
        )
    }

    if (showTheme) {
        AlertDialog(
            onDismissRequest = { showTheme = false },
            title = { Text("Appearance", fontFamily = GeistSans) },
            text = {
                Column {
                    ThemeMode.entries.forEach { mode ->
                        Text(
                            text = mode.name,
                            fontFamily = GeistSans,
                            fontWeight = if (mode == settings.themeMode) FontWeight.SemiBold else FontWeight.Normal,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onThemeMode(mode)
                                    showTheme = false
                                }
                                .padding(vertical = 12.dp)
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showTheme = false }) { Text("Close", fontFamily = GeistSans) }
            }
        )
    }
}

@Composable
private fun LimitDialog(
    initial: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    var hours by remember { mutableIntStateOf(initial / 60) }
    var minutes by remember { mutableIntStateOf(initial % 60) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Daily usage limit", fontFamily = GeistSans) },
        text = {
            Column {
                Stepper("Hours", hours, 0, 12) { hours = it }
                Stepper("Minutes", minutes, 0, 59) { minutes = it }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(hours * 60 + minutes) }) {
                Text("Save", fontFamily = GeistSans)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", fontFamily = GeistSans) }
        }
    )
}

@Composable
private fun Stepper(label: String, value: Int, min: Int, max: Int, onChange: (Int) -> Unit) {
    val colors = LocalGeistColors.current
    androidx.compose.foundation.layout.Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, modifier = Modifier.weight(1f), fontFamily = GeistSans, color = colors.textPrimary)
        Text(
            text = "–",
            modifier = Modifier
                .clickable { onChange((value - 1).coerceAtLeast(min)) }
                .padding(12.dp),
            fontFamily = GeistSans
        )
        Text(
            text = value.toString().padStart(2, '0'),
            fontFamily = GeistSans,
            fontWeight = FontWeight.Medium
        )
        Text(
            text = "+",
            modifier = Modifier
                .clickable { onChange((value + 1).coerceAtMost(max)) }
                .padding(12.dp),
            fontFamily = GeistSans
        )
    }
}
