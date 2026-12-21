package com.wand.lighter.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wand.lighter.R
import com.wand.lighter.ui.WandUiState
import com.wand.lighter.ui.communityBadgeFor
import com.wand.lighter.ui.grimorio.CollectionFilter
import com.wand.lighter.ui.grimorio.EffectRow
import com.wand.lighter.ui.grimorio.EffectView
import com.wand.lighter.ui.grimorio.collection
import com.wand.lighter.ui.grimorio.colorLabelRes
import com.wand.lighter.ui.grimorio.effectName
import com.wand.lighter.ui.grimorio.favoriteViews
import com.wand.lighter.ui.grimorio.filtered
import com.wand.lighter.ui.grimorio.patternLabelRes
import com.wand.lighter.ui.grimorio.presentColors
import com.wand.lighter.ui.grimorio.swatchArgb
import com.wand.lighter.ui.theme.WandColors
import com.wand.lighter.ui.theme.WandType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ColeccionScreen(
    state: WandUiState,
    onOpen: (Int, Int) -> Unit,
    onUse: (Int, Int) -> Unit,
    onToggleFavorite: (Int, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    // Held here so switching tabs keeps the search and chips.
    val query = rememberSaveable { mutableStateOf("") }
    val colorId = rememberSaveable { mutableStateOf<String?>(null) }
    val vibratesOnly = rememberSaveable { mutableStateOf(false) }
    val catalogScroll = rememberLazyListState()
    val snackbar = remember { SnackbarHostState() }
    // Screen-level scope: switching tabs must not cancel a pending Deshacer.
    val scope = rememberCoroutineScope()
    val all = remember(state.book, state.communityCatalog) { collection(state.book, state.communityCatalog) }
    val favorites = remember(state.book, state.communityCatalog) { favoriteViews(state.book, state.communityCatalog) }
    Box(modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
            Text(
                stringResource(R.string.nav_collection), style = WandType.display(22), color = WandColors.Ivory,
                modifier = Modifier.padding(top = 20.dp, bottom = 8.dp),
            )
            PrimaryTabRow(selectedTabIndex = tab, containerColor = Color.Transparent, contentColor = WandColors.Gilt) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, unselectedContentColor = WandColors.Muted, text = { Text(stringResource(R.string.tab_catalog)) })
                Tab(selected = tab == 1, onClick = { tab = 1 }, unselectedContentColor = WandColors.Muted, text = { Text(stringResource(R.string.tab_favorites, favorites.size)) })
            }
            if (tab == 0) CatalogTab(state, all, onOpen, query, colorId, vibratesOnly, catalogScroll)
            else FavoritesTab(state, favorites, snackbar, scope, onUse, onToggleFavorite, onExplore = { tab = 0 })
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
private fun CatalogTab(
    state: WandUiState,
    all: List<EffectView>,
    onOpen: (Int, Int) -> Unit,
    queryState: MutableState<String>,
    colorState: MutableState<String?>,
    vibratesState: MutableState<Boolean>,
    scroll: LazyListState,
) {
    val context = LocalContext.current
    var query by queryState
    var colorId by colorState
    var vibratesOnly by vibratesState
    val filter = CollectionFilter(query, colorId, vibratesOnly)
    val shown = all.filtered(filter) { v ->
        listOfNotNull(v.name, colorLabelRes(v.colorId)?.let(context::getString), patternLabelRes(v.patternId)?.let(context::getString)).joinToString(" ")
    }
    LazyColumn(Modifier.fillMaxSize(), state = scroll) {
        item(key = "search") {
            OutlinedTextField(
                value = query, onValueChange = { query = it },
                placeholder = { Text(stringResource(R.string.search_collection_hint)) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(26.dp),
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
            )
        }
        item(key = "chips") {
            LazyRow(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item { FilterChip(selected = colorId == null, onClick = { colorId = null }, label = { Text(stringResource(R.string.filter_all)) }) }
                items(presentColors(all), key = { it }) { id ->
                    FilterChip(
                        selected = colorId == id,
                        onClick = { colorId = if (colorId == id) null else id },
                        label = { Text(colorLabelRes(id)?.let { stringResource(it) } ?: id) },
                        leadingIcon = { ColorDot(id) },
                    )
                }
                item { FilterChip(selected = vibratesOnly, onClick = { vibratesOnly = !vibratesOnly }, label = { Text(stringResource(R.string.filter_vibrates)) }) }
            }
        }
        item(key = "count") {
            Text(
                if (filter.active) stringResource(R.string.collection_count_filtered, shown.size, all.size)
                else stringResource(R.string.collection_count, all.size),
                color = WandColors.Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
            )
        }
        items(shown, key = { it.codeLabel }) { v ->
            EffectRow(
                v, selected = false, onClick = { onOpen(v.code, v.lo) },
                community = state.communityBadgeFor(v.code, v.lo),
                trailing = if (v.favorite) {
                    { Icon(Icons.Rounded.Favorite, contentDescription = stringResource(R.string.group_favorites), tint = WandColors.Gilt) }
                } else null,
            )
        }
        if (shown.isEmpty()) item(key = "empty") {
            EmptyState(
                title = stringResource(R.string.collection_empty_title),
                body = stringResource(R.string.collection_empty_body),
            ) {
                if (filter.active) TextButton(onClick = { query = ""; colorId = null; vibratesOnly = false }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.collection_clear), color = WandColors.Gilt)
                }
            }
        }
        item(key = "foot") {
            val community = shown.any { state.communityBadgeFor(it.code, it.lo) != null }
            Text(
                stringResource(if (community) R.string.collection_foot_community else R.string.collection_foot_single),
                color = WandColors.Muted, fontSize = 12.sp, lineHeight = 18.sp, modifier = Modifier.padding(vertical = 20.dp),
            )
        }
    }
}

@Composable
private fun FavoritesTab(
    state: WandUiState,
    favorites: List<EffectView>,
    snackbar: SnackbarHostState,
    scope: CoroutineScope,
    onUse: (Int, Int) -> Unit,
    onToggleFavorite: (Int, Int) -> Unit,
    onExplore: () -> Unit,
) {
    val context = LocalContext.current
    if (favorites.isEmpty()) {
        EmptyState(stringResource(R.string.favorites_empty_title), stringResource(R.string.favorites_empty_body), Modifier.padding(top = 24.dp)) {
            Button(onClick = onExplore, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.favorites_explore)) }
        }
        return
    }
    LazyColumn(Modifier.fillMaxSize()) {
        item(key = "intro") {
            Text(stringResource(R.string.favorites_intro), color = WandColors.Muted, fontSize = 13.sp, modifier = Modifier.padding(top = 16.dp, bottom = 4.dp))
        }
        items(favorites, key = { it.codeLabel }) { v ->
            val name = effectName(v)
            EffectRow(
                v, selected = false, onClick = { onUse(v.code, v.lo) },
                community = state.communityBadgeFor(v.code, v.lo),
                trailing = {
                    IconButton(onClick = {
                        onToggleFavorite(v.code, v.lo)
                        scope.launch {
                            val result = snackbar.showSnackbar(
                                context.getString(R.string.favorite_removed_named, name),
                                actionLabel = context.getString(R.string.undo),
                                duration = SnackbarDuration.Short,
                            )
                            if (result == SnackbarResult.ActionPerformed) onToggleFavorite(v.code, v.lo)
                        }
                    }) {
                        Icon(Icons.Rounded.Favorite, contentDescription = stringResource(R.string.favorite_remove), tint = WandColors.Gilt)
                    }
                },
            )
        }
    }
}

@Composable
private fun EmptyState(title: String, body: String, modifier: Modifier = Modifier, action: @Composable () -> Unit) {
    Column(modifier.fillMaxWidth().padding(vertical = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = WandType.display(20), color = WandColors.Ivory)
        Text(body, color = WandColors.Muted, fontSize = 13.sp, lineHeight = 20.sp)
        action()
    }
}

@Composable
private fun ColorDot(id: String) {
    val fill = swatchArgb(id)?.let { Color(it) }
    val dot = Modifier.size(10.dp)
    Box(if (fill != null) dot.background(fill, CircleShape) else dot.border(1.dp, WandColors.Muted, CircleShape))
}
