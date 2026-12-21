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
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wand.lighter.R
import com.wand.lighter.community.EffectKey
import com.wand.lighter.ui.screens.*
import com.wand.lighter.ui.theme.WandTheme

private enum class Destination { CAST, COLLECTION, NOTEBOOK }

@Composable
fun WandApp(vm: WandViewModel) {
    val state by vm.state.collectAsState()
    var destination by remember { mutableStateOf(Destination.CAST) }
    var settingsOpen by remember { mutableStateOf(false) }
    var showRisk by remember { mutableStateOf(false) }
    var detail by remember { mutableStateOf<EffectKey?>(null) }
    BackHandler(settingsOpen || showRisk || detail != null) {
        if (showRisk) showRisk = false else if (settingsOpen) settingsOpen = false else detail = null
    }
    val use = { code: Int, lo: Int -> vm.selectCode(code, lo); detail = null; destination = Destination.CAST }
    WandTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.onBackground,
        ) {
        when {
            // Task 6 drops noticeShown = false once AvisoScreen shows the community block.
            !state.riskAccepted -> AvisoScreen(onAccept = { vm.acceptRisk(true, noticeShown = false) })
            showRisk -> AvisoScreen(onAccept = { showRisk = false }, canDismiss = true)
            settingsOpen -> AjustesScreen(
                state = state,
                onBack = { settingsOpen = false },
                onAuto = vm::setPasswordAuto,
                onKey = vm::setKey,
                onResetKey = vm::resetKey,
                onPwd = vm::setManualPwd,
                onAdvanced = vm::setAdvanced,
                onDiagnose = vm::armDiagnostic,
                onShowRisk = { showRisk = true },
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
                        onSettings = { settingsOpen = true },
                        onSurprise = vm::armSurprise,
                        onSelect = vm::selectCode,
                        onDescribe = vm::describe,
                        onClearLog = vm::clearLog,
                        onToggleFavorite = vm::toggleFavorite,
                        modifier = Modifier.padding(padding),
                    )
                    Destination.COLLECTION -> {
                        ColeccionScreen(
                            state = state,
                            onOpen = { code, lo -> detail = EffectKey(code, lo) },
                            onUse = use,
                            onToggleFavorite = vm::toggleFavorite,
                            modifier = Modifier.padding(padding),
                        )
                    }
                    Destination.NOTEBOOK -> ProximamenteScreen(stringResource(R.string.nav_notebook), Modifier.padding(padding))
                }
            }
            // Drawn over the Scaffold so Colección keeps its tab, filters and scroll on back.
            detail?.let { key ->
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    DetalleScreen(
                        state = state,
                        code = key.hi,
                        lo = key.lo,
                        onBack = { detail = null },
                        onToggleFavorite = vm::toggleFavorite,
                        onUse = use,
                        onDescribe = vm::describe,
                    )
                }
            }
            }
        }
        }
    }
}
