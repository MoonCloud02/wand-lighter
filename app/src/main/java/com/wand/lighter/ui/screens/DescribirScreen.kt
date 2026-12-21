package com.wand.lighter.ui.screens

import android.text.format.DateUtils
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wand.lighter.R
import com.wand.lighter.community.ShareStatus
import com.wand.lighter.ui.WandUiState
import com.wand.lighter.ui.grimorio.EffectView
import com.wand.lighter.ui.grimorio.LedStrokes
import com.wand.lighter.ui.grimorio.colorLabelRes
import com.wand.lighter.ui.grimorio.effectName
import com.wand.lighter.ui.grimorio.effectViewOf
import com.wand.lighter.ui.grimorio.ledModeOf
import com.wand.lighter.ui.grimorio.patternLabelRes
import com.wand.lighter.ui.grimorio.rememberAnimationsEnabled
import com.wand.lighter.ui.grimorio.swatchArgb
import com.wand.lighter.ui.shareStatusFor
import com.wand.lighter.ui.sharing
import com.wand.lighter.ui.theme.WandColors
import com.wand.lighter.ui.theme.WandType

enum class DescribeFrom { LANZAR, CUADERNO, DETALLE, LAB }

private const val UNSURE = "?"
private val COLOR_IDS = listOf("none", "white", "yellow", "orange", "red", "green", "cyan", "blue", "purple", "multicolor")
private val PATTERN_IDS = listOf("steady", "sequence", "pulse", "blink", "other")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DescribirScreen(
    state: WandUiState,
    code: Int,
    lo: Int,
    from: DescribeFrom,
    onClose: () -> Unit,
    onSave: (name: String?, note: String?, color: String?, pattern: String?, vibrates: Boolean?) -> Unit,
    onBack: () -> Unit,
    onNotebook: () -> Unit,
    onSettings: () -> Unit,
) {
    val spell = state.book[code, lo]
    // "" = unanswered, "?" = not sure, otherwise the id ("yes"/"no" for vibration).
    var color by rememberSaveable { mutableStateOf(spell?.observedColor.orEmpty()) }
    var pattern by rememberSaveable { mutableStateOf(spell?.observedPattern.orEmpty()) }
    var vib by rememberSaveable { mutableStateOf(when (spell?.vibrates) { true -> "yes"; false -> "no"; null -> "" }) }
    var name by rememberSaveable { mutableStateOf(spell?.name.orEmpty()) }
    var note by rememberSaveable { mutableStateOf(spell?.note.orEmpty()) }
    var saved by rememberSaveable { mutableStateOf(false) }
    var tried by rememberSaveable { mutableStateOf(false) }
    BackHandler { if (saved) onBack() else onClose() }

    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
        Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.describir_close)) }
            Text(stringResource(R.string.describe), style = WandType.display(22), color = WandColors.Ivory, modifier = Modifier.padding(start = 8.dp))
        }
        if (!saved) {
            val view = effectViewOf(state.book, code, lo, state.communityCatalog)
            val now = remember { System.currentTimeMillis() }
            val head = effectName(view) + (spell?.lastCastMillis?.let { " · " + DateUtils.getRelativeTimeSpanString(it, now, DateUtils.MINUTE_IN_MILLIS) } ?: "")
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
                Text(stringResource(R.string.describir_headline), style = WandType.display(26), color = WandColors.Ivory, modifier = Modifier.padding(top = 4.dp))
                Text("$head. ${stringResource(R.string.describir_subtitle_tail)}", color = WandColors.Muted, fontSize = 14.sp, lineHeight = 20.sp, modifier = Modifier.padding(top = 8.dp))
                Group(stringResource(R.string.detail_color)) {
                    COLOR_IDS.forEach { id ->
                        Chip(stringResource(colorLabelRes(id)!!), color == id, dot = swatchArgb(id)?.takeIf { id != "multicolor" }?.let(::Color)) { color = if (color == id) "" else id }
                    }
                    Chip(stringResource(R.string.describir_unsure), color == UNSURE) { color = if (color == UNSURE) "" else UNSURE }
                }
                Group(stringResource(R.string.describir_motion)) {
                    PATTERN_IDS.forEach { id ->
                        Chip(stringResource(patternLabelRes(id)!!), pattern == id) { pattern = if (pattern == id) "" else id }
                    }
                    Chip(stringResource(R.string.describir_unsure), pattern == UNSURE) { pattern = if (pattern == UNSURE) "" else UNSURE }
                }
                Group(stringResource(R.string.vibration)) {
                    Chip(stringResource(R.string.describir_vibrated), vib == "yes") { vib = if (vib == "yes") "" else "yes" }
                    Chip(stringResource(R.string.describir_not_vibrated), vib == "no") { vib = if (vib == "no") "" else "no" }
                    Chip(stringResource(R.string.describir_unsure), vib == UNSURE) { vib = if (vib == UNSURE) "" else UNSURE }
                }
                val fieldColors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = WandColors.Ivory, unfocusedTextColor = WandColors.Ivory, cursorColor = WandColors.Gilt,
                    focusedBorderColor = WandColors.Gilt, unfocusedBorderColor = WandColors.Rule,
                    focusedLabelColor = WandColors.Gilt, unfocusedLabelColor = WandColors.Muted,
                    unfocusedPlaceholderColor = WandColors.Muted, focusedPlaceholderColor = WandColors.Muted,
                )
                OutlinedTextField(
                    value = name, onValueChange = { name = it.take(60) },
                    label = { Text(stringResource(R.string.describir_name_label)) }, singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(top = 22.dp), colors = fieldColors,
                )
                OutlinedTextField(
                    value = note, onValueChange = { note = it.take(500) },
                    label = { Text(stringResource(R.string.describir_note_label)) },
                    placeholder = { Text(stringResource(R.string.describir_note_hint)) }, minLines = 3,
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 16.dp), colors = fieldColors,
                )
            }
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp)) {
                if (tried && color.isEmpty() && pattern.isEmpty() && vib.isEmpty()) {
                    Text(
                        stringResource(R.string.describir_need_one), color = WandColors.Danger, fontSize = 12.sp,
                        modifier = Modifier.padding(bottom = 8.dp).semantics { liveRegion = LiveRegionMode.Assertive },
                    )
                }
                Button(
                    onClick = {
                        if (color.isEmpty() && pattern.isEmpty() && vib.isEmpty()) {
                            tried = true
                        } else {
                            onSave(
                                name.trim().ifEmpty { null }, note.trim().ifEmpty { null },
                                color.takeIf { it.isNotEmpty() && it != UNSURE }, pattern.takeIf { it.isNotEmpty() && it != UNSURE },
                                when (vib) { "yes" -> true; "no" -> false; else -> null },
                            )
                            saved = true
                        }
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                ) { Text(stringResource(R.string.describir_save)) }
                val shares = state.sharing && spell?.lastCastMillis != null
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    Icon(if (shares) Icons.Rounded.Groups else Icons.Rounded.Lock, contentDescription = null, tint = WandColors.Muted, modifier = Modifier.size(16.dp))
                    Text(
                        stringResource(if (shares) R.string.describir_share_on else R.string.describir_share_off),
                        color = WandColors.Muted, fontSize = 12.sp, modifier = Modifier.weight(1f, fill = false).padding(start = 8.dp),
                    )
                    TextButton(onClick = onSettings, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.change), color = WandColors.Gilt) }
                }
            }
        } else {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                val pickedColor = color.takeIf { it.isNotEmpty() && it != UNSURE }
                // A lit color with no pattern answer shows steady, so the hero keeps the picked color.
                val pickedPattern = pattern.takeIf { it.isNotEmpty() && it != UNSURE } ?: "steady".takeIf { pickedColor != null && pickedColor != "none" }
                val picked = EffectView(code, lo, null, pickedColor, pickedPattern, null, null, false)
                Box(Modifier.fillMaxWidth().padding(top = 28.dp), contentAlignment = Alignment.Center) {
                    LedStrokes(swatchArgb(picked.colorId)?.let(::Color) ?: WandColors.Muted, ledModeOf(picked), 96.dp, rememberAnimationsEnabled())
                }
                Text(stringResource(R.string.describir_saved), style = WandType.display(26), color = WandColors.Ivory)
                val entry = state.communityCatalog?.find(code, lo)
                Text(
                    stringResource(if (entry != null) R.string.describir_saved_compare else R.string.describir_saved_new),
                    color = WandColors.Muted, style = MaterialTheme.typography.bodyMedium,
                )
                if (entry != null) {
                    val unanswered = stringResource(R.string.describir_unanswered)
                    val unsure = stringResource(R.string.describir_unsure)
                    val noData = stringResource(R.string.describir_no_data)
                    val vibrated = stringResource(R.string.describir_vibrated)
                    val notVibrated = stringResource(R.string.describir_not_vibrated)
                    val mineColor = when (color) { "" -> unanswered; UNSURE -> unsure; else -> stringResource(colorLabelRes(color)!!) }
                    val mineVib = when (vib) { "" -> unanswered; UNSURE -> unsure; "yes" -> vibrated; else -> notVibrated }
                    val mapColor = colorLabelRes(entry.color)?.let { stringResource(it) } ?: noData
                    val mapVib = when (entry.vibrates) { true -> vibrated; false -> notVibrated; null -> noData }
                    Card {
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            Cell(stringResource(R.string.describir_you_saw), mineColor, Modifier.weight(1f))
                            Cell(stringResource(R.string.describir_map_says), mapColor, Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.padding(top = 12.dp)) {
                            Cell(stringResource(R.string.describir_you_noticed), mineVib, Modifier.weight(1f))
                            Cell(stringResource(R.string.describir_map_says), mapVib, Modifier.weight(1f))
                        }
                        Text(stringResource(R.string.describir_diff_note), color = WandColors.Muted, fontSize = 12.sp, lineHeight = 18.sp, modifier = Modifier.padding(top = 12.dp))
                    }
                }
                val status = if (state.sharing) state.shareStatusFor(code, lo) else null
                if (status != null) {
                    val (dot, title, body) = when (status) {
                        ShareStatus.QUEUED -> Triple(WandColors.Gilt, R.string.describir_queued_title, R.string.describir_queued_body)
                        ShareStatus.SENT -> Triple(WandColors.Ok, R.string.describir_sent_title, R.string.describir_sent_body)
                        ShareStatus.FAILED -> Triple(WandColors.Danger, R.string.describir_failed_title, R.string.describir_failed_body)
                    }
                    Card {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                            Box(Modifier.padding(top = 5.dp).size(10.dp).background(dot, CircleShape))
                            Column {
                                Text(stringResource(title), color = WandColors.Ivory, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                Text(stringResource(body), color = WandColors.Muted, fontSize = 12.sp, lineHeight = 18.sp, modifier = Modifier.padding(top = 2.dp))
                            }
                        }
                    }
                }
                Spacer(Modifier.size(2.dp))
            }
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = onBack, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                    Text(stringResource(when (from) {
                        DescribeFrom.LANZAR, DescribeFrom.CUADERNO -> R.string.describir_back_cast
                        DescribeFrom.DETALLE -> R.string.describir_back_effect
                        DescribeFrom.LAB -> R.string.describir_back_lab
                    }))
                }
                OutlinedButton(onClick = onNotebook, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text(stringResource(R.string.describir_notebook)) }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Group(label: String, chips: @Composable () -> Unit) {
    Text(label, color = WandColors.Ivory, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 22.dp, bottom = 10.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { chips() }
}

@Composable
private fun Chip(label: String, selected: Boolean, dot: Color? = null, onClick: () -> Unit) {
    FilterChip(
        selected = selected, onClick = onClick, label = { Text(label) },
        leadingIcon = dot?.let { { Box(Modifier.size(10.dp).background(it, CircleShape)) } },
        modifier = Modifier.heightIn(min = 48.dp),
    )
}

@Composable
private fun Card(content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxWidth().background(WandColors.Surface, RoundedCornerShape(16.dp)).border(1.dp, WandColors.Rule, RoundedCornerShape(16.dp)).padding(16.dp),
    ) { content() }
}

@Composable
private fun Cell(label: String, value: String, modifier: Modifier) {
    Column(modifier) {
        Text(label, color = WandColors.Muted, fontSize = 12.sp)
        Text(value, color = WandColors.Ivory, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}
