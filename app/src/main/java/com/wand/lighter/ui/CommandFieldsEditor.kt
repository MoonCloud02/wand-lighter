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
        val (newHi, newLo) = CommandWord.withField(hi, lo, field, value)
        onChange(newHi, newLo)
    }
    val rows = listOf(
        CommandField.TYPE to CommandField.VIBRATION,
        CommandField.BRIGHTNESS to CommandField.COLOR,
        CommandField.DURATION to CommandField.RESERVED,
    )
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.command_fields_title), style = MaterialTheme.typography.titleSmall)
        rows.forEach { (left, right) ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                listOf(left, right).forEach { field ->
                    FieldDropdown(
                        field = field,
                        selected = fields[field],
                        onSelect = { select(field, it) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
        Text(
            stringResource(R.string.command_fields_unconfirmed),
            style = MaterialTheme.typography.labelSmall,
            color = WandColors.Muted,
        )
        if (showsSpeedHint(fields)) {
            Text(
                stringResource(R.string.command_fields_speed_hint),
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
    field: CommandField,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    val names = stringArrayResource(namesRes(field))
    val label = stringResource(labelRes(field))
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }, modifier = modifier) {
        OutlinedTextField(
            value = optionLabel(selected, names[selected]),
            onValueChange = {},
            readOnly = true,
            singleLine = false,
            maxLines = 2,
            label = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (field == CommandField.COLOR) ColorDot(colorSwatchArgb(selected))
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
            names.forEachIndexed { index, name ->
                DropdownMenuItem(
                    text = { Text(optionLabel(index, name)) },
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
private fun ColorDot(argb: Long?) {
    val base = Modifier.size(10.dp)
    if (argb != null) {
        Box(base.background(Color(argb), CircleShape))
    } else {
        Box(base.border(1.dp, WandColors.Muted, CircleShape))
    }
}
