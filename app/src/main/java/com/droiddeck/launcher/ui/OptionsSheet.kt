package com.droiddeck.launcher.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.droiddeck.launcher.R

/** A sheet over the page: up from the bottom on an upright screen, in from the end on a wide one. */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun SideSheet(open: Boolean, onClose: () -> Unit, returnFocus: FocusRequester?, tag: String, content: @Composable ColumnScope.() -> Unit) {
    val colors = MaterialTheme.colorScheme
    val input = LocalInputModeManager.current
    BackHandler(enabled = open) { onClose() }
    var wasOpen by remember { mutableStateOf(false) }
    LaunchedEffect(open) {
        if (open) wasOpen = true
        else if (wasOpen && returnFocus != null && input.inputMode == InputMode.Keyboard) focusSoon { returnFocus }
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val upright = maxHeight > maxWidth
        val width = minOf(600.dp, maxWidth * 0.92f)
        val height = maxHeight * 0.88f
        AnimatedVisibility(open, enter = fadeIn(Motion.tw(220)), exit = fadeOut(Motion.tw(200))) {
            Box(
                Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f))
                    .focusProperties { canFocus = false }
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onClose() },
            )
        }
        AnimatedVisibility(
            open, modifier = Modifier.align(if (upright) Alignment.BottomCenter else Alignment.CenterEnd),
            enter = if (upright) slideInVertically(Motion.sp(0.85f, 380f)) { it } else slideInHorizontally(Motion.sp(0.85f, 380f)) { it },
            exit = if (upright) slideOutVertically(Motion.tw(220)) { it } else slideOutHorizontally(Motion.tw(220)) { it },
        ) {
            val inside = remember { FocusRequester() }
            var holds by remember { mutableStateOf(false) }
            val pad = LocalInputModeManager.current.inputMode == InputMode.Keyboard
            // Focus (and its ring) only matters to a controller: opened by touch the sheet waits until one is picked up.
            LaunchedEffect(pad) {
                if (!pad) return@LaunchedEffect
                repeat(60) {
                    withFrameNanos { }
                    if (holds || !open || Steps.open) return@LaunchedEffect
                    runCatching { inside.requestFocus() }
                }
            }
            Column(
                (if (upright) Modifier.fillMaxWidth().height(height) else Modifier.width(width).fillMaxHeight().padding(12.dp))
                    .onFocusChanged { holds = it.hasFocus }
                    .focusRequester(inside)
                    .focusProperties { exit = { if (open && !Steps.open) FocusRequester.Cancel else FocusRequester.Default } }
                    .focusGroup()
                    .clip(if (upright) RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp) else RoundedCornerShape(32.dp))
                    .background(colors.background).blockTouches()
                    .padding(horizontal = 18.dp).padding(top = if (upright) 10.dp else 16.dp, bottom = if (upright) 0.dp else 12.dp).testTag(tag),
            ) {
                if (upright) Box(Modifier.align(Alignment.CenterHorizontally).padding(bottom = 10.dp).size(36.dp, 4.dp).clip(CircleShape).background(colors.onSurfaceVariant.copy(alpha = 0.5f)))
                content()
            }
        }
    }
}

/** The settings behind a start page's split button, one tab at a time. A hop into another page comes back to [key]'s sheet. */
@Composable
internal fun OptionsSheet(
    key: String, title: String, tabs: List<Pair<String, String>>, open: Boolean, onOpen: (Boolean) -> Unit, returnFocus: FocusRequester,
    closeTag: String = "sheet-close", rows: @Composable (tab: String) -> Unit,
) {
    var tab by rememberSaveable(key) { mutableStateOf(0) }
    val front = LocalFrontFocus.current
    val input = LocalInputModeManager.current
    LaunchedEffect(Unit) {
        val back = Hops.restore ?: return@LaunchedEffect
        if (back.surface != HOP_SURFACE_SHEET || back.rail != key) return@LaunchedEffect
        Hops.restore = null
        tab = tabs.indexOfFirst { it.first == back.tab }.coerceAtLeast(0)
        onOpen(true)
        if (input.inputMode == InputMode.Keyboard) focusSoon { front?.items?.get(back.control) ?: FocusRequester.Default }
    }
    val shown = tab.coerceIn(0, tabs.lastIndex)
    val layout = rememberLauncherTabLayout()
    val orientation = androidx.compose.ui.platform.LocalConfiguration.current.orientation
    val chips = remember(tabs.size) { List(tabs.size) { FocusRequester() } }
    val settled = remember { SheetBeat(listOf(Animatable(1f))) }
    SideSheet(open, onClose = { onOpen(false) }, returnFocus = returnFocus, tag = "options-sheet") {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
            Text(title, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onBackground, maxLines = 1, modifier = Modifier.weight(1f))
            Box(Modifier.testTag(closeTag).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onOpen(false) }.focusProperties { canFocus = false }) {
                SmallIconButton(Icons.Filled.Close, stringResource(R.string.common_close), tint = MaterialTheme.colorScheme.onSurfaceVariant) { onOpen(false) }
            }
        }
        SheetChips(tabs.map { it.second }, shown, chips, useDropdown = { width -> layout.usesLiftSheetDropdown(width, tabs.size, orientation) }) { tab = it }
        AnimatedContent(
            shown, transitionSpec = { fadeIn(Motion.tw(220, 60)) togetherWith fadeOut(Motion.tw(120)) },
            modifier = Modifier.weight(1f).fillMaxWidth().padding(top = 8.dp), label = "optionsTab",
        ) { at ->
            CompositionLocalProvider(LocalSheetBeat provides settled) {
                Column(Modifier.fillMaxSize().focusGroup().verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) { tabs.getOrNull(at)?.let { rows(it.first) } }
            }
        }
    }
}
