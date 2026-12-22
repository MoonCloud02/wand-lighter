package com.wand.lighter.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wand.lighter.R
import com.wand.lighter.community.EffectKey
import com.wand.lighter.spells.ExportKind
import com.wand.lighter.ui.screens.*
import com.wand.lighter.ui.theme.WandTheme
import kotlinx.coroutines.launch

private enum class Destination { CAST, COLLECTION, NOTEBOOK }

/** AJUSTES_PASSWORD is Ajustes opened by a password error, with the password controls unfolded. */
private enum class SettingsPage { NONE, AJUSTES, AJUSTES_PASSWORD, LAB, EXPORT_NOTES, EXPORT_LOG }

@Composable
fun WandApp(vm: WandViewModel) {
    val raw by vm.state.collectAsState()
    // The stored catalog keeps both languages; screens only ever see the app's.
    val spanish = LocalConfiguration.current.locales[0].language == "es"
    val catalog = remember(raw.communityCatalog, spanish) { raw.communityCatalog?.localized(spanish) }
    val state = remember(raw, catalog) { raw.copy(communityCatalog = catalog) }
    var destination by rememberSaveable { mutableStateOf(Destination.CAST) }
    var page by rememberSaveable { mutableStateOf(SettingsPage.NONE) }
    var showRisk by rememberSaveable { mutableStateOf(false) }
    var exportFromNotebook by rememberSaveable { mutableStateOf(false) }
    var labStart by rememberSaveable { mutableLongStateOf(0L) }
    // Saved as hi * 256 + lo (-1 = closed) so Detalle survives rotation.
    var detailId by rememberSaveable { mutableIntStateOf(-1) }
    val detail = if (detailId < 0) null else EffectKey(detailId shr 8, detailId and 0xFF)
    // Same hi * 256 + lo encoding; drawn above everything, with its own BackHandler.
    var describing by rememberSaveable { mutableIntStateOf(-1) }
    var describeFrom by rememberSaveable { mutableStateOf(DescribeFrom.LANZAR) }
    var noticeClosed by rememberSaveable { mutableStateOf(false) }
    val noticeSnackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val noticeYes = stringResource(R.string.notice_snack_yes)
    val noticeNo = stringResource(R.string.notice_snack_no)
    val openDescribe = { c: Int, l: Int, f: DescribeFrom -> describing = c * 256 + l; describeFrom = f }
    BackHandler(page != SettingsPage.NONE || showRisk || detail != null) {
        when {
            showRisk -> showRisk = false
            page == SettingsPage.AJUSTES || page == SettingsPage.AJUSTES_PASSWORD -> page = SettingsPage.NONE
            page != SettingsPage.NONE -> page = if (exportFromNotebook && (page == SettingsPage.EXPORT_NOTES || page == SettingsPage.EXPORT_LOG)) SettingsPage.NONE else SettingsPage.AJUSTES
            else -> detailId = -1
        }
    }
    val use = { code: Int, lo: Int -> vm.selectCode(code, lo); detailId = -1; destination = Destination.CAST }
    WandTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.onBackground,
        ) {
        when {
            !state.riskAccepted -> PrimerUsoScreen(onFinish = { share -> vm.acceptRisk(share); destination = Destination.COLLECTION })
            showRisk -> AvisoScreen(onClose = { showRisk = false })
            page == SettingsPage.LAB -> LaboratorioScreen(
                state = state,
                sessionStart = labStart,
                onBack = { page = SettingsPage.AJUSTES },
                onSelect = vm::selectCode,
                onDescribe = { c, l -> openDescribe(c, l, DescribeFrom.LAB) },
                onSettings = { page = SettingsPage.AJUSTES },
                onPassword = { page = SettingsPage.AJUSTES_PASSWORD },
            )
            page == SettingsPage.EXPORT_NOTES || page == SettingsPage.EXPORT_LOG -> ExportarScreen(
                state = state,
                initialKind = if (page == SettingsPage.EXPORT_LOG) ExportKind.LOG else ExportKind.NOTES,
                onBack = { page = if (exportFromNotebook) SettingsPage.NONE else SettingsPage.AJUSTES },
            )
            page == SettingsPage.AJUSTES || page == SettingsPage.AJUSTES_PASSWORD -> AjustesScreen(
                state = state,
                onBack = { page = SettingsPage.NONE },
                onAuto = vm::setPasswordAuto,
                onKey = vm::setKey,
                onResetKey = vm::resetKey,
                onPwd = vm::setManualPwd,
                onAdvanced = vm::setAdvanced,
                onDiagnose = vm::armDiagnostic,
                onShowRisk = { showRisk = true },
                onOpenLab = { labStart = System.currentTimeMillis(); page = SettingsPage.LAB },
                onOpenExport = { exportFromNotebook = false; page = if (it == ExportKind.LOG) SettingsPage.EXPORT_LOG else SettingsPage.EXPORT_NOTES },
                onShare = vm::setShare,
                onErase = vm::eraseMyContributions,
                onEraseShown = vm::dismissEraseResult,
                onCheckUpdate = { vm.checkForUpdate(byHand = true) },
                onStartUpdate = vm::startUpdate,
                onCancelUpdate = vm::cancelUpdate,
                onConsumeReady = vm::consumeReady,
                focusPassword = page == SettingsPage.AJUSTES_PASSWORD,
            )
            else -> Box {
            Scaffold(
                bottomBar = {
                    NavigationBar {
                        NavigationBarItem(
                            selected = destination == Destination.CAST,
                            onClick = { destination = Destination.CAST },
                            icon = { Icon(Icons.Rounded.AutoFixHigh, contentDescription = null) },
                            label = { Text(stringResource(R.string.nav_cast)) },
                        )
                        NavigationBarItem(
                            selected = destination == Destination.COLLECTION,
                            onClick = { destination = Destination.COLLECTION },
                            icon = { Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null) },
                            label = { Text(stringResource(R.string.nav_collection)) },
                        )
                        NavigationBarItem(
                            selected = destination == Destination.NOTEBOOK,
                            onClick = { destination = Destination.NOTEBOOK },
                            icon = { Icon(Icons.Rounded.EditNote, contentDescription = null) },
                            label = { Text(stringResource(R.string.nav_notebook)) },
                        )
                    }
                },
            ) { padding ->
                when (destination) {
                    Destination.CAST -> LanzarScreen(
                        state = state,
                        onSettings = { page = SettingsPage.AJUSTES },
                        onPassword = { page = SettingsPage.AJUSTES_PASSWORD },
                        onOpenCollection = { destination = Destination.COLLECTION },
                        onSurprise = vm::armSurprise,
                        onSelect = vm::selectCode,
                        onDescribe = { c, l -> openDescribe(c, l, DescribeFrom.LANZAR) },
                        onOpenNotebook = { destination = Destination.NOTEBOOK },
                        onToggleFavorite = vm::toggleFavorite,
                        onHideUpdateNotice = vm::hideUpdateNotice,
                        modifier = Modifier.padding(padding),
                    )
                    Destination.COLLECTION -> {
                        ColeccionScreen(
                            state = state,
                            onOpen = { code, lo -> detailId = code * 256 + lo },
                            onUse = use,
                            onToggleFavorite = vm::toggleFavorite,
                            modifier = Modifier.padding(padding),
                        )
                    }
                    Destination.NOTEBOOK -> CuadernoScreen(
                        state = state,
                        onDescribe = { c, l -> openDescribe(c, l, DescribeFrom.CUADERNO) },
                        onOpen = { c, l -> detailId = c * 256 + l },
                        onExport = { exportFromNotebook = true; page = SettingsPage.EXPORT_NOTES },
                        onBrowse = { destination = Destination.COLLECTION },
                        modifier = Modifier.padding(padding),
                    )
                }
            }
            SnackbarHost(noticeSnackbar, Modifier.align(Alignment.BottomCenter).padding(bottom = 80.dp))
            // Drawn over the Scaffold so Colección keeps its tab, filters and scroll on back.
            detail?.let { key ->
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    DetalleScreen(
                        state = state,
                        code = key.hi,
                        lo = key.lo,
                        onBack = { detailId = -1 },
                        onToggleFavorite = vm::toggleFavorite,
                        onUse = use,
                        onDescribe = { c, l -> openDescribe(c, l, DescribeFrom.DETALLE) },
                    )
                }
            }
            }
        }
        if (state.showCommunityNotice && !noticeClosed && page == SettingsPage.NONE && !showRisk && describing < 0) {
            CommunityNoticeSheet(
                onAnswer = { share ->
                    vm.answerCommunityNotice(share)
                    scope.launch { noticeSnackbar.showSnackbar(if (share) noticeYes else noticeNo) }
                },
                onDismiss = { noticeClosed = true },
            )
        }
        if (describing >= 0) {
            val c = describing shr 8
            val l = describing and 0xFF
            Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                DescribirScreen(
                    state = state, code = c, lo = l, from = describeFrom,
                    onClose = { describing = -1 },
                    onSave = { n, note, color, pattern, vib -> vm.describe(c, l, n, note, color, pattern, vib, select = describeFrom == DescribeFrom.LANZAR) },
                    onBack = {
                        describing = -1
                        if (describeFrom == DescribeFrom.LANZAR || describeFrom == DescribeFrom.CUADERNO) {
                            detailId = -1; page = SettingsPage.NONE; destination = Destination.CAST
                        }
                    },
                    onNotebook = { describing = -1; detailId = -1; page = SettingsPage.NONE; destination = Destination.NOTEBOOK },
                    onSettings = { describing = -1; page = SettingsPage.AJUSTES },
                )
            }
        }
        }
    }
}
