package com.wand.lighter.ui.screens

import android.text.format.DateUtils
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wand.lighter.R
import com.wand.lighter.community.ShareStatus
import com.wand.lighter.ui.WandUiState
import com.wand.lighter.ui.sharing
import com.wand.lighter.ui.grimorio.EffectRow
import com.wand.lighter.ui.grimorio.NotebookRow
import com.wand.lighter.ui.grimorio.effectSubtitle
import com.wand.lighter.ui.grimorio.notebookOf
import com.wand.lighter.ui.theme.WandColors
import com.wand.lighter.ui.theme.WandType

@Composable
fun CuadernoScreen(
    state: WandUiState,
    onDescribe: (Int, Int) -> Unit,
    onOpen: (Int, Int) -> Unit,
    onExport: () -> Unit,
    onBrowse: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var filter by rememberSaveable { mutableIntStateOf(0) } // 0 Todos, 1 Por describir, 2 Descritos
    val notebook = remember(state.book, state.communityCatalog, state.shareStatuses, state.sharing) {
        notebookOf(state.book, state.communityCatalog, state.shareStatuses, state.sharing)
    }
    val context = LocalContext.current
    fun time(t: Long) = DateUtils.getRelativeDateTimeString(context, t, DateUtils.DAY_IN_MILLIS, DateUtils.WEEK_IN_MILLIS, 0).toString()
    // Describing the last pending item leaves that filter empty; show Descritos instead of a blank list.
    val shown = if (filter == 1 && notebook.pending.isEmpty()) 2 else filter
    val empty = notebook.pending.isEmpty() && notebook.described.isEmpty()
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp)) {
        item {
            Row(Modifier.fillMaxWidth().heightIn(min = 64.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.nav_notebook), style = WandType.display(22), color = WandColors.Ivory, modifier = Modifier.weight(1f))
                IconButton(onClick = onExport) {
                    Icon(Icons.Rounded.FileUpload, contentDescription = stringResource(R.string.export_title), tint = WandColors.Ivory)
                }
            }
            Text(
                stringResource(if (state.sharing) R.string.cuaderno_intro_share else R.string.cuaderno_intro_local),
                color = WandColors.Muted, fontSize = 14.sp, modifier = Modifier.padding(top = 4.dp, bottom = 14.dp),
            )
        }
        if (empty) item {
            Column(Modifier.fillMaxWidth().padding(vertical = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.cuaderno_empty), color = WandColors.Ivory)
                Button(onClick = onBrowse, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.cuaderno_choose)) }
            }
        } else {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        stringResource(R.string.filter_all),
                        stringResource(R.string.cuaderno_filter_pending, notebook.pending.size),
                        stringResource(R.string.cuaderno_filter_done),
                    ).forEachIndexed { i, label ->
                        FilterChip(selected = shown == i, onClick = { filter = i }, label = { Text(label) }, modifier = Modifier.heightIn(min = 48.dp))
                    }
                }
            }
            if (shown != 2 && notebook.pending.isNotEmpty()) {
                item {
                    Text(stringResource(R.string.to_describe), style = WandType.display(19), color = WandColors.Ivory, modifier = Modifier.padding(top = 20.dp))
                    Text(stringResource(R.string.cuaderno_pending_hint), color = WandColors.Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 2.dp, bottom = 4.dp))
                }
                items(notebook.pending, key = { "p${it.view.codeLabel}" }) { row ->
                    val v = row.view
                    EffectRow(
                        v, selected = false, onClick = { onDescribe(v.code, v.lo) },
                        lines = {
                            val status = when (row.confirmed) {
                                true -> stringResource(R.string.cuaderno_responded)
                                false -> stringResource(R.string.cuaderno_unconfirmed)
                                null -> null
                            }
                            // Pending rows always have a last cast.
                            val last = stringResource(R.string.cuaderno_last_cast, time(row.lastCastMillis ?: 0L))
                            Text(if (status != null) "$last · $status" else last, color = WandColors.Muted, fontSize = 13.sp, modifier = Modifier.padding(top = 2.dp))
                        },
                        trailing = {
                            AssistChip(
                                onClick = { onDescribe(v.code, v.lo) },
                                label = { Text(stringResource(R.string.describe)) },
                                border = BorderStroke(1.dp, WandColors.Gilt),
                                colors = AssistChipDefaults.assistChipColors(labelColor = WandColors.Gilt),
                            )
                        },
                    )
                }
            }
            if (shown != 1 && notebook.described.isNotEmpty()) {
                item { Text(stringResource(R.string.cuaderno_filter_done), style = WandType.display(19), color = WandColors.Ivory, modifier = Modifier.padding(top = 20.dp, bottom = 4.dp)) }
                items(notebook.described, key = { "d${it.view.codeLabel}" }) { row ->
                    val v = row.view
                    EffectRow(
                        v, selected = false, onClick = { onOpen(v.code, v.lo) },
                        lines = {
                            if (v.colorId != null || v.patternId != null || v.vibrates != null) {
                                Text(effectSubtitle(v, withVibration = true), color = WandColors.Muted, fontSize = 13.sp, modifier = Modifier.padding(top = 2.dp))
                            }
                            DescribedMeta(row, row.lastCastMillis?.let { stringResource(R.string.cuaderno_last_cast, time(it)) })
                        },
                    )
                }
            }
        }
        item { Text(stringResource(R.string.cuaderno_foot), color = WandColors.Muted, fontSize = 12.sp, lineHeight = 18.sp, modifier = Modifier.padding(top = 18.dp, bottom = 12.dp)) }
    }
}

@Composable
private fun DescribedMeta(row: NotebookRow, lastCast: String?) {
    if (lastCast == null && row.status == null) return
    Row(Modifier.padding(top = 2.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        if (lastCast != null) Text(lastCast, color = WandColors.Muted, fontSize = 13.sp)
        row.status?.let { s ->
            val (label, color) = when (s) {
                ShareStatus.QUEUED -> R.string.cuaderno_status_queued to WandColors.Gilt
                ShareStatus.SENT -> R.string.cuaderno_status_sent to WandColors.Ok
                ShareStatus.FAILED -> R.string.cuaderno_status_failed to WandColors.Danger
            }
            Text(stringResource(label), color = color, fontSize = 12.sp)
        }
    }
}
