package com.app.mindfulwork.ui.parental

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
    onRecoverPin: () -> Unit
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
                subtitle = "Next",
                trailing = {
                    Text("Soon", color = colors.textMuted, fontFamily = GeistSans, fontSize = 16.sp)
                }
            )
            SettingsRow(
                title = "Emergency code",
                subtitle = "Next",
                trailing = {
                    Text("Soon", color = colors.textMuted, fontFamily = GeistSans, fontSize = 16.sp)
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
                modifier = Modifier.height(20.dp)
            )
        }
    }
}

@Composable
fun ChildStatusScreen(
    paired: Boolean,
    onBack: () -> Unit,
    onPairing: () -> Unit,
    onNewParent: () -> Unit
) {
    val colors = LocalGeistColors.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        ScreenHeader(title = "Child mode", onBack = onBack)
        Spacer(Modifier.height(12.dp))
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
    }
}
