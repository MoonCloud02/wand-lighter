# Grimorio parte 2 — Colección Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Bottom bar Lanzar · Colección · Cuaderno, with Colección (Catálogo + Favoritos tabs) and a Detalle screen. The data comes from a bundled catalog merged under the community one, and the spell book is keyed by (HI, LO).

**Architecture:**
- `SpellBook` is re-keyed by the existing `community.EffectKey(hi, lo)`.
- The bundled `assets/catalog.json` is parsed with the existing `CommunityCatalogJson` and merged under the server cache into `WandUiState.communityCatalog`.
- Pure functions in `ui/grimorio/` resolve each `(code, lo)` to an `EffectView`: own description first, then the catalog, then unknown. They also build, filter and sort the Colección lists.
- The Compose screens only render those lists. Navigation stays as plain state in `WandApp`.

**Tech Stack:** Kotlin, Jetpack Compose Material 3 (BOM 2025.01.00), material-icons-extended, org.json, JUnit 4.

**Spec:** `docs/superpowers/specs/2026-12-20-grimorio-parte2-coleccion-design.md`

## Global Constraints

- Gradle runs as `JAVA_HOME=C:/Users/migue/.jdks/jdk-17.0.21.1+2 ./gradlew.bat`.
  - Unit tests: `testDebugUnitTest`.
  - Build: `assembleDebug`.
- `minSdk 21`. Every new string goes in both `values/strings.xml` (English) and `values-es/strings.xml`.
- Touch targets ≥ 48 dp, buttons ≥ 52 dp, sizes in `sp`.
- With system animations off (`rememberAnimationsEnabled()` false), everything is static.
- Truth principle: a code nobody described never inherits color, pattern or vibration. Catalog entries are real observations; nothing is inferred from the HI:LO format.
- Community fields from master must survive every change:
  - `Spell.lastWandId`
  - the `wandId` parameter of `recordCast` / `afterCast`
  - `SpellBookJson.encode(book, includeWandIds)`
  - `Observation.fromSpell`
  - `community.store.forget(EffectKey(code, lo))`
- Catalog file limits (from `CommunityCatalogJson`): `name` not blank and ≤ 60 chars, `description` ≤ 500, `wandCount` ≥ 0. A bad entry is silently dropped.
- Badge: `communityBadgeFor` returns null unless `wandCount > 0`. Bundled entries have `wandCount: 0`.

## Review Focus

1. **A phone that already has a saved book** (one JSON row per code, written before this branch) must load every row unchanged, including favorites and `lastWandId`. Pinned in Task 1 (`savedBookFromMasterStillLoads`).
2. **The same HI cast with two LOs** (`88/10` and `88/90`) must show as two separate rows everywhere: Repetir, Por describir, Cambiar, Colección, Favoritos. Each Compose list keys on `codeLabel`, which differs per LO; a key on `code` alone would crash the LazyColumn. Pinned in Task 3 (`twoLosOfOneCodeAreTwoRows`).
3. **The first server download, holding only a few entries,** must not wipe the bundled observations. Pinned in Task 2 (`serverEntriesWinAndBundledOnesStay`).
4. **A server entry with no color or pattern** (allowed by the parser) must show unknown strokes and be skipped by the color chips, not crash or invent a color. Pinned in Task 3 (`catalogEntryWithoutColorStaysUnknown`).
5. **Removing a favorite in Favoritos and tapping Deshacer** on a catalog-only `(code, lo)` must bring it back with the same LO. Pinned in Task 1 (`favoriteRoundTripKeepsLo`).

---

### Task 1: Spell book keyed by (HI, LO)

**Files:**
- Modify: `app/src/main/java/com/wand/lighter/spells/SpellBook.kt`, `spells/SpellBookJson.kt`, `spells/SpellExport.kt`, `ui/ByteSliderValue.kt`, `ui/grimorio/EffectView.kt`, `ui/WandViewModel.kt` (`describe`), `ui/screens/LanzarScreen.kt`, `ui/screens/SpellDialogs.kt`
- Test: `app/src/test/java/com/wand/lighter/spells/SpellBookTest.kt`, `SpellExportTest.kt`, `ui/ByteSliderValueTest.kt`, `ui/grimorio/EffectViewTest.kt`

**Interfaces:**
- Produces:
  - `data class SpellBook(val spells: Map<EffectKey, Spell>)`, where `EffectKey` is `com.wand.lighter.community.EffectKey(hi, lo)` (reused as is, not moved).
  - `operator fun SpellBook.get(code: Int, lo: Int): Spell?`
  - `val Spell.key: EffectKey`
  - `SpellBook.recordCast(code, lo, atMillis, wandId = null)` now reads and writes the entry `(code, lo)`.
  - `SpellBook.describe(code: Int, lo: Int, name: String, note: String?, observedColor = this[code, lo]?.observedColor, observedPattern = …, vibrates = …)`. The new `lo` is the second parameter.
  - `SpellBook.toggleFavorite(code, lo)` works on `(code, lo)`.
  - `SpellBook.seed(...)` holds `EffectKey(0x10, 0x10)`.
  - `WandViewModel.describe(code: Int, lo: Int, name, note, observedColor, observedPattern, vibrates)` selects `(code, lo)`, reads `s.book[code, lo]` and forgets `EffectKey(code, lo)`.
  - `LanzarScreen(onDescribe: (Int, Int, String, String?, String?, String?, Boolean?) -> Unit)`.

- [ ] **Step 1: Write the failing tests** in `SpellBookTest`:

```kotlin
@Test fun castingOtherLoKeepsBothEntries() {
    val book = SpellBook(emptyMap()).recordCast(0x88, 0x10, 1).recordCast(0x88, 0x90, 2)
    assertEquals(1L, book[0x88, 0x10]?.lastCastMillis)
    assertEquals(2L, book[0x88, 0x90]?.lastCastMillis)
}
@Test fun describeOtherLoKeepsBoth() {
    val book = SpellBook(emptyMap()).describe(0x88, 0x10, "Rojo fijo", null).describe(0x88, 0x90, "Rojo", null)
    assertEquals("Rojo fijo", book[0x88, 0x10]?.name)
    assertEquals("Rojo", book[0x88, 0x90]?.name)
}
@Test fun favoriteRoundTripKeepsLo() {
    val once = SpellBook(emptyMap()).toggleFavorite(0x89, 0x90)
    assertTrue(once[0x89, 0x90]!!.favorite)
    assertNull(once[0x89, 0x10])
    assertNull(once.toggleFavorite(0x89, 0x90)[0x89, 0x90])
    assertTrue(once.toggleFavorite(0x89, 0x90).toggleFavorite(0x89, 0x90)[0x89, 0x90]!!.favorite)
}
@Test fun sameCodeTwoLosRoundTripJson() {
    val book = SpellBook(emptyMap()).recordCast(0x88, 0x10, 1).recordCast(0x88, 0x90, 2)
    assertEquals(book, SpellBookJson.decode(SpellBookJson.encode(book), seed()))
}
@Test fun duplicateCodeAndLoFallsBack() {
    val json = """{"spells":[{"code":42,"lo":16,"name":"A"},{"code":42,"lo":16,"name":"B"}]}"""
    assertEquals(seed(), SpellBookJson.decode(json, seed()))
}
@Test fun savedBookFromMasterStillLoads() {
    val json = """{"spells":[{"code":16,"lo":16,"name":"Luz","note":"Ilumina","lastCastMillis":5,"favorite":true,"lastWandId":"w1"},{"code":42,"lo":144,"name":null,"note":null,"lastCastMillis":7}]}"""
    val book = SpellBookJson.decode(json, SpellBook(emptyMap()))
    assertEquals("Luz", book[0x10, 0x10]?.name)
    assertTrue(book[0x10, 0x10]!!.favorite)
    assertEquals("w1", book[0x10, 0x10]?.lastWandId)
    assertEquals(7L, book[0x2A, 0x90]?.lastCastMillis)
}
```

Then rewrite the existing tests mechanically:
- `spells.getValue(c)` → `book[c, lo]!!`
- `c in book.spells` → `book[c, lo] != null`
- `describe(c, …)` → `describe(c, 0x10, …)`

Add `0x10` to the `describe` calls in `EffectViewTest` and `ByteSliderValueTest`.

- [ ] **Step 2: Run and verify they fail**

Run: `./gradlew.bat testDebugUnitTest`. Expected: compile failure on `book[…, …]` and on the new `describe` signature.

- [ ] **Step 3: Implement**
- `SpellBook` keys every lookup with `EffectKey(code, lo)`.
- `SpellBookJson.decode` puts `EffectKey(code, lo)`; a duplicate still `require`-fails, which makes the whole file fall back.
- `encode` and `SpellExport` sort by `code`, then by `lo`; `EffectKey` is not `Comparable`.
- `ByteSliderValue` reads `book[code, lo]`.
- `EffectView.effectViewOf` reads `book[code, lo]`. In `cambiarGroups`, `recentCodes` becomes a set of `Spell.key`.
- Every Compose `key = { … }` that used `it.code` now uses `it.codeLabel`, or `"${group.name}-${it.codeLabel}"` in `CambiarSheet`.
- `LanzarScreen`:
  - The DESCRIBE recovery opens `state.book[state.selectedCode, state.selectedLo] ?: Spell(state.selectedCode, state.selectedLo)`.
  - `DescribirSheet.onSave` passes `spell.code, spell.lo` to `onDescribe`.

- [ ] **Step 4: Run and verify they pass**

Run: `./gradlew.bat testDebugUnitTest assembleDebug`. Expected: BUILD SUCCESSFUL, 0 failures.

- [ ] **Step 5: Commit** `refactor: key the spell book by HI and LO`

---

### Task 2: Bundled catalog merged under the community one

**Files:**
- Create: `app/src/main/assets/catalog.json`
- Modify: `community/CommunityCatalog.kt` (adds `plus`), `ui/WandUiState.kt` (`communityBadgeFor`), `ui/WandViewModel.kt` (load and refresh)
- Test: create `app/src/test/java/com/wand/lighter/community/BundledCatalogTest.kt`; modify `CommunityCatalogTest.kt` and `ui/WandUiStateTest.kt`

**Interfaces:**
- Consumes: `CommunityCatalogJson.parse(json: String): CommunityCatalog?` and `CommunityCatalog.find(hi, lo)` (master).
- Produces:
  - `fun CommunityCatalog.plus(bundled: CommunityCatalog?): CommunityCatalog`. It keeps `this.version`, keeps every entry of `this`, then appends the bundled entries whose `(hi, lo)` is not in `this`.
  - `WandUiState.communityCatalog` is non-null whenever the asset parses.

- [ ] **Step 1: Write the failing tests**

```kotlin
// BundledCatalogTest
private val raw = java.io.File("src/main/assets/catalog.json").readText()
private val catalog = CommunityCatalogJson.parse(raw)!!
@Test fun everyEntryParses() = assertEquals(org.json.JSONObject(raw).getJSONArray("effects").length(), catalog.effects.size)
@Test fun hasTheObservedEffects() {
    assertTrue(catalog.effects.size >= 40)
    val first = catalog.find(0x10, 0x10)!!
    assertEquals("white", first.color); assertEquals("sequence", first.pattern); assertEquals(true, first.vibrates)
    assertNull(catalog.find(0x27, 0x10)); assertNull(catalog.find(0x2F, 0x10))
    assertNotNull(catalog.find(0x89, 0x90)); assertNotNull(catalog.find(0x4B, 0x38))
}
@Test fun bundledEntriesAreNotCommunity() = assertTrue(catalog.effects.all { it.wandCount == 0 && it.color != null && it.pattern != null })

// CommunityCatalogTest
@Test fun serverEntriesWinAndBundledOnesStay() {
    val server = CommunityCatalog(3, listOf(effect(0x2A, 0x10, "Servidor", wandCount = 4)))
    val bundled = CommunityCatalog(1, listOf(effect(0x2A, 0x10, "Incluido", 0), effect(0xDE, 0x10, "Atardecer", 0)))
    val merged = server.plus(bundled)
    assertEquals(3, merged.version)
    assertEquals("Servidor", merged.find(0x2A, 0x10)!!.name)
    assertEquals("Atardecer", merged.find(0xDE, 0x10)!!.name)
    assertEquals(2, merged.effects.size)
}

// WandUiStateTest
@Test fun badgeHiddenForBundledEntries() {
    val s = state().copy(communityCatalog = CommunityCatalog(1, listOf(effect(0x2A, 0x10, "A", 0), effect(0x21, 0x10, "B", 2))))
    assertNull(s.communityBadgeFor(0x2A, 0x10))
    assertEquals(2, s.communityBadgeFor(0x21, 0x10))
}
```

`effect(hi, lo, name, wandCount)` is a small test helper building a `CommunityEffect` with color `"yellow"` and pattern `"sequence"`. If `CommunityCatalogTest` already has one, reuse it.

- [ ] **Step 2: Run and verify they fail**

Run: `./gradlew.bat testDebugUnitTest`. Expected: `plus` unresolved, and the asset file is missing.

- [ ] **Step 3: Write `catalog.json`** from `c:/Users/migue/dev/varita-universal-gen2/color-map.md` (2026-12-20 version):
- Format: `{"version": 1, "effects": [...]}`.
- One entry per row of «Observaciones por código (LO=10)» and of «Observaciones con otros valores de LO», except `27/10` and `2F/10`.
- Translation rules: spec section «Catálogo inicial». Names and descriptions are in Spanish, with names ≤ 60 chars.
- Every entry has `wandCount: 0`; `hi` and `lo` are decimal numbers.
- `10/10`: white, sequence, `vibrates: true`, with the description «Secuencia blanca; la punta queda encendida un tiempo. Una vibración.»

- [ ] **Step 4: Implement**
- Add `CommunityCatalog.plus`.
- `communityBadgeFor` becomes `communityCatalog?.find(code, lo)?.wandCount?.takeIf { it > 0 }`.
- In `WandViewModel`:
  - Declare `private val bundled: CommunityCatalog? = runCatching { app.assets.open("catalog.json").bufferedReader().use { CommunityCatalogJson.parse(it.readText()) } }.getOrNull()` **above** `_state`, because property initializers run in order.
  - `loadState` sets `communityCatalog = Community.get(app).catalog.load()?.plus(bundled) ?: bundled`.
  - On refresh, set `communityCatalog = fresh.plus(bundled)`.

- [ ] **Step 5: Run and verify they pass**

Run: `./gradlew.bat testDebugUnitTest assembleDebug`. Expected: 0 failures.

- [ ] **Step 6: Commit** `feat: bundled catalog of observed effects under the community one`

---

### Task 3: Resolve effects through the catalog, Colección lists

**Files:**
- Modify: `ui/grimorio/EffectView.kt`, and the callers in `ui/screens/LanzarScreen.kt` and `ui/screens/SpellDialogs.kt`
- Create: `ui/grimorio/Collection.kt`
- Test: `ui/grimorio/EffectViewTest.kt`; create `ui/grimorio/CollectionTest.kt`

**Interfaces:**
- Consumes: Task 1 `book[code, lo]` and Task 2 `CommunityCatalog`.
- Produces:
  - `EffectView` gains `val fromCatalog: Boolean = false`.
  - `effectViewOf(book: SpellBook, code: Int, lo: Int, catalog: CommunityCatalog? = null): EffectView` resolves in this order:
    1. Own entry `(code, lo)`, if described (name, color or pattern).
    2. Otherwise `catalog.find(code, lo)`, giving name, color, pattern, vibrates, `note = description` and `fromCatalog = true`.
    3. Otherwise unknown.
    - `favorite` always comes from the own entry.
  - `recentCasts(book, limit, catalog = null)` and `cambiarGroups(book, query, catalog = null, searchText)` resolve with `effectViewOf(…, catalog)`.
  - In `Collection.kt`:
    - `fun collection(book: SpellBook, catalog: CommunityCatalog?): List<EffectView>`: every catalog entry, plus own named entries whose key is not in the catalog. Sorted by `(name ?: codeLabel).lowercase()`, then code, then lo.
    - `fun favoriteViews(book: SpellBook, catalog: CommunityCatalog?): List<EffectView>`: own entries with `favorite`, resolved, same sort.
    - `data class CollectionFilter(val query: String = "", val colorId: String? = null, val vibratesOnly: Boolean = false)`, with `val active: Boolean` (any field set).
    - `fun List<EffectView>.filtered(f: CollectionFilter, searchText: (EffectView) -> String): List<EffectView>`: the query is trimmed and lowercased and matched against `searchText(v)` or `codeLabel`; then the color filter; then `vibrates == true`.
    - `fun presentColors(views: List<EffectView>): List<String>`: the non-null `colorId`s present, in `SpellMetadata.colorIds` order.
- Callers pass `state.communityCatalog`. Lanzar's hero, Repetir, Por describir and Cambiar now show catalog names.

- [ ] **Step 1: Write the failing tests**

```kotlin
// EffectViewTest
private val cat = CommunityCatalog(1, listOf(CommunityEffect(0xDE, 0x10, "Pulsos de atardecer", "Pulsos naranjas", "multicolor", "pulse", false, 0)))
@Test fun catalogFillsUndescribedCode() {
    val v = effectViewOf(empty.recordCast(0xDE, 0x10, 1), 0xDE, 0x10, cat)
    assertEquals("Pulsos de atardecer", v.name); assertEquals("pulse", v.patternId); assertTrue(v.fromCatalog)
}
@Test fun ownDescriptionWins() {
    val v = effectViewOf(empty.describe(0xDE, 0x10, "Mío", "nota", "red", "steady", true), 0xDE, 0x10, cat)
    assertEquals("Mío", v.name); assertFalse(v.fromCatalog)
}
@Test fun otherLoDoesNotUseCatalog() = assertNull(effectViewOf(empty, 0xDE, 0x90, cat).name)
@Test fun favoriteComesFromBook() = assertTrue(effectViewOf(empty.toggleFavorite(0xDE, 0x10), 0xDE, 0x10, cat).favorite)
@Test fun catalogEntryWithoutColorStaysUnknown() {
    val bare = CommunityCatalog(1, listOf(CommunityEffect(0x2A, 0x10, "Algo", null, null, null, null, 3)))
    val v = effectViewOf(empty, 0x2A, 0x10, bare)
    assertEquals(LedMode.UNKNOWN, ledModeOf(v)); assertEquals(emptyList<String>(), presentColors(listOf(v)))
}

// CollectionTest
@Test fun unionWithoutDuplicates()     // catalog DE/10 + own named DE/10 + own named 2A/10 → 2 rows: own DE/10 view, 2A/10
@Test fun twoLosOfOneCodeAreTwoRows()  // own named 88/10 and 88/90 → 2 rows with distinct codeLabel "88" and "88/90"
@Test fun sortedByShownName()          // names "b", "A", "c" → A, b, c
@Test fun filtersCombine()             // query "pulsos" + colorId "multicolor" + vibratesOnly → expected subsets, inactive filter returns all
@Test fun favoritesOnlyAndResolved()   // favorite catalog-only DE/10 → one view named "Pulsos de atardecer"
```

Each `CollectionTest` line is a test with that name. Its comment gives the input and the exact expected result.

- [ ] **Step 2: Run and verify they fail**

Run: `./gradlew.bat testDebugUnitTest`. Expected: unresolved `fromCatalog`, `collection` and `filtered`.

- [ ] **Step 3: Implement** the functions above, and pass `state.communityCatalog` at every caller in `LanzarScreen` and `SpellDialogs`.

- [ ] **Step 4: Run and verify they pass**

Run: `./gradlew.bat testDebugUnitTest assembleDebug`. Expected: 0 failures.

- [ ] **Step 5: Commit** `feat: effects resolve through the catalog; collection lists`

---

### Task 4: Bottom bar and Colección screen

**Files:**
- Create: `ui/screens/ColeccionScreen.kt`
- Modify:
  - `ui/WandApp.kt`
  - `ui/grimorio/GrimorioPieces.kt`: `EffectRow` gains `trailing: (@Composable () -> Unit)? = null` and `community: Int? = null`; new `CommunityBadge(count: Int)`
  - `res/values/strings.xml`, `res/values-es/strings.xml`

**Interfaces:**
- Consumes: Task 3 `collection`, `favoriteViews`, `CollectionFilter`, `filtered` and `presentColors`; `WandUiState.communityBadgeFor`.
- Produces:
  - `ColeccionScreen(state: WandUiState, onOpen: (Int, Int) -> Unit, onUse: (Int, Int) -> Unit, onToggleFavorite: (Int, Int) -> Unit, modifier: Modifier = Modifier)`.
  - `WandApp`: `Destination { CAST, COLLECTION, NOTEBOOK }`.
    - Icons: `AutoFixHigh`, `AutoMirrored.Rounded.MenuBook` and `Rounded.EditNote`.
    - NOTEBOOK shows the existing `ProximamenteScreen(stringResource(R.string.nav_notebook))`.
    - `onUse` calls `vm.selectCode(code, lo)` and then sets the destination to CAST.

- [ ] **Step 1: Strings** (English / Spanish). Remove `nav_catalog`, `nav_favorites`, `catalog_title` and `favorites_title` if nothing else uses them.

| name | en | es |
|---|---|---|
| nav_collection | Collection | Colección |
| nav_notebook | Notebook | Cuaderno |
| tab_catalog | Catalog | Catálogo |
| tab_favorites | Favorites · %1$d | Favoritos · %1$d |
| search_collection_hint | Name, color or pattern | Nombre, color o patrón |
| filter_all | All | Todos |
| filter_vibrates | Vibration only | Solo con vibración |
| collection_count | %1$d observed effects | %1$d efectos observados |
| collection_count_filtered | %1$d of %2$d effects | %1$d de %2$d efectos |
| collection_empty_title | Nothing here. | Nada por aquí. |
| collection_empty_body | No observed effect matches. Remove a filter or try another word. | Ningún efecto observado coincide. Quita un filtro o prueba otra palabra. |
| collection_clear | Clear filters | Quitar filtros |
| collection_foot_single | Observed on a single wand. Proposed names; your wand may behave differently. | Observado en una sola varita. Nombres propuestos; tu varita puede comportarse distinto. |
| collection_foot_community | The Community mark means we reviewed it from what several wands described. The rest come from a single wand; yours may behave differently. | La marca Comunidad indica que lo revisamos a partir de lo que describieron varias varitas. Los demás vienen de una sola varita; la tuya puede comportarse distinto. |
| favorites_intro | Saved on this phone. Tap one to cast it. | Guardados en este teléfono. Tócalo para lanzarlo. |
| favorites_empty_title | Your favorites live here. | Tus favoritos viven aquí. |
| favorites_empty_body | Tap the heart on an effect to keep it one tap away, even offline. | Toca el corazón de un efecto para tenerlo a un toque, incluso sin conexión. |
| favorites_explore | Explore the catalog | Explorar el catálogo |
| favorite_removed_named | Removed: %1$s | Quitado: %1$s |
| undo | Undo | Deshacer |
| plurals community_badge | one: Community · %d wand / other: Community · %d wands | one: Comunidad · %d varita / other: Comunidad · %d varitas |

- [ ] **Step 2: Implement `CommunityBadge` and the `EffectRow` additions.**
- `CommunityBadge` is an outlined pill in `WandColors.Gilt` with `Icons.Rounded.Groups` and `pluralStringResource(R.plurals.community_badge, n, n)`.
- In `EffectRow`, the badge sits under the subtitle, and `trailing` replaces nothing (it is appended at the end of the row).

- [ ] **Step 3: Implement `ColeccionScreen`**, following the spec section «Colección»:
- Title «Colección» in `WandType.display(22)`; `PrimaryTabRow` with two tabs; the selected tab lives in `rememberSaveable`.
- **Catálogo tab:**
  - Rounded search `OutlinedTextField`, a `LazyRow` of `FilterChip`s («Todos» plus `presentColors`, each with a color dot), and the «Solo con vibración» chip.
  - The count line, rows with a filled-heart icon (not clickable) when the effect is a favorite, the empty state, and the footnote: `collection_foot_community` if any row has a badge, else `collection_foot_single`.
  - `searchText` follows `CambiarSheet`: name, plus the color and pattern labels in the phone's language.
- **Favoritos tab:**
  - The intro line, then rows whose `trailing` is an `IconButton` with a filled heart. Tapping a row calls `onUse(code, lo)` («tócalo para lanzarlo»); Catálogo rows call `onOpen`.
  - That button calls `onToggleFavorite` and shows the snackbar `favorite_removed_named` with action `undo`, which calls `onToggleFavorite` again.
  - The empty state's button switches to the Catálogo tab.
  - The screen owns its own `SnackbarHostState` and `SnackbarHost`.
- Every list key is `codeLabel`.

- [ ] **Step 4: Wire `WandApp`.** Row taps go to `onOpen`; Task 5 adds the screen it opens. Until then, `onOpen` = `onUse`.

- [ ] **Step 5: Verify**

Run: `./gradlew.bat testDebugUnitTest assembleDebug`. Expected: 0 failures, BUILD SUCCESSFUL.

- [ ] **Step 6: Commit** `feat: Colección with catalog and favorites tabs`

---

### Task 5: Detalle screen and on-device check

**Files:**
- Create: `ui/screens/DetalleScreen.kt`
- Modify: `ui/WandApp.kt`, both `strings.xml`

**Interfaces:**
- Consumes:
  - Task 3 `effectViewOf(book, code, lo, catalog)`
  - Task 1 `book[code, lo]` and `WandViewModel.describe(code, lo, …)`
  - `EffectHero(view, kind = CastKind.READY, ackAtMillis = null, showCode = false, onToggleFavorite = null, animate)` from part 1
  - `DescribirSheet` from part 1
- Produces:
  - `DetalleScreen(state: WandUiState, code: Int, lo: Int, onBack: () -> Unit, onToggleFavorite: (Int, Int) -> Unit, onUse: (Int, Int) -> Unit, onDescribe: (Int, Int, String, String?, String?, String?, Boolean?) -> Unit)`.
  - `WandApp` holds `var detail by remember { mutableStateOf<EffectKey?>(null) }`. While it is set, `DetalleScreen` replaces the Scaffold, and `BackHandler` clears it. `ColeccionScreen.onOpen` sets it.

- [ ] **Step 1: Strings** (en / es):

| name | en | es |
|---|---|---|
| detail_color | Color | Color |
| detail_light | Light | Luz |
| detail_vibration | Vibration | Vibración |
| detail_vibrates | Vibrates | Vibra |
| detail_no_vibration | Not observed | No observada |
| detail_unconfirmed | Unconfirmed | Sin confirmar |
| detail_hi_lo | HI / LO | HI / LO |
| detail_command | Command | Comando |
| detail_your_notes | Your notes | Tus notas |
| detail_annotate | Annotate | Anotar |
| detail_use | Use this effect | Usar este efecto |
| detail_catalog_note | Proposed name, based on what one wand showed. The animated light is a guide to color and rhythm, not an exact reproduction of the hardware. | Nombre propuesto, basado en lo observado en una varita. La luz animada es una guía de color y ritmo, no una reproducción exacta del hardware. |
| favorite_saved | Saved to favorites | Guardado en favoritos |
| favorite_removed | Removed from favorites | Quitado de favoritos |

- [ ] **Step 2: Implement `DetalleScreen`**, following the spec section «Detalle»:
- Top bar: back `IconButton` (`R.string.back`) and a heart `IconButton` (`favorite_add` / `favorite_remove`). The heart toggles and shows a snackbar; on removal the snackbar offers `undo`.
- `EffectHero` as in Interfaces. It already shows the description (`view.note`) and the vibration.
- `CommunityBadge` when `communityBadgeFor(code, lo)` is not null.
- A key-value block: Color (`colorLabelRes`), Luz (`patternLabelRes`), and Vibración (`true` → `detail_vibrates`, `false` → `detail_no_vibration`, `null` → `detail_unconfirmed`).
- Advanced mode adds `detail_hi_lo` with the HI and LO bytes, and `detail_command` with `command_preview`, in monospace.
- «Tus notas» shows the own `book[code, lo]?.note`, only when `view.fromCatalog` and that note is not blank.
- `detail_catalog_note` shows only when `view.fromCatalog`.
- Footer: `OutlinedButton(detail_annotate)` (weight 1) opens `DescribirSheet(book[code, lo] ?: Spell(code, lo))`, whose save calls `onDescribe(code, lo, …)`. `Button(detail_use)` (weight 2) calls `onUse(code, lo)` and closes Detalle.

- [ ] **Step 3: Verify the build**

Run: `./gradlew.bat testDebugUnitTest assembleDebug`. Expected: 0 failures, BUILD SUCCESSFUL.

- [ ] **Step 4: Verify on the emulator** (`WandLighter_API_35`, windowed; install with `adb install -r`, launch with `am start -W`, wait about 5 s before each screenshot):
1. Colección shows about 50 effects, the count line and the single-wand footnote.
2. Search «pulsos», the color chip «Naranja» and «Solo con vibración» narrow the list; «zzz» shows the empty state, and «Quitar filtros» restores it.
3. Open «Pulsos de atardecer»: the Detalle data is right. Heart, then back: Favoritos · 1 lists it. Remove it there and tap Deshacer.
4. «Usar este efecto» goes to Lanzar, whose hero shows the catalog name and the pulse strokes.
5. Advanced mode: Detalle shows HI/LO and the command.
6. Font scale 1.3 (`settings put system font_scale 1.3`): no clipping in Colección or Detalle; then reset it to 1.0.
7. Spanish (`cmd locale set-app-locales com.wand.lighter --locales es`, or the system language): the texts are in Spanish.

- [ ] **Step 5: Commit** `feat: effect detail with annotate and use`
