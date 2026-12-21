# Grimorio · Parte 3 — Ajustes, Laboratorio y Exportar · Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Move the advanced tools out of Lanzar and Cambiar into a redesigned Ajustes with Laboratorio and Exportar subscreens, plus the community switch, erase, an in-app language picker and the Ko-fi and repo links.

**Architecture:** Pure helpers (command bytes, lab session, bit groups, export text, share state, language tags) get unit tests. Compose screens (`AjustesScreen`, `LaboratorioScreen`, `ExportarScreen`) consume them and are wired in `WandApp` through one saveable enum. Language uses `LocaleManager` on API 33+ and an `attachBaseContext` override below 33, with no new dependencies.

**Tech Stack:** Kotlin 2.5.0 built by AGP 9.5.3 (Gradle 9.9.4), Jetpack Compose Material 3 (BOM 2025.01.00), material-icons-extended, JUnit 4, minSdk 21, JDK 17.

**Spec:** `docs/superpowers/specs/2026-12-21-grimorio-parte3-ajustes-design.md`

**Worktree:** `c:\Users\migue\dev\varita-universal-gen2\.worktrees\grimorio-ajustes`, branch `feat/grimorio-ajustes`.

**Test command (whole suite):** `JAVA_HOME=C:/Users/migue/.jdks/jdk-17.0.21.1+2 ./gradlew.bat testDebugUnitTest assembleDebug` (run from the worktree root).

## Global Constraints

- Kotlin + Compose M3, `minSdk 21`, JDK 17, no new dependencies. Do not touch `build.gradle` files beyond what a task names. Unit tests see Android's org.json: use `keys()` and `get()`, never `keySet()` or `similar()`.
- Every user-facing text goes in `app/src/main/res/values/strings.xml` (English) and `values-es/strings.xml` (Spanish copy exactly as the spec gives it).
- Touch targets ≥ 48 dp. Everything is still with animations off (`rememberAnimationsEnabled`).
- Only page 6 is written. Diagnostics only read. No sweeps: one tap, one code.
- No text claims more than what was observed: no «la varita respondió» in «Esta sesión».
- Commits: author `Miguel Luna <198395586+MoonCloud02@users.noreply.github.com>` (the repo config), with no Co-Authored-By or any other attribution line. Use `git -c core.filemode=false`. Never push.
- URLs: Ko-fi `https://ko-fi.com/miguelluna02`; repo `https://github.com/MoonCloud02/wand-lighter`.

## Review Focus

1. **Rotation and back on every new screen:** Ajustes, Laboratorio, Exportar, the language sheet and the erase sheet. Back closes the top layer only; rotation keeps the screen and the Lab session start. (Task 7 manual check.)
2. **Erase while offline:** «Borrando…» → «No se pudo borrar» with Reintentar; the row stays disabled while `Working`; the result snackbar is dismissed exactly once. (Task 7 manual check.)
3. **Language change below API 33:** the choice survives an app restart and «Según el teléfono» goes back to the system language. (Task 6 test + Task 8 on the API 35 emulator, plus a code read of the <33 path.)
4. **Export of an empty log:** Save and Share are disabled and nothing crashes. (Task 4 test `emptyLogExportsNothing`.)
5. **NFC tap while the Laboratorio is open:** it casts the Lab's HI/LO and the cast appears in «Esta sesión». (Task 3 test `castAfterOpenAppearsNewestFirst` + Task 8 manual check.)

---

### Task 1: One builder for page-6 write commands

**Files:**
- Modify: `app/src/main/java/com/wand/lighter/WandProtocol.kt:94-104`
- Test: `app/src/test/java/com/wand/lighter/WandProtocolTest.kt`

**Interfaces:**
- Produces: `WandProtocol.page6Write(hi: Int, lo: Int): ByteArray` (public, pure). It returns `A2 06 6E hi lo 11`, and `writePage6` uses it. Also `WandProtocol.effectWrites(hi: Int, lo: Int): List<ByteArray>` = `[page6Write(0,0), page6Write(hi,lo)]`, the exact order `writeEffect` sends.

- [ ] **Step 1: Write the failing tests**

```kotlin
@Test fun page6WriteBuildsTheOnlyWriteCommand() {
    assertArrayEquals(byteArrayOf(0xA2.toByte(), 0x06, 0x6E, 0x4B, 0x38, 0x11), WandProtocol.page6Write(0x4B, 0x38))
}
@Test fun effectWritesAreBaseThenEffect() {
    val w = WandProtocol.effectWrites(0xFF, 0x10)
    assertEquals(2, w.size)
    assertArrayEquals(WandProtocol.page6Write(0, 0), w[0])
    assertArrayEquals(WandProtocol.page6Write(0xFF, 0x10), w[1])
}
```

- [ ] **Step 2:** Run `./gradlew.bat testDebugUnitTest --tests "*WandProtocolTest*"`. Expected: FAIL, unresolved reference `page6Write`.
- [ ] **Step 3:** Implement both functions. `page6Write` calls `require(hi in 0..0xFF && lo in 0..0xFF)`. `writePage6` keeps its signature, but builds its bytes with `page6Write`; take `Int` instead of `Byte` if that is simpler. `writeEffect` behaviour is unchanged.
- [ ] **Step 4:** Run the same command. Expected: PASS, along with the existing WandProtocol tests.
- [ ] **Step 5:** Commit: `feat: single page-6 write builder shared with the UI`.

### Task 2: The Compartir switch answers the community notice

**Files:**
- Modify: `app/src/main/java/com/wand/lighter/ui/WandUiState.kt` (extension next to `showCommunityNotice`)
- Modify: `app/src/main/java/com/wand/lighter/ui/WandViewModel.kt:171-182`
- Test: `app/src/test/java/com/wand/lighter/ui/WandUiStateTest.kt`

**Interfaces:**
- Produces: `fun WandUiState.withShare(enabled: Boolean): WandUiState` = `copy(shareEnabled = enabled, shareNoticeSeen = true)`.
- Produces: `WandViewModel.setShare(enabled)` uses `withShare`. Turning it on calls `Community.scheduleSend`; turning it off clears the queue and cancels sending, as today. `answerCommunityNotice(share)` becomes a call to `setShare(share)`. Ajustes calls only `setShare`.

- [ ] **Step 1: Write the failing tests**

```kotlin
@Test fun switchingShareOffBeforeTheNoticeCountsAsAnswered() {
    val s = WandUiState.initial().copy(shareNoticeSeen = false, shareEnabled = true).withShare(false)
    assertFalse(s.shareEnabled); assertTrue(s.shareNoticeSeen); assertFalse(s.showCommunityNotice)
}
@Test fun switchingShareOnMarksNoticeSeen() {
    val s = WandUiState.initial().copy(riskAccepted = true, shareNoticeSeen = false, shareEnabled = false).withShare(true)
    assertTrue(s.shareEnabled); assertTrue(s.shareNoticeSeen)
}
```

- [ ] **Step 2:** Run `--tests "*WandUiStateTest*"`. Expected: FAIL, unresolved `withShare`.
- [ ] **Step 3:** Implement the extension and change the two VM functions as described in Interfaces.
- [ ] **Step 4:** Run it again. Expected: PASS.
- [ ] **Step 5:** Commit: `feat: share switch answers the community notice`.

### Task 3: Laboratorio logic (session list and bit groups)

**Files:**
- Create: `app/src/main/java/com/wand/lighter/ui/grimorio/Lab.kt`
- Test: `app/src/test/java/com/wand/lighter/ui/grimorio/LabTest.kt`

**Interfaces:**
- Produces: `fun labSession(book: SpellBook, sinceMillis: Long): List<Spell>`. It returns spells with `lastCastMillis != null && lastCastMillis >= sinceMillis`, newest first, ties broken by code then lo.
- Produces: `data class BitGroup(val field: CommandField, val bits: List<Int>)`, where `bits` runs from most to least significant bit, each 0 or 1. Also `fun bitGroups(hi: Int, lo: Int): List<BitGroup>`, one per `CommandField.entries` in order (TYPE, VIBRATION, BRIGHTNESS, COLOR, DURATION, RESERVED), sizes `field.bits`, read from the 16-bit word `hi shl 8 or lo`.

- [ ] **Step 1: Write the failing tests** (`TestBooks.kt` has helpers; build books with `SpellBook.EMPTY.recordCast(code, lo, at)`)

```kotlin
@Test fun castBeforeOpenIsNotInTheSession() {
    val b = SpellBook.EMPTY.recordCast(0x4B, 0x38, 100)
    assertTrue(labSession(b, 200).isEmpty())
}
@Test fun castAfterOpenAppearsNewestFirst() {
    val b = SpellBook.EMPTY.recordCast(0x4B, 0x38, 300).recordCast(0x4B, 0x39, 400).recordCast(0x10, 0x10, 100)
    assertEquals(listOf(0x39, 0x38), labSession(b, 200).map { it.lo })
}
@Test fun castAtTheOpeningInstantCounts() {
    assertEquals(1, labSession(SpellBook.EMPTY.recordCast(0x4B, 0x38, 200), 200).size)
}
@Test fun bitGroupsOf4B38() {
    val g = bitGroups(0x4B, 0x38)
    assertEquals(listOf(2, 2, 1, 4, 4, 3), g.map { it.bits.size })
    assertEquals(listOf(listOf(0,1), listOf(0,0), listOf(1), listOf(0,1,1,0), listOf(0,1,1,1), listOf(0,0,0)), g.map { it.bits })
}
```

- [ ] **Step 2:** Run `--tests "*LabTest*"`. Expected: FAIL, unresolved references.
- [ ] **Step 3:** Implement both in `Lab.kt`.
- [ ] **Step 4:** Run it again. Expected: PASS.
- [ ] **Step 5:** Commit: `feat: lab session and command bit groups`.

### Task 4: Exportar screen (moves the Registro card out of Lanzar)

**Files:**
- Modify: `app/src/main/java/com/wand/lighter/spells/SpellExport.kt`
- Create: `app/src/main/java/com/wand/lighter/ui/screens/ExportarScreen.kt`
- Modify: `app/src/main/java/com/wand/lighter/ui/screens/LanzarScreen.kt` (delete `RegistroCard`, `ExportActionMenu`, `writeExport` and the `onClearLog` parameter; move `writeExport` into `ExportarScreen.kt`)
- Modify: `app/src/main/java/com/wand/lighter/ui/WandViewModel.kt` (delete `clearLog`), `WandApp.kt` (drop `onClearLog`)
- Modify: strings in both languages (add the Exportar copy; delete strings nothing uses any more: copy, clear, `copy_export_format`, `export_copied`, `save_export_format`, `export_log_csv/json`, `export_effects_csv/json` and similar. Grep each one before deleting.)
- Test: `app/src/test/java/com/wand/lighter/spells/SpellExportTest.kt`

**Interfaces:**
- Produces: `enum class ExportKind { NOTES, LOG }` in `SpellExport.kt`.
- Produces: `SpellExport.content(kind: ExportKind, format: ExportFormat, book: SpellBook, log: List<LogEntry>, unredacted: Boolean): String?`. NOTES returns `effects(book, format)`. LOG returns `null` when `log` is empty, otherwise `log(log, format, redactSensitive = !unredacted)`.
- Produces: `SpellExport.fileName(kind: ExportKind, format: ExportFormat, millis: Long): String` = `wand-lighter-effects-{ms}.csv|json` or `wand-lighter-log-{ms}.csv|json`.
- Produces: `@Composable fun ExportarScreen(state: WandUiState, initialKind: ExportKind, onBack: () -> Unit, modifier: Modifier = Modifier)`.

- [ ] **Step 1: Write the failing tests**

```kotlin
@Test fun logContentHonoursTheUncensoredSwitch() {
    val log = listOf(/* one entry with a sensitive field, as the existing redaction tests build it */)
    assertEquals(SpellExport.log(log, ExportFormat.CSV, redactSensitive = true), SpellExport.content(ExportKind.LOG, ExportFormat.CSV, SpellBook.EMPTY, log, unredacted = false))
    assertEquals(SpellExport.log(log, ExportFormat.JSON, redactSensitive = false), SpellExport.content(ExportKind.LOG, ExportFormat.JSON, SpellBook.EMPTY, log, unredacted = true))
}
@Test fun notesIgnoreTheSwitch() {
    val b = seededBook("Luz", "nota")
    assertEquals(SpellExport.effects(b, ExportFormat.JSON), SpellExport.content(ExportKind.NOTES, ExportFormat.JSON, b, emptyList(), unredacted = true))
}
@Test fun emptyLogExportsNothing() {
    assertNull(SpellExport.content(ExportKind.LOG, ExportFormat.CSV, SpellBook.EMPTY, emptyList(), unredacted = false))
}
@Test fun fileNames() {
    assertEquals("wand-lighter-log-5.json", SpellExport.fileName(ExportKind.LOG, ExportFormat.JSON, 5))
    assertEquals("wand-lighter-effects-5.csv", SpellExport.fileName(ExportKind.NOTES, ExportFormat.CSV, 5))
}
```

- [ ] **Step 2:** Run `--tests "*SpellExportTest*"`. Expected: FAIL, unresolved `ExportKind`.
- [ ] **Step 3:** Implement `content` and `fileName`.
- [ ] **Step 4:** Run it again. Expected: PASS.
- [ ] **Step 5:** Build `ExportarScreen` per the spec's «Exportar» section and the `Exportar.dc.html` artboard.
  - Top bar with back arrow and «Exportar», then «Nada sale del teléfono hasta que tú lo compartes.»
  - Two single-choice chip rows: kind and format.
  - With LOG, the «Incluir datos sin censurar» switch, using `rememberSaveable`, false on entry. When on, an error card.
  - «Vista previa · {fileName}» showing `content(...)` in a scrollable monospace box. When `content` is null, show the existing empty-log string.
  - Footer: «Guardar archivo» uses the `CreateDocument` launchers and the moved `writeExport`. «Compartir…» uses `ACTION_SEND` with the existing subjects. Both are disabled when `content` is null. Snackbar messages are today's.
  - Save kind, format and switch with `rememberSaveable`.
- [ ] **Step 6:** Remove the Registro card from Lanzar and delete `clearLog`. Run the whole suite. Expected: BUILD SUCCESSFUL, all tests pass.
- [ ] **Step 7:** Commit: `feat: Exportar screen replaces the Registro card`.

### Task 5: Laboratorio screen and a lighter Cambiar

**Files:**
- Create: `app/src/main/java/com/wand/lighter/ui/screens/LaboratorioScreen.kt`
- Modify: `app/src/main/java/com/wand/lighter/ui/screens/SpellDialogs.kt` (move `ByteStepButtons` out as `internal`, into `LaboratorioScreen.kt`; strip Cambiar's advanced block)
- Modify: strings in both languages

**Interfaces:**
- Consumes: `WandProtocol.effectWrites` (Task 1), `labSession` and `bitGroups` (Task 3), `effectViewOf`, `castPresentation`, `StatusLine`, `ErrorCard`, `EffectHero` or its stroke piece, `CommandFieldsEditor(hi, lo, onChange)`, `adjacentSameColorCode`, `DescribirSheet`.
- Produces: `@Composable fun LaboratorioScreen(state: WandUiState, sessionStart: Long, onBack: () -> Unit, onSelect: (Int, Int) -> Unit, onDescribe: (Int, Int, String, String?, String?, String?, Boolean?) -> Unit, onSettings: () -> Unit, modifier: Modifier = Modifier)`.
  - HI and LO come from `state.selectedCode` / `state.selectedLo`. Every change calls `onSelect(hi, lo)`.
  - `onDescribe` is wired by WandApp to `vm.describe(..., select = false)`.
  - `onSettings` is the recovery action of `ErrorCard` (password recovery), and it goes back to Ajustes.

- [ ] **Step 1:** Build the screen top to bottom as the spec's «Laboratorio» section says:
  - **HI and LO cards:** `ByteStepButtons` with today's behaviour, clamped at 00 and FF. HI keeps same-colour navigation via `adjacentSameColorCode`.
  - **Bit strip:** from `bitGroups`, each group coloured, labels TIPO/VIB/B/COLOR/DURACIÓN/000. Read-only, with a `contentDescription` that reads the bits.
  - **Known-effect card:** three cases (yours, catalog, unknown) with the spec's copy, strokes from the resolved `EffectView`.
  - **«Campos»:** `CommandFieldsEditor`.
  - **«Se enviará»:** the two `effectWrites` lines in monospace, as hex, plus «· solo página 6».
  - **Status:** `StatusLine` or `ErrorCard` exactly as Lanzar picks them.
  - **«Esta sesión»:** from `labSession(state.book, sessionStart)`. Each row is the code `HI/LO`, then the name if `isNamed`, then the badge «Descrito» (ok colour) or «Por describir» (gilt). Tapping a row opens `DescribirSheet` for that spell. The section is hidden when the list is empty.
- [ ] **Step 2:** Cambiar changes:
  - Delete the HI/LO `ByteStepButtons`, both sliders and `CommandFieldsEditor`.
  - Show «Otro código», the hex field and «Usar código» only when `state.advanced`, followed by the hint «Para elegir HI y LO byte a byte, usa Ajustes › Laboratorio.»
  - Delete now-unused imports and strings (`hi_value`, `lo_value` if no longer used; grep first).
- [ ] **Step 3:** Run the whole suite. Expected: BUILD SUCCESSFUL, all tests pass.
- [ ] **Step 4:** Commit: `feat: Laboratorio screen; Cambiar keeps only the code field`.

### Task 6: App language

**Files:**
- Create: `app/src/main/java/com/wand/lighter/AppLanguage.kt`
- Create: `app/src/main/res/xml/locales_config.xml` (`en`, `es`)
- Modify: `app/src/main/AndroidManifest.xml` (`android:localeConfig="@xml/locales_config"` on `<application>`)
- Modify: `app/src/main/java/com/wand/lighter/MainActivity.kt`
- Test: `app/src/test/java/com/wand/lighter/AppLanguageTest.kt`

**Interfaces:**
- Produces: `enum class AppLanguage(val tag: String) { SYSTEM(""), ES("es"), EN("en"); companion object { fun fromTag(tag: String?): AppLanguage } }`. `fromTag` matches on the language part only: "es-CO" gives ES, "en-US" gives EN, and null, blank or anything else gives SYSTEM.
- Produces: `object AppLanguages`:
  - `fun current(context: Context): AppLanguage`. On API 33+ it reads `LocaleManager.applicationLocales[0]?.toLanguageTag()`. Below 33 it reads prefs `wand`/`appLanguage`.
  - `fun set(activity: Activity, lang: AppLanguage)`. On API 33+ it calls `LocaleManager.applicationLocales = LocaleList.forLanguageTags(lang.tag)`, which recreates the activity itself. Below 33 it writes the pref, then calls `activity.recreate()`.
  - `fun wrap(base: Context): Context`. Below 33, when the pref isn't SYSTEM, it returns `base.createConfigurationContext(config with Locale.forLanguageTag(tag))`. Otherwise it returns `base`.
- Produces: `MainActivity.attachBaseContext(newBase)` calls `super.attachBaseContext(AppLanguages.wrap(newBase))`.

- [ ] **Step 1: Write the failing test**

```kotlin
@Test fun fromTagMatchesLanguageOnly() {
    assertEquals(AppLanguage.ES, AppLanguage.fromTag("es-CO"))
    assertEquals(AppLanguage.EN, AppLanguage.fromTag("en"))
    assertEquals(AppLanguage.SYSTEM, AppLanguage.fromTag(""))
    assertEquals(AppLanguage.SYSTEM, AppLanguage.fromTag(null))
    assertEquals(AppLanguage.SYSTEM, AppLanguage.fromTag("fr"))
}
```

- [ ] **Step 2:** Run `--tests "*AppLanguageTest*"`. Expected: FAIL, unresolved `AppLanguage`.
- [ ] **Step 3:** Implement everything in Interfaces, plus the XML and manifest changes.
- [ ] **Step 4:** Run the whole suite. Expected: BUILD SUCCESSFUL, all tests pass.
- [ ] **Step 5:** Commit: `feat: in-app language choice`.

### Task 7: Ajustes and navigation

**Files:**
- Create: `app/src/main/java/com/wand/lighter/Links.kt`, containing `object Links { const val KOFI = "https://ko-fi.com/miguelluna02"; const val REPO = "https://github.com/MoonCloud02/wand-lighter" }`. LanzarScreen's `KOFI_URL` is replaced by `Links.KOFI`.
- Modify: `app/src/main/java/com/wand/lighter/ui/screens/SettingsScreens.kt` (rewrite `AjustesScreen`; `AvisoScreen` gains the «Modo seguro» section when `canDismiss`)
- Modify: `app/src/main/java/com/wand/lighter/ui/WandApp.kt`
- Modify: strings in both languages

**Interfaces:**
- Consumes: Tasks 2, 4, 5 and 6.
- Produces: `AjustesScreen(state: WandUiState, onBack, onAuto, onKey, onResetKey, onPwd, onAdvanced, onDiagnose, onShowRisk, onOpenLab: () -> Unit, onOpenExport: (ExportKind) -> Unit, onShare: (Boolean) -> Unit, onErase: () -> Unit, onEraseShown: () -> Unit)`.
  - `onShare` is wired to `vm.setShare`, `onErase` to `vm.eraseMyContributions`, `onEraseShown` to `vm.dismissEraseResult`.
  - The language row and sheet call `AppLanguages.current` and `AppLanguages.set` themselves, with `LocalContext.current as Activity`.
- Produces: in `WandApp`, `private enum class SettingsPage { NONE, AJUSTES, LAB, EXPORT_NOTES, EXPORT_LOG }`.
  - It is held by `rememberSaveable`. Today's `settingsOpen` is replaced by `page != NONE`, and `showRisk` becomes `rememberSaveable` too.
  - `labStart` is a `rememberSaveable { mutableLongStateOf(0L) }`, set to `System.currentTimeMillis()` whenever the LAB page is opened.
  - `BackHandler` order: risk, then LAB or EXPORT_* (back to AJUSTES), then AJUSTES (to NONE), then detail.

- [ ] **Step 1:** Rewrite `AjustesScreen` per the spec's «Ajustes» section and `P3Ajustes.dc.html`:
  - Sections are, in order: GENERAL, VARITA (with the advanced rows indented), COMUNIDAD, TUS DATOS and PROYECTO, each with the spec's copy.
  - Contraseña manual expands with today's controls.
  - Diagnóstico arms the diagnostic and shows the armed text in the ok colour.
  - Erase uses a `ModalBottomSheet` confirm. A `SnackbarHost` follows `state.erase` through a `LaunchedEffect(state.erase)`:
    - `Working` shows «Borrando tus aportes…».
    - `Done` and `Failed` show their text. `Failed` has the «Reintentar» action, which calls `onErase`.
    - After the snackbar returns, call `onEraseShown()` once.
  - The erase row is disabled while `Working`.
  - The language sheet is a `ModalBottomSheet` with three radio rows. The Idioma subtitle is the chosen option. With SYSTEM it reads «Según el teléfono · {Locale.getDefault().getDisplayLanguage(itself), capitalised}».
  - Ko-fi and Acerca de open `Links.KOFI` and `Links.REPO` through `LocalUriHandler`, wrapped in `runCatching`. Acerca de reads `BuildConfig.VERSION_NAME`.
- [ ] **Step 2:** In `AvisoScreen`, when `canDismiss`, add the «Modo seguro» title and the four `safe_rule_*` texts after the risk points.
- [ ] **Step 3:** Wire everything in `WandApp` per Interfaces. LAB renders `LaboratorioScreen(sessionStart = labStart, …)`. EXPORT_* renders `ExportarScreen(initialKind = …)`.
- [ ] **Step 4:** Run the whole suite. Expected: BUILD SUCCESSFUL, all tests pass.
- [ ] **Step 5:** Commit: `feat: Ajustes redesign with Laboratorio, Exportar, community and language`.

### Task 8: Emulator check

- [ ] **Step 1:** Install the debug build on `WandLighter_API_35` and walk through every Review Focus line:
  - Rotate on Ajustes, Laboratorio, Exportar and both sheets, and check that back always closes only the top layer.
  - Erase with the network off (`adb shell svc wifi disable; svc data disable`) to see «No se pudo borrar», then Reintentar.
  - Change the language to English and back. Check that «Según el teléfono» follows the system, and that the choice survives `am force-stop`.
  - Open the Lab and use `previewStatus` or a real cast if a wand is present. Otherwise, check the session list against a book that already has casts.
  - Export with an empty log and check the disabled buttons.
- [ ] **Step 2:** Fix anything found, TDD first where it's logic, then commit as `fix: …`.
