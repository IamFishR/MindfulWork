package com.app.mindfulwork.ui.apps

import android.graphics.drawable.Drawable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.app.mindfulwork.data.InstalledApp
import com.app.mindfulwork.ui.components.ScreenHeader
import com.app.mindfulwork.ui.components.SearchField
import com.app.mindfulwork.ui.components.swipeHorizontally
import com.app.mindfulwork.ui.theme.GeistSans
import com.app.mindfulwork.ui.theme.LocalGeistColors
import kotlinx.coroutines.launch
import java.util.Locale

private val Alphabet: List<Char> = listOf('#') + ('A'..'Z').toList()

private fun sectionLetter(label: String): Char {
    val first = label.trim().firstOrNull()?.uppercaseChar() ?: '#'
    return if (first in 'A'..'Z') first else '#'
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AllAppsScreen(
    apps: List<InstalledApp>,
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
    onUninstall: (InstalledApp) -> Unit
) {
    val colors = LocalGeistColors.current
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var actionsFor by remember { mutableStateOf<InstalledApp?>(null) }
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
    val letterIndex = remember(grouped) {
        val map = mutableMapOf<Char, Int>()
        var index = 0
        grouped.forEach { (letter, sectionApps) ->
            map[letter] = index
            index += 1 + sectionApps.size
        }
        map
    }
    val presentLetters = remember(grouped) { grouped.keys }
    val dimAlpha = wallpaperOpacity.coerceIn(0, 100) / 100f

    Box(
        modifier = Modifier
            .fillMaxSize()
            .swipeHorizontally(enabled = actionsFor == null, onSwipeRight = onBack)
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
                        contentPadding = PaddingValues(end = 32.dp, bottom = 16.dp)
                    ) {
                        grouped.forEach { (letter, sectionApps) ->
                            stickyHeader(key = "header-$letter") {
                                Text(
                                    text = letter.toString(),
                                    color = colors.textPrimary,
                                    fontFamily = GeistSans,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 18.sp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .then(
                                            if (dimAlpha > 0f) {
                                                Modifier.background(colors.background.copy(alpha = dimAlpha))
                                            } else {
                                                Modifier
                                            }
                                        )
                                        .padding(horizontal = 24.dp, vertical = 8.dp)
                                )
                            }
                            items(sectionApps, key = { it.id }) { app ->
                                AppLine(
                                    label = app.label,
                                    icon = app.icon,
                                    hideIcons = hideIcons,
                                    onClick = { onLaunch(app) },
                                    onLongClick = { actionsFor = app }
                                )
                            }
                        }
                    }
                    if (query.isBlank()) {
                        AlphabetRail(
                            present = presentLetters,
                            onLetter = { letter ->
                                val target = letterIndex[letter] ?: return@AlphabetRail
                                scope.launch {
                                    listState.scrollToItem(
                                        index = target,
                                        scrollOffset = 0
                                    )
                                }
                            },
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .fillMaxHeight()
                                .padding(top = 4.dp, bottom = 4.dp)
                        )
                    }
                }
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
                    onDismiss = { actionsFor = null }
                )
            }
    }
}

@Composable
private fun AlphabetRail(
    present: Set<Char>,
    onLetter: (Char) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalGeistColors.current
    Column(
        modifier = modifier
            .width(28.dp)
            .pointerInput(present, onLetter) {
                fun letterAt(y: Float): Char? {
                    if (size.height <= 0f) return null
                    val index = (y / size.height * Alphabet.size)
                        .toInt()
                        .coerceIn(0, Alphabet.lastIndex)
                    return Alphabet[index]
                }
                awaitEachGesture {
                    val down = awaitFirstDown()
                    var last: Char? = null
                    fun emit(y: Float) {
                        val letter = letterAt(y) ?: return
                        if (letter != last && present.contains(letter)) {
                            last = letter
                            onLetter(letter)
                        }
                    }
                    emit(down.position.y)
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull() ?: break
                        change.consume()
                        if (!change.pressed) break
                        emit(change.position.y)
                    }
                }
            },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Alphabet.forEach { letter ->
            val enabled = present.contains(letter)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = letter.toString(),
                    color = if (enabled) colors.textPrimary else colors.textMuted.copy(alpha = 0.35f),
                    fontFamily = GeistSans,
                    fontWeight = FontWeight.Medium,
                    fontSize = 10.sp
                )
            }
        }
    }
}

@Composable
fun AppLine(
    label: String,
    icon: Drawable?,
    hideIcons: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null
) {
    val colors = LocalGeistColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pointerInput(onClick, onLongClick) {
                detectTapGestures(
                    onTap = { onClick() },
                    onLongPress = { onLongClick?.invoke() }
                )
            }
            .padding(horizontal = 24.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (!hideIcons && icon != null) {
            val bmp = remember(icon) { icon.toBitmap() }
            Image(
                bitmap = bmp.asImageBitmap(),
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
