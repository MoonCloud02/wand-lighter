package com.wand.lighter.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Nfc
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.rememberCoroutineScope
import com.wand.lighter.BlockReason
import com.wand.lighter.Hex
import com.wand.lighter.R
import com.wand.lighter.spells.SpellExport
import com.wand.lighter.spells.ExportFormat
import com.wand.lighter.spells.Spell
import com.wand.lighter.spells.SpellBook
import com.wand.lighter.ui.CastStatus
import com.wand.lighter.ui.WandUiState
import com.wand.lighter.ui.theme.WandColors
import com.wand.lighter.ui.theme.WandType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.nio.charset.StandardCharsets
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LanzarScreen(
    state: WandUiState,
    onSettings: () -> Unit,
    onSurprise: () -> Unit,
    onSelect: (Int, Int) -> Unit,
    onDescribe: (Int, String, String?, String?, String?, Boolean?) -> Unit,
    onClearLog: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var choose by remember { mutableStateOf(false) }
    var describe by remember { mutableStateOf<Spell?>(null) }
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item {
            Fascia(onSettings)
            Spacer(Modifier.height(12.dp))
            StatusRow(state.status)
        }
        item { SpellTicket(state) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                Button(onClick = onSurprise, modifier = Modifier.weight(1f).heightIn(min = 52.dp), colors = ButtonDefaults.buttonColors(containerColor = WandColors.Oxblood)) {
                    Text(stringResource(R.string.surprise))
                }
                OutlinedButton(
                    onClick = { choose = true },
                    modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                    border = BorderStroke(1.dp, WandColors.Gilt),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = WandColors.Gilt),
                ) {
                    Text(stringResource(R.string.change))
                }
            }
        }
        if (state.book.porDescribir().isNotEmpty()) {
            item { Text(stringResource(R.string.to_describe), style = WandType.sectionLabel, color = WandColors.Ivory) }
            items(state.book.porDescribir(), key = { it.code }) { spell ->
                Card(colors = CardDefaults.cardColors(containerColor = WandColors.Surface)) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.spell_number, Hex.byte(spell.code)), modifier = Modifier.weight(1f), color = WandColors.Ivory)
                        TextButton(
                            onClick = { describe = spell },
                            modifier = Modifier.heightIn(min = 48.dp),
                            colors = ButtonDefaults.textButtonColors(contentColor = WandColors.Gilt),
                        ) { Text(stringResource(R.string.describe)) }
                    }
                }
            }
        }
        if (state.advanced) item { RegistroCard(state.log, state.book, onClearLog) }
    }
    if (choose) CambiarSheet(state, onDismiss = { choose = false }, onSelect = { code, lo -> onSelect(code, lo); choose = false })
    describe?.let { spell ->
        DescribirSheet(
            spell,
            onDismiss = { describe = null },
            onSave = { name, note, color, pattern, vibrates ->
                onDescribe(spell.code, name, note, color, pattern, vibrates)
                describe = null
            },
        )
    }
}

@Composable
private fun Fascia(onSettings: () -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Surface(color = WandColors.Fascia, shape = RoundedCornerShape(3.dp)) {
            Row(Modifier.fillMaxWidth().padding(start = 12.dp, end = 6.dp, top = 7.dp, bottom = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.app_title), style = WandType.fascia, color = WandColors.Gilt)
                    Text(stringResource(R.string.app_subtitle), style = WandType.efecto, color = WandColors.Gilt)
                }
                IconButton(onClick = onSettings, modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)) {
                    Icon(Icons.Rounded.Settings, contentDescription = stringResource(R.string.settings), tint = WandColors.Gilt)
                }
            }
        }
        Spacer(Modifier.height(3.dp))
        Surface(color = WandColors.Gilt, shape = RoundedCornerShape(3.dp), modifier = Modifier.fillMaxWidth().height(2.dp)) {}
        Spacer(Modifier.height(2.dp))
        Surface(color = WandColors.Gilt, shape = RoundedCornerShape(3.dp), modifier = Modifier.fillMaxWidth().height(1.dp)) {}
    }
}

@Composable
private fun StatusRow(status: CastStatus) {
    val text = when (status) {
        CastStatus.Ready -> stringResource(R.string.status_ready)
        CastStatus.Casting -> stringResource(R.string.status_casting)
        is CastStatus.Launched -> stringResource(R.string.status_launched)
        is CastStatus.Unconfirmed -> stringResource(R.string.status_unconfirmed)
        is CastStatus.Blocked -> when (status.reason) {
            BlockReason.UID_LENGTH -> stringResource(R.string.block_uid)
            BlockReason.NO_VERSION -> stringResource(R.string.block_no_version)
            BlockReason.UNKNOWN_CHIP -> stringResource(R.string.block_unknown_chip, status.detail)
            BlockReason.NO_CONFIG -> stringResource(R.string.block_no_config)
            BlockReason.AUTH_LIMITED -> stringResource(R.string.block_auth_limited, status.detail)
        }
        is CastStatus.Rejected -> stringResource(R.string.status_rejected, status.pwd)
        is CastStatus.InvalidPassword -> stringResource(R.string.status_invalid_password)
        CastStatus.Moved -> stringResource(R.string.status_moved)
        is CastStatus.DiagnosticDone -> stringResource(R.string.status_diag_done)
        is CastStatus.DiagnosticPartial -> stringResource(R.string.status_diag_partial, Hex.byte(status.page))
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Icon(Icons.Rounded.Nfc, contentDescription = null, tint = WandColors.Gilt)
        Column {
            Text(text, color = WandColors.Ivory, style = MaterialTheme.typography.bodyMedium)
            Text(stringResource(R.string.status_hint), color = WandColors.Muted, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun SpellTicket(state: WandUiState) {
    val context = LocalContext.current
    val confirmed = state.status as? CastStatus.Launched
    val rotation = remember { Animatable(0f) }
    LaunchedEffect(confirmed?.atMillis) {
        if (confirmed != null) {
            val animationsEnabled = runCatching { Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) != 0f }.getOrDefault(true)
            if (animationsEnabled) {
                rotation.snapTo(-3f)
                rotation.animateTo(0f, spring(dampingRatio = 0.5f, stiffness = 800f))
            } else rotation.snapTo(0f)
        }
    }
    Column(Modifier.fillMaxWidth().rotate(rotation.value)) {
        Surface(color = WandColors.Ivory, shape = RoundedCornerShape(5.dp), modifier = Modifier.padding(3.dp).fillMaxWidth()) {
                Column(
                    Modifier.fillMaxWidth()
                        .padding(6.dp)
                        .border(1.dp, WandColors.Fascia, RoundedCornerShape(2.dp))
                        .padding(3.dp)
                        .border(1.dp, WandColors.Fascia, RoundedCornerShape(1.dp))
                        .padding(horizontal = 12.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                    Text(if (state.surprise) stringResource(R.string.spell_unknown_number) else stringResource(R.string.spell_number, Hex.byte(state.selectedCode)), style = WandType.ticketNumber, color = WandColors.Ink)
                    val spell = state.book.spells[state.selectedCode]
                    Text(
                        text = when { state.surprise -> stringResource(R.string.surprise_name); spell?.name != null -> spell.name; else -> stringResource(R.string.unnamed_spell) },
                        style = WandType.spellName,
                        color = WandColors.Ink,
                    )
                    Text(stringResource(R.string.effect_label), style = WandType.efecto, color = WandColors.Ink)
                    Text(spell?.note ?: stringResource(R.string.effect_unknown), color = WandColors.Ink, style = MaterialTheme.typography.bodyLarge)
                    if (state.advanced) Text(stringResource(R.string.command_preview, Hex.byte(state.selectedCode), Hex.byte(state.selectedLo)), color = WandColors.Ink, style = MaterialTheme.typography.labelMedium)
                    if (confirmed?.code == state.selectedCode) {
                        val time = remember(confirmed.atMillis) { SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(confirmed.atMillis)) }
                        Text(stringResource(R.string.launched_stamp, time), color = WandColors.Gilt, style = MaterialTheme.typography.labelLarge)
                    }
                }
        }
    }
}

@Composable
private fun RegistroCard(log: List<com.wand.lighter.cast.LogEntry>, book: SpellBook, onClear: () -> Unit) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var pendingCsv by remember { mutableStateOf("") }
    var pendingJson by remember { mutableStateOf("") }
    var includeUnredactedLog by rememberSaveable { mutableStateOf(false) }
    val nak = stringResource(R.string.nak)
    val exportSaved = stringResource(R.string.export_saved)
    val exportFailed = stringResource(R.string.export_failed)
    val exportCopied = stringResource(R.string.export_copied)
    val shareFailed = stringResource(R.string.share_failed)
    val csvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) writeExport(uri, pendingCsv, context, coroutineScope, snackbarHostState, exportSaved, exportFailed)
    }
    val jsonLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) writeExport(uri, pendingJson, context, coroutineScope, snackbarHostState, exportSaved, exportFailed)
    }
    fun copyExport(content: String) {
        clipboard.setText(AnnotatedString(content))
        coroutineScope.launch { snackbarHostState.showSnackbar(exportCopied) }
    }
    fun shareExport(content: String, subject: String) {
        runCatching {
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, content)
            }
            context.startActivity(Intent.createChooser(sendIntent, context.getString(R.string.share_export_title, subject)))
        }.onFailure {
            coroutineScope.launch { snackbarHostState.showSnackbar(shareFailed) }
        }
    }
    fun saveCsv(content: String, prefix: String) {
        pendingCsv = content
        csvLauncher.launch("$prefix-${System.currentTimeMillis()}.csv")
    }
    fun saveJson(content: String, prefix: String) {
        pendingJson = content
        jsonLauncher.launch("$prefix-${System.currentTimeMillis()}.json")
    }
    Card(colors = CardDefaults.cardColors(containerColor = WandColors.Surface)) {
        Column(Modifier.fillMaxWidth().padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.log_title), style = WandType.sectionLabel, modifier = Modifier.weight(1f))
                TextButton(onClick = {
                    val lines = SpellExport.redactLogEntries(log, redactSensitive = !includeUnredactedLog).joinToString("\n") { entry ->
                        context.getString(R.string.log_entry_format, entry.label, entry.cmd, entry.resp ?: nak)
                    }
                    clipboard.setText(AnnotatedString(lines))
                }, enabled = log.isNotEmpty(), modifier = Modifier.heightIn(min = 48.dp), colors = ButtonDefaults.textButtonColors(contentColor = WandColors.Gilt)) { Text(stringResource(R.string.copy)) }
                TextButton(onClick = onClear, modifier = Modifier.heightIn(min = 48.dp), colors = ButtonDefaults.textButtonColors(contentColor = WandColors.Gilt)) { Text(stringResource(R.string.clear)) }
            }
            Text(stringResource(R.string.export_log_section), style = MaterialTheme.typography.labelLarge, color = WandColors.Muted)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.log_without_redaction), modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                Switch(checked = includeUnredactedLog, onCheckedChange = { includeUnredactedLog = it })
            }
            if (includeUnredactedLog) {
                Text(
                    stringResource(R.string.log_unredacted_warning),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ExportActionMenu(
                    label = stringResource(R.string.export_log_csv), format = ExportFormat.CSV,
                    enabled = log.isNotEmpty(),
                    modifier = Modifier.weight(1f),
                    onSave = { saveCsv(SpellExport.log(log, ExportFormat.CSV, redactSensitive = !includeUnredactedLog), "wand-lighter-log") },
                    onCopy = { copyExport(SpellExport.log(log, ExportFormat.CSV, redactSensitive = !includeUnredactedLog)) },
                    onShare = { shareExport(SpellExport.log(log, ExportFormat.CSV, redactSensitive = !includeUnredactedLog), context.getString(R.string.share_protocol_subject, "CSV")) },
                )
                ExportActionMenu(
                    label = stringResource(R.string.export_log_json), format = ExportFormat.JSON,
                    enabled = log.isNotEmpty(),
                    modifier = Modifier.weight(1f),
                    onSave = { saveJson(SpellExport.log(log, ExportFormat.JSON, redactSensitive = !includeUnredactedLog), "wand-lighter-log") },
                    onCopy = { copyExport(SpellExport.log(log, ExportFormat.JSON, redactSensitive = !includeUnredactedLog)) },
                    onShare = { shareExport(SpellExport.log(log, ExportFormat.JSON, redactSensitive = !includeUnredactedLog), context.getString(R.string.share_protocol_subject, "JSON")) },
                )
            }
            Text(stringResource(R.string.export_effects_section), style = MaterialTheme.typography.labelLarge, color = WandColors.Muted)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ExportActionMenu(
                    label = stringResource(R.string.export_effects_csv), format = ExportFormat.CSV,
                    enabled = book.spells.isNotEmpty(),
                    modifier = Modifier.weight(1f),
                    onSave = { saveCsv(SpellExport.effects(book, ExportFormat.CSV), "wand-lighter-effects") },
                    onCopy = { copyExport(SpellExport.effects(book, ExportFormat.CSV)) },
                    onShare = { shareExport(SpellExport.effects(book, ExportFormat.CSV), context.getString(R.string.share_effects_subject, "CSV")) },
                )
                ExportActionMenu(
                    label = stringResource(R.string.export_effects_json), format = ExportFormat.JSON,
                    enabled = book.spells.isNotEmpty(),
                    modifier = Modifier.weight(1f),
                    onSave = { saveJson(SpellExport.effects(book, ExportFormat.JSON), "wand-lighter-effects") },
                    onCopy = { copyExport(SpellExport.effects(book, ExportFormat.JSON)) },
                    onShare = { shareExport(SpellExport.effects(book, ExportFormat.JSON), context.getString(R.string.share_effects_subject, "JSON")) },
                )
            }
            if (log.isEmpty()) Text(stringResource(R.string.log_empty))
            else Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                log.takeLast(30).forEach { entry ->
                    Text(stringResource(R.string.log_entry_format, entry.label, entry.cmd, entry.resp ?: nak), fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
                }
            }
            SnackbarHost(snackbarHostState, modifier = Modifier.padding(top = 8.dp))
        }
    }
}

@Composable
private fun ExportActionMenu(
    label: String,
    format: ExportFormat,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onSave: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val formatName = format.name
    Box(modifier) {
        TextButton(
            onClick = { expanded = true },
            enabled = enabled,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            colors = ButtonDefaults.textButtonColors(contentColor = WandColors.Gilt),
        ) { Text(label) }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.save_export_format, formatName)) },
                onClick = { expanded = false; onSave() },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.copy_export_format, formatName)) },
                onClick = { expanded = false; onCopy() },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.share_export_format, formatName)) },
                onClick = { expanded = false; onShare() },
            )
        }
    }
}

private fun writeExport(
    uri: android.net.Uri,
    content: String,
    context: android.content.Context,
    scope: kotlinx.coroutines.CoroutineScope,
    snackbar: SnackbarHostState,
    savedMessage: String,
    failedMessage: String,
) {
    scope.launch {
        val result = withContext(Dispatchers.IO) {
            runCatching {
                val output = context.contentResolver.openOutputStream(uri)
                    ?: error("Could not open selected document")
                output.use { it.write(content.toByteArray(StandardCharsets.UTF_8)) }
            }
        }
        snackbar.showSnackbar(if (result.isSuccess) savedMessage else failedMessage)
    }
}
