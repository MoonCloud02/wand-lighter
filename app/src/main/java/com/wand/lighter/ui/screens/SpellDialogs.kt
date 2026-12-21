package com.wand.lighter.ui.screens

import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.wand.lighter.ui.grimorio.*
import com.wand.lighter.ui.theme.WandType
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.wand.lighter.Hex
import com.wand.lighter.R
import com.wand.lighter.ui.isSelected
import com.wand.lighter.spells.Spell
import com.wand.lighter.ui.WandUiState
import com.wand.lighter.ui.theme.WandColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CambiarSheet(state: WandUiState, onDismiss: () -> Unit, onSelect: (Int, Int) -> Unit, onOpenCollection: () -> Unit) {
    var codeText by remember { mutableStateOf("") }
    var query by remember { mutableStateOf("") }
    val context = LocalContext.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = com.wand.lighter.ui.theme.WandColors.Surface,
        contentColor = com.wand.lighter.ui.theme.WandColors.Ivory,
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.choose_effect_title), style = WandType.display(22), modifier = Modifier.weight(1f))
                IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.close)) }
            }
            OutlinedTextField(
                value = query, onValueChange = { query = it },
                placeholder = { Text(stringResource(R.string.search_effects_hint)) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(26.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            val groups = cambiarGroups(state.book, query, state.communityCatalog) { v ->
                listOfNotNull(v.name, colorLabelRes(v.colorId)?.let(context::getString), patternLabelRes(v.patternId)?.let(context::getString)).joinToString(" ")
            }
            LazyColumn(Modifier.heightIn(max = 360.dp)) {
                groups.forEach { (group, views) ->
                    item(key = group.name) {
                        Text(
                            stringResource(when (group) { CambiarGroup.FAVORITES -> R.string.group_favorites; CambiarGroup.RECENT -> R.string.group_recent; CambiarGroup.DESCRIBED -> R.string.group_described }),
                            color = WandColors.Muted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.5.sp,
                            modifier = Modifier.padding(top = 18.dp, bottom = 2.dp),
                        )
                    }
                    items(views, key = { "${group.name}-${it.codeLabel}" }) { v ->
                        EffectRow(v, selected = state.isSelected(v.code, v.lo), onClick = { onSelect(v.code, v.lo) })
                    }
                }
            }
            if (groups.isEmpty()) {
                Text(
                    if (query.isBlank()) stringResource(R.string.cambiar_empty) else stringResource(R.string.search_no_match, query.trim()),
                    color = WandColors.Muted, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(vertical = 16.dp),
                )
            }
            TextButton(
                onClick = onOpenCollection,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                colors = ButtonDefaults.textButtonColors(contentColor = WandColors.Gilt),
            ) { Text(stringResource(R.string.see_full_collection)) }
            if (state.advanced) {
                Text(stringResource(R.string.other_code), style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = codeText, onValueChange = { codeText = it.filter(Char::isLetterOrDigit).take(2).uppercase() },
                    label = { Text(stringResource(R.string.code_hex)) }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii, capitalization = KeyboardCapitalization.Characters),
                    modifier = Modifier.fillMaxWidth(),
                )
                val code = Hex.parse(codeText, 1)?.firstOrNull()?.toInt()?.and(0xFF)
                Button(onClick = { if (code != null) onSelect(code, state.selectedLo) }, enabled = code != null, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text(stringResource(R.string.use_code)) }
                Text(stringResource(R.string.cambiar_lab_hint), color = WandColors.Muted, style = MaterialTheme.typography.bodySmall)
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
    var name by rememberSaveable { mutableStateOf(spell.name.orEmpty()) }
    var note by rememberSaveable { mutableStateOf(spell.note.orEmpty()) }
    var color by rememberSaveable { mutableStateOf(spell.observedColor) }
    var pattern by rememberSaveable { mutableStateOf(spell.observedPattern) }
    var vibrates by rememberSaveable { mutableStateOf(spell.vibrates) }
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
