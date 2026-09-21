package com.app.mindfulwork.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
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
import com.app.mindfulwork.data.BuiltinQuickAction
import com.app.mindfulwork.data.InstalledApp
import com.app.mindfulwork.data.QuickApps
import com.app.mindfulwork.ui.components.ScreenHeader
import com.app.mindfulwork.ui.components.SearchField
import com.app.mindfulwork.ui.components.SectionLabel
import com.app.mindfulwork.ui.components.SettingsRow
import com.app.mindfulwork.ui.theme.GeistSans
import com.app.mindfulwork.ui.theme.LocalGeistColors
import java.util.Locale

@Composable
fun QuickAppsScreen(
    apps: List<InstalledApp>,
    tokens: List<String?>?,
    onBack: () -> Unit,
    onSetSlot: (Int, String?) -> Unit,
    onReset: () -> Unit
) {
    val colors = LocalGeistColors.current
    var selected by remember { mutableIntStateOf(0) }
    var query by remember { mutableStateOf("") }
    val resolved = remember(tokens, apps) { QuickApps.resolve(tokens, apps) }
    val defaultForSlot = remember(selected, apps) { QuickApps.defaultSlot(selected, apps) }
    val currentToken = tokens?.getOrNull(selected)?.takeIf { it.isNotBlank() }
    val q = query.trim().lowercase(Locale.getDefault())
    val shortcuts = listOf(
        ShortcutChoice("Use default", defaultForSlot.label, null, "default"),
        ShortcutChoice("Phone", "Open the dialer", QuickApps.builtinToken(BuiltinQuickAction.Dial), "dial"),
        ShortcutChoice("Camera", "Open the camera", QuickApps.builtinToken(BuiltinQuickAction.Camera), "camera"),
        ShortcutChoice(
            "Settings",
            "MindfulWork settings",
            QuickApps.builtinToken(BuiltinQuickAction.LauncherSettings),
            "launcher-settings"
        ),
        ShortcutChoice(
            "System Settings",
            "Android settings",
            QuickApps.builtinToken(BuiltinQuickAction.SystemSettings),
            "system-settings"
        ),
        ShortcutChoice(
            "Usage Insights",
            "Screen time",
            QuickApps.builtinToken(BuiltinQuickAction.UsageInsights),
            "usage"
        )
    ).filter { choice ->
        q.isEmpty() || choice.title.lowercase(Locale.getDefault()).contains(q) ||
            choice.subtitle.lowercase(Locale.getDefault()).contains(q)
    }
    val filteredApps = remember(apps, q) {
        if (q.isEmpty()) apps
        else apps.filter {
            it.label.lowercase(Locale.getDefault()).contains(q) ||
                it.packageName.lowercase(Locale.getDefault()).contains(q)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        ScreenHeader(title = "Bottom icons", onBack = onBack)
        Text(
            text = "Three icons at the bottom right of Home. Tap a slot, then choose what it opens. Defaults are Phone, Settings, and Camera.",
            color = colors.textMuted,
            fontFamily = GeistSans,
            fontSize = 13.sp,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
        )
        resolved.forEachIndexed { index, slot ->
            val explicit = tokens?.getOrNull(index)?.takeIf { it.isNotBlank() }
            SettingsRow(
                title = "Icon ${index + 1}",
                subtitle = if (explicit == null) "${slot.label} · Default" else slot.label,
                onClick = { selected = index },
                trailing = {
                    if (selected == index) {
                        Text(
                            text = "Editing",
                            color = colors.textPrimary,
                            fontFamily = GeistSans,
                            fontWeight = FontWeight.Medium,
                            fontSize = 14.sp
                        )
                    }
                }
            )
        }
        SettingsRow(
            title = "Reset to defaults",
            subtitle = "Phone, Settings, and Camera",
            onClick = onReset
        )
        SearchField(value = query, onValueChange = { query = it }, placeholder = "Search apps")
        LazyColumn(modifier = Modifier.weight(1f)) {
            if (shortcuts.isNotEmpty()) {
                item(key = "shortcuts-header") { SectionLabel("Shortcuts") }
                items(shortcuts, key = { "shortcut-${it.key}" }) { choice ->
                    ChoiceRow(
                        title = choice.title,
                        subtitle = choice.subtitle,
                        selected = currentToken == choice.token,
                        onClick = { onSetSlot(selected, choice.token) }
                    )
                }
            }
            if (filteredApps.isNotEmpty()) {
                item(key = "apps-header") { SectionLabel("Apps") }
                items(filteredApps, key = { "pick-${it.id}" }) { app ->
                    val token = QuickApps.appToken(app)
                    ChoiceRow(
                        title = app.label,
                        subtitle = "",
                        selected = currentToken == token,
                        onClick = { onSetSlot(selected, token) }
                    )
                }
            }
        }
    }
}

private data class ShortcutChoice(
    val title: String,
    val subtitle: String,
    val token: String?,
    val key: String
)

@Composable
private fun ChoiceRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalGeistColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = colors.textPrimary,
                fontFamily = GeistSans,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                fontSize = 16.sp
            )
            if (subtitle.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = colors.textMuted,
                    fontFamily = GeistSans,
                    fontSize = 13.sp
                )
            }
        }
        if (selected) {
            Icon(
                imageVector = Icons.Outlined.Check,
                contentDescription = "Selected",
                tint = colors.textPrimary
            )
        }
    }
}
