package com.wand.lighter.ui

import androidx.annotation.ArrayRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wand.lighter.CommandField
import com.wand.lighter.CommandWord
import com.wand.lighter.R
import com.wand.lighter.bottomLinked
import com.wand.lighter.edit
import com.wand.lighter.hasVariant
import com.wand.lighter.ui.theme.WandColors

/**
 * Editable view of the 16-bit command word HI:LO. Holds no field state: every value is derived
 * from [hi] and [lo] on each recomposition, so the ± buttons and sliders stay in sync.
 */
@Composable
fun CommandFieldsEditor(
    hi: Int,
    lo: Int,
    onChange: (hi: Int, lo: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val fields = CommandWord.decode(hi, lo)
    val select: (CommandField, Int) -> Unit = { field, value ->
        val (newHi, newLo) = CommandWord.encode(fields.edit(field, value))
        onChange(newHi, newLo)
    }
    val rows = listOf(
        CommandField.TYPE to CommandField.VIBRATION,
        CommandField.BRIGHTNESS to CommandField.COLOR,
        CommandField.DURATION to CommandField.RESERVED,
    )
    val colorNames = stringArrayResource(R.array.command_color_names)
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.command_fields_title), style = MaterialTheme.typography.titleSmall)
        rows.forEach { (left, right) ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                listOf(left, right).forEach { field ->
                    if (field == CommandField.DURATION && fields.hasVariant) {
                        // With a variant, bits 6–3 color the bottom pairs; option 0 links them to the main color.
                        val same = stringResource(R.string.command_bottom_same)
                        FieldDropdown(
                            label = stringResource(R.string.command_field_bottom_color),
                            options = listOf(same) + colorNames.mapIndexed { i, n -> optionLabel(i, n) },
                            selected = if (fields.bottomLinked) 0 else fields.duration + 1,
                            showDot = true,
                            dot = colorSwatchArgb(fields.duration),
                            onSelect = { select(CommandField.DURATION, if (it == 0) fields.color else it - 1) },
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        val names = stringArrayResource(namesRes(field))
                        FieldDropdown(
                            label = stringResource(labelRes(field)),
                            options = names.mapIndexed { i, n -> optionLabel(i, n) },
                            selected = fields[field],
                            showDot = field == CommandField.COLOR,
                            dot = colorSwatchArgb(fields.color),
                            onSelect = { select(field, it) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
        Text(
            stringResource(if (fields.hasVariant) R.string.command_fields_variant_note else R.string.command_fields_unconfirmed),
            style = MaterialTheme.typography.labelSmall,
            color = WandColors.Muted,
        )
        if (showsVibrationHint(fields)) {
            Text(
                stringResource(R.string.command_fields_vibration_hint),
                style = MaterialTheme.typography.labelSmall,
                color = WandColors.Gilt,
            )
        }
    }
}

@ArrayRes
private fun namesRes(field: CommandField): Int = when (field) {
    CommandField.TYPE -> R.array.command_type_names
    CommandField.VIBRATION -> R.array.command_vibration_names
    CommandField.BRIGHTNESS -> R.array.command_brightness_names
    CommandField.COLOR -> R.array.command_color_names
    CommandField.DURATION -> R.array.command_duration_names
    CommandField.RESERVED -> R.array.command_reserved_names
}

@StringRes
private fun labelRes(field: CommandField): Int = when (field) {
    CommandField.TYPE -> R.string.command_field_type
    CommandField.VIBRATION -> R.string.command_field_vibration
    CommandField.BRIGHTNESS -> R.string.command_field_brightness
    CommandField.COLOR -> R.string.command_field_color
    CommandField.DURATION -> R.string.command_field_duration
    CommandField.RESERVED -> R.string.command_field_reserved
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FieldDropdown(
    label: String,
    options: List<String>,
    selected: Int,
    showDot: Boolean,
    dot: Long?,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }, modifier = modifier) {
        OutlinedTextField(
            value = options[selected],
            onValueChange = {},
            readOnly = true,
            singleLine = false,
            maxLines = 2,
            label = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (showDot) ColorDot(dot)
                    Text(label)
                }
            },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            textStyle = MaterialTheme.typography.bodyMedium,
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = WandColors.Ivory,
                unfocusedTextColor = WandColors.Ivory,
                focusedBorderColor = WandColors.Gilt,
                unfocusedBorderColor = WandColors.Rule,
                focusedLabelColor = WandColors.Gilt,
                unfocusedLabelColor = WandColors.Muted,
                focusedTrailingIconColor = WandColors.Gilt,
                unfocusedTrailingIconColor = WandColors.Muted,
            ),
            modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEachIndexed { index, option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        expanded = false
                        onSelect(index)
                    },
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                )
            }
        }
    }
}

/** Decorative dot; the color name is always in the field text. Null (IR, no light) draws an empty ring. */
@Composable
internal fun ColorDot(argb: Long?) {
    val base = Modifier.size(10.dp)
    if (argb != null) {
        Box(base.background(Color(argb), CircleShape))
    } else {
        Box(base.border(1.dp, WandColors.Muted, CircleShape))
    }
}
