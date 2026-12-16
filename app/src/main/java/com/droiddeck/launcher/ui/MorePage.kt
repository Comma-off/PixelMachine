package com.droiddeck.launcher.ui

import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.droiddeck.launcher.R

@Composable
internal fun MorePage(s: FrontEndState, a: FrontEndActions, onSelect: (String) -> Unit, modifier: Modifier) {
    val keys = NavTabs.more(s)
    val open: (String) -> Unit = { key -> if (key == "components") a.onComponents(true) else onSelect(key) }
    Column(modifier.verticalScroll(rememberScrollState())) {
        PageHeader(stringResource(R.string.rail_more)) {
            Spacer(Modifier.weight(1f))
            SecondaryButton(stringResource(R.string.more_edit_tabs), compact = true,
                modifier = Modifier.focusRequester(MoreTabs.button).testTag("more-edit-tabs")) {
                MoreTabs.editing = true
            }
        }
        BoxWithConstraints(Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
            val columns = if (maxWidth >= 640.dp) 2 else 1
            Column(verticalArrangement = Arrangement.spacedBy(ConnectedGap)) {
                val rows = keys.withIndex().chunked(columns)
                rows.forEachIndexed { r, row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(ConnectedGap)) {
                        row.forEachIndexed { c, (i, key) ->
                            MoreRow(s, key, i, first = i == 0, shape = segmentShape(r, rows.size, c, columns), Modifier.weight(1f)) { open(key) }
                        }
                        if (row.size < columns) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

/** A cell of a segmented grid: round at the grid's own corners, tight everywhere else. */
internal fun segmentShape(row: Int, rows: Int, column: Int, columns: Int): RoundedCornerShape {
    fun at(corner: Boolean) = if (corner) 28.dp else 6.dp
    val top = row == 0
    val bottom = row == rows - 1
    return RoundedCornerShape(
        topStart = at(top && column == 0), topEnd = at(top && column == columns - 1),
        bottomStart = at(bottom && column == 0), bottomEnd = at(bottom && column == columns - 1),
    )
}

@Composable
private fun MoreRow(s: FrontEndState, key: String, index: Int, first: Boolean, shape: RoundedCornerShape, modifier: Modifier, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val pal = LocalPalette.current
    val (label, icon) = railLabelIcon(key)
    val (fill, ink) = placeTint(index)
    val src = remember { MutableInteractionSource() }
    val hot = rememberHot(src)
    val count = railCount(s, key)
    Row(
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier
            .then(if (first) Modifier.paneEntry() else Modifier.paneItem("more:$key"))
            .testTag("more-$key").heightIn(min = 72.dp).clip(shape).background(colors.surface)
            .glideBorder(hot, shape, pal.signal)
            .hoverable(src)
            .clickable(interactionSource = src, indication = LocalIndication.current, role = Role.Tab, onClick = onClick)
            .controllerConfirm(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Box(Modifier.size(44.dp).clip(CircleShape).background(fill), contentAlignment = Alignment.Center) { Icon(icon, contentDescription = null, tint = ink, modifier = Modifier.size(24.dp)) }
        Text(stringResource(label), fontSize = 17.sp, fontWeight = FontWeight.Medium, color = colors.onBackground,
            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        if (railBadge(s, key)) Box(Modifier.size(9.dp).clip(CircleShape).background(AttentionAmber))
        if (count > 0) CountPill(count)
        RowChevron()
    }
}
