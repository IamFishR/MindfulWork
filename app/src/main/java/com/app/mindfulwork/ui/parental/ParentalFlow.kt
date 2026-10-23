package com.app.mindfulwork.ui.parental

import android.Manifest
import android.graphics.Bitmap
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.app.mindfulwork.parental.ChildMonitoringNotifier
import com.app.mindfulwork.parental.ChildMonitoringPolicy
import com.app.mindfulwork.parental.ParentalMode
import com.app.mindfulwork.parental.ParentalSystemScreens
import com.app.mindfulwork.parental.PinHasher
import com.app.mindfulwork.parental.QrBitmaps
import com.app.mindfulwork.ui.theme.GeistSans
import com.app.mindfulwork.ui.theme.LocalGeistColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class ParentalSetupStep {
    How,
    Pin,
    PinConfirm,
    Recovery,
    Consent,
    PairShow,
    PairScan,
    PairConfirm,
    Done
}

@Composable
fun ParentalSetupFlow(
    mode: ParentalMode,
    initialStep: ParentalSetupStep,
    loadRecovery: suspend () -> String,
    savePin: suspend (String) -> Unit,
    acknowledgeRecovery: suspend () -> Unit,
    pairingOffer: suspend () -> String,
    pairingAck: suspend () -> String,
    onScannedOffer: suspend (String) -> Result<Unit>,
    onScannedAck: suspend (String) -> Result<Unit>,
    onChildPaired: suspend () -> Unit,
    onFinished: () -> Unit,
    onCancel: () -> Unit,
    onOpenConsentScreens: () -> Unit = {}
) {
    var step by rememberSaveable { mutableStateOf(initialStep) }
    var pin by rememberSaveable { mutableStateOf("") }
    var confirm by rememberSaveable { mutableStateOf("") }
    var pinError by rememberSaveable { mutableStateOf<String?>(null) }
    var recovery by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun goBack() {
        step = when (step) {
            ParentalSetupStep.How -> {
                onCancel()
                return
            }
            ParentalSetupStep.Pin -> ParentalSetupStep.How
            ParentalSetupStep.PinConfirm -> ParentalSetupStep.Pin
            ParentalSetupStep.Recovery -> ParentalSetupStep.PinConfirm
            ParentalSetupStep.Consent -> {
                onCancel()
                return
            }
            ParentalSetupStep.PairShow -> if (mode == ParentalMode.Parent) ParentalSetupStep.Recovery else ParentalSetupStep.Consent
            ParentalSetupStep.PairScan -> if (mode == ParentalMode.Parent) ParentalSetupStep.PairShow else ParentalSetupStep.Consent
            ParentalSetupStep.PairConfirm -> ParentalSetupStep.PairScan
            ParentalSetupStep.Done -> ParentalSetupStep.PairConfirm
        }
    }

    BackHandler(onBack = ::goBack)

    when (step) {
        ParentalSetupStep.How -> ParentalScaffold(
            kicker = "Parent",
            title = "How this works",
            lede = "Rules live on these two phones. No account. No internet needed.",
            backLabel = "Back",
            onBack = onCancel,
            nextLabel = "Continue",
            onNext = { step = ParentalSetupStep.Pin }
        ) {
            val colors = LocalGeistColors.current
            Text(
                text = "You set the rules. The child’s phone keeps them. You pair and send rules by QR. Emergency codes work over a phone call.",
                color = colors.textSecondary,
                fontFamily = GeistSans,
                fontSize = 15.sp,
                lineHeight = 21.sp
            )
            Spacer(Modifier.height(20.dp))
            Text(
                text = "This is strong control, not a kiosk. A factory-reset phone can be locked stronger later.",
                color = colors.textMuted,
                fontFamily = GeistSans,
                fontSize = 13.sp,
                lineHeight = 18.sp
            )
        }

        ParentalSetupStep.Pin -> ParentalPinScreen(
            title = "Create a PIN",
            lede = "Six digits. It protects rules and emergency codes.",
            value = pin,
            error = pinError,
            onDigit = { ch ->
                if (pin.length < PinHasher.PIN_LENGTH) {
                    pin += ch
                    pinError = null
                    if (pin.length == PinHasher.PIN_LENGTH) {
                        confirm = ""
                        step = ParentalSetupStep.PinConfirm
                    }
                }
            },
            onBackspace = { if (pin.isNotEmpty()) pin = pin.dropLast(1) },
            onBack = ::goBack
        )

        ParentalSetupStep.PinConfirm -> ParentalPinScreen(
            title = "Enter it again",
            lede = "Same six digits.",
            value = confirm,
            error = pinError,
            onDigit = { ch ->
                if (confirm.length < PinHasher.PIN_LENGTH) {
                    val next = confirm + ch
                    confirm = next
                    pinError = null
                    if (next.length == PinHasher.PIN_LENGTH) {
                        if (next != pin) {
                            pinError = "Those numbers did not match."
                            confirm = ""
                        } else {
                            scope.launch {
                                savePin(pin)
                                recovery = loadRecovery()
                                step = ParentalSetupStep.Recovery
                            }
                        }
                    }
                }
            },
            onBackspace = { if (confirm.isNotEmpty()) confirm = confirm.dropLast(1) },
            onBack = ::goBack
        )

        ParentalSetupStep.Recovery -> RecoveryScreen(
            code = recovery.ifBlank { "…" },
            onWroteDown = {
                scope.launch {
                    acknowledgeRecovery()
                    step = ParentalSetupStep.PairShow
                }
            },
            onBack = ::goBack
        )

        ParentalSetupStep.Consent -> ChildConsentScreen(
            onCancel = onCancel,
            onAgree = {
                onOpenConsentScreens()
                step = ParentalSetupStep.PairScan
            }
        )

        ParentalSetupStep.PairShow -> PairQrScreen(
            kicker = "Pair",
            title = "Show this to the child",
            lede = "They scan it in MindfulWork. Works with no internet.",
            loadPayload = pairingOffer,
            error = error,
            backLabel = "Later",
            onBack = onFinished,
            nextLabel = "I scanned theirs",
            onNext = {
                error = null
                step = ParentalSetupStep.PairScan
            }
        )

        ParentalSetupStep.PairScan -> ScanScreen(
            title = if (mode == ParentalMode.Parent) "Scan the child’s code" else "Scan the parent’s code",
            lede = if (mode == ParentalMode.Parent) {
                "Confirms this is the right phone."
            } else {
                "Hold the camera over the QR on their phone."
            },
            error = error,
            onBack = ::goBack,
            onCode = { raw ->
                scope.launch {
                    val result = if (mode == ParentalMode.Parent) onScannedAck(raw) else onScannedOffer(raw)
                    result.fold(
                        onSuccess = {
                            if (mode == ParentalMode.Parent) {
                                step = ParentalSetupStep.Done
                            } else {
                                step = ParentalSetupStep.PairConfirm
                            }
                        },
                        onFailure = { error = it.message ?: "That QR could not be read." }
                    )
                }
            }
        )

        ParentalSetupStep.PairConfirm -> PairQrScreen(
            kicker = "Almost done",
            title = "Show this to the parent",
            lede = "They scan it to finish pairing.",
            loadPayload = pairingAck,
            error = error,
            backLabel = "Back",
            onBack = ::goBack,
            nextLabel = "Paired",
            onNext = {
                scope.launch {
                    onChildPaired()
                    step = ParentalSetupStep.Done
                }
            }
        )

        ParentalSetupStep.Done -> ParentalScaffold(
            kicker = "Ready",
            title = "Paired",
            lede = "Rules stay on these two phones. Pairing and rules move by QR. Emergency codes work over a call.",
            nextLabel = "Continue",
            onNext = onFinished
        ) {}
    }

    LaunchedEffect(step) {
        if (step == ParentalSetupStep.Recovery && recovery.isBlank()) {
            recovery = loadRecovery()
        }
    }
}

@Composable
private fun ChildConsentScreen(
    onCancel: () -> Unit,
    onAgree: () -> Unit
) {
    val context = LocalContext.current
    val needsAsk = ChildMonitoringPolicy.needsRuntimePermission(Build.VERSION.SDK_INT)
    var allowed by remember {
        mutableStateOf(ChildMonitoringNotifier.canPost(context))
    }
    var asked by rememberSaveable { mutableStateOf(false) }
    val lifecycleOwner = LocalLifecycleOwner.current
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        asked = true
        allowed = granted && ChildMonitoringNotifier.canPost(context)
        if (allowed) ChildMonitoringNotifier.syncAsync(context)
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val nowAllowed = ChildMonitoringNotifier.canPost(context)
                allowed = nowAllowed
                if (nowAllowed) ChildMonitoringNotifier.syncAsync(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(Unit) {
        if (needsAsk && !allowed) {
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            asked = true
            if (allowed) ChildMonitoringNotifier.syncAsync(context)
        }
    }
    ParentalScaffold(
        kicker = "Child phone",
        title = "A few permissions",
        lede = "Before the settings open, here’s what each permission is for. Nothing leaves this phone.",
        backLabel = "Not now",
        onBack = onCancel,
        nextLabel = "Agree and continue",
        onNext = onAgree
    ) {
        AccessibilityDisclosure()
        Spacer(Modifier.height(8.dp))
        ConsentLine("Default Home", "So Home opens MindfulWork.")
        ConsentLine("Usage access", "To count time per app.")
        ConsentLine("Camera", "To scan the parent’s QR. Offline.")
        ConsentLine(
            "Notifications",
            "A persistent notice while parental rules are on this phone."
        )
        if (!allowed && asked) {
            NotificationDeniedHint(
                onOpenSettings = {
                    context.startActivity(
                        ParentalSystemScreens.notificationSettings(context.packageName)
                    )
                }
            )
        }
    }
}

@Composable
private fun AccessibilityDisclosure() {
    val colors = LocalGeistColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surface, RoundedCornerShape(12.dp))
            .border(1.dp, colors.textPrimary, RoundedCornerShape(12.dp))
            .padding(16.dp)
    ) {
        Text(
            text = "Accessibility",
            color = colors.textPrimary,
            fontFamily = GeistSans,
            fontWeight = FontWeight.Medium,
            fontSize = 16.sp,
            lineHeight = 22.sp,
            modifier = Modifier.semantics { heading() }
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "MindfulWork’s Accessibility service reads only which app opens on this phone. It uses that to send the child back Home when a blocked app opens. It doesn’t read screen content or typing, and nothing leaves this phone.",
            color = colors.textPrimary,
            fontFamily = GeistSans,
            fontSize = 15.sp,
            lineHeight = 21.sp
        )
    }
}

@Composable
private fun ConsentLine(title: String, subtitle: String) {
    val colors = LocalGeistColors.current
    Column(Modifier.padding(vertical = 14.dp)) {
        Text(title, color = colors.textPrimary, fontFamily = GeistSans, fontWeight = FontWeight.Medium, fontSize = 16.sp, lineHeight = 22.sp)
        Spacer(Modifier.height(2.dp))
        Text(subtitle, color = colors.textMuted, fontFamily = GeistSans, fontSize = 13.sp, lineHeight = 18.sp)
    }
}

@Composable
private fun RecoveryScreen(code: String, onWroteDown: () -> Unit, onBack: () -> Unit) {
    val colors = LocalGeistColors.current
    ParentalScaffold(
        kicker = "Keep this",
        title = "Write this down",
        lede = "It unlocks a forgotten PIN, and a new parent phone.",
        backLabel = "Back",
        onBack = onBack
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(colors.surface)
                .padding(vertical = 18.dp, horizontal = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = code,
                color = colors.textPrimary,
                fontFamily = GeistSans,
                fontWeight = FontWeight.Medium,
                fontSize = 18.sp,
                letterSpacing = 1.sp,
                lineHeight = 26.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = "We cannot show it again. Put the paper somewhere safe.",
            color = colors.textSecondary,
            fontFamily = GeistSans,
            fontSize = 15.sp,
            lineHeight = 21.sp
        )
        Spacer(Modifier.height(28.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(colors.invertedBackground)
                .clickable(onClick = onWroteDown)
                .padding(vertical = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "I wrote it down",
                color = colors.invertedText,
                fontFamily = GeistSans,
                fontWeight = FontWeight.Medium,
                fontSize = 16.sp,
                lineHeight = 22.sp
            )
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun PairQrScreen(
    kicker: String,
    title: String,
    lede: String,
    loadPayload: suspend () -> String,
    error: String?,
    backLabel: String,
    onBack: () -> Unit,
    nextLabel: String,
    onNext: () -> Unit
) {
    val colors = LocalGeistColors.current
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var loadError by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(title) {
        runCatching { withContext(Dispatchers.Default) { QrBitmaps.encode(loadPayload()) } }
            .onSuccess { bitmap = it }
            .onFailure { loadError = it.message }
    }
    ParentalScaffold(
        kicker = kicker,
        title = title,
        lede = lede,
        backLabel = backLabel,
        onBack = onBack,
        nextLabel = nextLabel,
        onNext = onNext
    ) {
        val qr = bitmap
        if (qr != null) {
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
                    contentDescription = "Pairing QR code",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit
                )
            }
        }
        val message = error ?: loadError
        if (!message.isNullOrBlank()) {
            Spacer(Modifier.height(12.dp))
            Text(message, color = colors.error, fontFamily = GeistSans, fontSize = 13.sp)
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = "Re-pairing replaces the old secret.",
            color = colors.textSecondary,
            fontFamily = GeistSans,
            fontSize = 15.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun ScanScreen(
    title: String,
    lede: String,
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
        kicker = "Pair",
        title = title,
        lede = lede,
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
                    context.startActivity(ParentalSystemScreens.cameraAppSettings(context.packageName))
                }
            )
        }
        if (!error.isNullOrBlank()) {
            Spacer(Modifier.height(12.dp))
            Text(error, color = colors.error, fontFamily = GeistSans, fontSize = 13.sp)
        }
    }
}
