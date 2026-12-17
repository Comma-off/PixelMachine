package com.droiddeck.launcher.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.droiddeck.launcher.R

private val SettingsSection.icon: ImageVector get() = when (this) {
    SettingsSection.OVERVIEW -> Icons.Filled.CheckCircle
    SettingsSection.UPDATES -> updatesIcon(RunningBuild.kind())
    SettingsSection.PERFORMANCE -> Icons.Filled.Speed
    SettingsSection.CONTROLLER -> Icons.Filled.SportsEsports
    SettingsSection.GLASSES -> Icons.Filled.Visibility
    SettingsSection.LAUNCHER -> Icons.Filled.Palette
    SettingsSection.DEVELOPER -> Icons.Filled.Code
}

/** The sections of Settings as one segmented list. [selected] is null where the list is a page of its own. */
@Composable
internal fun SettingsSectionList(selected: Int?, focus: List<FocusRequester>, modifier: Modifier = Modifier, attention: Boolean = false, update: Boolean = false, onPick: (Int) -> Unit) {
    val context = LocalContext.current
    val sections = SettingsSection.entries
    val summaries = remember(context) {
        sections.map { section ->
            SettingsIndex.entries.filter { it.section == section && it.title != section.title && it.shown(false) }.take(3).joinToString(", ") { context.getString(it.title) }
        }
    }
    Column(modifier.verticalScroll(rememberScrollState()).focusGroup().selectableGroup().padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(ConnectedGap)) {
        sections.forEachIndexed { i, section ->
            SectionRow(
                stringResource(section.title),
                if (section != SettingsSection.UPDATES) summaries[i]
                else if (update) stringResource(R.string.upd_available)
                else stringResource(R.string.upd_droiddeck_version, com.droiddeck.launcher.BuildConfig.VERSION_NAME),
                section.icon, i, sections.size, i == selected,
                attention = attention && section == SettingsSection.OVERVIEW || update && section == SettingsSection.UPDATES,
                Modifier.focusRequester(focus[i]).testTag("settings-section-${section.key}"),
            ) { onPick(i) }
        }
    }
}

@Composable
private fun SectionRow(
    title: String, summary: String, icon: ImageVector, index: Int, count: Int, selected: Boolean, attention: Boolean, modifier: Modifier, onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val pal = LocalPalette.current
    val src = remember { MutableInteractionSource() }
    val hot = rememberHot(src)
    val pressed by src.collectIsPressedAsState()
    val (tintFill, tintInk) = placeTint(index)
    val fill by animateColorAsState(if (selected) pal.selected else colors.surface, Motion.tw(220), label = "sectionFill")
    val shape = if (selected || pressed) RoundedCornerShape(28.dp) else segmentShape(index, count, 0, 1)
    Row(
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier.fillMaxWidth().heightIn(min = 72.dp).clip(shape).background(fill)
            .glideBorder(hot, shape, pal.signal)
            .hoverable(src).selectable(selected = selected, interactionSource = src, indication = LocalIndication.current, role = Role.Tab, onClick = onClick)
            .controllerConfirm(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Box(Modifier.size(44.dp).clip(CircleShape).background(if (selected) pal.signal else tintFill), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = if (selected) pal.onSignal else tintInk, modifier = Modifier.size(24.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 17.sp, fontWeight = FontWeight.Medium, color = colors.onBackground, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (summary.isNotEmpty()) Text(summary, fontSize = 13.sp, color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (attention) Box(Modifier.size(9.dp).clip(CircleShape).background(AttentionAmber))
    }
}
