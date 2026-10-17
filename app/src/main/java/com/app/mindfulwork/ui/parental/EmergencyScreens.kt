package com.app.mindfulwork.ui.parental

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.mindfulwork.parental.EmergencyCodes
import com.app.mindfulwork.ui.theme.GeistSans
import com.app.mindfulwork.ui.theme.LocalGeistColors
import kotlinx.coroutines.delay

@Composable
fun ParentEmergencyScreen(
    loadCode: (Int) -> String,
    onBack: () -> Unit
) {
    val colors = LocalGeistColors.current
    var duration by rememberSaveable { mutableIntStateOf(30) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var code by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(duration) {
        while (true) {
            now = System.currentTimeMillis()
            runCatching { loadCode(duration) }
                .onSuccess { code = it; error = null }
                .onFailure { error = it.message }
            delay(1_000)
        }
    }
    val remain = EmergencyCodes.remainingMs(now)
    val remainText = "%d:%02d".format((remain / 1000) / 60, (remain / 1000) % 60)
    ParentalScaffold(
        kicker = "Hidden · PIN ok",
        title = "Emergency code",
        lede = "Read this to them on a call. It works once.",
        backLabel = "Close",
        onBack = onBack
    ) {
        Text(
            text = if (code.isBlank()) "···· ····" else EmergencyCodes.grouped(code),
            color = colors.textPrimary,
            fontFamily = GeistSans,
            fontWeight = FontWeight.Medium,
            fontSize = 36.sp,
            letterSpacing = 1.sp,
            lineHeight = 44.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = error ?: "Refreshes in $remainText",
            color = if (error != null) colors.error else colors.textMuted,
            fontFamily = GeistSans,
            fontSize = 15.sp,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = "Works once. A used code will not unlock again.",
            color = colors.textMuted,
            fontFamily = GeistSans,
            fontSize = 13.sp
        )
        Spacer(Modifier.height(28.dp))
        Text("UNLOCK FOR", color = colors.textMuted, fontFamily = GeistSans, fontWeight = FontWeight.Medium, fontSize = 11.sp, letterSpacing = 1.4.sp)
        Spacer(Modifier.height(12.dp))
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            EmergencyCodes.DURATIONS.forEach { minutes ->
                val on = duration == minutes
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 44.dp)
                        .border(1.dp, if (on) colors.textPrimary else colors.border, RoundedCornerShape(20.dp))
                        .background(if (on) colors.surface else androidx.compose.ui.graphics.Color.Transparent)
                        .clickable { duration = minutes }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "$minutes min",
                        color = colors.textPrimary,
                        fontFamily = GeistSans,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}
