# Grimorio · Parte 1 (tema, Lanzar, Cambiar) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** La app pasa a la paleta ciruela del Grimorio y Lanzar + la hoja Cambiar se rehacen como en el lienzo, con favoritos.

**Architecture:** Los tokens cambian en `WandColors`/`WandType`/`WandTheme` (mismos nombres, valores nuevos) para que toda la app cambie de color sin tocar otras pantallas. La lógica de presentación (ficha del efecto, grupos de Cambiar, estados) son funciones puras con tests en `ui/grimorio/`; los composables del Grimorio las consumen. Material 3 estándar para botones, chips, búsqueda, hoja y barra inferior.

**Tech Stack:** Kotlin 2.1, Compose BOM 2025.01.00 (Material 3), JUnit 4, `org.json` en tests. Gradle con `JAVA_HOME=C:/Users/migue/.jdks/jdk-17.0.21.1+2 ./gradlew.bat`.

**Spec:** `docs/superpowers/specs/2026-12-20-grimorio-parte1-lanzar-design.md`

## Global Constraints

- Paleta: fondo `#261C31`, superficie `#34263F`, elevada `#41304D`, marfil `#FBF4E8`, secundario `#CFBFD6`, latón `#E6C584`, sobre latón `#302238`, líneas `#56415F`, error `#FFB6AE`, reconocida `#B8D8BA`.
- Un código sin describir nunca hereda color, patrón ni vibración.
- El ACK solo dice que el chip respondió; nunca que la varita hizo el efecto.
- Textos nuevos en `values/strings.xml` (inglés) y `values-es/strings.xml`; tamaños en `sp`; táctiles ≥ 48 dp; botones ≥ 52 dp.
- Escala de animación del sistema 0 ⇒ sin animaciones (trazos, anillos, halo, sello estáticos).
- `WandUiState.kt`, `WandViewModel.kt`, `SpellBook.kt`, `SpellBookJson.kt`, manifiesto: solo cambios aditivos; avisar a la sesión de comunidad antes de commitearlos. No renombrar `acceptRisk`. `SpellExport` no cambia de formato.
- Las otras pantallas (Ajustes, Aviso, Describir, Próximamente) solo cambian de color.
- Ponytail: sin envoltorios de botones/chips/campos; sin código «para después».

## Review Focus

1. Lanzar → Launched de 2A, luego Miguel elige 21 en Cambiar → la ficha de 21 no muestra sello ni «encendido». (Task 3, `ackOnlyForShownEffect`.)
2. JSON guardado por la versión anterior (sin `favorite`) → se carga con todo en `false`, sin perder el libro. (Task 1, `decodesLegacyJsonWithoutFavorite`.)
3. Favorito y lanzado a la vez → aparece una sola vez en Cambiar, bajo FAVORITOS. (Task 2, `favoriteNotRepeatedInRecents`.)
4. Búsqueda por código en minúsculas («2a») o con espacios → encuentra 2A. (Task 2, `searchMatchesCodeCaseInsensitive`.)
5. Texto del sistema a 1,3 → la ficha y las filas no se cortan. (Task 5, captura.)

---

### Task 1: Favoritos en el libro de hechizos

**Files:**
- Modify: `app/src/main/java/com/wand/lighter/spells/SpellBook.kt`, `spells/SpellBookJson.kt`, `ui/WandViewModel.kt`
- Test: `app/src/test/java/com/wand/lighter/spells/SpellBookTest.kt`

**Interfaces:**
- Produces: `Spell.favorite: Boolean = false` (último parámetro); `SpellBook.toggleFavorite(code: Int, lo: Int): SpellBook`; `WandViewModel.toggleFavorite(code: Int, lo: Int)`.

- [ ] **Step 1: Tests que fallan** en `SpellBookTest`:
  - `toggleFavoriteCreatesEntryForUncastCode`: `SpellBook(emptyMap()).toggleFavorite(0x2A, 0x10).spells[0x2A]!!.favorite == true`, `lastCastMillis == null`, `lo == 0x10`.
  - `toggleFavoriteTwiceClears`: dos llamadas ⇒ `favorite == false`.
  - `recordCastKeepsFavorite` y `describeKeepsFavorite`: favorito ⇒ tras `recordCast(0x2A, 0x10, 5)` / `describe(0x2A, "x", null)` sigue `true`.
  - `jsonRoundTripKeepsFavorite`: `SpellBookJson.decode(SpellBookJson.encode(book), fallback)` conserva `favorite`.
  - `decodesLegacyJsonWithoutFavorite`: `{"spells":[{"code":16,"lo":16,"name":"A","note":null,"lastCastMillis":null}]}` ⇒ un hechizo, `favorite == false` (no el fallback).
- [ ] **Step 2:** Run `./gradlew.bat testDebugUnitTest --tests "com.wand.lighter.spells.SpellBookTest"` → FAIL (no compila: `favorite`/`toggleFavorite`).
- [ ] **Step 3:** Implementar: campo en `Spell`; `recordCast`/`describe` copian `old?.favorite ?: false`; `toggleFavorite` invierte (crea `Spell(code, lo)` si no existe, conservando el `lo` existente si ya está). JSON: `put("favorite", spell.favorite)`; leer con `row.optBoolean("favorite", false)` pero exigir booleano si la clave existe. `WandViewModel.toggleFavorite` = `update { it.copy(book = it.book.toggleFavorite(code, lo)) }` (persiste como las demás acciones).
- [ ] **Step 4:** Run la misma clase de tests → PASS; luego `testDebugUnitTest` completo → PASS.
- [ ] **Step 5:** Avisar a la sesión de comunidad (`Spell.favorite`, `toggleFavorite`, campo JSON `favorite`). Commit `feat: favorite spells`.

### Task 2: Ficha del efecto, recientes y grupos de Cambiar (lógica pura)

**Files:**
- Create: `app/src/main/java/com/wand/lighter/ui/grimorio/EffectView.kt`
- Test: `app/src/test/java/com/wand/lighter/ui/grimorio/EffectViewTest.kt`

**Interfaces:**
- Consumes: `Spell`, `SpellBook` (Task 1).
- Produces:
  - `enum class LedMode { SEQUENCE, PULSE, ASYNC, STEADY, FLICK, IGNITE, OFF, UNKNOWN }`
  - `data class EffectView(val code: Int, val lo: Int, val name: String?, val colorId: String?, val patternId: String?, val vibrates: Boolean?, val note: String?, val favorite: Boolean)` con `val described: Boolean` (= nombre, color o patrón presentes) y `val codeLabel: String` («2A» o «2A/90» si `lo != 0x10`).
  - `fun effectViewOf(book: SpellBook, code: Int, lo: Int): EffectView` (usa el `Spell` de `code` si existe; si no, todo null y `favorite=false`).
  - `fun ledModeOf(view: EffectView): LedMode`: `colorId == "none"` ⇒ OFF; `patternId` steady→STEADY, pulse→PULSE, blink→FLICK, sequence→SEQUENCE, other→ASYNC; sin patrón ⇒ UNKNOWN.
  - `fun swatchArgb(colorId: String?): Long?`: null/none ⇒ null; red `0xFFF09A9A`, orange `0xFFF0A582`, yellow `0xFFF2D36B`, green `0xFFA8D8A0`, cyan `0xFF8FD8E0`, blue `0xFF8FB6F4`, purple `0xFFC9A0F0`, white `0xFFFBF4E8`, multicolor `0xFFE6C584`.
  - `fun recentCasts(book: SpellBook, limit: Int): List<EffectView>` (con `lastCastMillis`, más reciente primero, empate por código).
  - `enum class CambiarGroup { FAVORITES, RECENT, DESCRIBED }`
  - `fun cambiarGroups(book: SpellBook, query: String, searchText: (EffectView) -> String): List<Pair<CambiarGroup, List<EffectView>>>`: FAVORITES (por código), RECENT (lanzados no favoritos, recientes primero, máx. 20), DESCRIBED (con nombre, nunca lanzados, no favoritos, por código); grupos vacíos fuera. Coincide si `query.trim()` vacío, o está contenido (sin mayúsculas) en `searchText(view)` o en `codeLabel`.

- [ ] **Step 1: Tests que fallan:**
  - `undescribedCodeInheritsNothing`: libro con 0x2A descrito amarillo/secuencia; `effectViewOf(book, 0x21, 0x10)` ⇒ `colorId/patternId/vibrates == null`, `described == false`, `ledModeOf == UNKNOWN`.
  - `codeLabelShowsLoOnlyWhenNot10`: «2A» para lo 0x10; «2A/90» para 0x90.
  - `noneColorMeansOffLeds`: colorId "none" ⇒ `OFF`, `swatchArgb("none") == null`.
  - `patternMapsToLedMode`: los cinco patrones ⇒ modos de la tabla.
  - `recentCastsNewestFirstAndLimited`: tres lanzados en 5, 9, 7 ⇒ límite 2 da [9, 7].
  - `favoriteNotRepeatedInRecents`: 0x2A favorito y lanzado ⇒ solo en FAVORITES.
  - `describedGroupHoldsNamedNeverCast`: `SpellBook.seed("n","x")` ⇒ un grupo DESCRIBED con 0x10.
  - `searchMatchesCodeCaseInsensitive`: query «  2a » encuentra 0x2A; query «azul» con `searchText = { "Azul" }` encuentra; query «zzz» ⇒ lista vacía.
- [ ] **Step 2:** Run `--tests "com.wand.lighter.ui.grimorio.EffectViewTest"` → FAIL (no compila).
- [ ] **Step 3:** Implementar en `EffectView.kt`.
- [ ] **Step 4:** Run → PASS.
- [ ] **Step 5:** Commit `feat: effect view model for Grimorio screens`.

### Task 3: Presentación de estados (lógica pura)

**Files:**
- Create: `app/src/main/java/com/wand/lighter/ui/grimorio/CastPresentation.kt`
- Test: `app/src/test/java/com/wand/lighter/ui/grimorio/CastPresentationTest.kt`
- Modify: `app/src/main/res/values/strings.xml`, `values-es/strings.xml`

**Interfaces:**
- Consumes: `CastStatus`, `BlockReason`.
- Produces:
  - `enum class CastKind { READY, READING, ACK, ERROR }`
  - `enum class Recovery { DESCRIBE, SETTINGS, PASSWORD }`
  - `data class CastPresentation(val kind: CastKind, @StringRes val title: Int, @StringRes val body: Int, val recovery: Recovery?, val ackAtMillis: Long?)`
  - `fun castPresentation(status: CastStatus, shownCode: Int): CastPresentation`

| Estado | kind | title (es / en) | body (es / en) | recovery |
|---|---|---|---|---|
| Ready, o Launched de otro código | READY | `cast_ready_title` «Listo · acerca la varita» / «Ready · bring the wand close» | `cast_ready_body` «Apóyala en la parte trasera del teléfono y mantenla quieta un segundo.» / «Rest it on the back of the phone and hold it still for a second.» | — |
| Casting | READING | `cast_reading_title` «Leyendo… no la muevas» / «Reading… don't move it» | `cast_reading_body` «Mantén el contacto hasta que la luz cambie.» / «Keep contact until the light changes.» | — |
| Launched(shownCode) | ACK (`ackAtMillis`) | `cast_ack_title` «La varita respondió» / «The wand responded» | `cast_ack_body` «Mira la luz y siente la vibración: el chip no confirma el efecto.» / «Watch the light and feel for vibration: the chip doesn't confirm the effect.» | — |
| Unconfirmed | ERROR | `cast_noack_title` «Sin respuesta del chip» / «No answer from the chip» | `cast_noack_body` «No sabemos si se ejecutó. Mira la varita antes de repetir.» / «We don't know if it ran. Look at the wand before trying again.» | DESCRIBE (`cast_noack_action` «Sí hizo algo: describirlo» / «It did something: describe it») |
| Moved | ERROR | `cast_lost_title` «Se perdió el contacto» / «Contact was lost» | `cast_lost_body` «Este intento no quedó confirmado. Vuelve a apoyarla y no la muevas.» / «This attempt wasn't confirmed. Rest it again and keep it still.» | — |
| Blocked(AUTH_LIMITED) | ERROR | `cast_locked_title` «Detenido por seguridad» / «Stopped for safety» | `cast_locked_body` «Esta varita limita los intentos de contraseña. La app no intentará autenticarse.» / «This wand limits password attempts. The app won't try to authenticate.» | SETTINGS |
| Blocked(otro) | ERROR | `cast_unknown_title` «Chip no reconocido» / «Chip not recognized» | `cast_unknown_body` «No se intentó escribir. Esta revisión de varita aún no está verificada.» / «Nothing was written. This wand revision isn't verified yet.» | SETTINGS |
| Rejected / InvalidPassword | ERROR | `cast_rejected_title` «Contraseña no aceptada» / «Password not accepted» | `cast_rejected_body` «No se escribió nada. No pruebes contraseñas al azar: algunos chips se bloquean.» / «Nothing was written. Don't try random passwords: some chips lock up.» | PASSWORD |
| DiagnosticDone / DiagnosticPartial | READY | los strings de estado de diagnóstico que ya usa `StatusRow` | ídem | — |

Acciones: SETTINGS `cast_action_settings` «Ver ajustes» / «Open settings»; PASSWORD `cast_action_password` «Revisar contraseña» / «Check password».

- [ ] **Step 1: Tests que fallan:** `ackOnlyForShownEffect` (Launched(0x2A) con shownCode 0x21 ⇒ READY, `ackAtMillis == null`; con 0x2A ⇒ ACK y `ackAtMillis` = el del estado), `authLimitedIsLockedNotUnknown`, `everyBlockReasonIsError` (todos los `BlockReason` ⇒ ERROR con SETTINGS), `unconfirmedOffersDescribe`, `rejectedAndInvalidOfferPassword`, `movedHasNoRecovery`.
- [ ] **Step 2:** Run `--tests "com.wand.lighter.ui.grimorio.CastPresentationTest"` → FAIL.
- [ ] **Step 3:** Implementar + strings.
- [ ] **Step 4:** Run → PASS.
- [ ] **Step 5:** Commit `feat: cast state presentation for Grimorio`.

### Task 4: Tema ciruela y piezas del Grimorio

**Files:**
- Modify: `ui/theme/Color.kt`, `ui/theme/Theme.kt`, `ui/theme/Type.kt`
- Create: `ui/grimorio/GrimorioPieces.kt` (`WandMark`, `LedStrokes`, `ListenRing`, `StatusLine`, `ErrorCard`, `EffectHero`, `EffectRow`, `rememberAnimationsEnabled`)

**Interfaces:**
- Consumes: `EffectView`, `LedMode`, `ledModeOf`, `swatchArgb` (Task 2); `CastPresentation` (Task 3).
- Produces:
  - `WandColors`: valores nuevos — `Fascia #261C31`, `Surface #34263F`, `Gilt #E6C584`, `GiltText #302238`, `Ivory #FBF4E8`, `Ink #302238`, `Muted #CFBFD6`, `Rule #56415F`, `Oxblood` = `Gilt` (deja de haber rojo vino; los botones rellenos pasan a latón); nuevos `Raised #41304D`, `Danger #FFB6AE`, `Ok #B8D8BA`.
  - `NightScheme`: `primary = Gilt`, `onPrimary = GiltText`, `surfaceContainer*` = `Surface`/`Raised`, `outline = Rule`, `error = Danger`, `secondaryContainer = Gilt` al 22 % (pastilla de la barra inferior). Botones en píldora (`Shapes` con `extraLarge` 28 dp y botones por defecto ya redondos).
  - `WandType.display(sizeSp: Int): TextStyle` (Bodoni Medium); los estilos existentes se quedan.
  - `@Composable fun rememberAnimationsEnabled(): Boolean` (lee `Settings.Global.ANIMATOR_DURATION_SCALE`, 0 ⇒ false).
  - `@Composable fun LedStrokes(color: Color, mode: LedMode, size: Dp, animate: Boolean, modifier: Modifier = Modifier)` — 4 trazos de alturas 38/58/79/100 %; tiempos del lienzo (secuencia 2,8 s con desfase 0,18 s, pulsos 1,9 s, continuo 3,6 s, destello 0,4 s solo en el 4.º, encendido 0,7 s con desfase 0,14 s); OFF contorno, UNKNOWN contorno discontinuo.
  - `@Composable fun WandMark()`, `ListenRing(kind: CastKind, animate: Boolean)`, `StatusLine(p: CastPresentation, animate: Boolean)`, `ErrorCard(p: CastPresentation, onRecovery: (Recovery) -> Unit)`.
  - `@Composable fun EffectHero(view: EffectView, kind: CastKind, ackAtMillis: Long?, showCode: Boolean, onToggleFavorite: () -> Unit, animate: Boolean)` — halo radial del color (atenuado en ERROR), punto + «color · patrón» o «Sin describir todavía», insignia `codeLabel` si `showCode`, corazón (`contentDescription` «Guardar en favoritos»/«Quitar de favoritos»), nombre en `display(42)` (o «Código {codeLabel}»), `LedStrokes` (ACK ⇒ IGNITE, ERROR ⇒ OFF, si no `ledModeOf`), sello «Respondió · HH:mm» si ACK, nota y línea de vibración.
  - `@Composable fun EffectRow(view: EffectView, selected: Boolean, onClick: () -> Unit)` — miniatura de trazos, nombre, «color · patrón · vibración», insignia «Elegido».
  - Strings nuevos: `effect_code_name` «Código %s» / «Code %s», `effect_undescribed` «Sin describir todavía» / «Not described yet», `effect_vibrates` «Vibra» / «Vibrates», `effect_no_vibration` «Sin vibración observada» / «No vibration observed», `effect_ack_seal` «Respondió · %s» / «Responded · %s», `favorite_add` «Guardar en favoritos» / «Save to favorites», `favorite_remove` «Quitar de favoritos» / «Remove from favorites», `effect_selected` «Elegido» / «Selected».

- [ ] **Step 1:** Tema (colores, esquema, tipo). Run `testDebugUnitTest assembleDebug` → PASS (los tests no dependen de colores).
- [ ] **Step 2:** Piezas en `GrimorioPieces.kt`. Run `assembleDebug` → BUILD SUCCESSFUL.
- [ ] **Step 3:** Commit `feat: Grimorio theme and pieces`.

### Task 5: Lanzar y Cambiar con las piezas

**Files:**
- Modify: `ui/screens/LanzarScreen.kt`, `ui/screens/SpellDialogs.kt` (`CambiarSheet`), `ui/WandApp.kt`, `MainActivity.kt`, `ui/WandViewModel.kt`, strings.

**Interfaces:**
- Consumes: todo lo anterior; `WandViewModel.toggleFavorite`, `selectCode`, `armSurprise`, `describe`.
- Produces: `LanzarScreen(..., onToggleFavorite: (Int, Int) -> Unit, onOpenSettings: () -> Unit)` (añadido a la firma actual); `WandViewModel.previewStatus(status: CastStatus)` (solo lo llama `MainActivity` en debug).

- [ ] **Step 1: Lanzar** (de arriba abajo): barra (`WandMark` + «Wand Lighter» en `display(22)` + ajustes); `StatusLine` o `ErrorCard` según `castPresentation(state.status, state.selectedCode)` — DESCRIBE abre la `DescribirSheet` actual para el código seleccionado, SETTINGS/PASSWORD abren Ajustes; `EffectHero(effectViewOf(book, selectedCode, selectedLo), …, showCode = state.advanced)`; fila con dos `OutlinedButton` «Cambiar» y «Sorpresa» (`weight(1f)`, ≥ 52 dp); «Repetir» (`repeat_title` «Repetir» / «Repeat») con `FilterChip` horizontales de `recentCasts(book, 4)`, el seleccionado marcado, oculto si está vacío; la sección «Por describir» actual con `EffectRow` *(se conserva hasta la parte 4: es el único acceso a Describir)*; `RegistroCard` en avanzado, como hoy.
- [ ] **Step 2: Cambiar:** `ModalBottomSheet` con título «Elegir efecto» (`choose_effect_title`) y cerrar; `OutlinedTextField` de búsqueda redondo con lupa (`search_effects_hint` «Buscar por nombre o color» / «Search by name or color»); grupos de `cambiarGroups(book, query, searchText = nombre + color + patrón localizados)` con encabezados `group_favorites` «FAVORITOS» / «FAVORITES», `group_recent` «USADOS HACE POCO» / «RECENTLY USED», `group_described` «DESCRITOS» / «DESCRIBED»; `EffectRow` selecciona y cierra; sin coincidencias ⇒ `search_no_match` «Nada coincide con «%s». Busca un color (azul, rojo…) o un patrón (pulsos, continuo).» / «Nothing matches “%s”. Try a color (blue, red…) or a pattern (pulses, steady).»; sin nada ⇒ `cambiar_empty` «Aún no hay efectos guardados. Prueba Sorpresa o lanza uno.» / «No saved effects yet. Try Surprise or cast one.»; en avanzado, debajo, «Otro código» con los controles actuales intactos.
- [ ] **Step 2b: Ko-fi** (pedido por Miguel, maqueta en el lienzo `Main.dc.html`): al final de Lanzar, enlace discreto centrado con icono de taza, `kofi_support` «¿Te gusta Wand Lighter? Apóyalo en Ko-fi» / «Enjoying Wand Lighter? Support it on Ko-fi», color secundario, ≥ 48 dp de alto; abre `https://ko-fi.com/miguelluna02` con `LocalUriHandler`. En `README.md`, sección «Apoyar el proyecto» / «Support» con el mismo enlace. (La fila de Ajustes va en la parte 3.)
- [ ] **Step 3: Barra inferior:** misma `NavigationBar` de tres destinos, sin colores a mano (los da el tema).
- [ ] **Step 4: Estado de prueba:** `WandViewModel.previewStatus(status)` = `update { it.copy(status = status) }`; en `MainActivity.onCreate`, si la app es depurable (`ApplicationInfo.FLAG_DEBUGGABLE`), leer el extra `preview_status` (`ready|casting|launched|unconfirmed|moved|blocked|locked|rejected`) y llamarlo (launched usa el código seleccionado y la hora actual). Avisar a la sesión de comunidad de `toggleFavorite`/`previewStatus`.
- [ ] **Step 5:** Run `testDebugUnitTest assembleDebug` → PASS / BUILD SUCCESSFUL.
- [ ] **Step 6: Capturas** en el emulador (instalar, `am start -n com.wand.lighter/.MainActivity --es preview_status <x>`): Lanzar en ready, casting, launched y moved; Cambiar con un favorito y con búsqueda «zzz»; `settings put system font_scale 1.3` con Lanzar y Cambiar (después volver a 1.0). Revisar que nada se corte y que el sello solo salga en launched.
- [ ] **Step 7:** Commit `feat: Grimorio Lanzar and Cambiar`.
