package com.app.mindfulwork.ui.parental

import android.Manifest
import android.app.TimePickerDialog
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.mindfulwork.data.InstalledApp
import com.app.mindfulwork.parental.ParentalRules
import com.app.mindfulwork.parental.QrBitmaps
import com.app.mindfulwork.parental.formatClockMinutes
import com.app.mindfulwork.ui.apps.AppLimitDialog
import com.app.mindfulwork.ui.components.GeistToggle
import com.app.mindfulwork.ui.components.Hairline
import com.app.mindfulwork.ui.components.ScreenHeader
import com.app.mindfulwork.ui.components.SectionLabel
import com.app.mindfulwork.ui.components.SettingsRow
import com.app.mindfulwork.ui.theme.GeistSans
import com.app.mindfulwork.ui.theme.LocalGeistColors
import com.app.mindfulwork.util.formatDuration
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun RulesEditorScreen(
    rules: ParentalRules,
    apps: List<InstalledApp>,
    paired: Boolean,
    onChange: (ParentalRules) -> Unit,
    onShowQr: () -> Unit,
    onBack: () -> Unit
) {
    val colors = LocalGeistColors.current
    val context = LocalContext.current
    var picking by rememberSaveable { mutableStateOf<PickKind?>(null) }
    var limitTarget by remember { mutableStateOf<InstalledApp?>(null) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        ScreenHeader(title = "Rules", onBack = onBack)
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
            Spacer(Modifier.height(12.dp))
            SectionLabel("Schedule")
            SettingsRow(
                title = "Bedtime",
                subtitle = "${formatClockMinutes(rules.bedtimeStartMin)} – ${formatClockMinutes(rules.bedtimeEndMin)}",
                onClick = {
                    pickTime(context, rules.bedtimeStartMin) { start ->
                        pickTime(context, rules.bedtimeEndMin) { end ->
                            onChange(rules.copy(bedtimeStartMin = start, bedtimeEndMin = end))
                        }
                    }
                },
                trailing = { GeistToggle(checked = rules.bedtimeOn, onCheckedChange = { onChange(rules.copy(bedtimeOn = it)) }) }
            )
            Hairline()
            SettingsRow(
                title = "Allowed window",
                subtitle = "${formatClockMinutes(rules.windowStartMin)} – ${formatClockMinutes(rules.windowEndMin)}",
                onClick = {
                    pickTime(context, rules.windowStartMin) { start ->
                        pickTime(context, rules.windowEndMin) { end ->
                            onChange(rules.copy(windowStartMin = start, windowEndMin = end))
                        }
                    }
                },
                trailing = { GeistToggle(checked = rules.windowOn, onCheckedChange = { onChange(rules.copy(windowOn = it)) }) }
            )
            Spacer(Modifier.height(8.dp))
            SectionLabel("Always allowed")
            SettingsRow(
                title = "Phone, SOS, Camera, Messages",
                subtitle = "Never locked"
            )
            Hairline()
            SettingsRow(
                title = "Essentials",
                subtitle = labelsFor(rules.extraAllowed, apps).ifBlank { "None" },
                onClick = { picking = PickKind.Extra },
                trailing = { Icon(Icons.Outlined.ChevronRight, null, tint = colors.textMuted) }
            )
            Spacer(Modifier.height(8.dp))
            SectionLabel("Limits")
            if (rules.limits.isEmpty()) {
                SettingsRow(title = "Add an app limit", subtitle = "Minutes a day", onClick = { picking = PickKind.Limit })
            } else {
                rules.limits.forEach { (pkg, minutes) ->
                    val label = apps.firstOrNull { it.packageName == pkg }?.label ?: pkg.substringAfterLast('.')
                    SettingsRow(
                        title = label,
                        subtitle = "${formatDuration(minutes)} a day",
                        onClick = {
                            limitTarget = apps.firstOrNull { it.packageName == pkg }
                                ?: InstalledApp(pkg, label, null)
                        }
                    )
                    Hairline()
                }
                SettingsRow(title = "Add an app limit", subtitle = "", onClick = { picking = PickKind.Limit })
            }
            Spacer(Modifier.height(8.dp))
            SectionLabel("Blocked")
            SettingsRow(
                title = labelsFor(rules.blocked, apps).ifBlank { "None" },
                subtitle = "Opens lock the phone",
                onClick = { picking = PickKind.Blocked },
                trailing = { Icon(Icons.Outlined.ChevronRight, null, tint = colors.textMuted) }
            )
            Text(
                text = "1-minute warning, then an immediate lock. Settings stays blocked except emergency call.",
                color = colors.textMuted,
                fontFamily = GeistSans,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp)
            )
            if (paired) {
                SettingsRow(
                    title = "Show QR on the child phone",
                    subtitle = "Sends these rules offline",
                    onClick = onShowQr,
                    trailing = { Icon(Icons.Outlined.ChevronRight, null, tint = colors.textMuted) }
                )
            }
        }
    }
    when (picking) {
        PickKind.Extra -> AppPickScreen(
            title = "Essentials",
            apps = apps,
            selected = rules.extraAllowed.toSet(),
            onToggle = { id ->
                val next = rules.extraAllowed.toMutableList()
                if (id in next) next.remove(id) else next.add(id)
                onChange(rules.copy(extraAllowed = next))
            },
            onBack = { picking = null }
        )
        PickKind.Blocked -> AppPickScreen(
            title = "Blocked",
            apps = apps,
            selected = rules.blocked.toSet(),
            onToggle = { id ->
                val next = rules.blocked.toMutableList()
                if (id in next) next.remove(id) else next.add(id)
                onChange(rules.copy(blocked = next))
            },
            onBack = { picking = null }
        )
        PickKind.Limit -> AppPickScreen(
            title = "Set a limit",
            apps = apps,
            selected = rules.limits.keys,
            onToggle = { id ->
                picking = null
                limitTarget = apps.firstOrNull { it.packageName == id }
            },
            onBack = { picking = null }
        )
        null -> Unit
    }
    limitTarget?.let { app ->
        AppLimitDialog(
            label = app.label,
            initial = rules.limits[app.packageName],
            onDismiss = { limitTarget = null },
            onSave = { minutes ->
                val next = rules.limits.toMutableMap()
                if (minutes == null) next.remove(app.packageName) else next[app.packageName] = minutes
                onChange(rules.copy(limits = next))
                limitTarget = null
            }
        )
    }
}

@Composable
fun RulesQrScreen(
    loadPayload: suspend () -> String,
    onBack: () -> Unit
) {
    val colors = LocalGeistColors.current
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        runCatching { withContext(Dispatchers.Default) { QrBitmaps.encode(loadPayload()) } }
            .onSuccess { bitmap = it }
            .onFailure { error = it.message }
    }
    ParentalScaffold(
        kicker = "Rules",
        title = "Show this to the child",
        lede = "They scan it in Child mode. Works with no internet.",
        backLabel = "Close",
        onBack = onBack
    ) {
        bitmap?.let { qr ->
            Box(
                modifier = Modifier
                    .size(228.dp)
                    .align(Alignment.CenterHorizontally)
                    .clip(RoundedCornerShape(16.dp))
                    .background(androidx.compose.ui.graphics.Color.White)
                    .padding(12.dp)
            ) {
                Image(
                    bitmap = qr.asImageBitmap(),
                    contentDescription = "Rules QR code",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit
                )
            }
        }
        if (!error.isNullOrBlank()) {
            Spacer(Modifier.height(12.dp))
            Text(error!!, color = colors.error, fontFamily = GeistSans, fontSize = 13.sp)
        }
    }
}

@Composable
private fun AppPickScreen(
    title: String,
    apps: List<InstalledApp>,
    selected: Set<String>,
    onToggle: (String) -> Unit,
    onBack: () -> Unit
) {
    val colors = LocalGeistColors.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        ScreenHeader(title = title, onBack = onBack)
        Column(Modifier.verticalScroll(rememberScrollState())) {
            apps.sortedBy { it.label.lowercase() }.forEach { app ->
                val on = app.packageName in selected
                SettingsRow(
                    title = app.label,
                    subtitle = if (on) "Selected" else "",
                    onClick = { onToggle(app.packageName) }
                )
                Hairline()
            }
        }
    }
}

@Composable
fun RulesScanScreen(
    error: String?,
    onBack: () -> Unit,
    onCode: (String) -> Unit
) {
    val colors = LocalGeistColors.current
    val context = LocalContext.current
    var granted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                android.content.pm.PackageManager.PERMISSION_GRANTED
        )
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        granted = it
    }
    LaunchedEffect(Unit) {
        if (!granted) launcher.launch(Manifest.permission.CAMERA)
    }
    ParentalScaffold(
        kicker = "Rules",
        title = "Scan the parent’s code",
        lede = "Hold the camera over the QR on their phone.",
        backLabel = "Back",
        onBack = onBack
    ) {
        if (granted) {
            Box(
                modifier = Modifier
                    .size(240.dp)
                    .align(Alignment.CenterHorizontally)
                    .clip(RoundedCornerShape(20.dp))
                    .background(colors.surface)
            ) {
                QrScanPreview(onCode = onCode, modifier = Modifier.fillMaxSize())
            }
        } else {
            CameraDeniedHint(
                onOpenSettings = {
                    context.startActivity(
                        com.app.mindfulwork.parental.ParentalSystemScreens.cameraAppSettings(context.packageName)
                    )
                }
            )
        }
        if (!error.isNullOrBlank()) {
            Spacer(Modifier.height(12.dp))
            Text(error, color = colors.error, fontFamily = GeistSans, fontSize = 13.sp)
        }
    }
}

private enum class PickKind { Extra, Blocked, Limit }

private fun labelsFor(packages: List<String>, apps: List<InstalledApp>): String =
    packages.map { pkg -> apps.firstOrNull { it.packageName == pkg }?.label ?: pkg.substringAfterLast('.') }
        .joinToString(", ")

private fun pickTime(context: android.content.Context, minutes: Int, onPicked: (Int) -> Unit) {
    TimePickerDialog(
        context,
        { _, hour, minute -> onPicked(hour * 60 + minute) },
        minutes / 60,
        minutes % 60,
        false
    ).show()
}
