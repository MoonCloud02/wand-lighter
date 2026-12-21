package com.wand.lighter.ui.screens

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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.wand.lighter.Hex
import com.wand.lighter.Links
import com.wand.lighter.R
import com.wand.lighter.ui.isSelected
import com.wand.lighter.spells.Spell
import com.wand.lighter.ui.WandUiState
import com.wand.lighter.ui.theme.WandColors
import com.wand.lighter.ui.theme.WandType

@Composable
fun LanzarScreen(
    state: WandUiState,
    onSettings: () -> Unit,
    onPassword: () -> Unit,
    onOpenCollection: () -> Unit,
    onSurprise: () -> Unit,
    onSelect: (Int, Int) -> Unit,
    onDescribe: (Int, Int, String, String?, String?, String?, Boolean?) -> Unit,
    onToggleFavorite: (Int, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var choose by remember { mutableStateOf(false) }
    // Saved as hi * 256 + lo (-1 = closed) so the sheet survives rotation.
    var describeKey by rememberSaveable { mutableIntStateOf(-1) }
    val describe = if (describeKey < 0) null else state.book[describeKey shr 8, describeKey and 0xFF] ?: Spell(describeKey shr 8, describeKey and 0xFF)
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
                    when (r) {
                        Recovery.DESCRIBE -> describeKey = state.selectedCode * 256 + state.selectedLo
                        Recovery.PASSWORD -> onPassword()
                        Recovery.SETTINGS -> onSettings()
                    }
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
                EffectRow(effectViewOf(state.book, spell.code, spell.lo, state.communityCatalog), selected = false, onClick = { describeKey = spell.code * 256 + spell.lo }, action = stringResource(R.string.describe))
            }
        }
        item {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                TextButton(onClick = { runCatching { uriHandler.openUri(Links.KOFI) } }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Icon(Icons.Rounded.Coffee, contentDescription = null, tint = WandColors.Muted, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.kofi_support), color = WandColors.Muted, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
    if (choose) CambiarSheet(state, onDismiss = { choose = false }, onSelect = { code, lo -> onSelect(code, lo); choose = false }, onOpenCollection = { choose = false; onOpenCollection() })
    describe?.let { spell ->
        DescribirSheet(
            spell,
            onDismiss = { describeKey = -1 },
            onSave = { name, note, color, pattern, vibrates ->
                onDescribe(spell.code, spell.lo, name, note, color, pattern, vibrates)
                describeKey = -1
            },
        )
    }
}

