package com.droiddeck.launcher.ui

import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.platform.testTag
import com.droiddeck.launcher.R
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.focus.focusRequester
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.key
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.DataObject
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SdStorage
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import com.droiddeck.launcher.session.SessionPrefs
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onPlaced
import com.droiddeck.launcher.core.PhantomProcessLimit

internal val AttentionAmber: Color @Composable get() = LocalPalette.current.warning

@Composable
internal fun BottomBar(
    s: FrontEndState, selected: String,
    onSelect: (String) -> Unit, onFocusSelect: (String) -> Unit, a: FrontEndActions, modifier: Modifier,
) {
    val shown = Hops.railPreview ?: selected
    val keys = navigationKeys(s)
    val barContext = LocalContext.current
    remember { RailLabels.load(barContext) }
    val needsAttention = setupNeedsAttention(s)
    val downloadsAt = if ("downloads" in NavTabs.more(s)) NavTabs.MORE else "downloads"
    Row(
        modifier.fillMaxWidth().background(if (LocalFrost.current != null) Color.Transparent else MaterialTheme.colorScheme.background)
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        BoxWithConstraints(Modifier.weight(1f).clip(RoundedCornerShape(40.dp)).background(MaterialTheme.colorScheme.surfaceVariant)) {
            val room = maxWidth
            Row(
                Modifier.horizontalScroll(rememberScrollState()).widthIn(min = room).selectableGroup().padding(8.dp),
                horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically,
            ) {
                for (key in keys) key(key) {
                    val (label, base) = railLabelIcon(key)
                    BarItem(
                        stringResource(label), if (key == NavTabs.MORE && MoreTabs.inside) Icons.AutoMirrored.Outlined.ArrowBack else base, key,
                        current = shown == key, named = RailLabels.shown, badge = railBadge(s, key, needsAttention), count = railCount(s, key),
                        modifier = Modifier.onGloballyPositioned {
                            Hops.railBounds[key] = it.boundsInRoot()
                            if (key == downloadsAt) StoresMotion.downloadsChip = it.boundsInRoot()
                        },
                        onFocus = { onFocusSelect(key) },
                    ) { onSelect(key) }
                }
            }
        }
        if (s.running != null) ResumeRailItem(s.running, compact = true, iconOnly = true, onResume = a.onResume)
    }
}

/** A destination of the bottom bar: an icon, which grows into a filled pill with its name while it is the current one. */
@Composable
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
private fun BarItem(
    label: String, icon: ImageVector, key: String, current: Boolean, named: Boolean, badge: Boolean, count: Int,
    modifier: Modifier, onFocus: () -> Unit, onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val pal = LocalPalette.current
    val frontFocus = LocalFrontFocus.current
    val src = remember { MutableInteractionSource() }
    val focused by src.collectIsFocusedAsState()
    val hovered by src.collectIsHoveredAsState()
    val pressed by src.collectIsPressedAsState()
    if (frontFocus != null) LaunchedEffect(focused) {
        if (focused) {
            frontFocus.focusedRail = key
            onFocus()
        } else if (frontFocus.focusedRail == key) frontFocus.focusedRail = null
    }
    val ink by animateColorAsState(if (current) pal.onSignal else if (focused || hovered) colors.onBackground else colors.onSurfaceVariant, Motion.tw(220), label = "barInk")
    val fill by animateColorAsState(
        if (current) pal.signal else if (focused || hovered || pressed) colors.onBackground.copy(alpha = 0.10f) else Color.Transparent, Motion.tw(220), label = "barFill",
    )
    val corner by animateFloatAsState(if (pressed) 18f else 32f, Motion.sp(0.6f, 800f), label = "barCorner")
    val shape = RoundedCornerShape(corner.coerceAtLeast(0f).dp)
    val reveal = remember { BringIntoViewRequester() }
    LaunchedEffect(current) { if (current) reveal.bringIntoView() }
    Row(
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
        modifier = Modifier
            .then(if (frontFocus != null) Modifier.focusRequester(frontFocus.railFor(key)) else Modifier)
            .testTag("rail-$key").then(modifier)
            .landingPop(Hops.railLanded[key] ?: 0)
            .bringIntoViewRequester(reveal)
            .height(64.dp).widthIn(min = 56.dp).clip(shape).background(fill)
            .glideBorder(focused, shape, if (current) colors.onBackground else pal.signal)
            .hoverable(src)
            .selectable(selected = current, interactionSource = src, indication = LocalIndication.current, role = Role.Tab, onClick = onClick)
            .then(if (current && named) Modifier else Modifier.semantics { contentDescription = label })
            .padding(horizontal = if (current && named) 20.dp else 14.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            androidx.compose.animation.Crossfade(icon, animationSpec = Motion.tw(220), label = "barIcon") { Icon(it, contentDescription = null, tint = ink, modifier = Modifier.size(28.dp)) }
            if (badge) Box(Modifier.align(Alignment.TopEnd).size(9.dp).clip(CircleShape).background(pal.warning))
            if (count > 0) Text(
                if (count > 9) "9+" else count.toString(),
                fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.Bold, color = if (current) pal.signal else pal.onSignal, maxLines = 1,
                modifier = Modifier.align(Alignment.TopEnd).offset(x = 8.dp, y = (-6).dp)
                    .landingPop().clip(CircleShape).background(if (current) pal.onSignal else pal.signal).padding(horizontal = 5.dp, vertical = 1.dp),
            )
        }
        AnimatedVisibility(
            current && named,
            enter = androidx.compose.animation.expandHorizontally(Motion.sp(0.75f, 500f)) + fadeIn(Motion.tw(200, 60)),
            exit = androidx.compose.animation.shrinkHorizontally(Motion.tw(180)) + fadeOut(Motion.tw(90)),
        ) {
            Text(
                label, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 10.dp).widthIn(max = 140.dp),
            )
        }
    }
}

internal fun navigationKeys(s: FrontEndState) = NavTabs.bar(s)

internal object RailLabels {
    var shown by mutableStateOf(true)
        private set

    fun load(context: android.content.Context) {
        shown = SessionPrefs.railLabels(context)
    }

    fun set(context: android.content.Context, show: Boolean) {
        shown = show
        SessionPrefs.setRailLabels(context, show)
    }
}

private val RailLabelled = 54.dp

/** Plays Steam from any page; the home page has its own button, so it stays away there. */
@Composable
private fun RailPlay(elsewhere: Boolean, enabled: Boolean, onPlay: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val label = stringResource(R.string.games_play_steam)
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val corner by animateFloatAsState(if (pressed) 12f else 20f, Motion.sp(0.6f, 800f), label = "fabCorner")
    // The slot stays while the button is away, so the destinations never move.
    Box(Modifier.size(width = 56.dp, height = 64.dp)) { AnimatedVisibility(elsewhere, enter = fadeIn(Motion.tw(220)) + androidx.compose.animation.scaleIn(Motion.sp(0.7f), initialScale = 0.6f), exit = fadeOut(Motion.tw(160)) + androidx.compose.animation.scaleOut(Motion.tw(160), targetScale = 0.6f)) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(bottom = 8.dp).size(56.dp).clip(RoundedCornerShape(corner.coerceAtLeast(0f).dp))
                .background(if (enabled) colors.primaryContainer else colors.surfaceVariant)
                .focusProperties { canFocus = false }
                .clickable(interactionSource = src, indication = LocalIndication.current, enabled = enabled, role = Role.Button, onClick = onPlay)
                .testTag("rail-play").semantics { contentDescription = label },
        ) { Icon(Icons.Filled.PlayArrow, null, tint = if (enabled) colors.onPrimaryContainer else colors.onSurfaceVariant, modifier = Modifier.size(28.dp)) }
    } }
}

@Composable
internal fun SideRail(
    s: FrontEndState, selected: String,
    onSelect: (String) -> Unit, onFocusSelect: (String) -> Unit, a: FrontEndActions, modifier: Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val compact = LocalConfiguration.current.screenHeightDp < 420
    val railContext = LocalContext.current
    remember { RailLabels.load(railContext) }
    val labelled = !isNarrowScreen() && RailLabels.shown
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.width(if (labelled) 88.dp else 72.dp).background(colors.background).padding(vertical = if (compact) 8.dp else 12.dp),
    ) {
        val count = navigationKeys(s).size
        if (s.running == null) RailPlay(elsewhere = selected != "steam", enabled = !s.busy, onPlay = a.onPlay)
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
        val each = maxHeight / count - 4.dp
        val iconOnly = !labelled || each < RailLabelled
        val fit = each.coerceIn(if (iconOnly) 44.dp else RailLabelled, if (iconOnly) 48.dp else 64.dp)
        val shown = Hops.railPreview ?: selected
        val keys = navigationKeys(s)
        val bounds = remember { androidx.compose.runtime.mutableStateMapOf<String, androidx.compose.ui.geometry.Rect>() }
        val tint = androidx.compose.runtime.rememberUpdatedState(LocalPalette.current.selected)
        val content = remember { arrayOfNulls<LayoutCoordinates>(1) }
        Box(Modifier.align(Alignment.Center).fillMaxWidth().verticalScroll(rememberScrollState()).onPlaced { content[0] = it }) {
        if (shown in keys) ChipGlide(keys.indexOf(shown), bounds[shown], tint, GlideAxis.Vertical, fill = 1f, always = true)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.fillMaxWidth().selectableGroup(),
        ) {
            val place: (String) -> Modifier = { key ->
                Modifier.onGloballyPositioned { item -> Hops.railBounds[key] = item.boundsInRoot() }
            }
            val indicator: (String) -> Modifier = { key ->
                Modifier.onGloballyPositioned { item -> content[0]?.let { bounds[key] = it.localBoundingBoxOf(item) } }
            }
            NavigationItems(s, shown, compact, iconOnly, fit, if (labelled) 80.dp else 60.dp, place, indicator, onSelect, onFocusSelect)
        }
        }
        }
        var lastRunning by remember { mutableStateOf("") }
        if (s.running != null) lastRunning = s.running
        AnimatedVisibility(
            s.running != null,
            enter = expandVertically(Motion.sp(0.75f)) + fadeIn(Motion.tw(300)),
            exit = shrinkVertically(Motion.tw(220)) + fadeOut(Motion.tw(180)),
        ) { ResumeRailItem(lastRunning, compact, !labelled, onResume = a.onResume) }
    }
}

// Solid icons in the Steam Deck menu's style; where Steam has the same place (Library, Store, Downloads, Settings) its glyph is used.
internal fun railLabelIcon(key: String): Pair<Int, ImageVector> = when (key) {
    "steam" -> R.string.rail_steam to Icons.Filled.SportsEsports
    "games" -> R.string.rail_games to Icons.Filled.GridView
    "frozen" -> R.string.frozen_session to Icons.Outlined.Save
    "soundtracks" -> R.string.rail_music to SoundtrackIcon
    "stores" -> R.string.rail_stores to Icons.Filled.LocalOffer
    PORTS_TAB -> R.string.rail_ports to Icons.Filled.DataObject
    "downloads" -> R.string.stores_tab_downloads to Icons.Filled.Download
    "desktop" -> R.string.rail_desktop to Icons.Filled.DesktopWindows
    "components" -> R.string.rail_components to Icons.Filled.Layers
    "agent" -> R.string.rail_agent to Icons.Filled.Terminal
    "android-apps" -> R.string.rail_apps to Icons.Filled.Apps
    "setup" -> R.string.rail_setup to Icons.Filled.Settings
    "storage" -> R.string.rail_storage to Icons.Filled.SdStorage
    "sync" -> R.string.rail_sync to Icons.Filled.Sync
    "decky" -> R.string.rail_decky to DeckyIcon
    "boot-movies" -> R.string.rail_boot_movies to Icons.Filled.Movie
    "npu" -> R.string.rail_npu to Icons.Filled.Memory
    COMPANIONS_TAB -> R.string.rail_companions to Icons.Filled.Extension
    NEXUS_TAB -> R.string.rail_nexus to Icons.Filled.Build
    NavTabs.MORE -> R.string.rail_more to Icons.Filled.MoreHoriz
    else -> R.string.rail_updates to updatesIcon(RunningBuild.kind())
}

internal fun setupNeedsAttention(s: FrontEndState): Boolean = !s.ready || (s.available != null && s.available != s.installed) ||
    PhantomProcessLimit.blocksSteam(s.phantomProcessStatus)

internal fun railBadge(s: FrontEndState, key: String, setupNeedsAttention: Boolean = setupNeedsAttention(s)): Boolean = when (key) {
    "setup" -> setupNeedsAttention
    "sync" -> com.droiddeck.launcher.sync.Syncthing.needsAttention
    "updates" -> s.updates.hasUpdate
    PORTS_TAB -> com.droiddeck.launcher.ports.PortsState.updates.isNotEmpty()
    NavTabs.MORE -> NavTabs.more(s).any { it != NavTabs.MORE && railBadge(s, it, setupNeedsAttention) }
    else -> false
}

internal fun railCount(s: FrontEndState, key: String): Int = when (key) {
    "downloads" -> s.storeDownloadsActive
    NavTabs.MORE -> if ("downloads" in NavTabs.more(s)) s.storeDownloadsActive else 0
    else -> 0
}

@Composable
private fun NavigationItems(
    s: FrontEndState, shown: String, compact: Boolean, iconOnly: Boolean, height: Dp, width: Dp,
    place: (String) -> Modifier, indicator: (String) -> Modifier, onSelect: (String) -> Unit, onFocusSelect: (String) -> Unit,
) {
    val setupNeedsAttention = setupNeedsAttention(s)
    val downloadsAt = if ("downloads" in NavTabs.more(s)) NavTabs.MORE else "downloads"
    for (key in navigationKeys(s)) {
        val (label, base) = railLabelIcon(key)
        val icon = if (key == NavTabs.MORE && MoreTabs.inside) Icons.AutoMirrored.Outlined.ArrowBack else base
        key(key) {
            RailItem(stringResource(label), icon, key, shown == key, compact, iconOnly, height, width,
                badge = railBadge(s, key, setupNeedsAttention),
                count = railCount(s, key),
                place = { k -> if (k == downloadsAt) place(k).onGloballyPositioned { StoresMotion.downloadsChip = it.boundsInRoot() } else place(k) },
                indicator = indicator(key),
                onFocus = { onFocusSelect(key) }) { onSelect(key) }
        }
    }
}

@Composable
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
private fun RailItem(
    label: String, icon: ImageVector, key: String, current: Boolean, compact: Boolean, iconOnly: Boolean, height: Dp, width: Dp,
    badge: Boolean = false,
    count: Int = 0,
    place: (String) -> Modifier = { Modifier },
    indicator: Modifier = Modifier,
    onFocus: () -> Unit = {}, onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val pal = LocalPalette.current
    val frontFocus = LocalFrontFocus.current
    val src = remember { MutableInteractionSource() }
    val focused by src.collectIsFocusedAsState()
    val hovered by src.collectIsHoveredAsState()
    val pressed by src.collectIsPressedAsState()
    if (frontFocus != null) LaunchedEffect(focused) {
        if (focused) {
            frontFocus.focusedRail = key
            onFocus()
        }
        else if (frontFocus.focusedRail == key) frontFocus.focusedRail = null
    }
    val fg by animateColorAsState(
        if (current || focused || hovered) colors.onBackground else colors.onSurfaceVariant,
        Motion.tw(220), label = "railFg",
    )
    val fill by animateColorAsState(
        if (current) Color.Transparent else if (focused || hovered) colors.onBackground.copy(alpha = 0.08f) else Color.Transparent,
        Motion.tw(220), label = "railFill",
    )
    val scale by animateFloatAsState(if (pressed) 0.95f else 1f, Motion.sp(0.5f, Spring.StiffnessMedium), label = "railScale")
    val itemShape = if (iconOnly) CircleShape else Shape14
    val bringIntoView = remember { BringIntoViewRequester() }
    LaunchedEffect(current) { if (current) bringIntoView.bringIntoView() }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .then(if (frontFocus != null) Modifier.focusRequester(frontFocus.railFor(key)) else Modifier)
            .testTag("rail-$key")
            .then(place(key))
            .landingPop(Hops.railLanded[key] ?: 0)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .size(width = width, height = height)
            .bringIntoViewRequester(bringIntoView)
            .clip(itemShape)
            .glideBorder(focused, itemShape, pal.signal)
            .hoverable(src)
            .selectable(selected = current, interactionSource = src, indication = LocalIndication.current, role = Role.Tab, onClick = onClick)
            .then(if (iconOnly) Modifier.semantics { contentDescription = label } else Modifier),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Box(indicator.size(width = 56.dp, height = if (iconOnly) 40.dp else 32.dp).clip(CircleShape).background(fill), contentAlignment = Alignment.Center) {
                androidx.compose.animation.Crossfade(icon, animationSpec = Motion.tw(220), label = "railIcon") { Icon(it, contentDescription = null, tint = fg, modifier = Modifier.size(24.dp)) }
                if (badge) Box(Modifier.align(Alignment.TopEnd).padding(top = 4.dp, end = 12.dp).size(8.dp).clip(CircleShape).background(pal.warning))
                if (count > 0) Text(
                    if (count > 9) "9+" else count.toString(),
                    fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.Bold, color = pal.onSignal, maxLines = 1,
                    modifier = Modifier.align(Alignment.TopEnd).padding(top = 1.dp, end = 5.dp)
                        .landingPop().clip(CircleShape).background(pal.signal).padding(horizontal = 5.dp, vertical = 1.dp),
                )
            }
            if (!iconOnly) FitText(label, maxSize = 12.sp, modifier = Modifier.padding(horizontal = 2.dp), fontWeight = if (current) FontWeight.Bold else FontWeight.Medium, color = fg)
        }
    }
}

@Composable
private fun ResumeRailItem(name: String, compact: Boolean, iconOnly: Boolean, onResume: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val pal = LocalPalette.current
    val live = pal.good
    val src = remember { MutableInteractionSource() }
    val focused by src.collectIsFocusedAsState()
    val hovered by src.collectIsHoveredAsState()
    val resumeDescription = stringResource(R.string.rail_resume_named, name)
    val pulse = rememberInfiniteTransition(label = "pulse")
    val ringScale by pulse.animateFloat(0.4f, 1.6f, infiniteRepeatable(tween(1600, easing = Motion.Ease), RepeatMode.Restart), label = "ring")
    val still = Motion.scale == 0f
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
        modifier = Modifier
            .padding(top = 6.dp)
            .width(if (iconOnly) 52.dp else 80.dp)
            .clip(Shape14)
            .background(live.copy(alpha = if (focused || hovered) 0.20f else 0.12f))
            .glideBorder(focused, Shape14, pal.signal)
            .hoverable(src)
            .clickable(interactionSource = src, indication = LocalIndication.current, role = Role.Button, onClick = onResume)
            .semantics { contentDescription = resumeDescription }
            .padding(vertical = if (iconOnly) 15.dp else if (compact) 6.dp else 9.dp, horizontal = 4.dp),
    ) {
        Box(modifier = Modifier.size(14.dp), contentAlignment = Alignment.Center) {
            if (!still) Box(modifier = Modifier.size(14.dp).graphicsLayer { scaleX = ringScale; scaleY = ringScale; alpha = (1.6f - ringScale) / 1.2f }.border(1.5.dp, live, CircleShape))
            Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(live))
        }
        if (!iconOnly) {
            Text(stringResource(R.string.resume_session), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = colors.onBackground, maxLines = 1, softWrap = false)
            Text(name, fontSize = 12.sp, color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
