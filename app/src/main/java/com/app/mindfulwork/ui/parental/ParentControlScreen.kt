package com.app.mindfulwork.ui.parental

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.app.mindfulwork.parental.ChildMonitoringNotifier
import com.app.mindfulwork.parental.ParentalSystemScreens
import com.app.mindfulwork.ui.components.Hairline
import com.app.mindfulwork.ui.components.ScreenHeader
import com.app.mindfulwork.ui.components.SectionLabel
import com.app.mindfulwork.ui.components.SettingsRow
import com.app.mindfulwork.ui.theme.GeistSans
import com.app.mindfulwork.ui.theme.LocalGeistColors

@Composable
fun ParentControlScreen(
    paired: Boolean,
    peerId: String,
    onBack: () -> Unit,
    onPairing: () -> Unit,
    onRecoverPin: () -> Unit,
    onRules: () -> Unit,
    onEmergency: () -> Unit,
    onMakePersonal: () -> Unit
) {
    val colors = LocalGeistColors.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        ScreenHeader(title = "Parental control", onBack = onBack)
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
            Spacer(Modifier.height(12.dp))
            SectionLabel("Parent")
            SettingsRow(
                title = "Child’s phone",
                subtitle = if (paired) {
                    "Paired · ${peerId.take(8)}"
                } else {
                    "Not paired yet"
                }
            )
            Spacer(Modifier.height(8.dp))
            Hairline()
            Spacer(Modifier.height(16.dp))
            SectionLabel("Control")
            SettingsRow(
                title = "Rules",
                subtitle = "Limits, bedtime, always-allowed",
                onClick = onRules,
                trailing = {
                    Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = colors.textMuted)
                }
            )
            SettingsRow(
                title = "Emergency code",
                subtitle = "Read it on a call",
                onClick = onEmergency,
                trailing = {
                    Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = colors.textMuted)
                }
            )
            SettingsRow(
                title = "Pairing",
                subtitle = "Show or scan a QR",
                onClick = onPairing,
                trailing = {
                    Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = colors.textMuted)
                }
            )
            SettingsRow(
                title = "Recovery",
                subtitle = "Forgotten PIN",
                onClick = onRecoverPin,
                trailing = {
                    Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = colors.textMuted)
                }
            )
            Spacer(Modifier.height(24.dp))
            Text(
                text = "Rules stay on these two phones. No account.",
                color = colors.textMuted,
                fontFamily = GeistSans,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                modifier = Modifier.padding(horizontal = 24.dp)
            )
            Spacer(Modifier.height(16.dp))
            Hairline()
            SettingsRow(
                title = "Make this phone personal again",
                subtitle = "Needs the parent PIN or recovery code",
                onClick = onMakePersonal
            )
        }
    }
}

@Composable
fun ChildStatusScreen(
    paired: Boolean,
    onBack: () -> Unit,
    onPairing: () -> Unit,
    onNewParent: () -> Unit,
    onScanRules: () -> Unit,
    onMakePersonal: () -> Unit
) {
    val colors = LocalGeistColors.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var notificationsAllowed by remember {
        mutableStateOf(ChildMonitoringNotifier.canPost(context))
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                notificationsAllowed = ChildMonitoringNotifier.canPost(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        ScreenHeader(title = "Child mode", onBack = onBack)
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
            Spacer(Modifier.height(12.dp))
            if (!notificationsAllowed) {
                Column(Modifier.padding(horizontal = 24.dp)) {
                    NotificationDeniedHint(
                        onOpenSettings = {
                            context.startActivity(
                                ParentalSystemScreens.notificationSettings(context.packageName)
                            )
                        }
                    )
                }
            }
            SectionLabel("This phone")
            SettingsRow(
                title = if (paired) "Paired with a parent" else "Waiting to pair",
                subtitle = "Rules and the parent PIN live on this phone."
            )
            Hairline()
            SettingsRow(
                title = "Pairing",
                subtitle = "Scan or show a QR",
                onClick = onPairing,
                trailing = {
                    Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = colors.textMuted)
                }
            )
            SettingsRow(
                title = "New parent phone",
                subtitle = "Uses the recovery code",
                onClick = onNewParent,
                trailing = {
                    Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = colors.textMuted)
                }
            )
            SettingsRow(
                title = "Scan rules",
                subtitle = "QR from the parent phone",
                onClick = onScanRules,
                trailing = {
                    Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = colors.textMuted)
                }
            )
            Hairline()
            SettingsRow(
                title = "Make this phone personal again",
                subtitle = "Needs the parent PIN or recovery code",
                onClick = onMakePersonal
            )
        }
    }
}
