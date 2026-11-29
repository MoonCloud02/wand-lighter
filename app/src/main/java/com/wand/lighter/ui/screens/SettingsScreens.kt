package com.wand.lighter.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.wand.lighter.R
import com.wand.lighter.ui.WandUiState
import com.wand.lighter.ui.theme.WandColors

@Composable
fun AjustesScreen(
    state: WandUiState,
    onBack: () -> Unit,
    onAuto: (Boolean) -> Unit,
    onKey: (String) -> Unit,
    onResetKey: () -> Unit,
    onPwd: (String) -> Unit,
    onAdvanced: (Boolean) -> Unit,
    onDiagnose: () -> Unit,
    onShowRisk: () -> Unit,
) {
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back)) }
            Text(stringResource(R.string.settings), style = MaterialTheme.typography.headlineSmall)
        }
        Text(stringResource(R.string.password_source), style = MaterialTheme.typography.titleMedium)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                Modifier.weight(1f).heightIn(min = 48.dp).selectable(
                    selected = state.passwordAuto,
                    onClick = { onAuto(true) },
                    role = Role.RadioButton,
                ),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(
                    selected = state.passwordAuto,
                    onClick = null,
                    colors = RadioButtonDefaults.colors(selectedColor = WandColors.Gilt, unselectedColor = WandColors.Muted),
                )
                Text(stringResource(R.string.password_auto))
            }
            Row(
                Modifier.weight(1f).heightIn(min = 48.dp).selectable(
                    selected = !state.passwordAuto,
                    onClick = { onAuto(false) },
                    role = Role.RadioButton,
                ),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(
                    selected = !state.passwordAuto,
                    onClick = null,
                    colors = RadioButtonDefaults.colors(selectedColor = WandColors.Gilt, unselectedColor = WandColors.Muted),
                )
                Text(stringResource(R.string.password_manual))
            }
        }
        if (state.passwordAuto) {
            OutlinedTextField(state.keyText, onKey, label = { Text(stringResource(R.string.key_hex)) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedButton(
                onClick = onResetKey,
                modifier = Modifier.heightIn(min = 48.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = WandColors.Gilt),
            ) { Text(stringResource(R.string.default_key)) }
        } else {
            OutlinedTextField(state.pwdText, onPwd, label = { Text(stringResource(R.string.password_hex)) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        }
        HorizontalDivider()
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.advanced_mode), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.advanced_description), style = MaterialTheme.typography.bodySmall)
            }
            Switch(checked = state.advanced, onCheckedChange = onAdvanced)
        }
        if (state.advanced) {
            OutlinedButton(
                onClick = onDiagnose,
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = WandColors.Gilt),
            ) { Text(stringResource(R.string.diagnose_next)) }
            if (state.diagnoseNext) Text(stringResource(R.string.diagnose_armed), color = MaterialTheme.colorScheme.secondary)
        }
        HorizontalDivider()
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
            Text(stringResource(R.string.safe_mode), style = MaterialTheme.typography.titleMedium)
        }
        Text(stringResource(R.string.safe_rule_one))
        Text(stringResource(R.string.safe_rule_two))
        Text(stringResource(R.string.safe_rule_three))
        Text(stringResource(R.string.safe_rule_four))
        TextButton(onClick = onShowRisk, modifier = Modifier.heightIn(min = 48.dp), colors = ButtonDefaults.textButtonColors(contentColor = WandColors.Gilt)) { Text(stringResource(R.string.view_risk)) }
    }
}

@Composable
fun AvisoScreen(onAccept: () -> Unit, canDismiss: Boolean = false) {
    var checked by remember { mutableStateOf(false) }
    Column(
        Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 28.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Text(stringResource(R.string.risk_title), style = MaterialTheme.typography.headlineMedium)
        Text(stringResource(R.string.risk_intro), style = MaterialTheme.typography.bodyLarge)
        Text(stringResource(R.string.risk_point_one))
        Text(stringResource(R.string.risk_point_two))
        Text(stringResource(R.string.risk_point_three))
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(
                value = checked,
                role = Role.Checkbox,
                onValueChange = { checked = it },
            ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(
                checked = checked,
                onCheckedChange = null,
                colors = CheckboxDefaults.colors(checkedColor = WandColors.Gilt, checkmarkColor = WandColors.Ink, uncheckedColor = WandColors.Muted),
            )
            Text(stringResource(R.string.risk_accept_label), modifier = Modifier.weight(1f))
        }
        Button(onClick = onAccept, enabled = checked, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
            Text(stringResource(if (canDismiss) R.string.close else R.string.start))
        }
    }
}

@Composable
fun ProximamenteScreen(title: String, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.headlineSmall)
            Text(stringResource(R.string.coming_soon))
        }
    }
}
