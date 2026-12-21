# Grimorio Partes 4–6 (Describir, Cuaderno, aviso de comunidad, Primer uso) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Replace the small Describir sheet with a full Describir screen, fill the Cuaderno tab, add the one-time community notice for updaters and a 5-step first run, and link draft terms and privacy texts.

**Architecture:** Two new optional `Spell` fields (`describedAt`, `lastConfirmed`) carry the new data; everything else is UI driven by `WandUiState`. Navigation stays plain saveable state in `WandApp` (like `detailId`/`page`); Describir is drawn over everything. Pure helpers in `ui/grimorio/` hold the list logic so it is tested on the JVM.

**Tech Stack:** Kotlin 2.5, Jetpack Compose M3 (BOM 2025.01.00), material-icons-extended, JUnit 4, org.json (tests).

**Spec:** `docs/superpowers/specs/2026-12-21-grimorio-partes4-6-comunidad-design.md` (approved by Miguel 2026-12-21). Visual reference: canvas `89067adc-f6e9-45ca-b592-96475efd8b15`, row «Partes 4–5 · propuesta» (`P4Describir`, `P4Cuaderno`, `P4Lanzar`), plus `Onboarding.dc.html` and `AvisoComunidad.dc.html`. Local copies:
- `C:/Users/migue/AppData/Local/Temp/claude/s/269262426011/scratchpad/p4/project/`
- `C:/Users/migue/AppData/Local/Temp/claude/s/269262426011/scratchpad/claude-0/a/00000000-0000-0000-0000-000000000000/scratchpad/artifact-files/89067adc-f6e9-45ca-b592-96475efd8b15/project/`

Spanish copy comes verbatim from those artboards and the spec; English is translated.

## Global Constraints
- Kotlin + Compose M3, `minSdk 21`, JDK 17; no new dependencies.
- Every user-visible string in both `res/values/strings.xml` (English) and `res/values-es/strings.xml` (Spanish). Plurals via `<plurals>`.
- Touch targets ≥ 48 dp; no animation required to understand a screen.
- Server-accepted ids only: colors `none, red, orange, yellow, green, cyan, blue, purple, white, multicolor`; patterns `steady, pulse, blink, sequence, other`; name ≤ 60, note ≤ 500.
- A casual user (advanced off) sees no HI/LO except through the existing `effectName` fallback that Colección already uses.
- Nothing leaves the phone unless `state.sharing` (= `shareEnabled && shareNoticeSeen`).
- Build/test from the worktree root: `export JAVA_HOME=C:/Users/migue/.jdks/jdk-17.0.21.1+2; ./gradlew.bat testDebugUnitTest assembleDebug > <log> 2>&1; grep -E '^e:|BUILD' <log>`.
- Commits: `git -c core.filemode=false commit`, author is the repo config (Miguel Luna), no Co-Authored-By or attribution lines, never push.

## Review Focus
1. **Old saved books.** A book persisted before this branch (no `describedAt`/`lastConfirmed`) must load unchanged, and its named spells must count as described. Test in Task 1.
2. **Sharing off or never cast.** Cuaderno shows no status pills when `sharing` is false, and Describir says «Se guarda solo en este teléfono» for a code that was never cast. Test for pills in Task 3; Describir checked on the emulator in Task 9.
3. **Rotation.** Rotating on Describir (form with «No estoy seguro» picked, and the saved state) and in the middle of Primer uso keeps everything. Emulator check in Task 9.
4. **Language change in Primer uso on API < 33.** Changing language recreates the Activity; the flow stays on step 1 with the new language picked. Emulator check on `WandLighter_API_32` in Task 9.
5. **Describing with only «No estoy seguro».** This leaves the code described in the notebook (out of «Por describir») and sends nothing. Tests in Tasks 1 and 2.

---

### Task 1: Spell gains `describedAt` and `lastConfirmed`

**Files:**
- Modify: `app/src/main/java/com/wand/lighter/spells/SpellBook.kt`
- Modify: `app/src/main/java/com/wand/lighter/spells/SpellBookJson.kt`
- Modify: `app/src/main/java/com/wand/lighter/ui/WandUiState.kt` (`afterCast`, the `recordCast` call)
- Modify: `app/src/main/java/com/wand/lighter/ui/grimorio/EffectView.kt` (`described`)
- Test: `app/src/test/java/com/wand/lighter/spells/SpellBookTest.kt`, `app/src/test/java/com/wand/lighter/ui/grimorio/EffectViewTest.kt`

**Interfaces:**
- Produces:
  - `Spell.describedAt: Long? = null` and `Spell.lastConfirmed: Boolean? = null`, added as the last two constructor params.
  - `val Spell.isDescribed: Boolean` (`describedAt != null || isNamed`).
  - `SpellBook.recordCast(code: Int, lo: Int, atMillis: Long, wandId: String? = null, confirmed: Boolean? = null)`.
  - `SpellBook.describe(code, lo, name: String?, note: String?, observedColor, observedPattern, vibrates, atMillis: Long? = null)`, where a blank name is stored as null.
  - `porDescribir()` uses `!isDescribed`.
  - JSON keys `describedAt` and `lastConfirmed`.

- [ ] **Step 1: Write the failing tests** in `SpellBookTest`:
  - `recordCastStoresConfirmation`: `EMPTY.recordCast(0x3D, 0x10, 5L, confirmed = false)[0x3D,0x10]!!.lastConfirmed == false`. Then `recordCast(..., confirmed = true)` gives `true`.
  - `recordCastKeepsDescribedAt`: describe with `atMillis = 7L`, then `recordCast` → `describedAt == 7L`.
  - `describeWithoutNameLeavesPorDescribir`: cast `0x3D`, then `describe(0x3D, 0x10, name = null, note = null, observedColor = null, observedPattern = null, vibrates = null, atMillis = 9L)` → `porDescribir()` is empty, `name == null`, `isDescribed`.
  - `blankNameIsStoredAsNull`: `describe(..., name = "  ", ..., atMillis = 1L)` → `name == null`.
  - `describeKeepsLastConfirmed`.
  - `newFieldsRoundTripThroughJson`: a book with both fields set → `decode(encode(book)) == book`.
  - `oldJsonWithoutNewFieldsStillLoads` (Review Focus 1): JSON `{"spells":[{"code":61,"lo":16,"name":"Viejo","note":null,"lastCastMillis":3,"favorite":false}]}` decodes with `describedAt == null`, `lastConfirmed == null` and `isDescribed == true`, and `porDescribir()` is empty.

  In `EffectViewTest`, add `vibrationAloneCountsAsDescribed`: a spell with only `vibrates = true` and a catalog entry for the same key → `effectViewOf(...).fromCatalog == false`.

- [ ] **Step 2: Run the tests and see them fail.**
  Run the build command. Expected: compile errors (`describedAt`, `confirmed`, `atMillis` unresolved).

- [ ] **Step 3: Implement.**
  - `recordCast` and `describe` copy the new fields across, as they already do for `favorite`.
  - `SpellBookJson.encode` writes the two keys with `putNullable`. `decode` reads them with `nullableLong` / `nullableBoolean` when present, and null otherwise, so a malformed value does not drop the book.
  - `afterCast` passes `confirmed = outcome.confirmed`.
  - `EffectView.described` adds `|| vibrates != null`.
  - Existing callers of `describe` with a `String` name still compile.

- [ ] **Step 4: Run the build command.**
  Expected: `BUILD SUCCESSFUL`, 0 failures. The count rises from 226 by the tests above.

- [ ] **Step 5: Commit** with message `feat: Spell remembers when it was described and whether the last tap was confirmed`.

### Task 2: Sharing a description without a name

**Files:**
- Modify: `app/src/main/java/com/wand/lighter/community/Observation.kt` (`fromSpell`)
- Modify: `app/src/main/java/com/wand/lighter/ui/WandViewModel.kt` (`describe`)
- Test: `app/src/test/java/com/wand/lighter/community/ObservationTest.kt`

**Interfaces:**
- Consumes: Task 1 `SpellBook.describe(..., name: String?, ..., atMillis)`.
- Produces: `WandViewModel.describe(code: Int, lo: Int, name: String?, note: String?, observedColor: String?, observedPattern: String?, vibrates: Boolean?, select: Boolean = true)`. It passes `atMillis = System.currentTimeMillis()`.

- [ ] **Step 1: Write the failing tests.** Replace `unnamedSpellIsNotShared` with:
  - `unnamedSpellWithColorIsShared`: a cast spell with `name = null`, `observedColor = "green"` → the observation is non-null, with `name == null` and `color == "green"`.
  - `spellWithNothingToTellIsNotShared` (Review Focus 5): a cast spell with name, note, color, pattern and vibrates all null → `null`.
  - `blankNameIsSentAsNull`: `name = " \u0007 "` plus `vibrates = true` → `name == null`.

  `neverCastSpellIsNotShared` stays.

- [ ] **Step 2: Run the build command.** Expected: FAIL in `unnamedSpellWithColorIsShared`.

- [ ] **Step 3: Implement.**
  - `fromSpell` returns null when `lastCastMillis == null`. It also returns null when name, note, color, pattern and vibrates are all null after cleaning. A cleaned blank name becomes null.
  - Update the KDoc line accordingly.
  - In the view-model `describe`, the name is `name?.trim()?.ifEmpty { null }`.

- [ ] **Step 4: Run the build command.** Expected: `BUILD SUCCESSFUL`, 0 failures.

- [ ] **Step 5: Commit** with message `feat: descriptions without a name are shared when something was answered`.

### Task 3: Notebook lists (`notebookOf`)

**Files:**
- Create: `app/src/main/java/com/wand/lighter/ui/grimorio/Notebook.kt`
- Test: `app/src/test/java/com/wand/lighter/ui/grimorio/NotebookTest.kt`

**Interfaces:**
- Consumes: Task 1 `isDescribed`, `lastConfirmed`, `describedAt`; `effectViewOf`; `ShareStatus`.
- Produces:
  ```kotlin
  data class NotebookRow(val view: EffectView, val lastCastMillis: Long?, val confirmed: Boolean?, val status: ShareStatus?)
  data class Notebook(val pending: List<NotebookRow>, val described: List<NotebookRow>)
  fun notebookOf(book: SpellBook, catalog: CommunityCatalog?, statuses: Map<EffectKey, ShareStatus>, sharing: Boolean): Notebook
  ```

- [ ] **Step 1: Write the failing tests** in `NotebookTest`:
  - `pendingIsBookPorDescribirNewestFirst`: two casts at t = 1 and t = 2, neither described → `pending` keys are `[t2, t1]` and `described` is empty.
  - `describedIncludesNeverCastAndSortsByCastThenDescribedAt`:
    - A: cast at t = 5, described at t = 6.
    - B: never cast, described at t = 9.
    - C: cast at t = 8, named.
    - Expected order `[C, A, B]`: rows with a cast come first, by cast time descending; the rest follow by `describedAt` descending.
  - `statusOnlyWhenSharing` (Review Focus 2): with a SENT status for A, `sharing = true` gives `status == SENT`, and `sharing = false` gives `status == null`.
  - `rowCarriesConfirmation`: a pending row's `confirmed` equals `lastConfirmed`.

- [ ] **Step 2: Run the build command.** Expected: compile error, `notebookOf` unresolved.

- [ ] **Step 3: Implement** `notebookOf` in `Notebook.kt`. Pending comes from `book.porDescribir()`. Described is the book values with `isDescribed`. Views come from `effectViewOf(book, code, lo, catalog)`.

- [ ] **Step 4: Run the build command.** Expected: `BUILD SUCCESSFUL`, 0 failures.

- [ ] **Step 5: Commit** with message `feat: notebook lists for the Cuaderno tab`.

### Task 4: Describir screen and its navigation

**Files:**
- Create: `app/src/main/java/com/wand/lighter/ui/screens/DescribirScreen.kt`
- Modify: `app/src/main/java/com/wand/lighter/ui/WandApp.kt`
- Modify: `app/src/main/java/com/wand/lighter/ui/screens/LanzarScreen.kt`, `LaboratorioScreen.kt`, `DetalleScreen.kt`
- Modify: `app/src/main/java/com/wand/lighter/ui/screens/SpellDialogs.kt` (delete `DescribirSheet` and its now-unused imports and strings)
- Modify: `res/values/strings.xml`, `res/values-es/strings.xml`

**Interfaces:**
- Consumes: Task 2 `vm.describe(... name: String? ...)`; `state.communityCatalog.find`; `shareStatusFor`; `state.sharing`; the `LedStrokes`, `effectColor`, `ledModeOf` and `effectName` pieces; `colorLabelRes` and `patternLabelRes`, wherever Colección gets its labels.
- Produces:
  - `enum class DescribeFrom { LANZAR, CUADERNO, DETALLE, LAB }` in `DescribirScreen.kt`.
  - The composable below.
  - In `LanzarScreen`, `LaboratorioScreen` and `DetalleScreen`, `onDescribe: (code: Int, lo: Int) -> Unit` replaces the old 7-argument lambda; each screen drops its own `describeKey` and sheet.

  ```kotlin
  @Composable fun DescribirScreen(
      state: WandUiState, code: Int, lo: Int, from: DescribeFrom,
      onClose: () -> Unit,                 // X / back without saving
      onSave: (name: String?, note: String?, color: String?, pattern: String?, vibrates: Boolean?) -> Unit,
      onBack: () -> Unit,                  // «Volver a lanzar / al efecto / al laboratorio»
      onNotebook: () -> Unit,              // «Ver mi cuaderno»
      onSettings: () -> Unit,              // «Cambiar» in the share line
  )
  ```

- [ ] **Step 1: Add the strings**, both languages, using `strings.py`. The Spanish copy is exact:
  - Header and form:
    - «Describir», «Cerrar sin guardar», «¿Qué hizo tu varita?»
    - The subtitle tail «Cuenta lo que viste, no lo que esperabas; «No estoy seguro» también sirve.»
    - «Color», «Cómo se movió la luz», «Vibración», «Vibró», «No vibró», «No estoy seguro»
    - «Nombre que propones · opcional», «Algo más · opcional», placeholder «Por ejemplo: la punta quedó encendida unos 5 segundos»
  - Save and the share line:
    - «Guardar en mi cuaderno», «Responde al menos una pregunta para guardar.»
    - «Se compartirá con la comunidad, sin tu nombre», «Se guarda solo en este teléfono», «Cambiar»
  - Saved state:
    - «Guardado.», «Ahora puedes compararlo con lo que dice el catálogo.», «Este código aún no está en el catálogo: tu descripción ayuda a completarlo.»
    - «Tú viste», «Tú notaste», «El mapa dice», «Sin responder», «Sin dato»
    - «Una diferencia no es un error: varitas distintas pueden comportarse distinto.»
  - Send-status card: the three title/body pairs from the spec's table.
  - Buttons: «Volver a lanzar», «Volver al efecto», «Volver al laboratorio», «Ver mi cuaderno».

  Reuse the existing `observation_unknown` only if its Spanish text is «No estoy seguro»; otherwise add a new string.

- [ ] **Step 2: Implement `DescribirScreen`** following `P4Describir.dc.html` and the spec's «Describir» section:
  - **Chip order:** color `none, white, yellow, orange, red, green, cyan, blue, purple, multicolor`, then unsure. Each chip has a dot from `swatchArgb`, except `none` and `multicolor`.
  - **Answer state:** one saveable `String` per group. `""` means unanswered, `"?"` means unsure, otherwise the id; `"yes"`/`"no"` for vibration. Tapping the picked chip clears it.
  - **Fields:** name and note start from the spell. A null starts as `""` / unanswered.
  - **Save:** with all three groups unanswered, show the alert and do not save. Otherwise call `onSave` with `"?"` mapped to null and a blank name or note mapped to null, then flip a saveable `saved` flag.
  - **Subtitle:** `effectName(view)`, then « · » and `DateUtils.getRelativeTimeSpanString(lastCast, now, MINUTE_IN_MILLIS)` when cast, then the tail.
  - **Share line:** «Se compartirá…» only when `state.sharing && spell?.lastCastMillis != null`; otherwise the lock line.
  - **Saved state:**
    - LED hero: `LedStrokes` at a large size, with the picked color and mode.
    - The catalog line and comparison card from the raw `communityCatalog?.find(code, lo)`; values as the spec says.
    - The send card when `state.sharing` and `shareStatusFor` is non-null.
    - The primary button label from `from` (LANZAR/CUADERNO → «Volver a lanzar», DETALLE → «Volver al efecto», LAB → «Volver al laboratorio»), then «Ver mi cuaderno».
  - **Back:** a `BackHandler` inside the screen calls `onClose` before saving and `onBack` after.

- [ ] **Step 3: Wire `WandApp`.**
  - Add `var describing by rememberSaveable { mutableIntStateOf(-1) }` (hi*256+lo) and `var describeFrom by rememberSaveable { mutableStateOf(DescribeFrom.LANZAR) }`.
  - Add `val openDescribe = { c: Int, l: Int, f: DescribeFrom -> describing = c * 256 + l; describeFrom = f }`.
  - Draw `DescribirScreen` in a full-size `Surface` after everything else in the `when`/Box, so it sits on top of Detalle and the settings pages.
  - Callbacks:
    - `onClose`: `describing = -1`.
    - `onSave`: `vm.describe(c, l, …, select = describeFrom == DescribeFrom.LANZAR)`.
    - `onBack`: LANZAR or CUADERNO → `describing = -1; detailId = -1; page = NONE; destination = CAST`. DETALLE or LAB → `describing = -1`.
    - `onNotebook`: `describing = -1; detailId = -1; page = NONE; destination = NOTEBOOK`.
    - `onSettings`: `describing = -1; page = AJUSTES`.
  - The outer `BackHandler` does not need a Describir case, because the screen has its own; check that the order still works.
  - Hook up the screens:
    - Lanzar: `onDescribe = { c, l -> openDescribe(c, l, LANZAR) }` for the `Recovery.DESCRIBE` path. Keep its current «Por describir» list calling `onDescribe` until Task 5 replaces it.
    - Laboratorio rows: LAB.
    - Detalle «Anotar»: DETALLE.

- [ ] **Step 4: Run the build command.** Expected: `BUILD SUCCESSFUL`, 0 failures, no unused-string warnings turned into errors.

- [ ] **Step 5: Emulator smoke check** on `WandLighter_API_32`, using `scratchpad/ui.sh`:
  - Open Detalle › Anotar, pick «Verde» and «Vibró», then Guardar.
  - Expect the saved state, «Volver al efecto», and the catalog line for a code that is in `assets/catalog.json` (for example `0A/10`).
  - Screenshot `p4-describir`.

- [ ] **Step 6: Commit** with message `feat: Describir is a full screen that saves, compares with the catalog and shows the send status`.

### Task 5: Cuaderno tab and the Lanzar link

**Files:**
- Create: `app/src/main/java/com/wand/lighter/ui/screens/CuadernoScreen.kt`
- Modify: `app/src/main/java/com/wand/lighter/ui/WandApp.kt` (`Destination.NOTEBOOK`)
- Modify: `app/src/main/java/com/wand/lighter/ui/screens/LanzarScreen.kt` («Por describir» section)
- Modify: `app/src/main/java/com/wand/lighter/ui/screens/SettingsScreens.kt` (delete `ProximamenteScreen` if it has no other caller)
- Modify: strings (both languages)

**Interfaces:**
- Consumes: Task 3 `notebookOf`, `NotebookRow`; Task 4 `DescribeFrom`, `openDescribe`.
- Produces:
  - `@Composable fun CuadernoScreen(state: WandUiState, onDescribe: (Int, Int) -> Unit, onOpen: (Int, Int) -> Unit, onExport: () -> Unit, onBrowse: () -> Unit, modifier: Modifier = Modifier)`.
  - `LanzarScreen` gains `onOpenNotebook: () -> Unit`.

- [ ] **Step 1: Add the strings.**
  - Intro and filter:
    - «Cuaderno», «Exportar»
    - The two intro texts from the spec
    - «Todos», «Por describir · %d», «Descritos», «Descríbelos mientras lo recuerdas.»
  - Rows:
    - «Último toque %s», «La varita respondió», «Sin confirmar», «Describir»
    - The pills «En cola», «Enviado», «No se pudo enviar»
    - The footnote from the spec
  - Empty state: «Aún no has lanzado ningún efecto.», «Elegir un efecto».
  - Lanzar row: the plural «%d efecto por describir / %d efectos por describir», «Descríbelos en tu cuaderno», «Abrir».

- [ ] **Step 2: Implement `CuadernoScreen`** following `P4Cuaderno.dc.html`:
  - **Filter:** a saveable `Int` (0 Todos, 1 Por describir, 2 Descritos).
  - **Rows:** use `EffectRow` where it fits; otherwise a row with the same swatch and the extra line.
  - **Pending lines:** `Último toque {DateUtils.getRelativeDateTimeString(context, t, DAY_IN_MILLIS, WEEK_IN_MILLIS, 0)}`, plus « · {confirmation}» when `confirmed != null`. Each row has a «Describir» chip that calls `onDescribe`.
  - **Described lines:** the `effectSubtitle(view, withVibration = true)` summary, then the time and pill. Tapping the row calls `onOpen`.
  - **Empty:** when both lists are empty, show the text and an «Elegir un efecto» button that calls `onBrowse`.
  - **Footnote:** always shown.

- [ ] **Step 3: Wire it in `WandApp`.**
  - `Destination.NOTEBOOK -> CuadernoScreen(...)` with:
    - `onDescribe = { c, l -> openDescribe(c, l, CUADERNO) }`
    - `onOpen = { c, l -> detailId = c * 256 + l }`
    - `onExport = { page = EXPORT_NOTES }`
    - `onBrowse = { destination = COLLECTION }`
  - Check that Exportar's back returns to Ajustes as today. The existing `BackHandler` sends sub-pages to AJUSTES; that is acceptable.
  - In `LanzarScreen`, replace the «Por describir» list with one bordered row like `P4Lanzar.dc.html`. It shows only when `state.book.porDescribir().isNotEmpty()` and calls `onOpenNotebook`; WandApp sets `destination = NOTEBOOK`.

- [ ] **Step 4: Run the build command.** Expected: `BUILD SUCCESSFUL`, 0 failures.

- [ ] **Step 5: Emulator check.**
  - Cuaderno empty state.
  - After a debug cast preview there is no NFC, so use the Lab or Detalle to describe a code. The row then appears under «Descritos», with no pill because sharing is off on the emulator.
  - Screenshot `p4-cuaderno`.

- [ ] **Step 6: Commit** with message `feat: Cuaderno tab with pending and described effects; Lanzar links to it`.

### Task 6: Community notice for updaters

**Files:**
- Create: `app/src/main/java/com/wand/lighter/ui/screens/CommunityNoticeSheet.kt`
- Modify: `app/src/main/java/com/wand/lighter/ui/WandApp.kt`
- Modify: strings (both languages)

**Interfaces:**
- Consumes: `state.showCommunityNotice`, and `vm.answerCommunityNotice(share)`, which already calls `setShare`. `withShare` already sets `shareNoticeSeen = true`; that is covered by `WandUiStateTest.sharingNeedsTheNoticeAnswered`.
- Produces: `@Composable fun CommunityNoticeSheet(onAnswer: (share: Boolean) -> Unit, onDismiss: () -> Unit)`.

- [ ] **Step 1: Add the strings** from `AvisoComunidad.dc.html`:
  - «NOVEDAD», «Construyamos el catálogo juntos.», and the two paragraphs
  - «Entendido, compartir», «No compartir», «Puedes cambiarlo en Ajustes › Comunidad.»
  - The two snackbar texts from the spec.

- [ ] **Step 2: Implement the sheet** as a `ModalBottomSheet` with an LED hero (`LedStrokes`), the label, H1, paragraphs and two buttons.

- [ ] **Step 3: Wire it in `WandApp`.**
  - Add `var noticeClosed by rememberSaveable { mutableStateOf(false) }`.
  - Show the sheet over the main Box when `state.showCommunityNotice && !noticeClosed` and no settings page is open.
  - `onAnswer` calls `vm.answerCommunityNotice(it)` and then shows the matching snackbar through a `SnackbarHostState` attached to the main Box.
  - `onDismiss` sets `noticeClosed = true`. A saveable value resets on a new process, which gives «next start» for free.

- [ ] **Step 4: Run the build command.** Expected: `BUILD SUCCESSFUL`.

- [ ] **Step 5: Emulator check.**
  - On the emulator, accepted risk plus an unseen notice should show the sheet.
  - Answer «No compartir», then check the snackbar and that Ajustes › Comunidad is off.
  - Screenshot `p4-aviso`.
  - To get back into that state, use `adb shell run-as com.wand.lighter` and edit `shared_prefs/wand.xml`, setting `community_notice_seen` to false.

- [ ] **Step 6: Commit** with message `feat: one-time community notice for people updating the app`.

### Task 7: Terms and privacy texts, linked from the app

**Files:**
- Create (repo root): `TERMS.md`, `TERMS.es.md`, `PRIVACY.md`, `PRIVACY.es.md`
- Modify: `res/values/strings.xml`, `res/values-es/strings.xml` (`terms_url`, `privacy_url`, link labels)
- Modify: `app/src/main/java/com/wand/lighter/ui/screens/SettingsScreens.kt` (`AvisoScreen` gains the two links)

**Interfaces:**
- Produces:
  - String resources `terms_url` and `privacy_url`, each set to `https://github.com/MoonCloud02/wand-lighter/blob/master/<file>`: `TERMS.md` / `PRIVACY.md` in `values`, and `TERMS.es.md` / `PRIVACY.es.md` in `values-es`.
  - Labels «Leer las condiciones de uso» and «Qué datos se guardan».
  - Links open the same way the Ko-fi link does (`LocalUriHandler`).

- [ ] **Step 1: Write the four files.** Each starts with a draft notice (es «Borrador · …», en «Draft · …») and covers the spec's bullet points.
  - Take the facts from `README.md` «Privacy and the community catalog», `README.es.md`, and `docs/superpowers/specs/2026-12-20-community-contributions-design.md`.
  - Do not state anything those sources do not.
  - Add a link line to each file in `README.md` / `README.es.md` under the privacy section.

- [ ] **Step 2: Add the strings and links.** `AvisoScreen` (Ajustes mode) shows the two links under the risk points.

- [ ] **Step 3: Run the build command.** Expected: `BUILD SUCCESSFUL`.

- [ ] **Step 4: Commit** with message `docs: draft terms of use and privacy notes, linked from the app`.

- [ ] **Step 5: Hand off for review.**
  - Send the paths of the four files to the session «Estado del desarrollo de la app» (SendMessage) so it can check them against the server.
  - Ledger a note that Miguel must review the text before any push.
  - Continue without waiting.

### Task 8: Primer uso (5 steps)

**Files:**
- Create: `app/src/main/java/com/wand/lighter/ui/screens/PrimerUsoScreen.kt`
- Modify: `app/src/main/java/com/wand/lighter/ui/WandApp.kt` (the `!state.riskAccepted` branch)
- Modify: `app/src/main/java/com/wand/lighter/ui/screens/SettingsScreens.kt` (`AvisoScreen` keeps only the Ajustes mode: drop `onAccept`'s first-run path and the checkbox if only that path used them)
- Modify: strings (both languages)

**Interfaces:**
- Consumes: `AppLanguages.current(context)` / `AppLanguages.set(activity, lang)`; Task 7 `terms_url` and `privacy_url`; `vm.acceptRisk(share, noticeShown = true)`.
- Produces: `@Composable fun PrimerUsoScreen(onFinish: (share: Boolean) -> Unit)`.

- [ ] **Step 1: Add the strings** for the five steps from `Onboarding.dc.html`:
  - «Paso %1$d de %2$d»
  - Step 1:
    - «¿En qué idioma?»
    - «Español» and «English» are shown as written; they are not translated.
    - «Puedes cambiarlo después en Ajustes.»
  - Step 2: the intro, «Necesitas», the requirement lines and «Proyecto independiente de la comunidad.»
  - Step 3:
    - «Antes del primer toque», the «nunca hace» lines and the two links (Task 7)
    - «Acepto las condiciones de uso», «Entiendo que existe un riesgo y decido continuar.»
    - «Marca las dos casillas para continuar.», «Condiciones en borrador»
  - Step 4: «Construyamos el catálogo juntos.», the three rows, «Entendido, compartir», «No compartir mis descripciones».
  - Step 5: «Apoya y no la muevas.», the three numbered steps, «Elegir mi primer efecto».
  - Reuse existing `risk_*` strings where the text is identical.

- [ ] **Step 2: Implement `PrimerUsoScreen`.**
  - **State:** `step`, `terms`, `risk` and `share` are all `rememberSaveable`.
  - **Navigation:** a top bar with back, shown from step 2 onward, and «Paso N de 5». A `BackHandler(step > 1) { step-- }`.
  - **Step 1:** radio cards for Español and English, preselected from `AppLanguages.current`. If it is SYSTEM, preselect the effective language. Picking one calls `AppLanguages.set`; the `recreate()` keeps the step because it is saveable. A «Continuar» button moves on.
  - **Step 3:** «Continuar» is enabled only when `terms && risk`; the hint is shown otherwise.
  - **Step 4:** the two buttons set `share` and go to step 5.
  - **Step 5:** an antenna illustration drawn with Compose shapes (phone outline plus a mark on its back), the three numbered lines, and «Elegir mi primer efecto», which calls `onFinish(share)`.

- [ ] **Step 3: Wire it in `WandApp`.**
  - `!state.riskAccepted -> PrimerUsoScreen(onFinish = { share -> vm.acceptRisk(share, noticeShown = true); destination = Destination.COLLECTION })`.
  - Remove `acceptRisk(true, noticeShown = false)` and its «Task 6 drops…» comment.
  - If `acceptRisk`'s `noticeShown` parameter has no other caller, drop it.

- [ ] **Step 4: Run the build command.** Expected: `BUILD SUCCESSFUL`, 0 failures.

- [ ] **Step 5: Emulator check on API 32** (Review Focus 3 and 4).
  - Clear app data. Primer uso appears.
  - Pick Español, so the Activity recreates, and check it stays on step 1 with Español marked.
  - Go to step 3, check one box, rotate, and check the box is still checked and «Continuar» is still disabled.
  - Finish with «No compartir», check that Colección opens, and that no community notice appears.
  - Screenshots `p5-paso1` and `p5-paso3`.

- [ ] **Step 6: Commit** with message `feat: five-step first run replaces the first-launch risk page`.

### Task 9: End-to-end check (part 6)

**Files:** none, unless a defect is found.

- [ ] **Step 1: Emulator pass on API 32 and API 35.**
  - **Describir:**
    - Rotate on the form with «No estoy seguro» picked in all three groups and check that it is kept. Then save, and check that the code leaves «Por describir» (Review Focus 5).
    - Rotate on the saved state.
    - Check that a never-cast code (Detalle › Anotar on a catalog code never cast) shows the lock line (Review Focus 2).
  - **Cuaderno:** «Por describir · N» counts.
  - **Advanced off:** check that no HI/LO appears except the existing `effectName` fallback.
  - Ledger what was seen.

- [ ] **Step 2: Phone test.** This needs Miguel. Leave the spec's «Parte 6» checklist, steps 1 to 5, in the final message for him to run with a debug build on his phone, and ledger the result when he reports it. It does not block the local merge.
