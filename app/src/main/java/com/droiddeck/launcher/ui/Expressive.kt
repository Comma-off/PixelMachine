package com.droiddeck.launcher.ui

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal val ConnectedGap = 2.dp
private val ConnectedOuter = 24.dp
private val ConnectedInner = 8.dp

/** One button of a connected group: round outside, tight against its neighbours, and a full pill once chosen. */
@Composable
internal fun connectedShape(index: Int, count: Int, selected: Boolean, pressed: Boolean = false): RoundedCornerShape {
    val round = selected && !pressed
    val start by animateDpAsState(if (round || (index == 0 && !pressed)) ConnectedOuter else ConnectedInner, Motion.sp(0.7f, 800f), label = "connectedStart")
    val end by animateDpAsState(if (round || (index == count - 1 && !pressed)) ConnectedOuter else ConnectedInner, Motion.sp(0.7f, 800f), label = "connectedEnd")
    fun Dp.held() = coerceAtLeast(0.dp)
    return RoundedCornerShape(topStart = start.held(), bottomStart = start.held(), topEnd = end.held(), bottomEnd = end.held())
}

/** Off where rows lie straight on a sheet, with no card to cut into segments. */
internal val LocalRowGapShown = compositionLocalOf { true }

@Composable
internal fun RowChevron(tint: Color = MaterialTheme.colorScheme.onSurfaceVariant) =
    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp))

/** The page showing between a group's rows, with the rows' corners rounded against it, so each reads as a segment. */
@Composable
internal fun RowGap(modifier: Modifier = Modifier) {
    if (!LocalRowGapShown.current) return
    val page = LocalPalette.current.background
    val path = remember { Path() }
    Canvas(modifier.fillMaxWidth().height(ConnectedGap)) {
        val r = 6.dp.toPx()
        drawRect(page)
        fun notch(x: Float, y: Float, dx: Float, dy: Float) {
            path.rewind()
            path.moveTo(x, y)
            path.lineTo(x + dx * r, y)
            path.quadraticTo(x, y, x, y + dy * r)
            path.close()
            drawPath(path, page)
        }
        notch(0f, 0f, 1f, -1f)
        notch(size.width, 0f, -1f, -1f)
        notch(0f, size.height, 1f, 1f)
        notch(size.width, size.height, -1f, 1f)
    }
}

/** How far a button's end is squared off to meet the trailing half of a split button, 0..1. */
internal val LocalSplitLead = compositionLocalOf { 0f }

private val SplitInner = 8.dp

@Composable
internal fun splitLeadShape(pressed: Boolean, split: Float): RoundedCornerShape {
    val round by animateFloatAsState(if (pressed) 24f else 50f, Motion.sp(0.6f, 800f), label = "splitLead")
    return RoundedCornerShape(
        topStartPercent = round.coerceIn(0f, 50f).toInt(), bottomStartPercent = round.coerceIn(0f, 50f).toInt(),
        topEndPercent = (round + (12f - round) * split).coerceIn(0f, 50f).toInt(), bottomEndPercent = (round + (12f - round) * split).coerceIn(0f, 50f).toInt(),
    )
}

/** The trailing half of a split button. */
@Composable
internal fun SplitTrail(
    description: String, height: Dp, modifier: Modifier = Modifier, focused: Boolean = false, down: Boolean = false,
    pull: () -> Float = { 0f }, onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val pal = LocalPalette.current
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val hot = rememberHot(src) || focused
    val inner by animateDpAsState(if (pressed) 20.dp else SplitInner, Motion.sp(0.6f, 800f), label = "splitInner")
    val shape = RoundedCornerShape(topStart = inner.coerceAtLeast(0.dp), bottomStart = inner.coerceAtLeast(0.dp), topEnd = height / 2, bottomEnd = height / 2)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(width = 56.dp, height = height).clip(shape).background(pal.primary2)
            .glideBorder(hot, shape, pal.signal, hotFillAlpha = 0f)
            .hoverable(src)
            .clickable(interactionSource = src, indication = LocalIndication.current, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
    ) {
        Icon(
            Icons.Filled.KeyboardArrowUp, null, tint = colors.onPrimary,
            modifier = Modifier.padding(end = 4.dp).size(26.dp).rotate(if (down) 180f else 0f).graphicsLayer { translationY = -pull() },
        )
    }
}

/** What a page shows before there is anything to list. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun EmptyState(icon: ImageVector, text: String, modifier: Modifier = Modifier, action: (@Composable () -> Unit)? = null) {
    val colors = MaterialTheme.colorScheme
    Column(
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 28.dp),
    ) {
        Box(Modifier.size(112.dp).clip(MaterialShapes.Cookie9Sided.toShape()).background(colors.secondaryContainer), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = colors.onSecondaryContainer, modifier = Modifier.size(48.dp))
        }
        Text(
            text, fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.Medium, color = colors.onSurfaceVariant, textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 420.dp),
        )
        action?.invoke()
    }
}
