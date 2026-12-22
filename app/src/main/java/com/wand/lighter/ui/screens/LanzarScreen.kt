package com.wand.lighter.ui.screens

import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.foundation.background
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.platform.LocalUriHandler
import com.wand.lighter.ui.grimorio.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.wand.lighter.Hex
import com.wand.lighter.Links
import com.wand.lighter.R
import com.wand.lighter.ui.isSelected
import com.wand.lighter.ui.WandUiState
import com.wand.lighter.ui.showUpdateNotice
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
    onDescribe: (Int, Int) -> Unit,
    onOpenNotebook: () -> Unit,
    onToggleFavorite: (Int, Int) -> Unit,
    onHideUpdateNotice: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var choose by remember { mutableStateOf(false) }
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
                Text(stringResource(R.string.app_name), style = WandType.display(22), color = WandColors.Ivory, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                val kofi = stringResource(R.string.kofi_open)
                OutlinedButton(
                    onClick = { runCatching { uriHandler.openUri(Links.KOFI) } },
                    border = BorderStroke(1.dp, WandColors.Gilt),
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = WandColors.Gilt.copy(alpha = .16f), contentColor = WandColors.Gilt),
                    contentPadding = PaddingValues(start = 11.dp, end = 14.dp),
                    modifier = Modifier.heightIn(min = 36.dp).semantics { contentDescription = kofi },
                ) {
                    Icon(Icons.Rounded.Coffee, contentDescription = null, modifier = Modifier.size(19.dp))
                    Spacer(Modifier.width(7.dp))
                    Text(stringResource(R.string.kofi_short), fontWeight = FontWeight.SemiBold, modifier = Modifier.clearAndSetSemantics { })
                }
                IconButton(onClick = onSettings) {
                    Icon(Icons.Rounded.Settings, contentDescription = stringResource(R.string.settings), tint = WandColors.Ivory)
                }
            }
            state.update.offer?.takeIf { state.showUpdateNotice }?.let { offer ->
                Row(
                    Modifier.fillMaxWidth().padding(bottom = 18.dp).heightIn(min = 56.dp)
                        .border(1.dp, WandColors.Rule, RoundedCornerShape(14.dp))
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(role = Role.Button, onClick = onSettings)
                        .padding(start = 14.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Icon(Icons.Rounded.FileDownload, contentDescription = null, tint = WandColors.Gilt, modifier = Modifier.size(22.dp))
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.update_notice_title), color = WandColors.Ivory, fontWeight = FontWeight.Medium)
                        Text(stringResource(R.string.update_notice_body, offer.versionName), color = WandColors.Muted, fontSize = 13.sp)
                    }
                    IconButton(onClick = onHideUpdateNotice, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.update_notice_hide), tint = WandColors.Ivory)
                    }
                }
            }
            if (presentation.kind == CastKind.ERROR) {
                ErrorCard(presentation, onRecovery = { r ->
                    // Presentation only shows DESCRIBE for an Unconfirmed of the shown code.
                    when (r) {
                        Recovery.DESCRIBE -> onDescribe(state.selectedCode, state.selectedLo)
                        Recovery.PASSWORD -> onPassword()
                        Recovery.SETTINGS -> onSettings()
                    }
                })
            } else if (!state.nfcOn) NfcOffLine()
            else StatusLine(presentation, animate)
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
        val pending = state.book.porDescribir().size
        if (pending > 0) item {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 56.dp)
                    .border(1.dp, WandColors.Rule, RoundedCornerShape(14.dp))
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onOpenNotebook)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Icon(Icons.Rounded.EditNote, contentDescription = null, tint = WandColors.Gilt, modifier = Modifier.size(22.dp))
                Column(Modifier.weight(1f)) {
                    Text(pluralStringResource(R.plurals.lanzar_notebook_count, pending, pending), color = WandColors.Ivory, fontWeight = FontWeight.Medium)
                    Text(stringResource(R.string.lanzar_notebook_hint), color = WandColors.Muted, fontSize = 13.sp)
                }
                Text(stringResource(R.string.lanzar_notebook_open) + " →", color = WandColors.Gilt, fontWeight = FontWeight.Medium, fontSize = 14.sp)
            }
        }
    }
    if (choose) CambiarSheet(state, onDismiss = { choose = false }, onSelect = { code, lo -> onSelect(code, lo); choose = false }, onOpenCollection = { choose = false; onOpenCollection() })
}
