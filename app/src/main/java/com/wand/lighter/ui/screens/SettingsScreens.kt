package com.wand.lighter.ui.screens

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.wand.lighter.ui.UpdatePhase
import com.wand.lighter.ui.VersionLine
import com.wand.lighter.ui.versionLine
import com.wand.lighter.ui.grimorio.openNfcSettings
import com.wand.lighter.update.AppRelease
import com.wand.lighter.update.canInstall
import com.wand.lighter.update.installIntent
import com.wand.lighter.update.unknownSourcesIntent
import java.io.File
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wand.lighter.AppLanguage
import com.wand.lighter.AppLanguages
import com.wand.lighter.BuildConfig
import com.wand.lighter.Links
import com.wand.lighter.R
import com.wand.lighter.spells.ExportKind
import com.wand.lighter.ui.EraseState
import com.wand.lighter.ui.WandUiState
import com.wand.lighter.ui.sharing
import com.wand.lighter.ui.theme.WandColors
import com.wand.lighter.ui.theme.WandType

@OptIn(ExperimentalMaterial3Api::class)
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
    onOpenLab: () -> Unit,
    onOpenExport: (ExportKind) -> Unit,
    onShare: (Boolean) -> Unit,
    onErase: () -> Unit,
    onEraseShown: () -> Unit,
    onCheckUpdate: () -> Unit,
    onStartUpdate: () -> Unit,
    onCancelUpdate: () -> Unit,
    onConsumeReady: () -> File?,
    focusPassword: Boolean = false,
) {
    val activity = LocalContext.current as Activity
    val uriHandler = LocalUriHandler.current
    val language = remember { AppLanguages.current(activity) }
    var languageOpen by rememberSaveable { mutableStateOf(false) }
    var confirmErase by rememberSaveable { mutableStateOf(false) }
    var manualOpen by rememberSaveable { mutableStateOf(focusPassword) }
    var permissionOpen by rememberSaveable { mutableStateOf(false) }
    var awaitingPermission by rememberSaveable { mutableStateOf(false) }
    val lifecycleOwner = LocalLifecycleOwner.current
    val latestStart by rememberUpdatedState(onStartUpdate)
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && awaitingPermission) {
                awaitingPermission = false
                if (canInstall(activity)) latestStart()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val snackbar = remember { SnackbarHostState() }
    val working = stringResource(R.string.erase_working)
    val done = stringResource(R.string.erase_done)
    val failed = stringResource(R.string.erase_failed)
    val retry = stringResource(R.string.retry)
    LaunchedEffect(state.erase) {
        when (state.erase) {
            EraseState.Idle -> Unit
            EraseState.Working -> snackbar.showSnackbar(working, duration = SnackbarDuration.Indefinite)
            EraseState.Done -> { snackbar.showSnackbar(done); onEraseShown() }
            EraseState.Failed -> {
                val result = snackbar.showSnackbar(failed, actionLabel = retry, duration = SnackbarDuration.Long)
                onEraseShown()
                if (result == SnackbarResult.ActionPerformed) onErase()
            }
        }
    }

    Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
            Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back)) }
                Text(stringResource(R.string.settings), style = WandType.display(22), color = WandColors.Ivory, modifier = Modifier.padding(start = 8.dp))
            }

            state.update.offer?.let { offer ->
                UpdateCard(
                    offer = offer,
                    phase = state.update.phase,
                    onUpdate = { if (canInstall(activity)) onStartUpdate() else permissionOpen = true },
                    onNotes = { runCatching { uriHandler.openUri(offer.notesUrl) } },
                    onCancel = onCancelUpdate,
                    onInstall = {
                        val apk = onConsumeReady()
                        // The file is gone: the user asked for the install, so download again.
                        if (apk == null) { if (canInstall(activity)) onStartUpdate() else permissionOpen = true }
                        else runCatching { activity.startActivity(installIntent(activity, apk)) }
                    },
                )
            }
            KofiCard(prominent = state.update.offer == null, onOpen = { runCatching { uriHandler.openUri(Links.KOFI) } })
            SectionLabel(R.string.settings_general)
            SettingRow(
                Icons.Rounded.Translate, stringResource(R.string.language_title),
                if (language == AppLanguage.SYSTEM) stringResource(R.string.language_system_current, stringResource(R.string.current_language_name)) else languageLabel(language),
                onClick = { languageOpen = true },
            )
            val version = state.update.versionLine
            SettingRow(
                Icons.Rounded.Sync, stringResource(R.string.version_title, BuildConfig.VERSION_NAME), versionText(version, state.update.offer),
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                onClick = onCheckUpdate, enabled = version != VersionLine.CHECKING,
                subtitleColor = when (version) {
                    VersionLine.CHECKING, VersionLine.NEW -> WandColors.Gilt
                    VersionLine.FAILED -> MaterialTheme.colorScheme.error
                    else -> WandColors.Muted
                },
            )

            SectionLabel(R.string.settings_wand)
            SettingRow(
                Icons.Rounded.Key,
                stringResource(if (state.passwordAuto) R.string.pwd_auto_title else R.string.pwd_manual_title),
                stringResource(if (state.passwordAuto) R.string.pwd_auto_hint else R.string.pwd_manual_hint),
            )
            SettingRow(
                Icons.Rounded.Tune, stringResource(R.string.advanced_mode), stringResource(R.string.advanced_hint),
                modifier = Modifier.toggleable(value = state.advanced, role = Role.Switch, onValueChange = onAdvanced),
            ) { Switch(checked = state.advanced, onCheckedChange = null) }
            if (state.advanced) {
                SettingRow(Icons.Rounded.Science, stringResource(R.string.lab_title), stringResource(R.string.lab_row_hint), onClick = onOpenLab, indent = true)
                SettingRow(Icons.AutoMirrored.Rounded.ReceiptLong, stringResource(R.string.log_row_title), stringResource(R.string.log_row_hint), onClick = { onOpenExport(ExportKind.LOG) }, indent = true)
                SettingRow(
                    Icons.Rounded.Visibility, stringResource(R.string.diagnose_title),
                    stringResource(
                        when {
                            !state.nfcOn -> R.string.diagnose_nfc_off
                            state.diagnoseNext -> R.string.diagnose_armed_hint
                            else -> R.string.diagnose_hint
                        },
                    ),
                    // With NFC off the row can't arm; it opens the NFC setting instead.
                    onClick = { if (state.nfcOn) onDiagnose() else openNfcSettings(activity) }, indent = true,
                    subtitleColor = when {
                        !state.nfcOn -> WandColors.Gilt
                        state.diagnoseNext -> WandColors.Ok
                        else -> WandColors.Muted
                    },
                )
                SettingRow(
                    Icons.Rounded.Password, stringResource(R.string.manual_pwd_title), stringResource(R.string.manual_pwd_hint),
                    onClick = { manualOpen = !manualOpen }, indent = true,
                ) { Icon(if (manualOpen) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, contentDescription = null, tint = WandColors.Muted) }
                if (manualOpen) {
                    PasswordControls(state, onAuto, onKey, onResetKey, onPwd, Modifier.padding(start = 76.dp, end = 20.dp, bottom = 12.dp))
                }
            }

            SectionLabel(R.string.settings_community)
            SettingRow(
                Icons.Rounded.Groups, stringResource(R.string.share_title),
                stringResource(if (state.sharing) R.string.share_on_hint else R.string.share_off_hint),
                modifier = Modifier.toggleable(value = state.sharing, role = Role.Switch, onValueChange = onShare),
            ) { Switch(checked = state.sharing, onCheckedChange = null) }
            SettingRow(
                Icons.Rounded.DeleteOutline, stringResource(R.string.erase_title), stringResource(R.string.erase_hint),
                onClick = { confirmErase = true }, enabled = state.erase != EraseState.Working,
            )

            SectionLabel(R.string.settings_your_data)
            SettingRow(Icons.Rounded.FileDownload, stringResource(R.string.export_notes_title), stringResource(R.string.export_notes_hint), onClick = { onOpenExport(ExportKind.NOTES) })

            SectionLabel(R.string.settings_project)
            SettingRow(Icons.Rounded.Security, stringResource(R.string.risk_row_title), stringResource(R.string.risk_row_hint), onClick = onShowRisk)
            SettingRow(Icons.Rounded.Code, stringResource(R.string.source_title), stringResource(R.string.source_hint), onClick = { runCatching { uriHandler.openUri(Links.REPO) } })
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
    }

    if (permissionOpen) {
        ModalBottomSheet(onDismissRequest = { permissionOpen = false }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = WandColors.Surface, contentColor = WandColors.Ivory) {
            Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.update_perm_title), style = WandType.display(22))
                Text(stringResource(R.string.update_perm_body), color = WandColors.Muted)
                Text(stringResource(R.string.update_perm_steps), color = WandColors.Muted)
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = WandColors.Gilt, contentColor = WandColors.GiltText),
                    onClick = {
                        permissionOpen = false
                        awaitingPermission = true
                        if (runCatching { activity.startActivity(unknownSourcesIntent(activity)) }.isFailure) awaitingPermission = false
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                ) { Text(stringResource(R.string.update_perm_open)) }
                TextButton(
                    onClick = { permissionOpen = false },
                    colors = ButtonDefaults.textButtonColors(contentColor = WandColors.Gilt),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) { Text(stringResource(R.string.update_perm_later)) }
            }
        }
    }

    if (languageOpen) {
        ModalBottomSheet(onDismissRequest = { languageOpen = false }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = WandColors.Surface, contentColor = WandColors.Ivory) {
            Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 24.dp)) {
                Text(stringResource(R.string.language_sheet_title), style = WandType.display(22))
                Text(stringResource(R.string.language_sheet_body), color = WandColors.Muted, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 6.dp, bottom = 10.dp))
                AppLanguage.entries.forEach { option ->
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 56.dp).selectable(
                            selected = option == language, role = Role.RadioButton,
                            onClick = { languageOpen = false; AppLanguages.set(activity, option) },
                        ),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = option == language, onClick = null,
                            colors = RadioButtonDefaults.colors(selectedColor = WandColors.Gilt, unselectedColor = WandColors.Muted),
                        )
                        Column(Modifier.padding(start = 12.dp)) {
                            Text(languageLabel(option))
                            if (option == AppLanguage.SYSTEM) Text(stringResource(R.string.language_system_hint), color = WandColors.Muted, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }

    if (confirmErase) {
        ModalBottomSheet(onDismissRequest = { confirmErase = false }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = WandColors.Surface, contentColor = WandColors.Ivory) {
            Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.erase_confirm_title), style = WandType.display(22))
                Text(stringResource(R.string.erase_confirm_body_one), color = WandColors.Muted)
                Text(stringResource(R.string.erase_confirm_body_two), color = WandColors.Muted)
                Button(
                    onClick = { confirmErase = false; onErase() },
                    colors = ButtonDefaults.buttonColors(containerColor = WandColors.Danger, contentColor = WandColors.Ink),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                ) { Text(stringResource(R.string.erase_confirm)) }
                TextButton(
                    onClick = { confirmErase = false },
                    colors = ButtonDefaults.textButtonColors(contentColor = WandColors.Gilt),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) { Text(stringResource(R.string.cancel)) }
            }
        }
    }
}

@Composable
private fun versionText(line: VersionLine, offer: AppRelease?): String = when (line) {
    VersionLine.CHECKING -> stringResource(R.string.version_checking)
    VersionLine.NEW -> stringResource(R.string.version_new, offer?.versionName.orEmpty())
    VersionLine.JUST_CHECKED -> stringResource(R.string.version_just_checked)
    VersionLine.CURRENT -> stringResource(R.string.version_current)
    VersionLine.FAILED -> stringResource(R.string.version_failed)
    VersionLine.UNKNOWN -> stringResource(R.string.version_unknown)
}

/** [prominent] is false while an update is on offer, so only one filled button competes for the tap. */
@Composable
private fun KofiCard(prominent: Boolean, onOpen: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)
            .background(WandColors.Surface, shape).border(1.dp, WandColors.Rule, shape).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(Modifier.size(44.dp).background(WandColors.Gilt.copy(alpha = .16f), CircleShape), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Coffee, contentDescription = null, tint = WandColors.Gilt, modifier = Modifier.size(24.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.support_title), color = WandColors.Ivory, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
                Text(stringResource(R.string.support_hint), color = WandColors.Muted, style = MaterialTheme.typography.bodyMedium)
            }
        }
        val button = Modifier.fillMaxWidth().heightIn(min = 52.dp)
        val label = stringResource(R.string.support_button)
        if (prominent) Button(onClick = onOpen, colors = ButtonDefaults.buttonColors(containerColor = WandColors.Gilt, contentColor = WandColors.GiltText), modifier = button) { Text(label) }
        else OutlinedButton(onClick = onOpen, colors = ButtonDefaults.outlinedButtonColors(contentColor = WandColors.Gilt), modifier = button) { Text(label) }
    }
}

@Composable
private fun UpdateCard(
    offer: AppRelease,
    phase: UpdatePhase,
    onUpdate: () -> Unit,
    onNotes: () -> Unit,
    onCancel: () -> Unit,
    onInstall: () -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)
            .background(WandColors.Surface, shape).border(1.dp, WandColors.Gilt, shape).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Icon(Icons.Rounded.FileDownload, contentDescription = null, tint = WandColors.Gilt, modifier = Modifier.size(24.dp))
            Column {
                Text(stringResource(R.string.update_card_title, offer.versionName), color = WandColors.Ivory, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
                val mb = Math.max(1L, Math.round(offer.size / 1_000_000.0))
                if (phase == UpdatePhase.Idle) {
                    Text(stringResource(R.string.update_card_body, BuildConfig.VERSION_NAME, mb.toInt()), color = WandColors.Muted, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        when (phase) {
            UpdatePhase.Idle -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Button(onClick = onUpdate, colors = ButtonDefaults.buttonColors(containerColor = WandColors.Gilt, contentColor = WandColors.GiltText), modifier = Modifier.weight(1f).heightIn(min = 52.dp)) { Text(stringResource(R.string.update_now)) }
                OutlinedButton(
                    onClick = onNotes,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = WandColors.Gilt),
                    modifier = Modifier.heightIn(min = 52.dp),
                ) { Text(stringResource(R.string.update_notes)) }
            }
            is UpdatePhase.Downloading -> {
                val text = stringResource(R.string.update_downloading, phase.pct)
                // Announced once per phase from a static node; the progress bar carries the changing percentage.
                val announce = stringResource(R.string.update_downloading_a11y)
                Box(Modifier.semantics(mergeDescendants = true) { contentDescription = announce; liveRegion = LiveRegionMode.Polite }) {
                    Text(text, color = WandColors.Muted, modifier = Modifier.clearAndSetSemantics { })
                }
                LinearProgressIndicator(progress = { phase.pct / 100f }, modifier = Modifier.fillMaxWidth(), color = WandColors.Gilt, trackColor = WandColors.Rule)
                TextButton(onClick = onCancel, colors = ButtonDefaults.textButtonColors(contentColor = WandColors.Gilt), modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.cancel)) }
            }
            UpdatePhase.Verifying -> {
                Text(stringResource(R.string.update_verifying), color = WandColors.Muted, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = WandColors.Gilt, trackColor = WandColors.Rule)
            }
            is UpdatePhase.Ready -> {
                Text(stringResource(R.string.update_ready), color = WandColors.Muted, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                Button(onClick = onInstall, colors = ButtonDefaults.buttonColors(containerColor = WandColors.Gilt, contentColor = WandColors.GiltText), modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text(stringResource(R.string.update_install)) }
            }
            UpdatePhase.NetError -> {
                Text(stringResource(R.string.update_net_error), color = WandColors.Muted, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                Button(onClick = onUpdate, colors = ButtonDefaults.buttonColors(containerColor = WandColors.Gilt, contentColor = WandColors.GiltText), modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text(stringResource(R.string.retry)) }
            }
            UpdatePhase.Mismatch -> {
                Text(stringResource(R.string.update_mismatch), color = WandColors.Muted, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                OutlinedButton(
                    onClick = onNotes,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = WandColors.Gilt),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                ) { Text(stringResource(R.string.update_view_release)) }
            }
        }
    }
}

@Composable
private fun languageLabel(lang: AppLanguage): String = stringResource(
    when (lang) {
        AppLanguage.SYSTEM -> R.string.language_system
        AppLanguage.ES -> R.string.language_es
        AppLanguage.EN -> R.string.language_en
    },
)

@Composable
private fun SectionLabel(text: Int) {
    Text(
        stringResource(text), color = WandColors.Gilt, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 4.dp),
    )
}

@Composable
private fun SettingRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    indent: Boolean = false,
    enabled: Boolean = true,
    subtitleColor: Color = WandColors.Muted,
    trailing: (@Composable () -> Unit)? = null,
) {
    val clickable = if (onClick != null) Modifier.clickable(enabled = enabled, onClick = onClick) else Modifier
    Column(modifier.then(clickable).fillMaxWidth()) {
        Row(
            Modifier.heightIn(min = 64.dp).padding(start = if (indent) 44.dp else 20.dp, end = 20.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, tint = if (enabled) WandColors.Gilt else WandColors.Muted, modifier = Modifier.size(24.dp))
            Column(Modifier.weight(1f).padding(start = 16.dp, end = 8.dp)) {
                Text(title, color = if (enabled) WandColors.Ivory else WandColors.Muted, style = MaterialTheme.typography.bodyLarge)
                Text(subtitle, color = subtitleColor, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 2.dp))
            }
            trailing?.invoke()
        }
        HorizontalDivider(color = WandColors.Rule, modifier = Modifier.padding(start = if (indent) 84.dp else 60.dp))
    }
}

@Composable
private fun PasswordControls(
    state: WandUiState,
    onAuto: (Boolean) -> Unit,
    onKey: (String) -> Unit,
    onResetKey: () -> Unit,
    onPwd: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            listOf(true to R.string.password_auto, false to R.string.password_manual).forEach { (auto, label) ->
                Row(
                    Modifier.weight(1f).heightIn(min = 48.dp).selectable(selected = state.passwordAuto == auto, onClick = { onAuto(auto) }, role = Role.RadioButton),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(
                        selected = state.passwordAuto == auto, onClick = null,
                        colors = RadioButtonDefaults.colors(selectedColor = WandColors.Gilt, unselectedColor = WandColors.Muted),
                    )
                    Text(stringResource(label))
                }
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
    }
}

@Composable
fun AvisoScreen(onClose: () -> Unit) {
    val uriHandler = LocalUriHandler.current
    Column(
        Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 28.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Text(stringResource(R.string.risk_title), style = MaterialTheme.typography.headlineMedium)
        Text(stringResource(R.string.risk_intro), style = MaterialTheme.typography.bodyLarge)
        Text(stringResource(R.string.risk_point_one))
        Text(stringResource(R.string.risk_point_two))
        Text(stringResource(R.string.risk_point_three))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Rounded.Lock, contentDescription = null, tint = WandColors.Gilt)
            Text(stringResource(R.string.safe_mode), style = MaterialTheme.typography.titleMedium)
        }
        Text(stringResource(R.string.safe_rule_one))
        Text(stringResource(R.string.safe_rule_two))
        Text(stringResource(R.string.safe_rule_three))
        Text(stringResource(R.string.safe_rule_four))
        val termsUrl = stringResource(R.string.terms_url)
        val privacyUrl = stringResource(R.string.privacy_url)
        TextButton(onClick = { runCatching { uriHandler.openUri(termsUrl) } }, modifier = Modifier.heightIn(min = 48.dp)) {
            Text(stringResource(R.string.terms_link), color = WandColors.Gilt)
        }
        TextButton(onClick = { runCatching { uriHandler.openUri(privacyUrl) } }, modifier = Modifier.heightIn(min = 48.dp)) {
            Text(stringResource(R.string.privacy_link), color = WandColors.Gilt)
        }
        Button(onClick = onClose, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
            Text(stringResource(R.string.close))
        }
    }
}
