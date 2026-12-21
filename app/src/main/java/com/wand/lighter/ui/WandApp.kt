package com.wand.lighter.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wand.lighter.R
import com.wand.lighter.ui.screens.*
import com.wand.lighter.ui.theme.WandTheme

private enum class Destination { CAST, CATALOG, FAVORITES }

@Composable
fun WandApp(vm: WandViewModel) {
    val state by vm.state.collectAsState()
    var destination by remember { mutableStateOf(Destination.CAST) }
    var settingsOpen by remember { mutableStateOf(false) }
    var showRisk by remember { mutableStateOf(false) }
    BackHandler(settingsOpen || showRisk) {
        if (showRisk) showRisk = false else settingsOpen = false
    }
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
            else -> Scaffold(
                bottomBar = {
                    NavigationBar {
                        NavigationBarItem(
                            selected = destination == Destination.CAST,
                            onClick = { destination = Destination.CAST },
                            icon = { Icon(Icons.Rounded.AutoFixHigh, contentDescription = null) },
                            label = { Text(stringResource(R.string.nav_cast)) },
                        )
                        NavigationBarItem(
                            selected = destination == Destination.CATALOG,
                            onClick = { destination = Destination.CATALOG },
                            icon = { Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null) },
                            label = { Text(stringResource(R.string.nav_catalog)) },
                        )
                        NavigationBarItem(
                            selected = destination == Destination.FAVORITES,
                            onClick = { destination = Destination.FAVORITES },
                            icon = { Icon(Icons.Rounded.Favorite, contentDescription = null) },
                            label = { Text(stringResource(R.string.nav_favorites)) },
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
                    Destination.CATALOG -> ProximamenteScreen(stringResource(R.string.catalog_title), Modifier.padding(padding))
                    Destination.FAVORITES -> ProximamenteScreen(stringResource(R.string.favorites_title), Modifier.padding(padding))
                }
            }
        }
        }
    }
}
