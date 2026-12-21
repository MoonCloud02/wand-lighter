package com.wand.lighter.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.unit.dp
import com.wand.lighter.R
import com.wand.lighter.spells.ExportFormat
import com.wand.lighter.spells.ExportKind
import com.wand.lighter.spells.SpellExport
import com.wand.lighter.ui.WandUiState
import com.wand.lighter.ui.theme.WandColors
import com.wand.lighter.ui.theme.WandType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.nio.charset.StandardCharsets

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExportarScreen(state: WandUiState, initialKind: ExportKind, onBack: () -> Unit, modifier: Modifier = Modifier) {
    var kind by rememberSaveable { mutableStateOf(initialKind) }
    var format by rememberSaveable { mutableStateOf(ExportFormat.CSV) }
    var unredacted by rememberSaveable { mutableStateOf(false) }
    val content = remember(kind, format, unredacted, state.book, state.log) {
        SpellExport.content(kind, format, state.book, state.log, unredacted && kind == ExportKind.LOG)
    }
    // The file keeps HI and LO; only the preview hides them outside advanced mode.
    val preview = remember(content, kind, format, state.advanced) {
        if (state.advanced) content else SpellExport.content(kind, format, state.book, state.log, unredacted = false, includeCodes = false)
    }
    val fileName = remember(kind, format) { SpellExport.fileName(kind, format, System.currentTimeMillis()) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val saved = stringResource(R.string.export_saved)
    val failed = stringResource(R.string.export_failed)
    val shareFailed = stringResource(R.string.share_failed)
    val csvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        // The current content, not one captured at launch: the activity may be recreated while the picker is open.
        if (uri != null) content?.let { writeExport(uri, it, context, scope, snackbar, saved, failed) } ?: scope.launch { snackbar.showSnackbar(failed) }
    }
    val jsonLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        // The current content, not one captured at launch: the activity may be recreated while the picker is open.
        if (uri != null) content?.let { writeExport(uri, it, context, scope, snackbar, saved, failed) } ?: scope.launch { snackbar.showSnackbar(failed) }
    }
    fun save() {
        (if (format == ExportFormat.CSV) csvLauncher else jsonLauncher).launch(fileName)
    }
    fun share(text: String) {
        val subject = context.getString(
            if (kind == ExportKind.LOG) R.string.share_protocol_subject else R.string.share_effects_subject,
            format.name,
        )
        runCatching {
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, text)
            }
            context.startActivity(Intent.createChooser(send, context.getString(R.string.share_export_title, subject)))
        }.onFailure { scope.launch { snackbar.showSnackbar(shareFailed) } }
    }

    Box(modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back)) }
                Text(stringResource(R.string.export_title), style = WandType.display(22), color = WandColors.Ivory, modifier = Modifier.padding(start = 8.dp))
            }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
                Text(stringResource(R.string.export_intro), color = WandColors.Muted, style = MaterialTheme.typography.bodyMedium)
                FieldLabel(stringResource(R.string.export_what))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChoiceChip(stringResource(R.string.export_kind_notes), kind == ExportKind.NOTES) { kind = ExportKind.NOTES }
                    if (state.advanced) ChoiceChip(stringResource(R.string.export_kind_log), kind == ExportKind.LOG) { kind = ExportKind.LOG }
                }
                FieldLabel(stringResource(R.string.export_format))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChoiceChip(stringResource(R.string.export_format_csv), format == ExportFormat.CSV) { format = ExportFormat.CSV }
                    ChoiceChip(stringResource(R.string.export_format_json), format == ExportFormat.JSON) { format = ExportFormat.JSON }
                }
                if (kind == ExportKind.LOG) {
                    Row(
                        Modifier.fillMaxWidth().padding(top = 10.dp).heightIn(min = 64.dp)
                            .toggleable(value = unredacted, role = Role.Switch, onValueChange = { unredacted = it }),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(R.string.export_raw_title), color = WandColors.Ivory, fontWeight = FontWeight.Medium)
                            Text(stringResource(R.string.export_raw_body), color = WandColors.Muted, style = MaterialTheme.typography.bodySmall)
                        }
                        Switch(checked = unredacted, onCheckedChange = null)
                    }
                    if (unredacted) {
                        Column(
                            Modifier.fillMaxWidth().padding(top = 12.dp)
                                .background(WandColors.Surface, RoundedCornerShape(14.dp))
                                .border(1.dp, Color(0xFF7A4A52), RoundedCornerShape(14.dp))
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.Warning, contentDescription = null, tint = WandColors.Danger, modifier = Modifier.size(20.dp))
                                Text(stringResource(R.string.export_raw_warn_title), color = WandColors.Danger, fontWeight = FontWeight.SemiBold)
                            }
                            Text(stringResource(R.string.export_raw_warn_body), color = WandColors.Muted, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                FieldLabel(stringResource(R.string.export_preview, fileName))
                Text(
                    preview ?: stringResource(R.string.log_empty),
                    fontFamily = FontFamily.Monospace,
                    style = MaterialTheme.typography.bodySmall,
                    color = WandColors.Muted,
                    softWrap = false,
                    modifier = Modifier.fillMaxWidth().heightIn(max = 220.dp)
                        .background(Color(0xFF1D1524), RoundedCornerShape(12.dp))
                        .border(1.dp, WandColors.Rule, RoundedCornerShape(12.dp))
                        .verticalScroll(rememberScrollState())
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                )
                Spacer(Modifier.height(24.dp))
            }
            HorizontalDivider(color = WandColors.Rule)
            Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = ::save, enabled = content != null, modifier = Modifier.weight(1f).heightIn(min = 52.dp)) {
                    Text(stringResource(R.string.export_save))
                }
                Button(onClick = { content?.let(::share) }, enabled = content != null, modifier = Modifier.weight(1f).heightIn(min = 52.dp)) {
                    Text(stringResource(R.string.export_share))
                }
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(bottom = 96.dp))
    }
}

@Composable
private fun FieldLabel(text: String) {
    Text(text, color = WandColors.Muted, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 18.dp, bottom = 8.dp))
}

@Composable
private fun ChoiceChip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(selected = selected, onClick = onClick, label = { Text(label) }, modifier = Modifier.heightIn(min = 48.dp))
}

private fun writeExport(
    uri: android.net.Uri,
    content: String,
    context: android.content.Context,
    scope: CoroutineScope,
    snackbar: SnackbarHostState,
    savedMessage: String,
    failedMessage: String,
) {
    scope.launch {
        val result = withContext(Dispatchers.IO) {
            runCatching {
                val output = context.contentResolver.openOutputStream(uri) ?: error("Could not open selected document")
                output.use { it.write(content.toByteArray(StandardCharsets.UTF_8)) }
            }
        }
        snackbar.showSnackbar(if (result.isSuccess) savedMessage else failedMessage)
    }
}
