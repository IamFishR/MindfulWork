package com.app.mindfulwork.ui.apps

import android.graphics.drawable.Drawable
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.mindfulwork.data.InstalledApp
import com.app.mindfulwork.logic.listEntranceProgress
import com.app.mindfulwork.ui.components.ScreenHeader
import com.app.mindfulwork.ui.components.SearchField
import com.app.mindfulwork.ui.components.SectionLabel
import com.app.mindfulwork.ui.components.swipeHorizontally
import com.app.mindfulwork.ui.motion.LocalReducedMotion
import com.app.mindfulwork.ui.theme.GeistSans
import com.app.mindfulwork.ui.theme.LocalGeistColors
import com.app.mindfulwork.util.AppIcons
import kotlinx.coroutines.launch
import java.util.Locale

private val Alphabet: List<Char> = listOf('#') + ('A'..'Z').toList()

private data class LetterBubble(val letter: Char, val centerYInRoot: Float)

private fun sectionLetter(label: String): Char {
    val first = label.trim().firstOrNull()?.uppercaseChar() ?: '#'
    return if (first in 'A'..'Z') first else '#'
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AllAppsScreen(
    apps: List<InstalledApp>,
    recentApps: List<InstalledApp>,
    hasUsagePermission: Boolean?,
    hideIcons: Boolean,
    wallpaperOpacity: Int,
    isOnHome: (InstalledApp) -> Boolean,
    isPinned: (InstalledApp) -> Boolean,
    canUninstall: (InstalledApp) -> Boolean,
    onBack: () -> Unit,
    onLaunch: (InstalledApp) -> Unit,
    onToggleHome: (InstalledApp) -> Unit,
    onTogglePin: (InstalledApp) -> Unit,
    onAppInfo: (InstalledApp) -> Unit,
    onUninstall: (InstalledApp) -> Unit,
    onRequestUsageAccess: () -> Unit,
    onSetLimit: (String, Int?) -> Unit = { _, _ -> },
    onViewUsage: (InstalledApp) -> Unit = {},
    appLimits: Map<String, Int> = emptyMap(),
    entranceProgress: Float? = null,
    scrubLetter: Char? = null
) {
    val colors = LocalGeistColors.current
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    var query by remember { mutableStateOf("") }
    var actionsFor by remember { mutableStateOf<InstalledApp?>(null) }
    var limitFor by remember { mutableStateOf<InstalledApp?>(null) }
    var showIndex by remember { mutableStateOf(false) }
    var indexMounted by remember { mutableStateOf(false) }
    var letterBubble by remember { mutableStateOf<LetterBubble?>(null) }
    var hostTop by remember { mutableFloatStateOf(0f) }
    fun openIndex() {
        letterBubble = null
        indexMounted = true
        showIndex = true
    }
    fun closeIndex() {
        showIndex = false
    }
    val filtered = remember(apps, query) {
        val q = query.trim().lowercase(Locale.getDefault())
        if (q.isEmpty()) apps
        else apps.filter {
            it.label.lowercase(Locale.getDefault()).contains(q) ||
                it.packageName.lowercase(Locale.getDefault()).contains(q)
        }
    }
    val grouped = remember(filtered) {
        filtered.groupBy { sectionLetter(it.label) }
            .toSortedMap(compareBy { if (it == '#') '@' else it })
    }
    val showRecent = query.isBlank() && hasUsagePermission != null
    val recentBlock = when {
        !showRecent -> 0
        hasUsagePermission == false || recentApps.isEmpty() -> 2
        else -> 1 + recentApps.size
    }
    val letterIndex = remember(grouped, recentBlock) {
        val map = mutableMapOf<Char, Int>()
        var index = recentBlock
        grouped.forEach { (letter, sectionApps) ->
            map[letter] = index
            index += 1 + sectionApps.size
        }
        map
    }
    val presentLetters = remember(grouped) { grouped.keys }
    val reducedMotion = LocalReducedMotion.current
    val entrance = remember {
        Animatable(entranceProgress ?: if (reducedMotion) 1f else 0f)
    }
    LaunchedEffect(entranceProgress, reducedMotion) {
        when {
            entranceProgress != null -> entrance.snapTo(entranceProgress.coerceIn(0f, 1f))
            reducedMotion -> entrance.snapTo(1f)
            entrance.value < 1f -> entrance.animateTo(1f, tween(360, easing = FastOutSlowInEasing))
        }
    }
    val timeline = entrance.value
    val motionIndex = remember(grouped, showRecent, hasUsagePermission, recentApps) {
        val map = HashMap<String, Int>()
        var index = 0
        if (showRecent) {
            map["recent-header"] = index++
            if (hasUsagePermission == false || recentApps.isEmpty()) {
                map["recent-note"] = index++
            } else {
                recentApps.forEach { map["recent-${it.id}"] = index++ }
            }
        }
        grouped.forEach { (letter, sectionApps) ->
            map["header-$letter"] = index++
            sectionApps.forEach { map[it.id] = index++ }
        }
        map
    }
    fun riseFor(key: String): Float = listEntranceProgress(motionIndex[key] ?: 8, timeline)

    fun jumpTo(letter: Char) {
        val target = letterIndex[letter] ?: return
        scope.launch {
            listState.scrollToItem(index = target, scrollOffset = 0)
        }
    }

    BackHandler(enabled = indexMounted) { closeIndex() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { hostTop = it.positionInRoot().y }
            .swipeHorizontally(
                enabled = actionsFor == null && limitFor == null && !indexMounted,
                onSwipeRight = onBack
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
                ScreenHeader(title = "All apps", onBack = onBack)
                SearchField(value = query, onValueChange = { query = it }, placeholder = "Search apps")
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 16.dp)
                    ) {
                        if (showRecent) {
                            item(key = "recent-header") {
                                Box(Modifier.rise(riseFor("recent-header"))) { SectionLabel("Recent") }
                            }
                            if (hasUsagePermission == false) {
                                item(key = "recent-permission") {
                                    Box(Modifier.rise(riseFor("recent-note"))) {
                                        RecentPermissionNote(onRequest = onRequestUsageAccess)
                                    }
                                }
                            } else if (recentApps.isEmpty()) {
                                item(key = "recent-empty") {
                                    Text(
                                        text = "Nothing opened recently.",
                                        color = colors.textMuted,
                                        fontFamily = GeistSans,
                                        fontSize = 13.sp,
                                        modifier = Modifier
                                            .rise(riseFor("recent-note"))
                                            .padding(horizontal = 24.dp, vertical = 10.dp)
                                    )
                                }
                            } else {
                                items(recentApps, key = { "recent-${it.id}" }) { app ->
                                    AppLine(
                                        label = app.label,
                                        icon = app.icon,
                                        iconId = app.id,
                                        hideIcons = hideIcons,
                                        rise = riseFor("recent-${app.id}"),
                                        onClick = { onLaunch(app) },
                                        onLongClick = { actionsFor = app }
                                    )
                                }
                            }
                        }
                        grouped.forEach { (letter, sectionApps) ->
                            stickyHeader(key = "header-$letter") {
                                LetterStrip(
                                    letter = letter,
                                    rise = riseFor("header-$letter"),
                                    onClick = { openIndex() }
                                )
                            }
                            items(sectionApps, key = { it.id }) { app ->
                                AppLine(
                                    label = app.label,
                                    icon = app.icon,
                                    iconId = app.id,
                                    hideIcons = hideIcons,
                                    rise = riseFor(app.id),
                                    onClick = { onLaunch(app) },
                                    onLongClick = { actionsFor = app }
                                )
                            }
                        }
                    }
                    if (query.isBlank() && !indexMounted) {
                        AlphabetRail(
                            present = presentLetters,
                            scrubLetter = scrubLetter,
                            onLetter = { jumpTo(it) },
                            onBubble = { letterBubble = it },
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .fillMaxHeight()
                                .padding(top = 4.dp, bottom = 4.dp)
                        )
                    }
                }
            }
        letterBubble?.let { bubble ->
            val y = with(density) { (bubble.centerYInRoot - hostTop).toDp() - 22.dp }
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 32.dp)
                    .offset(y = y)
                    .size(44.dp)
                    .clip(RoundedCornerShape(50))
                    .background(colors.textPrimary),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = bubble.letter.toString(),
                    color = colors.background,
                    fontFamily = GeistSans,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp
                )
            }
        }
        if (indexMounted && query.isBlank()) {
            LetterIndexOverlay(
                present = presentLetters,
                visible = showIndex,
                onLetter = { letter ->
                    closeIndex()
                    jumpTo(letter)
                },
                onDismiss = { closeIndex() },
                onHidden = {
                    indexMounted = false
                }
            )
        }
            actionsFor?.let { app ->
                AppActionSheet(
                    app = app,
                    onHome = isOnHome(app),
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
                    onDismiss = {
                        actionsFor = null
                    },
                    onSetLimit = {
                        limitFor = app
                        actionsFor = null
                    },
                    onViewUsage = {
                        onViewUsage(app)
                        actionsFor = null
                    }
                )
            }
            limitFor?.let { app ->
                AppLimitDialog(
                    label = app.label,
                    initial = appLimits[app.packageName],
                    onDismiss = { limitFor = null },
                    onSave = { minutes ->
                        onSetLimit(app.packageName, minutes)
                        limitFor = null
                    }
                )
            }
    }
}

@Composable
private fun LetterStrip(
    letter: Char,
    rise: Float,
    onClick: () -> Unit
) {
    val colors = LocalGeistColors.current
    Text(
        text = letter.toString(),
        color = colors.textPrimary,
        fontFamily = GeistSans,
        fontWeight = FontWeight.Medium,
        fontSize = 18.sp,
        modifier = Modifier
            .fillMaxWidth()
            .rise(rise)
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() },
                onClick = onClick
            )
            .padding(horizontal = 24.dp, vertical = 10.dp)
    )
}

@Composable
private fun LetterIndexOverlay(
    present: Set<Char>,
    visible: Boolean,
    onLetter: (Char) -> Unit,
    onDismiss: () -> Unit,
    onHidden: () -> Unit
) {
    val colors = LocalGeistColors.current
    val reducedMotion = LocalReducedMotion.current
    val progress = remember { Animatable(0f) }
    LaunchedEffect(visible, reducedMotion) {
        if (reducedMotion) {
            progress.snapTo(if (visible) 1f else 0f)
            if (!visible) onHidden()
            return@LaunchedEffect
        }
        if (visible) {
            progress.animateTo(1f, tween(durationMillis = 320, easing = FastOutSlowInEasing))
        } else {
            progress.animateTo(0f, tween(durationMillis = 240, easing = FastOutSlowInEasing))
            onHidden()
        }
    }
    val p = progress.value
    val gridAlpha = ((p - 0.08f) / 0.92f).coerceIn(0f, 1f)
    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = p }
                .background(colors.background.copy(alpha = 0.92f))
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    alpha = gridAlpha
                    translationY = (1f - p) * 18.dp.toPx()
                    val scale = 0.96f + 0.04f * p
                    scaleX = scale
                    scaleY = scale
                }
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() },
                    onClick = onDismiss
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 28.dp)
                    .clickable(
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() },
                        onClick = {}
                    )
                    .padding(horizontal = 8.dp, vertical = 18.dp)
            ) {
                Text(
                    text = "JUMP TO",
                    color = colors.textMuted,
                    fontFamily = GeistSans,
                    fontWeight = FontWeight.Medium,
                    fontSize = 11.sp,
                    letterSpacing = 1.4.sp,
                    modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 8.dp)
                )
                Alphabet.chunked(7).forEach { row ->
                    Row(modifier = Modifier.fillMaxWidth()) {
                        row.forEach { letter ->
                            val enabled = present.contains(letter)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable(
                                        enabled = enabled,
                                        indication = null,
                                        interactionSource = remember(letter) { MutableInteractionSource() },
                                        onClick = { onLetter(letter) }
                                    )
                                    .padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = letter.toString(),
                                    color = if (enabled) colors.textPrimary else colors.textMuted,
                                    fontFamily = GeistSans,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 16.sp
                                )
                            }
                        }
                        repeat(7 - row.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecentPermissionNote(onRequest: () -> Unit) {
    val colors = LocalGeistColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() },
                onClick = onRequest
            )
            .padding(horizontal = 24.dp, vertical = 10.dp)
    ) {
        Text(
            text = "Allow usage access to show apps you opened recently. The rest of this list still works.",
            color = colors.textMuted,
            fontFamily = GeistSans,
            fontSize = 13.sp
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Grant access",
            color = colors.textPrimary,
            fontFamily = GeistSans,
            fontWeight = FontWeight.Medium,
            fontSize = 15.sp
        )
    }
}

@Composable
private fun AlphabetRail(
    present: Set<Char>,
    onLetter: (Char) -> Unit,
    onBubble: (LetterBubble?) -> Unit,
    scrubLetter: Char? = null,
    modifier: Modifier = Modifier
) {
    val colors = LocalGeistColors.current
    val haptic = LocalHapticFeedback.current
    var active by remember { mutableStateOf<Char?>(null) }
    var railCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val shown = scrubLetter ?: active
    fun publish(coords: LayoutCoordinates?) {
        val letter = shown
        if (letter == null || coords == null || !coords.isAttached) {
            onBubble(null)
            return
        }
        val index = Alphabet.indexOf(letter)
        if (index < 0 || coords.size.height <= 0) {
            onBubble(null)
            return
        }
        val localY = coords.size.height * ((index + 0.5f) / Alphabet.size)
        onBubble(LetterBubble(letter, coords.positionInRoot().y + localY))
    }
    DisposableEffect(Unit) {
        onDispose { onBubble(null) }
    }
    LaunchedEffect(shown, railCoords) {
        publish(railCoords)
    }
    Box(
        modifier = modifier
            .width(28.dp)
            .onGloballyPositioned {
                railCoords = it
                publish(it)
            }
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .width(28.dp)
                .fillMaxHeight()
                .pointerInput(present, onLetter) {
                    fun letterAt(y: Float): Char? {
                        if (size.height <= 0f) return null
                        val letterIndex = (y / size.height * Alphabet.size)
                            .toInt()
                            .coerceIn(0, Alphabet.lastIndex)
                        return Alphabet[letterIndex]
                    }
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        var last: Char? = null
                        fun emit(y: Float) {
                            val letter = letterAt(y) ?: return
                            if (letter == last) return
                            last = letter
                            active = letter
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            if (present.contains(letter)) onLetter(letter)
                        }
                        emit(down.position.y)
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull() ?: break
                            change.consume()
                            if (!change.pressed) break
                            emit(change.position.y)
                        }
                        active = null
                    }
                },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Alphabet.forEach { letter ->
                val enabled = present.contains(letter)
                val highlighted = letter == shown
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = letter.toString(),
                        color = when {
                            highlighted -> colors.textPrimary
                            enabled -> colors.textPrimary
                            else -> colors.textMuted.copy(alpha = 0.35f)
                        },
                        fontFamily = GeistSans,
                        fontWeight = if (highlighted) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 10.sp,
                        modifier = Modifier
                            .wrapContentSize(unbounded = true)
                            .graphicsLayer {
                                val scale = if (highlighted) 1.6f else 1f
                                scaleX = scale
                                scaleY = scale
                            }
                    )
                }
            }
        }
    }
}

private fun Modifier.rise(progress: Float): Modifier = graphicsLayer {
    alpha = progress
    translationY = (1f - progress) * 28.dp.toPx()
}

@Composable
fun AppLine(
    label: String,
    icon: Drawable?,
    hideIcons: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    rise: Float = 1f,
    iconId: String = label
) {
    val colors = LocalGeistColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .rise(rise)
            .pointerInput(onClick, onLongClick) {
                detectTapGestures(
                    onTap = { onClick() },
                    onLongPress = { onLongClick?.invoke() }
                )
            }
            .padding(start = 24.dp, top = 10.dp, end = 56.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (!hideIcons && icon != null) {
            Image(
                bitmap = remember(iconId, icon) { AppIcons.bitmap(iconId, icon) },
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .padding(end = 10.dp)
                    .size(18.dp)
            )
        }
        Text(
            text = label,
            color = colors.textPrimary,
            fontFamily = GeistSans,
            fontWeight = FontWeight.Normal,
            fontSize = 15.sp
        )
    }
}
