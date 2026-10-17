package com.app.mindfulwork.ui.parental

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.mindfulwork.parental.LockEvaluation
import com.app.mindfulwork.parental.PinHasher
import com.app.mindfulwork.ui.theme.GeistSans
import com.app.mindfulwork.ui.theme.LocalGeistColors
import kotlinx.coroutines.launch

@Composable
fun ChildWarningCard(
    text: String,
    onOkay: () -> Unit
) {
    val colors = LocalGeistColors.current
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background.copy(alpha = 0.42f))
            .padding(28.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = maxHeight)
                .clipRound()
                .background(colors.surface)
                .verticalScroll(rememberScrollState())
                .padding(24.dp)
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .background(colors.warning.copy(alpha = 0.35f))
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(0.12f)
                        .height(4.dp)
                        .background(colors.warning)
                )
            }
            Spacer(Modifier.height(16.dp))
            Text(
                "1 minute left",
                color = colors.textPrimary,
                fontFamily = GeistSans,
                fontWeight = FontWeight.SemiBold,
                fontSize = 22.sp,
                lineHeight = 28.sp
            )
            Spacer(Modifier.height(8.dp))
            Text(text, color = colors.textSecondary, fontFamily = GeistSans, fontSize = 15.sp, lineHeight = 21.sp)
            Spacer(Modifier.height(20.dp))
            PrimaryButton("Okay", onClick = onOkay)
        }
    }
}

@Composable
fun ChildLockScreen(
    evaluation: LockEvaluation,
    onCall: () -> Unit,
    onEnterCode: () -> Unit,
    onPhone: () -> Unit,
    onCamera: () -> Unit
) {
    val colors = LocalGeistColors.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 28.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Spacer(Modifier.height(48.dp))
        Text(
            text = "Time’s up.\nAsk a parent.",
            color = colors.textPrimary,
            fontFamily = GeistSans,
            fontWeight = FontWeight.SemiBold,
            fontSize = 34.sp,
            lineHeight = 42.sp,
            letterSpacing = (-0.8).sp
        )
        evaluation.nextUnlockLabel?.let {
            Spacer(Modifier.height(12.dp))
            Text(
                text = "Next unlock $it",
                color = colors.textSecondary,
                fontFamily = GeistSans,
                fontSize = 16.sp,
                lineHeight = 22.sp
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Phone still works. Everything else waits.",
            color = colors.textMuted,
            fontFamily = GeistSans,
            fontSize = 15.sp,
            lineHeight = 22.sp
        )
        Spacer(Modifier.height(32.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            QuietChip("Phone", onPhone)
            QuietChip("Camera", onCamera)
        }
        Spacer(Modifier.height(20.dp))
        PrimaryButton("Call", onClick = onCall)
        Spacer(Modifier.height(12.dp))
        QuietButton("Enter a code", onClick = onEnterCode)
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
fun EnterEmergencyCodeScreen(
    triesLeft: Int,
    error: String?,
    onDigit: (Char) -> Unit,
    onBackspace: () -> Unit,
    value: String,
    onCall: () -> Unit,
    onBack: () -> Unit
) {
    val colors = LocalGeistColors.current
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = maxHeight)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(Modifier.fillMaxWidth()) {
                Spacer(Modifier.height(28.dp))
                Text("FROM A PARENT", color = colors.textMuted, fontFamily = GeistSans, fontWeight = FontWeight.Medium, fontSize = 11.sp, letterSpacing = 1.4.sp)
                Spacer(Modifier.height(12.dp))
                Text(
                    "Enter the code",
                    color = colors.textPrimary,
                    fontFamily = GeistSans,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 28.sp,
                    lineHeight = 34.sp
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Ask them to read it. It works once.",
                    color = colors.textSecondary,
                    fontFamily = GeistSans,
                    fontSize = 15.sp,
                    lineHeight = 22.sp
                )
                Spacer(Modifier.height(28.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    repeat(PinHasher.PIN_LENGTH) { index ->
                        val filled = index < value.length
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 52.dp)
                                .border(1.dp, if (filled) colors.textPrimary else colors.border, RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (filled) {
                                Text(value[index].toString(), color = colors.textPrimary, fontSize = 22.sp, fontFamily = GeistSans)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = error ?: "$triesLeft tries left. 5 wrong tries wait 15 minutes.",
                    color = if (error != null) colors.error else colors.textMuted,
                    fontFamily = GeistSans,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
            }
            Column(Modifier.fillMaxWidth()) {
                Text(
                    "Back",
                    color = colors.textMuted,
                    fontFamily = GeistSans,
                    fontSize = 16.sp,
                    lineHeight = 22.sp,
                    modifier = Modifier.clickable(onClick = onBack).padding(vertical = 8.dp)
                )
                val keys = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "", "0", "⌫")
                keys.chunked(3).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        row.forEach { key ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 56.dp)
                                    .clickable(enabled = key.isNotEmpty()) {
                                        when (key) {
                                            "⌫" -> onBackspace()
                                            else -> onDigit(key[0])
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(key, color = colors.textPrimary, fontFamily = GeistSans, fontWeight = FontWeight.Medium, fontSize = if (key == "⌫") 18.sp else 22.sp)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                PrimaryButton("Call", onClick = onCall)
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
fun EmergencyCodeOkScreen(durationMin: Int, onContinue: () -> Unit) {
    val colors = LocalGeistColors.current
    ParentalScaffold(
        kicker = "Unlocked",
        title = "That code worked.",
        lede = "Open for $durationMin minutes. This code will not work again.",
        nextLabel = "Continue",
        onNext = onContinue
    ) {}
}

@Composable
fun ChildLockHost(
    evaluation: LockEvaluation,
    triesLeft: Int,
    onCall: () -> Unit,
    onPhone: () -> Unit,
    onCamera: () -> Unit,
    onRedeem: suspend (String) -> Result<Int>
) {
    var warningDismissed by remember(evaluation.warningLabel) { mutableStateOf(false) }
    var entering by rememberSaveable { mutableStateOf(false) }
    var code by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    var unlockedFor by rememberSaveable { mutableStateOf<Int?>(null) }
    val scope = rememberCoroutineScope()
    when {
        unlockedFor != null -> EmergencyCodeOkScreen(unlockedFor!!) { unlockedFor = null }
        entering -> EnterEmergencyCodeScreen(
            triesLeft = triesLeft,
            error = error,
            value = code,
            onDigit = { ch ->
                if (code.length < PinHasher.PIN_LENGTH) {
                    val next = code + ch
                    code = next
                    error = null
                    if (next.length == PinHasher.PIN_LENGTH) {
                        scope.launch {
                            val result = onRedeem(next)
                            result.fold(
                                onSuccess = {
                                    unlockedFor = it
                                    entering = false
                                    code = ""
                                },
                                onFailure = {
                                    error = it.message
                                    code = ""
                                }
                            )
                        }
                    }
                }
            },
            onBackspace = { if (code.isNotEmpty()) code = code.dropLast(1) },
            onCall = onCall,
            onBack = { entering = false; code = ""; error = null }
        )
        evaluation.locked -> ChildLockScreen(
            evaluation = evaluation,
            onCall = onCall,
            onEnterCode = { entering = true },
            onPhone = onPhone,
            onCamera = onCamera
        )
        evaluation.warning && !warningDismissed -> ChildWarningCard(
            text = evaluation.warningLabel ?: "Phone still works.",
            onOkay = { warningDismissed = true }
        )
    }
}

@Composable
private fun PrimaryButton(label: String, onClick: () -> Unit) {
    val colors = LocalGeistColors.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clipRound()
            .background(colors.invertedBackground)
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = colors.invertedText, fontFamily = GeistSans, fontWeight = FontWeight.Medium, fontSize = 16.sp, lineHeight = 22.sp)
    }
}

@Composable
private fun QuietButton(label: String, onClick: () -> Unit) {
    val colors = LocalGeistColors.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clipRound()
            .border(1.dp, colors.border, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = colors.textPrimary, fontFamily = GeistSans, fontSize = 16.sp, lineHeight = 22.sp)
    }
}

@Composable
private fun QuietChip(label: String, onClick: () -> Unit) {
    val colors = LocalGeistColors.current
    Box(
        modifier = Modifier
            .clipRound()
            .border(1.dp, colors.border, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 10.dp)
    ) {
        Text(label, color = colors.textPrimary, fontFamily = GeistSans, fontSize = 14.sp, lineHeight = 20.sp)
    }
}

private fun Modifier.clipRound() = this.then(Modifier.clip(RoundedCornerShape(12.dp)))
