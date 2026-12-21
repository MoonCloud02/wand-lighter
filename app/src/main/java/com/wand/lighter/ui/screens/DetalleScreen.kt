package com.wand.lighter.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wand.lighter.Hex
import com.wand.lighter.R
import com.wand.lighter.spells.Spell
import com.wand.lighter.ui.WandUiState
import com.wand.lighter.ui.communityBadgeFor
import com.wand.lighter.ui.grimorio.CastKind
import com.wand.lighter.ui.grimorio.CommunityBadge
import com.wand.lighter.ui.grimorio.EffectHero
import com.wand.lighter.ui.grimorio.colorLabelRes
import com.wand.lighter.ui.grimorio.effectViewOf
import com.wand.lighter.ui.grimorio.patternLabelRes
import com.wand.lighter.ui.grimorio.rememberAnimationsEnabled
import com.wand.lighter.ui.theme.WandColors
import kotlinx.coroutines.launch

@Composable
fun DetalleScreen(
    state: WandUiState,
    code: Int,
    lo: Int,
    onBack: () -> Unit,
    onToggleFavorite: (Int, Int) -> Unit,
    onUse: (Int, Int) -> Unit,
    onDescribe: (Int, Int, String, String?, String?, String?, Boolean?) -> Unit,
) {
    val view = effectViewOf(state.book, code, lo, state.communityCatalog)
    val own = state.book[code, lo]
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var annotate by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back)) }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = {
                    val wasFavorite = view.favorite
                    onToggleFavorite(code, lo)
                    scope.launch {
                        snackbar.currentSnackbarData?.dismiss()
                        val result = snackbar.showSnackbar(
                            context.getString(if (wasFavorite) R.string.favorite_removed else R.string.favorite_saved),
                            actionLabel = if (wasFavorite) context.getString(R.string.undo) else null,
                            duration = SnackbarDuration.Short,
                        )
                        if (result == SnackbarResult.ActionPerformed) onToggleFavorite(code, lo)
                    }
                }) {
                    Icon(
                        if (view.favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = stringResource(if (view.favorite) R.string.favorite_remove else R.string.favorite_add),
                        tint = WandColors.Gilt,
                    )
                }
            }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
                EffectHero(view, kind = CastKind.READY, ackAtMillis = null, showCode = false, onToggleFavorite = null, animate = rememberAnimationsEnabled())
                state.communityBadgeFor(code, lo)?.let { CommunityBadge(it, Modifier.padding(top = 12.dp)) }
                Column(Modifier.padding(top = 20.dp)) {
                    KeyValue(stringResource(R.string.detail_color), colorLabelRes(view.colorId)?.let { stringResource(it) } ?: stringResource(R.string.detail_unconfirmed))
                    KeyValue(stringResource(R.string.detail_light), patternLabelRes(view.patternId)?.let { stringResource(it) } ?: stringResource(R.string.detail_unconfirmed))
                    KeyValue(
                        stringResource(R.string.detail_vibration),
                        stringResource(when (view.vibrates) { true -> R.string.detail_vibrates; false -> R.string.detail_no_vibration; null -> R.string.detail_unconfirmed }),
                    )
                    if (state.advanced) {
                        KeyValue(stringResource(R.string.detail_hi_lo), "${Hex.byte(code)} / ${Hex.byte(lo)}", mono = true)
                        KeyValue(stringResource(R.string.detail_command), stringResource(R.string.command_preview, Hex.byte(code), Hex.byte(lo)), mono = true)
                    }
                }
                own?.note?.takeIf { view.fromCatalog && it.isNotBlank() }?.let {
                    Text(stringResource(R.string.detail_your_notes), color = WandColors.Muted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 20.dp))
                    Text(it, color = WandColors.Ivory, fontSize = 14.sp, lineHeight = 21.sp, modifier = Modifier.padding(top = 4.dp))
                }
                if (view.fromCatalog) {
                    Text(stringResource(R.string.detail_catalog_note), color = WandColors.Muted, fontSize = 12.sp, lineHeight = 18.sp, modifier = Modifier.padding(vertical = 20.dp))
                }
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = { annotate = true }, modifier = Modifier.weight(1f).heightIn(min = 52.dp), contentPadding = PaddingValues(horizontal = 12.dp)) { Text(stringResource(R.string.detail_annotate)) }
                Button(onClick = { onUse(code, lo) }, modifier = Modifier.weight(2f).heightIn(min = 52.dp), contentPadding = PaddingValues(horizontal = 12.dp)) { Text(stringResource(R.string.detail_use)) }
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(bottom = 76.dp))
    }
    if (annotate) {
        DescribirSheet(
            own ?: Spell(code = code, lo = lo),
            onDismiss = { annotate = false },
            onSave = { name, note, color, pattern, vibrates ->
                onDescribe(code, lo, name, note, color, pattern, vibrates)
                annotate = false
            },
        )
    }
}

@Composable
private fun KeyValue(key: String, value: String, mono: Boolean = false) {
    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(key, color = WandColors.Muted, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Text(value, color = WandColors.Ivory, fontSize = 14.sp, fontFamily = if (mono) FontFamily.Monospace else null, modifier = Modifier.weight(1.4f))
    }
    HorizontalDivider(color = WandColors.Rule)
}
