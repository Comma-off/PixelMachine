package com.droiddeck.launcher.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt


private fun lerpF(a: Float, b: Float, t: Float) = a + (b - a) * t

internal enum class StepSide {
    Left,
    Right,
}

internal fun fitStepSide(preferred: StepSide, pill: Rect, hostWidth: Float, wanted: Float): StepSide {
    val leftRoom = pill.right
    val rightRoom = hostWidth - pill.left
    val room = if (preferred == StepSide.Left) leftRoom else rightRoom
    val other = if (preferred == StepSide.Left) rightRoom else leftRoom
    return if (room >= wanted || other <= room) preferred else if (preferred == StepSide.Left) StepSide.Right else StepSide.Left
}

internal fun stepReach(side: StepSide, pill: Rect, hostWidth: Float, width: Int): Pair<Float, Float> =
    if (side == StepSide.Left) pill.left to (pill.right - width).coerceAtLeast(0f)
    else pill.right to (pill.left + width).coerceAtMost(hostWidth)

internal class StepOutScope(private val items: List<Animatable<Float, AnimationVector1D>>, val first: FocusRequester, val open: Boolean, val maxHeight: Dp) {
    fun Modifier.stepItem(i: Int): Modifier = graphicsLayer {
        val v = items[i.coerceIn(0, items.lastIndex)].value
        alpha = v
        translationY = (1f - v) * 6.dp.toPx()
    }
}

internal object OpenMenus {
    val leave = ArrayList<(Boolean) -> Unit>()

    fun leaveAll(withPage: Boolean) = leave.toList().forEach { it(withPage) }
}

private val OutPull = 6.dp
private val OutBoxCorner = 16.dp
private val OutFillet = 10.dp

@Composable
internal fun StepOut(
    open: Boolean,
    pill: Rect,
    preferredSide: StepSide,
    accent: Color,
    onDismiss: () -> Unit,
    onClosed: () -> Unit,
    pillCorner: Dp? = null,
    maxWidth: Dp = 300.dp,
    items: Int = 4,
    handle: @Composable () -> Unit,
    content: @Composable StepOutScope.() -> Unit,
) = SolidSurfaces { StepOutPanel(open, pill, preferredSide, accent, onDismiss, onClosed, pillCorner, maxWidth, items, handle, content) }

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun StepOutPanel(
    open: Boolean,
    pill: Rect,
    preferredSide: StepSide,
    accent: Color,
    onDismiss: () -> Unit,
    onClosed: () -> Unit,
    pillCorner: Dp?,
    maxWidth: Dp,
    items: Int,
    handle: @Composable () -> Unit,
    content: @Composable StepOutScope.() -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val inputMode = LocalInputModeManager.current
    val edge = remember { Animatable(0f) }
    val bottom = remember { Animatable(0f) }
    val tint = remember { Animatable(0f) }
    val dim = remember { Animatable(0f) }
    val pieces = remember { List(items) { Animatable(0f) } }
    var grown by remember { mutableStateOf(false) }
    var measured by remember { mutableStateOf<IntSize?>(null) }
    val first = remember { FocusRequester() }
    var holdsFocus by remember { mutableStateOf(false) }
    val glide = LocalFocusGlide.current
    val opener = remember { arrayOfNulls<GlideSource>(1) }
    val openNow = androidx.compose.runtime.rememberUpdatedState(open)
    val dismissNow = androidx.compose.runtime.rememberUpdatedState(onDismiss)
    val leavesWithPage = remember { booleanArrayOf(false) }
    val presence = remember { Animatable(1f) }
    if (open) androidx.compose.runtime.DisposableEffect(Unit) {
        val leave = { withPage: Boolean ->
            opener[0] = null
            leavesWithPage[0] = withPage
            dismissNow.value()
        }
        OpenMenus.leave += leave
        onDispose { OpenMenus.leave -= leave }
    }
    var moving by remember { mutableStateOf(false) }
    val placed = remember { arrayOfNulls<Any>(3) }
    if (moving) VeilRing()
    val pull = with(density) { OutPull.toPx() }
    val corner = pillCorner?.let { with(density) { it.toPx() } } ?: minOf(pill.height, pill.width) / 2f

    BoxWithConstraints(Modifier.fillMaxSize().graphicsLayer { alpha = presence.value }) {
        val hostWidth = constraints.maxWidth.toFloat()
        val hostHeight = constraints.maxHeight.toFloat()
        val availableHeight = with(density) {
            maxOf(hostHeight - pill.bottom - pull, pill.top - pull).coerceAtLeast(44.dp.toPx()).toDp()
        }
        val up = measured?.let { pill.bottom + pull + it.height > hostHeight && pill.top - pull - it.height >= 0f } ?: false
        val wantedW = with(density) { maxWidth.toPx() }
        val side = fitStepSide(preferredSide, pill, hostWidth, wantedW)
        val room = if (side == StepSide.Left) pill.right else hostWidth - pill.left
        val maxW = wantedW.coerceAtMost(room).coerceAtLeast(pill.width)
        LaunchedEffect(open, measured, side, pill, hostWidth) {
            val moved = placed[0] == open && placed[1] == measured
            val flipped = placed[2] != null && placed[2] != side
            placed[0] = open; placed[1] = measured; placed[2] = side
            if (!open && !grown) { if (!moved) onClosed(); return@LaunchedEffect }
            val c = measured ?: return@LaunchedEffect
            val (rest, out) = stepReach(side, pill, hostWidth, c.width)
            if (grown && flipped) edge.snapTo(if (open) out else rest)
            val boxBottom = pill.bottom + pull + c.height
            if (open) {
                leavesWithPage[0] = false
                presence.snapTo(1f)
                if (!grown) {
                    opener[0] = glide?.current
                    edge.snapTo(rest); bottom.snapTo(pill.bottom); tint.snapTo(0f); dim.snapTo(0f)
                    pieces.forEach { it.snapTo(0f) }
                    grown = true
                }
                coroutineScope {
                    launch { dim.animateTo(1f, Motion.tw(260)) }
                    launch { tint.animateTo(1f, Motion.sp(0.8f, 500f)) }
                    moving = true
                    val down = launch { bottom.animateTo(boxBottom, Motion.sp(0.8f, 380f)) }
                    val across = launch { edge.animateTo(out, Motion.sp(0.8f, 380f)) }
                    launch { down.join(); across.join(); moving = false }
                    pieces.forEachIndexed { i, a ->
                        launch { delay(Motion.ms(260 + i * 55).toLong()); a.animateTo(1f, Motion.tw(220)) }
                    }
                }
            } else {
                opener[0]?.let { o -> if (inputMode.inputMode == InputMode.Keyboard) runCatching { o.requester.requestFocus() } }
                opener[0] = null
                if (leavesWithPage[0]) {
                    moving = true
                    presence.animateTo(0f, Motion.tw(160))
                } else coroutineScope {
                    pieces.forEach { launch { it.animateTo(0f, Motion.tw(90)) } }
                    launch { delay(Motion.ms(60).toLong()); dim.animateTo(0f, Motion.tw(300)) }
                    moving = true
                    launch { delay(Motion.ms(60).toLong()); edge.animateTo(rest, Motion.tw(240)) }
                    launch { delay(Motion.ms(60).toLong()); bottom.animateTo(pill.bottom, Motion.tw(240)) }
                    launch { delay(Motion.ms(200).toLong()); tint.animateTo(0f, Motion.tw(200)) }
                }
                grown = false
                moving = false
                onClosed()
            }
        }

        LaunchedEffect(open, measured) {
            if (!open || measured == null || inputMode.inputMode != InputMode.Keyboard) return@LaunchedEffect
            delay(Motion.ms(300).toLong())
            // Another focus group can hold on to focus for a few frames, so the request is repeated until it lands.
            repeat(30) {
                withFrameNanos { }
                if (holdsFocus) return@LaunchedEffect
                runCatching { first.requestFocus() }
            }
        }

        LaunchedEffect(open, grown, inputMode.inputMode) {
            if (open && grown && inputMode.inputMode == InputMode.Keyboard) { withFrameNanos { }; runCatching { first.requestFocus() } }
        }
        Box(
            Modifier.fillMaxSize().graphicsLayer { alpha = dim.value }.background(Color(0x59000000))
                .focusProperties { canFocus = false }
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, enabled = open, onClick = onDismiss),
        )
        val x = if (side == StepSide.Left) pill.right - (measured?.width?.toFloat() ?: maxW) else pill.left
        Column(
            modifier = Modifier
                .offset { IntOffset(x.roundToInt(), (if (up) pill.top - pull - (measured?.height ?: 0) else pill.bottom + pull).roundToInt()) }
                .widthIn(min = with(density) { pill.width.toDp() }, max = with(density) { maxW.toDp() })
                .heightIn(max = availableHeight)
                .onSizeChanged { if (measured != it) measured = it }
                .graphicsLayer {
                    val v = tint.value
                    alpha = v
                    scaleX = 0.86f + 0.14f * v
                    scaleY = 0.86f + 0.14f * v
                    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(if (side == StepSide.Left) 1f else 0f, if (up) 1f else 0f)
                }
                .clip(RoundedCornerShape(28.dp)).background(colors.surfaceVariant)
                .controllerBack(onDismiss)
                .onFocusChanged { holdsFocus = it.hasFocus }
                .focusProperties { exit = { if (openNow.value) FocusRequester.Cancel else FocusRequester.Default } }
                .focusGroup()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
        ) { androidx.compose.runtime.CompositionLocalProvider(LocalRowGapShown provides false) { StepOutScope(pieces, first, open, availableHeight).content() } }
    }
}

@Composable
internal fun StepChoice(
    label: String,
    modifier: Modifier = Modifier,
    danger: Boolean = false,
    icon: ImageVector? = null,
    trailing: String? = null,
    selected: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val pal = LocalPalette.current
    val src = remember { MutableInteractionSource() }
    val hot = rememberHot(src)
    val shape = RoundedCornerShape(28.dp)
    val accent = if (danger) colors.error else pal.signal
    Row(
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier.heightIn(min = 40.dp).clip(shape)
            .background(if (danger) colors.errorContainer else if (hot || selected) pal.selected else colors.surfaceVariant)
            .glideBorder(hot, shape, accent)
            .hoverable(src)
            .clickable(interactionSource = src, indication = LocalIndication.current, enabled = enabled, role = Role.Button, onClick = onClick)
            .controllerConfirm(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp),
    ) {
        if (icon != null) Icon(icon, null, tint = if (hot) accent else colors.onBackground, modifier = Modifier.size(20.dp))
        Text(
            label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = colors.onBackground,
            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = if (trailing != null) Modifier.weight(1f) else Modifier,
        )
        if (trailing != null) Text(trailing, fontSize = 12.sp, color = colors.onSurfaceVariant, maxLines = 1)
    }
}

@Composable
internal fun StepTile(
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    detail: String? = null,
    warning: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val pal = LocalPalette.current
    val src = remember { MutableInteractionSource() }
    val hot = rememberHot(src)
    val shape = RoundedCornerShape(28.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier.width(184.dp).height(IntrinsicSize.Min).clip(shape)
            .background(if (hot) pal.selected else colors.surfaceVariant)
            .glideBorder(hot, shape, pal.signal)
            .hoverable(src)
            .clickable(interactionSource = src, indication = LocalIndication.current, enabled = enabled, role = Role.Button, onClick = onClick)
            .controllerConfirm(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Icon(icon, null, tint = if (hot) pal.signal else colors.onBackground, modifier = Modifier.fillMaxHeight().aspectRatio(1f))
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = colors.onBackground, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (detail != null) Text(detail, fontSize = 12.sp, color = if (warning) colors.error else colors.onSurfaceVariant, maxLines = 2)
        }
    }
}

@Composable
internal fun StepOutScope.StepTitle(text: String) {
    Text(
        text, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground, maxLines = 1, overflow = TextOverflow.Ellipsis,
        modifier = Modifier.stepItem(0).padding(start = 4.dp, bottom = 10.dp),
    )
}

@Composable
internal fun StepList(content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp), content = content)
}
