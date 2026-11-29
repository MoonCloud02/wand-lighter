package com.wand.lighter.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
    var loText by remember { mutableStateOf("10") }
    val options = (state.book.named() + state.book.porDescribir()).distinctBy { it.code }
    ModalBottomSheet(onDismissRequest = onDismiss) {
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
            OutlinedTextField(
                value = codeText, onValueChange = { codeText = it.filter(Char::isLetterOrDigit).take(2).uppercase() },
                label = { Text(stringResource(R.string.code_hex)) }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii, capitalization = KeyboardCapitalization.Characters),
                modifier = Modifier.fillMaxWidth(),
            )
            if (state.advanced) OutlinedTextField(
                value = loText, onValueChange = { loText = it.filter(Char::isLetterOrDigit).take(2).uppercase() },
                label = { Text(stringResource(R.string.lo_hex)) }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii, capitalization = KeyboardCapitalization.Characters),
                modifier = Modifier.fillMaxWidth(),
            )
            val code = Hex.parse(codeText, 1)?.firstOrNull()?.toInt()?.and(0xFF)
            val lo = Hex.parse(loText, 1)?.firstOrNull()?.toInt()?.and(0xFF) ?: 0x10
            Button(onClick = { if (code != null) onSelect(code, lo) }, enabled = code != null, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text(stringResource(R.string.use_code)) }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
fun DescribirDialog(spell: Spell, onDismiss: () -> Unit, onSave: (String, String?) -> Unit) {
    var name by remember { mutableStateOf(spell.name.orEmpty()) }
    var note by remember { mutableStateOf(spell.note.orEmpty()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.describe_spell)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text(stringResource(R.string.spell_name)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(note, { note = it }, label = { Text(stringResource(R.string.what_did_it_do)) }, modifier = Modifier.fillMaxWidth(), minLines = 2)
            }
        },
        confirmButton = { TextButton(onClick = { onSave(name.trim(), note.trim().ifEmpty { null }) }, enabled = name.isNotBlank(), colors = ButtonDefaults.textButtonColors(contentColor = com.wand.lighter.ui.theme.WandColors.Gilt)) { Text(stringResource(R.string.save)) } },
        dismissButton = { TextButton(onClick = onDismiss, colors = ButtonDefaults.textButtonColors(contentColor = com.wand.lighter.ui.theme.WandColors.Gilt)) { Text(stringResource(R.string.cancel)) } },
    )
}
