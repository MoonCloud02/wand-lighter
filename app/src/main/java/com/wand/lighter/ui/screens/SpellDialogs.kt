package com.wand.lighter.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.wand.lighter.Hex
import com.wand.lighter.R
import com.wand.lighter.spells.Spell
import com.wand.lighter.ui.WandUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CambiarSheet(state: WandUiState, onDismiss: () -> Unit, onSelect: (Int, Int) -> Unit) {
    var codeText by remember { mutableStateOf("") }
    var hi by remember(state.selectedCode) { mutableIntStateOf(state.selectedCode) }
    var lo by remember(state.selectedLo) { mutableIntStateOf(state.selectedLo) }
    val options = (state.book.named() + state.book.porDescribir()).distinctBy { it.code }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = com.wand.lighter.ui.theme.WandColors.Surface,
        contentColor = com.wand.lighter.ui.theme.WandColors.Ivory,
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(R.string.change_spell), style = MaterialTheme.typography.titleLarge)
            LazyColumn(Modifier.heightIn(max = 360.dp)) {
                items(options, key = { it.code }) { spell ->
                    TextButton(onClick = { onSelect(spell.code, spell.lo) }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp), colors = ButtonDefaults.textButtonColors(contentColor = com.wand.lighter.ui.theme.WandColors.Gilt)) {
                        Text("${spell.name ?: stringResource(R.string.unnamed_spell)}  ·  ${stringResource(R.string.spell_number, Hex.byte(spell.code))}", modifier = Modifier.fillMaxWidth())
                    }
                }
            }
            Text(stringResource(R.string.other_code), style = MaterialTheme.typography.titleMedium)
            if (state.advanced) {
                Text(stringResource(R.string.hi_value, Hex.byte(hi)), style = MaterialTheme.typography.labelLarge)
                Slider(
                    value = hi.toFloat(), onValueChange = { hi = com.wand.lighter.ui.sliderByte(it) },
                    valueRange = 0f..255f, steps = 254,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(stringResource(R.string.lo_value, Hex.byte(lo)), style = MaterialTheme.typography.labelLarge)
                Slider(
                    value = lo.toFloat(), onValueChange = { lo = com.wand.lighter.ui.sliderByte(it) },
                    valueRange = 0f..255f, steps = 254,
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(onClick = { onSelect(hi, lo) }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text(stringResource(R.string.use_code)) }
            } else {
                OutlinedTextField(
                    value = codeText, onValueChange = { codeText = it.filter(Char::isLetterOrDigit).take(2).uppercase() },
                    label = { Text(stringResource(R.string.code_hex)) }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii, capitalization = KeyboardCapitalization.Characters),
                    modifier = Modifier.fillMaxWidth(),
                )
                val code = Hex.parse(codeText, 1)?.firstOrNull()?.toInt()?.and(0xFF)
                Button(onClick = { if (code != null) onSelect(code, state.selectedLo) }, enabled = code != null, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text(stringResource(R.string.use_code)) }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DescribirSheet(
    spell: Spell,
    onDismiss: () -> Unit,
    onSave: (String, String?, String?, String?, Boolean?) -> Unit,
) {
    var name by remember { mutableStateOf(spell.name.orEmpty()) }
    var note by remember { mutableStateOf(spell.note.orEmpty()) }
    var color by remember { mutableStateOf(spell.observedColor) }
    var pattern by remember { mutableStateOf(spell.observedPattern) }
    var vibrates by remember { mutableStateOf(spell.vibrates) }
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = com.wand.lighter.ui.theme.WandColors.Ivory,
        unfocusedTextColor = com.wand.lighter.ui.theme.WandColors.Ivory,
        cursorColor = com.wand.lighter.ui.theme.WandColors.Gilt,
        focusedBorderColor = com.wand.lighter.ui.theme.WandColors.Gilt,
        unfocusedBorderColor = com.wand.lighter.ui.theme.WandColors.Rule,
        focusedLabelColor = com.wand.lighter.ui.theme.WandColors.Gilt,
        unfocusedLabelColor = com.wand.lighter.ui.theme.WandColors.Muted,
    )
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = com.wand.lighter.ui.theme.WandColors.Surface,
        contentColor = com.wand.lighter.ui.theme.WandColors.Ivory,
    ) {
        Column(
            Modifier.fillMaxWidth().imePadding().navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp).padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(R.string.describe_spell), style = MaterialTheme.typography.titleLarge)
            Text(stringResource(R.string.spell_number, Hex.byte(spell.code)), color = com.wand.lighter.ui.theme.WandColors.Muted)
            OutlinedTextField(
                value = name, onValueChange = { name = it },
                label = { Text(stringResource(R.string.spell_name)) }, singleLine = true,
                modifier = Modifier.fillMaxWidth(), colors = fieldColors,
            )
            OutlinedTextField(
                value = note, onValueChange = { note = it },
                label = { Text(stringResource(R.string.what_did_it_do)) },
                modifier = Modifier.fillMaxWidth(), minLines = 2, colors = fieldColors,
            )

            Text(stringResource(R.string.observed_color), style = MaterialTheme.typography.titleSmall)
            val colors = listOf(
                null to R.string.observation_unknown,
                "none" to R.string.color_none,
                "red" to R.string.color_red,
                "orange" to R.string.color_orange,
                "yellow" to R.string.color_yellow,
                "green" to R.string.color_green,
                "cyan" to R.string.color_cyan,
                "blue" to R.string.color_blue,
                "purple" to R.string.color_purple,
                "white" to R.string.color_white,
                "multicolor" to R.string.color_multicolor,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                colors.forEach { (id, label) ->
                    FilterChip(
                        selected = color == id,
                        onClick = { color = id },
                        label = { Text(stringResource(label)) },
                    )
                }
            }

            Text(stringResource(R.string.observed_pattern), style = MaterialTheme.typography.titleSmall)
            val patterns = listOf(
                null to R.string.observation_unknown,
                "steady" to R.string.pattern_steady,
                "pulse" to R.string.pattern_pulse,
                "blink" to R.string.pattern_blink,
                "sequence" to R.string.pattern_sequence,
                "other" to R.string.pattern_other,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                patterns.forEach { (id, label) ->
                    FilterChip(
                        selected = pattern == id,
                        onClick = { pattern = id },
                        label = { Text(stringResource(label)) },
                    )
                }
            }

            Text(stringResource(R.string.vibration), style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                listOf(
                    null to R.string.observation_unknown,
                    true to R.string.vibration_yes,
                    false to R.string.vibration_no,
                ).forEach { (value, label) ->
                    FilterChip(
                        selected = vibrates == value,
                        onClick = { vibrates = value },
                        label = { Text(stringResource(label)) },
                    )
                }
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    colors = ButtonDefaults.textButtonColors(contentColor = com.wand.lighter.ui.theme.WandColors.Gilt),
                ) { Text(stringResource(R.string.cancel)) }
                Button(
                    onClick = { onSave(name.trim(), note.trim().ifEmpty { null }, color, pattern, vibrates) },
                    enabled = name.isNotBlank(),
                    modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                ) { Text(stringResource(R.string.save)) }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}
