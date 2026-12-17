package com.droiddeck.launcher.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.droiddeck.launcher.R
import com.droiddeck.launcher.frontend.Library

internal val HeroShape = RoundedCornerShape(36.dp)
private val TileShape = RoundedCornerShape(28.dp)

/** A start page: a hero card with the page's main action, then whatever the page lists, scrolling together. */
@Composable
internal fun StartPage(modifier: Modifier, content: @Composable BoxWithConstraintsScope.(wide: Boolean) -> Unit) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        val wide = maxWidth >= 640.dp
        val page = this
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                .padding(horizontal = if (wide) 24.dp else 16.dp).padding(top = if (wide) 20.dp else 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(if (wide) 20.dp else 24.dp),
        ) { page.content(wide) }
    }
}

/** The large tinted card a start page opens with; [art] sits behind at the end, [content] at the bottom start. */
@Composable
internal fun HeroCard(modifier: Modifier, art: @Composable BoxWithConstraintsScope.() -> Unit, content: @Composable () -> Unit) {
    val colors = MaterialTheme.colorScheme
    BoxWithConstraints(modifier.clip(HeroShape).background(colors.primaryContainer)) {
        art()
        Column(
            Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) { content() }
    }
}

/** Recent games cut into Material shapes, or plain shapes while there are none. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun BoxWithConstraintsScope.ShapeArt(art: List<Any>, marks: List<ImageVector>) {
    val colors = MaterialTheme.colorScheme
    val still = Motion.scale == 0f
    val turn by if (still) remember { mutableStateOf(0f) } else rememberInfiniteTransition(label = "heroShapes")
        .animateFloat(0f, 360f, infiniteRepeatable(tween(90_000, easing = LinearEasing), RepeatMode.Restart), label = "heroTurn")
    val shapes = listOf(MaterialShapes.Cookie9Sided.toShape(), MaterialShapes.Clover4Leaf.toShape(), MaterialShapes.Sunny.toShape())
    val fills = listOf(colors.primary to colors.onPrimary, colors.tertiary to colors.onTertiary, colors.secondary to colors.onSecondary)
    val tall = maxHeight > maxWidth * 0.8f
    val big = if (tall) minOf(maxWidth * 0.5f, maxHeight * 0.42f) else minOf(maxHeight * 0.62f, maxWidth * 0.34f)
    val spots = if (tall) listOf(Triple(maxWidth - big - 20.dp, 20.dp, big), Triple(20.dp, 24.dp, big * 0.72f), Triple(maxWidth - big * 1.45f - 20.dp, 20.dp + big * 0.66f, big * 0.5f))
        else listOf(Triple(maxWidth - big - 20.dp, 18.dp, big), Triple(maxWidth - big * 1.72f - 20.dp, 22.dp, big * 0.68f), Triple(maxWidth - big * 0.6f - 18.dp, maxHeight - big * 0.56f - 16.dp, big * 0.56f))
    spots.forEachIndexed { i, (x, y, side) ->
        val (fill, ink) = fills[i]
        val angle = { if (i % 2 == 0) turn else -turn }
        Box(
            Modifier.offset(x, y).size(side).graphicsLayer { rotationZ = angle() }.clip(shapes[i]).background(fill),
            contentAlignment = Alignment.Center,
        ) {
            val upright = Modifier.graphicsLayer { rotationZ = -angle() }
            art.getOrNull(i)?.let { AsyncImage(it, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize().graphicsLayer { rotationZ = -angle(); scaleX = 1.3f; scaleY = 1.3f }) }
                ?: marks.getOrNull(i)?.let { Icon(it, null, tint = ink, modifier = upright.size(side * 0.42f)) }
        }
    }
}

/** A split button: the page's main action, and its options behind the arrow. */
@Composable
internal fun SplitAction(openTag: String, onOptions: () -> Unit, trailFocus: FocusRequester? = null, button: @Composable () -> Unit) {
    val density = LocalDensity.current
    var height by remember { mutableStateOf(0) }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(ConnectedGap)) {
        Box(Modifier.onSizeChanged { height = it.height }) { CompositionLocalProvider(LocalSplitLead provides 1f) { button() } }
        if (height > 0) SplitTrail(
            stringResource(R.string.sheet_lip), with(density) { height.toDp() },
            modifier = (trailFocus?.let { Modifier.focusRequester(it) } ?: Modifier).testTag(openTag).controllerConfirm(onClick = onOptions),
            onClick = onOptions,
        )
    }
}

/** Says that a new version of the app is out. The card opens its page, and the button also starts the update. */
@Composable
internal fun UpdateCard(version: String, stage: String?, percent: Int, onOpen: () -> Unit, onUpdate: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val pal = LocalPalette.current
    val src = remember { MutableInteractionSource() }
    val hot = rememberHot(src)
    val detail = when {
        stage == null -> stringResource(R.string.upd_droiddeck_version, version)
        percent >= 0 -> stringResource(R.string.upd_stage_percent, stage, percent)
        else -> stringResource(R.string.upd_stage, stage)
    }
    Row(
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxWidth().paneItem("home:update").testTag("home-update").clip(TileShape).background(colors.tertiaryContainer)
            .glideBorder(hot, TileShape, pal.signal)
            .hoverable(src).clickable(interactionSource = src, indication = LocalIndication.current, role = Role.Button, onClick = onOpen)
            .controllerConfirm(onClick = onOpen)
            .padding(16.dp),
    ) {
        Icon(updatesIcon(BuildKind.STABLE), null, tint = colors.onTertiaryContainer, modifier = Modifier.size(28.dp))
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.upd_available), fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = colors.onTertiaryContainer)
            Text(detail, fontSize = 14.sp, color = colors.onTertiaryContainer)
        }
        if (stage == null) PrimaryButton(stringResource(R.string.common_update), modifier = Modifier.testTag("home-update-install"), onClick = onUpdate)
    }
}

@Composable
internal fun StartHeading(text: String, trailing: @Composable RowScope.() -> Unit = {}) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth().padding(start = 4.dp)) {
        Text(text, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground, maxLines = 1, modifier = Modifier.weight(1f))
        trailing()
    }
}

/** A place the home page leads to: its icon in a Material shape over its name. */
@Composable
internal fun PlaceTile(
    label: String, icon: ImageVector, shape: Shape, fill: Color, ink: Color, modifier: Modifier = Modifier,
    detail: String? = null, badge: Boolean = false, id: String, onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val pal = LocalPalette.current
    val src = remember { MutableInteractionSource() }
    val hot = rememberHot(src)
    val pressed by src.collectIsPressedAsState()
    val corner by androidx.compose.animation.core.animateDpAsState(if (pressed) 18.dp else 28.dp, Motion.sp(0.6f, 800f), label = "tileCorner")
    val tile = RoundedCornerShape(corner.coerceAtLeast(0.dp))
    Row(
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.paneItem(id).testTag(id).heightIn(min = 72.dp).clip(tile).background(colors.surface)
            .glideBorder(hot, tile, pal.signal)
            .hoverable(src).clickable(interactionSource = src, indication = LocalIndication.current, role = Role.Button, onClick = onClick)
            .controllerConfirm(onClick = onClick)
            .padding(12.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Box(Modifier.size(48.dp).clip(shape).background(fill), contentAlignment = Alignment.Center) { Icon(icon, null, tint = ink, modifier = Modifier.size(24.dp)) }
            if (badge) Box(Modifier.align(Alignment.TopEnd).size(12.dp).clip(RoundedCornerShape(50)).background(pal.warning))
        }
        Column(Modifier.weight(1f)) {
            Text(label, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = colors.onBackground, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (detail != null) Text(detail, fontSize = 12.sp, color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun placeShape(i: Int): Shape = when (i % 4) {
    0 -> MaterialShapes.Cookie6Sided
    1 -> MaterialShapes.Clover4Leaf
    2 -> MaterialShapes.Pentagon
    else -> MaterialShapes.Sunny
}.toShape()

@Composable
internal fun placeTint(i: Int): Pair<Color, Color> = MaterialTheme.colorScheme.run {
    when (i % 3) {
        0 -> tertiaryContainer to onTertiaryContainer
        1 -> primaryContainer to onPrimaryContainer
        else -> secondaryContainer to onSecondaryContainer
    }
}

private val HOME_PLACES = listOf("desktop", "downloads", "components", "storage")

@Composable
internal fun HomePlaces(s: FrontEndState, a: FrontEndActions, columns: Int, modifier: Modifier = Modifier) {
    val show = LocalShowSection.current
    val keys = HOME_PLACES.filter { NavTabs.available(s, it) && NavTabs.place(s, it) != TabPlace.HIDDEN }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        keys.withIndex().chunked(columns).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { (i, key) ->
                    val (label, icon) = railLabelIcon(key)
                    val (fill, ink) = placeTint(i)
                    val count = railCount(s, key)
                    PlaceTile(
                        stringResource(label), icon, placeShape(i), fill, ink, Modifier.weight(1f),
                        detail = count.takeIf { it > 0 }?.toString(), badge = railBadge(s, key), id = "home:$key",
                    ) { if (key == "components") a.onComponents(true) else show(key) }
                }
                repeat(columns - row.size) { Box(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
internal fun RecentGames(games: List<Library.SteamGame>, wide: Boolean) {
    val show = LocalShowSection.current
    val width = if (wide) 124.dp else 132.dp
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        games.forEach { g ->
            androidx.compose.runtime.key(g.appId) { RecentGame(g, width) { show("app:${g.appId}") } }
        }
    }
}

@Composable
private fun RecentGame(g: Library.SteamGame, width: Dp, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val pal = LocalPalette.current
    val src = remember { MutableInteractionSource() }
    val hot = rememberHot(src)
    val pressed by src.collectIsPressedAsState()
    val corner by androidx.compose.animation.core.animateDpAsState(if (pressed) 14.dp else 24.dp, Motion.sp(0.6f, 800f), label = "gameCorner")
    val shape = RoundedCornerShape(corner.coerceAtLeast(0.dp))
    Column(Modifier.width(width), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            Modifier.fillMaxWidth().paneItem("home:game:${g.appId}").clip(shape).glideBorder(hot, shape, pal.signal)
                .hoverable(src).clickable(interactionSource = src, indication = LocalIndication.current, role = Role.Button, onClickLabel = g.name, onClick = onClick)
                .controllerConfirm(onClick = onClick),
        ) { ArtCard(g.name, null, g.art, null, hot = false, capsule = true, chip = null, showDetail = false, nameBelow = true) {} }
        Text(g.name, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = colors.onBackground, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 4.dp))
    }
}
