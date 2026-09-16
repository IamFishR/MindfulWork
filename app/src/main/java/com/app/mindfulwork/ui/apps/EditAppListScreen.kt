package com.app.mindfulwork.ui.apps

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.app.mindfulwork.data.AppSettings
import com.app.mindfulwork.data.InstalledApp
import com.app.mindfulwork.ui.components.ScreenHeader
import com.app.mindfulwork.ui.components.SearchField
import com.app.mindfulwork.ui.components.SectionLabel
import com.app.mindfulwork.ui.theme.GeistSans
import com.app.mindfulwork.ui.theme.LocalGeistColors
import com.app.mindfulwork.util.formatLimit
import java.util.Locale

@Composable
fun EditAppListScreen(
    apps: List<InstalledApp>,
    settings: AppSettings,
    onBack: () -> Unit,
    onToggle: (InstalledApp) -> Unit,
    onMove: (InstalledApp, Boolean) -> Unit,
    onSetLimit: (String, Int?) -> Unit
) {
    val colors = LocalGeistColors.current
    var query by remember { mutableStateOf("") }
    var limitFor by remember { mutableStateOf<InstalledApp?>(null) }
    val homeApps = settings.homePackages.mapNotNull { stored ->
        apps.firstOrNull { it.id == stored } ?: apps.firstOrNull { it.matchesStored(stored) }
    }
    val filtered = remember(apps, query) {
        val q = query.trim().lowercase(Locale.getDefault())
        if (q.isEmpty()) apps
        else apps.filter {
            it.label.lowercase(Locale.getDefault()).contains(q) ||
                it.packageName.lowercase(Locale.getDefault()).contains(q)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        ScreenHeader(title = "Edit App List", onBack = onBack)
        SearchField(value = query, onValueChange = { query = it }, placeholder = "Filter apps")
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            if (query.isEmpty() && homeApps.isNotEmpty()) {
                item { SectionLabel("On Home") }
                items(homeApps, key = { "home-${it.id}" }) { app ->
                    EditRow(
                        app = app,
                        checked = true,
                        showReorder = true,
                        limit = settings.appLimitsMinutes[app.packageName],
                        onToggle = { onToggle(app) },
                        onMoveUp = { onMove(app, true) },
                        onMoveDown = { onMove(app, false) },
                        onLimit = { limitFor = app }
                    )
                }
                item { SectionLabel("All Apps") }
            }
            items(filtered, key = { it.id }) { app ->
                EditRow(
                    app = app,
                    checked = settings.homePackages.any { app.matchesStored(it) },
                    showReorder = false,
                    limit = settings.appLimitsMinutes[app.packageName],
                    onToggle = { onToggle(app) },
                    onMoveUp = {},
                    onMoveDown = {},
                    onLimit = { limitFor = app }
                )
            }
        }
    }

    limitFor?.let { app ->
        AppLimitDialog(
            label = app.label,
            initial = settings.appLimitsMinutes[app.packageName],
            onDismiss = { limitFor = null },
            onSave = {
                onSetLimit(app.packageName, it)
                limitFor = null
            }
        )
    }
}

@Composable
private fun EditRow(
    app: InstalledApp,
    checked: Boolean,
    showReorder: Boolean,
    limit: Int?,
    onToggle: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onLimit: () -> Unit
) {
    val colors = LocalGeistColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = { onToggle() },
            colors = CheckboxDefaults.colors(
                checkedColor = colors.textPrimary,
                uncheckedColor = colors.textMuted,
                checkmarkColor = colors.background
            )
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .clickable(onClick = onToggle)
        ) {
            Text(
                text = app.label,
                fontFamily = GeistSans,
                fontWeight = FontWeight.Medium,
                fontSize = 16.sp,
                color = colors.textPrimary
            )
            Text(
                text = "Limit: ${formatLimit(limit)}",
                fontFamily = GeistSans,
                fontSize = 12.sp,
                color = colors.textMuted,
                modifier = Modifier.clickable(onClick = onLimit)
            )
        }
        Text(
            text = "Limit",
            fontFamily = GeistSans,
            fontSize = 12.sp,
            color = colors.textSecondary,
            modifier = Modifier
                .clickable(onClick = onLimit)
                .padding(8.dp)
        )
        if (showReorder) {
            Icon(
                imageVector = Icons.Outlined.KeyboardArrowUp,
                contentDescription = "Move up",
                tint = colors.textPrimary,
                modifier = Modifier
                    .clickable(onClick = onMoveUp)
                    .padding(6.dp)
            )
            Icon(
                imageVector = Icons.Outlined.KeyboardArrowDown,
                contentDescription = "Move down",
                tint = colors.textPrimary,
                modifier = Modifier
                    .clickable(onClick = onMoveDown)
                    .padding(6.dp)
            )
        }
    }
}

@Composable
private fun AppLimitDialog(
    label: String,
    initial: Int?,
    onDismiss: () -> Unit,
    onSave: (Int?) -> Unit
) {
    var none by remember { mutableStateOf(initial == null) }
    var minutes by remember { mutableIntStateOf(initial ?: 30) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("$label limit", fontFamily = GeistSans) },
        text = {
            Column {
                Text(
                    text = if (none) "No limit" else "Limit: $minutes min",
                    fontFamily = GeistSans,
                    modifier = Modifier
                        .clickable { none = !none }
                        .padding(vertical = 8.dp)
                )
                if (!none) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "–",
                            modifier = Modifier
                                .clickable { minutes = (minutes - 5).coerceAtLeast(5) }
                                .padding(12.dp),
                            fontFamily = GeistSans
                        )
                        Text("$minutes", fontFamily = GeistSans, fontWeight = FontWeight.Medium)
                        Text(
                            "+",
                            modifier = Modifier
                                .clickable { minutes = (minutes + 5).coerceAtMost(24 * 60) }
                                .padding(12.dp),
                            fontFamily = GeistSans
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(if (none) null else minutes) }) {
                Text("Save", fontFamily = GeistSans)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", fontFamily = GeistSans) }
        }
    )
}
