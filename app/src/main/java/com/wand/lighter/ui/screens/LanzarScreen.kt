package com.wand.lighter.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.foundation.background
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.platform.LocalUriHandler
import com.wand.lighter.ui.grimorio.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.wand.lighter.Hex
import com.wand.lighter.R
import com.wand.lighter.ui.isSelected
import com.wand.lighter.spells.SpellExport
import com.wand.lighter.spells.ExportFormat
import com.wand.lighter.spells.Spell
import com.wand.lighter.spells.SpellBook
import com.wand.lighter.ui.WandUiState
import com.wand.lighter.ui.theme.WandColors
import com.wand.lighter.ui.theme.WandType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.nio.charset.StandardCharsets

@Composable
fun LanzarScreen(
    state: WandUiState,
    onSettings: () -> Unit,
    onSurprise: () -> Unit,
    onSelect: (Int, Int) -> Unit,
    onDescribe: (Int, Int, String, String?, String?, String?, Boolean?) -> Unit,
    onClearLog: () -> Unit,
    onToggleFavorite: (Int, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var choose by remember { mutableStateOf(false) }
    var describe by remember { mutableStateOf<Spell?>(null) }
    val animate = rememberAnimationsEnabled()
    val presentation = castPresentation(state.status, state.selectedCode)
    val surpriseName = stringResource(R.string.surprise_name)
    // A surprise keeps its code hidden until cast, as before.
    val shown = if (state.surprise) EffectView(state.selectedCode, state.selectedLo, surpriseName, null, null, null, null, false)
    else effectViewOf(state.book, state.selectedCode, state.selectedLo, state.communityCatalog)
    val recent = recentCasts(state.book, 4, state.communityCatalog)
    val uriHandler = LocalUriHandler.current
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item {
            Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                WandMark(Modifier.padding(end = 10.dp))
                Text(stringResource(R.string.app_name), style = WandType.display(22), color = WandColors.Ivory, modifier = Modifier.weight(1f))
                IconButton(onClick = onSettings) {
                    Icon(Icons.Rounded.Settings, contentDescription = stringResource(R.string.settings), tint = WandColors.Ivory)
                }
            }
            if (presentation.kind == CastKind.ERROR) {
                ErrorCard(presentation, onRecovery = { r ->
                    // Presentation only shows DESCRIBE for an Unconfirmed of the shown code.
                    if (r == Recovery.DESCRIBE) describe = state.book[state.selectedCode, state.selectedLo] ?: Spell(state.selectedCode, state.selectedLo)
                    else onSettings()
                })
            } else StatusLine(presentation, animate)
        }
        item {
            EffectHero(
                view = shown,
                kind = presentation.kind,
                ackAtMillis = presentation.ackAtMillis,
                showCode = state.advanced && !state.surprise,
                // Hidden while a surprise is armed: the heart would reveal or silently change the hidden code.
                onToggleFavorite = if (state.surprise) null else ({ onToggleFavorite(state.selectedCode, state.selectedLo) }),
                animate = animate,
            )
            if (state.advanced && !state.surprise) {
                Text(
                    stringResource(R.string.command_preview, Hex.byte(state.selectedCode), Hex.byte(state.selectedLo)),
                    color = WandColors.Muted, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(top = 10.dp),
                )
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = { choose = true }, modifier = Modifier.weight(1f).heightIn(min = 52.dp)) {
                    Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.change))
                }
                OutlinedButton(onClick = onSurprise, modifier = Modifier.weight(1f).heightIn(min = 52.dp)) {
                    Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.surprise_short))
                }
            }
        }
        if (recent.isNotEmpty()) item {
            Text(stringResource(R.string.repeat_title), style = WandType.display(19), color = WandColors.Ivory, modifier = Modifier.padding(top = 4.dp, bottom = 6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(recent, key = { it.codeLabel }) { v ->
                    FilterChip(
                        selected = state.isSelected(v.code, v.lo),
                        onClick = { onSelect(v.code, v.lo) },
                        label = { Text(effectName(v)) },
                        leadingIcon = { Box(Modifier.size(10.dp).background(effectColor(v), CircleShape)) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }
        }
        if (state.book.porDescribir().isNotEmpty()) {
            item { Text(stringResource(R.string.to_describe), style = WandType.display(19), color = WandColors.Ivory) }
            items(state.book.porDescribir(), key = { "${it.code}/${it.lo}" }) { spell ->
                EffectRow(effectViewOf(state.book, spell.code, spell.lo, state.communityCatalog), selected = false, onClick = { describe = spell }, action = stringResource(R.string.describe))
            }
        }
        if (state.advanced) item { RegistroCard(state.log, state.book, onClearLog) }
        item {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                TextButton(onClick = { runCatching { uriHandler.openUri(KOFI_URL) } }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Icon(Icons.Rounded.Coffee, contentDescription = null, tint = WandColors.Muted, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.kofi_support), color = WandColors.Muted, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
    if (choose) CambiarSheet(state, onDismiss = { choose = false }, onSelect = { code, lo -> onSelect(code, lo); choose = false })
    describe?.let { spell ->
        DescribirSheet(
            spell,
            onDismiss = { describe = null },
            onSave = { name, note, color, pattern, vibrates ->
                onDescribe(spell.code, spell.lo, name, note, color, pattern, vibrates)
                describe = null
            },
        )
    }
}

private const val KOFI_URL = "https://ko-fi.com/miguelluna02"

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
