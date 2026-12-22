package com.wand.lighter.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wand.lighter.CommandField
import com.wand.lighter.Hex
import com.wand.lighter.R
import androidx.compose.ui.res.stringArrayResource
import com.wand.lighter.ui.colorSwatchArgb
import com.wand.lighter.ui.ColorDot
import com.wand.lighter.hasVariant
import com.wand.lighter.bottomLinked
import com.wand.lighter.CommandWord
import com.wand.lighter.CommandFields
import com.wand.lighter.WandProtocol
import com.wand.lighter.spells.Spell
import com.wand.lighter.ui.CommandFieldsEditor
import com.wand.lighter.ui.WandUiState
import com.wand.lighter.ui.adjacentSameColorCode
import com.wand.lighter.ui.grimorio.*
import com.wand.lighter.ui.stepByte
import com.wand.lighter.ui.theme.WandColors
import com.wand.lighter.ui.theme.WandType

@Composable
fun LaboratorioScreen(
    state: WandUiState,
    sessionStart: Long,
    onBack: () -> Unit,
    onSelect: (Int, Int) -> Unit,
    onDescribe: (Int, Int) -> Unit,
    onSettings: () -> Unit,
    onPassword: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hi = state.selectedCode
    val lo = state.selectedLo
    val animate = rememberAnimationsEnabled()
    val presentation = castPresentation(state.status, hi)
    val session = labSession(state.book, sessionStart)

    Column(modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
        Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back)) }
            Text(stringResource(R.string.lab_title), style = WandType.display(22), color = WandColors.Ivory, modifier = Modifier.padding(start = 8.dp))
        }
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp)) {
            item {
                Text(stringResource(R.string.lab_intro), color = WandColors.Muted, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(bottom = 16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ByteCard(stringResource(R.string.hi_short), hi, { onSelect(it, lo) }, Modifier.weight(1f))
                    ByteCard(stringResource(R.string.lo_short), lo, { onSelect(hi, it) }, Modifier.weight(1f))
                }
                SameColorNav(
                    previous = adjacentSameColorCode(state.book, hi, lo, direction = -1),
                    next = adjacentSameColorCode(state.book, hi, lo, direction = 1),
                    onSelect = { onSelect(it, lo) },
                )
                BitStrip(hi, lo, Modifier.padding(top = 12.dp))
                KnownCard(effectViewOf(state.book, hi, lo, state.communityCatalog), CommandWord.decode(hi, lo), Modifier.padding(top = 16.dp))
                CommandFieldsEditor(hi = hi, lo = lo, onChange = onSelect, modifier = Modifier.padding(top = 22.dp))
                Text(stringResource(R.string.lab_will_send), color = WandColors.Muted, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 16.dp, bottom = 4.dp))
                Column(
                    Modifier.fillMaxWidth().background(Color(0xFF1D1524), RoundedCornerShape(12.dp))
                        .border(1.dp, WandColors.Rule, RoundedCornerShape(12.dp)).padding(horizontal = 14.dp, vertical = 12.dp),
                ) {
                    WandProtocol.effectWrites(hi, lo).forEach { cmd ->
                        Text(Hex.format(cmd), fontFamily = FontFamily.Monospace, fontSize = 13.sp, color = WandColors.Ivory)
                    }
                    Text(stringResource(R.string.lab_page6_only), fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = WandColors.Muted)
                }
                Box(Modifier.padding(top = 14.dp)) {
                    if (presentation.kind == CastKind.ERROR) {
                        ErrorCard(presentation, onRecovery = { r ->
                            when (r) {
                                Recovery.DESCRIBE -> onDescribe(hi, lo)
                                Recovery.PASSWORD -> onPassword()
                                Recovery.SETTINGS -> onSettings()
                            }
                        })
                    } else if (!state.nfcOn) NfcOffLine()
                    else StatusLine(presentation, animate)
                }
                if (session.isNotEmpty()) {
                    Text(stringResource(R.string.lab_session_title), style = WandType.display(19), color = WandColors.Ivory, modifier = Modifier.padding(top = 24.dp, bottom = 4.dp))
                    Text(stringResource(R.string.lab_session_hint), color = WandColors.Muted, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(bottom = 4.dp))
                }
            }
            items(session, key = { "${it.code}/${it.lo}" }) { spell -> SessionRow(spell) { onDescribe(spell.code, spell.lo) } }
        }
    }
}

@Composable
private fun ByteCard(label: String, value: Int, onChange: (Int) -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier.background(WandColors.Surface, RoundedCornerShape(16.dp)).border(1.dp, WandColors.Rule, RoundedCornerShape(16.dp)).padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(label, color = WandColors.Muted, style = MaterialTheme.typography.bodySmall)
        Text(Hex.byte(value), fontFamily = FontFamily.Monospace, fontSize = 40.sp, color = WandColors.Ivory, modifier = Modifier.padding(top = 4.dp, bottom = 10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedIconButton(onClick = { onChange(stepByte(value, -1)) }, enabled = value > 0, modifier = Modifier.weight(1f).height(48.dp), shape = RoundedCornerShape(12.dp)) {
                Icon(Icons.Rounded.Remove, contentDescription = stringResource(R.string.byte_decrement, label))
            }
            OutlinedIconButton(onClick = { onChange(stepByte(value, 1)) }, enabled = value < 0xFF, modifier = Modifier.weight(1f).height(48.dp), shape = RoundedCornerShape(12.dp)) {
                Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.byte_increment, label))
            }
        }
    }
}

@Composable
private fun SameColorNav(previous: Int?, next: Int?, onSelect: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(R.string.same_color_label), color = WandColors.Muted, style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
        TextButton(onClick = { previous?.let(onSelect) }, enabled = previous != null, modifier = Modifier.heightIn(min = 48.dp), colors = ButtonDefaults.textButtonColors(contentColor = WandColors.Gilt)) {
            Text(stringResource(R.string.same_color_previous_short))
        }
        TextButton(onClick = { next?.let(onSelect) }, enabled = next != null, modifier = Modifier.heightIn(min = 48.dp), colors = ButtonDefaults.textButtonColors(contentColor = WandColors.Gilt)) {
            Text(stringResource(R.string.same_color_next_short))
        }
    }
}

private val groupColors = mapOf(
    CommandField.TYPE to Color(0xFFE6C584), CommandField.VIBRATION to Color(0xFFD9B0E0), CommandField.BRIGHTNESS to Color(0xFFB8D8BA),
    CommandField.COLOR to Color(0xFFF0A582), CommandField.DURATION to Color(0xFF9CC0F5), CommandField.RESERVED to Color(0xFFB3A1BB),
)

private fun groupLabel(field: CommandField, variant: Boolean): Int = when (field) {
    CommandField.TYPE -> R.string.lab_bits_type
    CommandField.VIBRATION -> R.string.lab_bits_vib
    CommandField.BRIGHTNESS -> R.string.lab_bits_bright
    CommandField.COLOR -> R.string.lab_bits_color
    CommandField.DURATION -> if (variant) R.string.lab_bits_bottom else R.string.lab_bits_duration
    CommandField.RESERVED -> if (variant) R.string.lab_bits_variant else R.string.lab_bits_reserved
}

@Composable
private fun BitStrip(hi: Int, lo: Int, modifier: Modifier = Modifier) {
    val groups = bitGroups(hi, lo)
    val variant = CommandWord.decode(hi, lo).hasVariant
    val labels = groups.map { stringResource(groupLabel(it.field, variant)) }
    val description = stringResource(
        R.string.lab_bits_description, "${Hex.byte(hi)}/${Hex.byte(lo)}",
        groups.zip(labels).joinToString(", ") { (g, l) -> l + " " + g.bits.joinToString("") },
    )
    Row(modifier.fillMaxWidth().semantics(mergeDescendants = true) { contentDescription = description }, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        groups.zip(labels).forEach { (g, label) ->
            val color = groupColors.getValue(g.field)
            Column(Modifier.weight(g.bits.size.toFloat()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    g.bits.forEach { bit ->
                        Column(Modifier.weight(1f)) {
                            Text(
                                bit.toString(), fontFamily = FontFamily.Monospace, fontSize = 13.sp, textAlign = TextAlign.Center,
                                color = if (bit == 1) WandColors.Ivory else Color(0xFFA996B2),
                                modifier = Modifier.fillMaxWidth().background(WandColors.Surface, RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp)).padding(vertical = 3.dp),
                            )
                            Box(Modifier.fillMaxWidth().height(3.dp).background(color))
                        }
                    }
                }
                // Unbounded so a long label at a large font overflows its narrow group instead of clipping.
                Text(label, color = color, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, maxLines = 1, softWrap = false, modifier = Modifier.fillMaxWidth().wrapContentWidth(unbounded = true))
            }
        }
    }
}

@Composable
private fun KnownCard(view: EffectView, fields: CommandFields, modifier: Modifier = Modifier) {
    val mine = view.described && !view.fromCatalog
    val known = view.described
    // A variant with its own bottom color: both halves come from the code's palette, lit even when not yet described.
    val split = fields.hasVariant && !fields.bottomLinked
    fun swatch(index: Int) = colorSwatchArgb(index)?.let { Color(it) } ?: WandColors.Muted
    Row(
        modifier.fillMaxWidth().background(WandColors.Surface, RoundedCornerShape(16.dp)).border(1.dp, WandColors.Rule, RoundedCornerShape(16.dp)).padding(18.dp),
        horizontalArrangement = Arrangement.spacedBy(18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (split) {
            LedStrokes(swatch(fields.color), if (known) ledModeOf(view) else LedMode.STEADY, 64.dp, animate = false, bottomColor = swatch(fields.duration))
        } else {
            LedStrokes(if (known) effectColor(view) else WandColors.Muted, if (known) ledModeOf(view) else LedMode.UNKNOWN, 64.dp, animate = false)
        }
        Column(Modifier.weight(1f)) {
            Text(
                if (known) effectName(view) else stringResource(R.string.lab_unknown_title, "${Hex.byte(view.code)}/${Hex.byte(view.lo)}"),
                color = if (known) WandColors.Ok else WandColors.Ivory, fontWeight = FontWeight.SemiBold,
            )
            if (split) {
                val names = stringArrayResource(R.array.command_color_names)
                Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    listOf(R.string.command_top_chip to fields.color, R.string.command_bottom_chip to fields.duration).forEach { (label, index) ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ColorDot(colorSwatchArgb(index))
                            Text(stringResource(label, names[index]), color = WandColors.Ivory, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
            val body = when {
                mine -> view.note?.takeIf { it.isNotBlank() }?.let { stringResource(R.string.lab_known_mine, it) }
                known -> stringResource(R.string.lab_known_catalog)
                else -> stringResource(R.string.lab_unknown_body)
            }
            body?.let { Text(it, color = WandColors.Muted, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp)) }
        }
    }
}

@Composable
private fun SessionRow(spell: Spell, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("${Hex.byte(spell.code)}/${Hex.byte(spell.lo)}", fontFamily = FontFamily.Monospace, color = WandColors.Ivory, modifier = Modifier.width(64.dp))
            Text(spell.name?.takeIf { spell.isNamed }.orEmpty(), color = WandColors.Muted, fontSize = 13.sp, modifier = Modifier.weight(1f))
            val (label, color) = if (spell.isNamed) R.string.lab_described to WandColors.Ok else R.string.lab_to_describe to WandColors.Gilt
            Text(
                stringResource(label), color = color, fontSize = 12.sp, fontWeight = FontWeight.Medium,
                modifier = Modifier.background(WandColors.Raised, RoundedCornerShape(12.dp)).padding(horizontal = 9.dp, vertical = 3.dp),
            )
        }
        HorizontalDivider(color = WandColors.Rule)
    }
}
