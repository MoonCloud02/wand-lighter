# Aportes de la comunidad — app Android · Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** La app envía cada descripción guardada al servidor `wand.miguelluna.cloud` (si la persona no lo apagó), muestra su estado y descarga el catálogo publicado para mostrarlo en la lista de efectos.

**Architecture:**
- **Paquete nuevo** `com.wand.lighter.community`: lógica pura y testeable (contrato JSON, ids, cola, emisor, catálogo) sobre una interfaz `KeyValueStore` y una interfaz `CommunityApi`.
- **Lo Android queda fino:** `HttpCommunityApi` (HttpURLConnection), `ShareWorker` (WorkManager) y el cableado en `WandViewModel`.
- **UI:** se integra en la UI Compose actual (no en el rediseño Grimorio): `AvisoScreen`, una hoja única para quien actualiza, `AjustesScreen`, `DescribirSheet` y `CambiarSheet`.

**Tech Stack:** Kotlin 2.1, Compose + Material 3, minSdk 21, `org.json` (ya en el SDK; `testImplementation 'org.json:json:20240303'` en tests), WorkManager 2.9.1, JUnit 4.

**Spec:** `docs/superpowers/specs/2026-12-20-community-contributions-design.md`. Lee «Privacidad», «Qué se envía», «Componentes › 1. App» y «Reglas precisas». Las maquetas aprobadas están en el canvas https://claude.ai/artifact/HvPTgyQD25qttLiExsp5kp (artboards Onboarding paso 4, AvisoComunidad, Ajustes, Describir, Cuaderno, Catálogo); los textos que importan están copiados abajo.

## Global Constraints

- Rama `feat/community-contributions` desde `master` (en `b8115be` o posterior: incluye el decodificador HI:LO, `favorite` y la parte 1 del rediseño), en el worktree `.worktrees/community-contributions`. No tocar los cambios solo de modo de `.gitignore`, `gradlew` y `ic_launcher.xml` del worktree principal.
- Base URL fija: `https://wand.miguelluna.cloud`. Solo HTTPS.
- **Nunca sale del teléfono** el UID, la PWD, el PACK ni nada derivado (tampoco un hash). Solo `installId` y `wandId`, UUID aleatorios.
- Encender la varita no usa la red ni espera por ella. Ninguna llamada de red en el hilo principal.
- Contrato del envío (el servidor es estricto: **no mandar claves extra**). Cuerpo de `POST /v1/observations`: `{"observations":[ <una> ]}`. La app manda **una observación por petición** (recorte aprobado por Miguel: volumen bajo, menos código). Cada observación tiene exactamente estas claves: `id, installId, wandId, hi, lo, color, pattern, vibrates, name, note, observedOn, appVersion, locale` (los nulos van como JSON `null`).
- Límites: `hi`, `lo` 0–255; `name` ≤ 60; `note` ≤ 500; `appVersion` ≤ 20; `locale` ≤ 10; `observedOn` = `yyyy-MM-dd` (fecha local, sin hora).
- Ids válidos: `color ∈ SpellMetadata.colorIds`, `pattern ∈ SpellMetadata.patternIds`, o null.
- Respuestas del servidor: `202 {"accepted":n}`; `400 {"errors":[…]}`; `413` (cuerpo > 64 KiB); `429` sin cuerpo; `GET /v1/catalog` → `200` con `ETag: "v<n>"` o `304` si `If-None-Match` coincide. Cuerpo del catálogo: `{"version":n,"effects":[{"hi","lo","name","description","color","pattern","vibrates","wandCount"}]}`.
- **Borrar aportes:** la app usa `POST /v1/observations/delete` con `{"installId":"…"}` → `204`. (HttpURLConnection de Android lanza `ProtocolException: DELETE does not support writing` con cuerpo en DELETE; el servidor añade este alias, ver «Dependencia del servidor».)
- Preferencias de la persona en `SharedPreferences("wand")`: `community_share` (Boolean, **por defecto `true`**) y `community_notice_seen` (Boolean, por defecto `false`).
- Datos técnicos en `SharedPreferences("community")`, **excluido de las copias de seguridad**: `install_id`, `wand_ids` (JSON `{uidHex: uuid}`), `queue`, `statuses`, `catalog_json`, `catalog_etag`, `catalog_fetched_at`. El catálogo descargado se guarda como texto en `catalog_json` (recorte aprobado: sin archivo aparte). Así el `installId` se regenera al reinstalar y el mapa con UIDs nunca sale en un backup.
- Textos: todo con `stringResource`, en `values/strings.xml` (inglés) y `values-es/strings.xml` (español). Los textos de la UI dicen «efectos», nunca «hechizos», y ningún nombre de franquicia.
- Los textos del catálogo se muestran como texto plano (`Text` normal, nunca HTML ni enlaces).
- Todos los tests JVM: `./gradlew testDebugUnitTest` con JDK 17 (`JAVA_HOME=C:/Users/migue/.jdks/jdk-17.0.21.1+2`).

## Review Focus

1. **Sin conexión o servidor caído al guardar** → el efecto queda «En cola», el trabajo reintenta con espera exponencial y encender la varita sigue igual. Test: `ShareSenderTest.retryLaterKeepsQueueAndAsksForRetry`.
2. **Nombre o nota más largos que el límite** (pegados) → se recortan antes de encolar, así el servidor nunca responde 400 por eso. Test: `ObservationTest.fromSpellTrimsAndClampsText`.
3. **La persona apaga «Compartir» con envíos en cola** → la cola se vacía y nada sale después. Test: `ShareSenderTest.shareOffClearsQueueWithoutSending`.
4. **Catálogo con una entrada mal formada o un color desconocido** → las demás se muestran. Test: `CommunityCatalogJsonTest.badEntryIsSkippedOthersKept`.
5. **Efecto descrito pero nunca lanzado** (el efecto semilla 0x10) → no se envía ni muestra estado. Test: `ObservationTest.neverCastSpellIsNotShared`.

## Dependencia del servidor

Antes del despliegue (tarea 7 del plan del servidor) el servidor añade `POST /v1/observations/delete` con el mismo cuerpo y respuesta que `DELETE /v1/observations`, con un test, y un test de contrato que lee `observation-example.json` (copiado de `app/src/test/resources/community/`). El controlador del plan del servidor lo despacha como parte de esa tarea.

---

### Task 1: Contrato, identificadores y `Spell.lastWandId`

**Files:**
- Create: `app/src/main/java/com/wand/lighter/community/KeyValueStore.kt`, `community/CommunityIds.kt`, `community/Observation.kt`
- Modify: `spells/SpellBook.kt`, `spells/SpellBookJson.kt`, `ui/WandUiState.kt` (`afterCast`)
- Test: `app/src/test/java/com/wand/lighter/community/ObservationTest.kt`, `CommunityIdsTest.kt`, `MemoryKeyValue.kt` (fake); `spells/SpellBookTest.kt`, `ui/WandUiStateTest.kt`; fixture `app/src/test/resources/community/observation-example.json`

**Interfaces:**
- Produces:
  - `interface KeyValueStore { fun getString(key: String): String?; fun putString(key: String, value: String?); fun getLong(key: String): Long?; fun putLong(key: String, value: Long?) }` y `class PrefsKeyValue(prefs: SharedPreferences) : KeyValueStore`.
  - `class CommunityIds(kv: KeyValueStore, newId: () -> String = { UUID.randomUUID().toString() })` con `fun installId(): String` y `fun wandIdFor(uid: ByteArray): String` (crea y guarda la primera vez; clave = `Hex` del UID sin espacios, en mayúsculas).
  - `data class Observation(id: String, installId: String, wandId: String?, hi: Int, lo: Int, color: String?, pattern: String?, vibrates: Boolean?, name: String?, note: String?, observedOn: String, appVersion: String, locale: String)` con `fun toJson(): JSONObject` y `companion fun fromJson(o: JSONObject): Observation`.
  - `fun Observation.Companion.fromSpell(spell: Spell, installId: String, today: String, appVersion: String, locale: String, id: String): Observation?`
  - `Spell.lastWandId: String?` (último parámetro, por defecto null, después de `favorite`; construir siempre con argumentos con nombre. Igual que `favorite`, si el JSON trae un tipo inválido se ignora solo ese campo); `SpellBook.recordCast(code, lo, atMillis, wandId: String? = null)`; `WandUiState.afterCast(outcome, castCode, entries, tagLost = false, wandId: String? = null)`.

- [ ] **Step 1: Write the failing tests**

```kotlin
// ObservationTest
@Test fun toJsonMatchesContractFixture() {
    val o = Observation("0b9c6a52-8f0e-4b8e-9a51-1d7f3c2e4a10", "5f1e2d3c-4b5a-4968-8776-655443322110",
        "a3c1e5f7-0b2d-4c6e-8f10-325476981abc", 137, 144, "green", "steady", true,
        "Verde bosque", "Luz verde fija", "2026-12-20", "2.0-alpha1", "es")
    val fixture = JSONObject(javaClass.getResource("/community/observation-example.json")!!.readText())
    assertEquals(fixture.keySet(), o.toJson().keySet())          // exactamente las 13 claves
    assertTrue(fixture.similar(o.toJson()))
}
@Test fun nullsAreExplicitJsonNull()            // wandId/color/pattern/vibrates/note null → has(key) && isNull(key)
@Test fun fromSpellTrimsAndClampsText()         // name " "+"a"*70 → 60 chars trimmed; note "b"*600 → 500; note "  " → null
@Test fun fromSpellStripsControlCharacters()     // name "Ver\u0000de" → "Verde"; note keeps \n
@Test fun neverCastSpellIsNotShared()           // lastCastMillis == null → fromSpell returns null
@Test fun unnamedSpellIsNotShared()             // name null o en blanco → null
@Test fun fromSpellUsesCodeAndLastLo()          // Spell(code=0x89, lo=0x90, lastWandId="w") → hi=137, lo=144, wandId="w"
@Test fun roundTripsThroughJson()               // fromJson(toJson()) == original
// CommunityIdsTest
@Test fun installIdIsCreatedOnceAndStable()
@Test fun sameUidGetsSameWandIdDifferentUidAnother()
@Test fun storedMapNeverContainsTheWandIdAsKeyOrTheUidAsValue()
// SpellBookTest / WandUiStateTest
@Test fun recordCastStoresWandIdAndKeepsOldOneWhenNull()
@Test fun describeKeepsLastWandId()
@Test fun jsonRoundTripKeepsLastWandIdAndOldJsonDecodesAsNull()
@Test fun afterCastSentPassesWandIdToBook()
```

The fixture file holds the same values as `toJsonMatchesContractFixture`, with keys in the spec's order.

- [ ] **Step 2: Run** `./gradlew testDebugUnitTest --tests "com.wand.lighter.community.*" --tests "*SpellBookTest" --tests "*WandUiStateTest"` → FAIL (types not defined).
- [ ] **Step 3: Implement** the interfaces above. `fromSpell`: first remove control characters (C0 except `\n` and `\t`; the server rejects them), then `name.trim().take(60)`, `note?.trim()?.take(500)?.ifBlank { null }`, `hi = spell.code`, `lo = spell.lo`, color/pattern/vibrates from the spell's `observed*` fields. `toJson` writes `JSONObject.NULL` for nulls.
- [ ] **Step 4: Run** the same command → PASS, then the full `testDebugUnitTest` → PASS.
- [ ] **Step 5: Commit** `feat: observation contract, random ids and lastWandId`

---

### Task 2: Cola y estados de envío (`CommunityStore`)

**Files:**
- Create: `community/CommunityStore.kt`
- Test: `community/CommunityStoreTest.kt`

**Interfaces:**
- Consumes: `KeyValueStore`, `Observation` (Task 1).
- Produces:
  - `enum class ShareStatus { QUEUED, SENT, FAILED }`
  - `class CommunityStore(kv: KeyValueStore)`, every method `@Synchronized`, state persisted in `queue` (JSON array of observations) and `statuses` (JSON `{code: {"id":…,"status":…}}`):
    - `val statuses: StateFlow<Map<Int, ShareStatus>>` (by spell code = `hi`; the status of that code's **last** save)
    - `fun enqueue(o: Observation)` → adds; status of `o.hi` becomes `QUEUED` with `o.id`
    - `fun next(): Observation?` (the oldest; does not remove)
    - `fun markSent(ids: Collection<String>)` / `fun markFailed(ids: Collection<String>)` → remove from queue; update a code's status only if its stored id is among `ids`
    - `fun clearQueue()` → empties the queue and removes the statuses that were `QUEUED`
    - `fun forgetAll()` → empties queue and statuses

- [ ] **Step 1: Write the failing tests**

```kotlin
@Test fun enqueueShowsQueuedForThatCode()
@Test fun nextIsTheOldest()
@Test fun markSentRemovesFromQueueAndShowsSent()
@Test fun olderSaveResultDoesNotOverwriteNewerStatus()     // save A then B for code 0x89; markSent([A]) → still QUEUED
@Test fun markFailedShowsFailedAndDoesNotRequeue()
@Test fun clearQueueDropsPendingAndTheirQueuedStatuses()   // SENT statuses of other codes stay
@Test fun forgetAllEmptiesEverything()
@Test fun stateSurvivesANewStoreOnTheSameKeyValue()        // persistence
@Test fun corruptStoredJsonStartsEmpty()                   // "queue" = "{" → empty, no crash
```

- [ ] **Step 2: Run** `./gradlew testDebugUnitTest --tests "*CommunityStoreTest"` → FAIL.
- [ ] **Step 3: Implement** `CommunityStore`.
- [ ] **Step 4: Run** → PASS.
- [ ] **Step 5: Commit** `feat: persistent share queue with per-effect status`

---

### Task 3: Cliente HTTP y emisor (`ShareSender`)

**Files:**
- Create: `community/CommunityApi.kt` (interface + results), `community/HttpCommunityApi.kt`, `community/ShareSender.kt`
- Test: `community/ShareSenderTest.kt` (with `FakeCommunityApi`), `community/HttpCommunityApiTest.kt` (only the pure request/response mapping)

**Interfaces:**
- Consumes: `CommunityStore`, `Observation`.
- Produces:
  - `sealed interface SubmitResult { data object Accepted; data object Rejected; data object RetryLater }`
  - `sealed interface CatalogFetch { data object NotModified; data class Updated(val body: String, val etag: String?); data object Failed }`
  - `interface CommunityApi { fun submit(o: Observation): SubmitResult; fun forget(installId: String): Boolean; fun fetchCatalog(etag: String?): CatalogFetch }` — all blocking, called off the main thread.
  - `class HttpCommunityApi(baseUrl: String = "https://wand.miguelluna.cloud") : CommunityApi`. Status mapping: submit `202`→Accepted, `400`/`413`→Rejected, `429`/`5xx`/`IOException`→RetryLater, any other→RetryLater; forget `204`→true, else false; catalog `200`→Updated(body, header `ETag`), `304`→NotModified, else/IOException→Failed. Timeouts 10 s connect and read; `Content-Type: application/json; charset=utf-8`; UTF-8 body; no cookies, no other headers. Keep the mapping in `internal fun submitResultFor(code: Int): SubmitResult` (and the same for catalog) so it is unit-testable.
  - `class ShareSender(store: CommunityStore, api: CommunityApi, shareEnabled: () -> Boolean, noticeSeen: () -> Boolean)` with `fun run(): SendRun` where `enum class SendRun { DONE, RETRY }`.

`run()` algorithm:
1. If `!shareEnabled()` → `store.clearQueue()`, return DONE.
2. If `!noticeSeen()` → return DONE (the queue waits).
3. Loop: `o = store.next()`; null → DONE. `submit(o)`:
   - Accepted → `markSent(listOf(o.id))`, continue.
   - Rejected → `markFailed(listOf(o.id))`, continue.
   - RetryLater → return RETRY.

- [ ] **Step 1: Write the failing tests**

```kotlin
@Test fun acceptedMarksSentAndSendsTheNext()     // 3 queued → 3 calls, all SENT
@Test fun retryLaterKeepsQueueAndAsksForRetry()
@Test fun shareOffClearsQueueWithoutSending()          // fake api records zero calls
@Test fun noticeNotSeenSendsNothingAndKeepsQueue()
@Test fun rejectedFailsAloneAndTheRestContinue()  // 3 items, item 2 rejected → 1,3 SENT, 2 FAILED
@Test fun httpStatusMapping()                          // 202,400,413,429,500,503,302 → Accepted,Rejected,Rejected,RetryLater…
@Test fun submitBodyWrapsObservationInArray()          // internal fun submitBody(o): String → {"observations":[o]}
```

- [ ] **Step 2: Run** `./gradlew testDebugUnitTest --tests "*ShareSenderTest" --tests "*HttpCommunityApiTest"` → FAIL.
- [ ] **Step 3: Implement** the three files.
- [ ] **Step 4: Run** → PASS.
- [ ] **Step 5: Commit** `feat: community api client and sender`

---

### Task 4: Catálogo comunitario (parseo y caché)

**Files:**
- Create: `community/CommunityCatalog.kt`
- Test: `community/CommunityCatalogTest.kt`

**Interfaces:**
- Consumes: `KeyValueStore`, `CommunityApi.fetchCatalog`, `CatalogFetch` (Task 3).
- Produces:
  - `data class CommunityEffect(val hi: Int, val lo: Int, val name: String, val description: String?, val color: String?, val pattern: String?, val vibrates: Boolean?, val wandCount: Int)`
  - `data class CommunityCatalog(val version: Int, val effects: List<CommunityEffect>) { fun find(hi: Int, lo: Int): CommunityEffect? }`
  - `object CommunityCatalogJson { fun parse(json: String): CommunityCatalog? }`
  - `class CatalogCache(kv: KeyValueStore)` with `fun load(): CommunityCatalog?`, `fun isDue(nowMillis: Long): Boolean` (true if never fetched or 12 h or more since `catalog_fetched_at`), `fun refresh(api: CommunityApi, nowMillis: Long): CommunityCatalog?` (returns the catalog to show).

Rules (from the spec):
- An entry is skipped when `hi`/`lo` is missing or outside 0–255, `name` is blank or longer than 60, `wandCount` is negative, or the entry is not an object. An unknown `color`/`pattern` id becomes null and the entry stays. A `description` longer than 500 is cut to 500.
- The whole body is rejected (`parse` → null, cache unchanged) only if it is not JSON or has no `effects` array.
- A `version` lower than the cached one still replaces the cache. An empty `effects` list is stored and shown as no badges.
- `refresh` handles the three fetch results:
  - `Updated`: if it parses, store `catalog_json` and the etag; if it does not parse, keep the old cache.
  - `NotModified`: only update `catalog_fetched_at`.
  - `Failed`: leave everything, including `catalog_fetched_at`, so the next app start tries again.

- [ ] **Step 1: Write the failing tests**

```kotlin
@Test fun parsesPublishedEffects()
@Test fun badEntryIsSkippedOthersKept()            // hi=300, name="", wandCount=-1, "x" → skipped; 2 good kept
@Test fun unknownColorBecomesNullEntryKept()
@Test fun notJsonOrNoEffectsArrayIsRejected()
@Test fun lowerVersionStillReplacesCache()
@Test fun emptyCatalogClearsBadges()               // find() returns null for all
@Test fun dueAfter12HoursNotBefore()
@Test fun notModifiedOnlyTouchesFetchTime()
@Test fun failedFetchKeepsCacheAndStaysDue()
@Test fun sendsStoredEtagAsIfNoneMatch()           // fake api sees the stored etag
```

- [ ] **Step 2: Run** `./gradlew testDebugUnitTest --tests "*CommunityCatalogTest"` → FAIL.
- [ ] **Step 3: Implement** using `org.json`.
- [ ] **Step 4: Run** → PASS.
- [ ] **Step 5: Commit** `feat: community catalog parsing and 12 h cache`

---

### Task 5: Cableado Android (manifiesto, WorkManager, ViewModel)

**Files:**
- Modify: `app/build.gradle` (dependency `androidx.work:work-runtime-ktx:2.9.1`; `buildFeatures { buildConfig true }`), `AndroidManifest.xml`, `ui/WandUiState.kt`, `ui/WandViewModel.kt`
- Create: `community/Community.kt` (process singleton), `community/ShareWorker.kt`, `res/xml/backup_rules.xml`, `res/xml/data_extraction_rules.xml`
- Test: `ui/WandUiStateTest.kt` (new pure state helpers only)

**Interfaces:**
- Consumes: everything from Tasks 1–4.
- Produces (used by Task 6):
  - `WandUiState` new fields:
    - `shareEnabled: Boolean = true`
    - `shareNoticeSeen: Boolean = false`
    - `shareStatuses: Map<Int, ShareStatus> = emptyMap()`
    - `communityCatalog: CommunityCatalog? = null`
    - `erase: EraseState = EraseState.Idle`, with `enum class EraseState { Idle, Working, Done, Failed }`
  - `val WandUiState.showCommunityNotice: Boolean get() = riskAccepted && !shareNoticeSeen`
  - `WandViewModel` functions:
    - `acceptRisk(share: Boolean)` replaces `acceptRisk()`. The current `AvisoScreen` calls it with `true`. This is the only UI line this task touches. It sets `riskAccepted`, `shareNoticeSeen = true` and `shareEnabled = share`.
    - `answerCommunityNotice(share: Boolean)`
    - `setShare(enabled: Boolean)`
    - `eraseMyContributions()`
    - `dismissEraseResult()`

Implementation:
- **Manifest:**
  - `<uses-permission android:name="android.permission.INTERNET" />`;
  - on `<application>`, `android:fullBackupContent="@xml/backup_rules"` and `android:dataExtractionRules="@xml/data_extraction_rules"`. Both exclude the shared pref `community.xml`.
- **`Community.get(context)`:** a lazily built singleton holding:
  - `ids` (`CommunityIds` over `PrefsKeyValue(context.getSharedPreferences("community", MODE_PRIVATE))`);
  - `store`;
  - `api = HttpCommunityApi()`;
  - `catalog = CatalogCache(kv)`.

  It also has `fun scheduleSend(context)`, which enqueues unique work `"community-send"` with:
  - `ExistingWorkPolicy.APPEND_OR_REPLACE`;
  - constraint `NetworkType.CONNECTED`;
  - backoff `EXPONENTIAL`, 30 s.

  And `fun cancelSend(context)`.
- **`ShareWorker : CoroutineWorker`:** reads `community_share` and `community_notice_seen` from prefs `"wand"`, runs `ShareSender(...).run()` on `Dispatchers.IO`, and maps `RETRY` → `Result.retry()`, `DONE` → `Result.success()`.
- **`WandViewModel`:**
  - **`loadState`:** reads both community prefs (`community_share` default `true`) and `Community.catalog.load()`. `persist` writes them.
  - **`init`:**
    - collect `store.statuses` into `shareStatuses`;
    - if `catalog.isDue(now)`, call `refresh` on `Dispatchers.IO` and put the result in `communityCatalog`;
    - if `shareEnabled && shareNoticeSeen`, call `scheduleSend` to drain a queue left from before.
  - **`onTag`:** before `afterCast`, `val wandId = community.ids.wandIdFor(uid)`, passed as `afterCast(..., wandId = wandId)`. No other change to the cast path. No network.
  - **`describe(...)`:** after updating the book, if `shareEnabled`, build `Observation.fromSpell(...)` and, when it is not null, `enqueue` it and call `scheduleSend`. `fromSpell` gets:
    - `installId = ids.installId()`;
    - `today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())`. Do not use `java.time`: minSdk 21 has no desugaring;
    - `appVersion = BuildConfig.VERSION_NAME.take(20)`;
    - `locale = Locale.getDefault().language.take(10)`;
    - `id = UUID.randomUUID().toString()`.
  - **`setShare(false)`:** `store.clearQueue()` + `cancelSend`.
  - **`setShare(true)`:** persist only.
  - **`answerCommunityNotice(share)`:** sets `shareNoticeSeen = true` and `shareEnabled = share`; if `share`, `scheduleSend`; else `clearQueue`.
  - **`eraseMyContributions()`:**
    1. Set `erase = Working`.
    2. On IO, call `api.forget(ids.installId())`.
    3. If true: `store.forgetAll()`, `cancelSend`, `erase = Done`. Otherwise `erase = Failed`.
- **Pure helpers in `WandUiState`** (so Task 6 and tests share them):
  - `fun WandUiState.communityBadgeFor(code: Int, lo: Int): Int?` → the `wandCount`, or null;
  - `fun WandUiState.communityOnlyEffects(): List<CommunityEffect>` → published effects whose `(hi, lo)` is not a named spell's `(code, lo)`, sorted by `wandCount` descending, then `hi`, then `lo`.

- [ ] **Step 1: Write the failing tests**

```kotlin
@Test fun showCommunityNoticeOnlyForAcceptedRiskAndUnseenNotice()
@Test fun badgeMatchesOnlyExactHiAndLo()                 // own 0x89/0x90 vs published 0x89/0x91 → null
@Test fun communityOnlyEffectsExcludesOwnNamedAndSortsByWands()
@Test fun noCatalogMeansNoBadgesAndNoCommunityEffects()
```

- [ ] **Step 2: Run** `./gradlew testDebugUnitTest --tests "*WandUiStateTest"` → FAIL.
- [ ] **Step 3: Implement** the wiring above.
- [ ] **Step 4: Run** the full `./gradlew testDebugUnitTest assembleDebug` → PASS, and `grep -rn "uid" app/src/main/java/com/wand/lighter/community/` shows it is only used inside `CommunityIds`.
- [ ] **Step 5: Commit** `feat: wire community sharing, worker and catalog refresh`

---

### Task 6: UI (Compose) y textos

> **Owner: the redesign session («Grimorio» in Compose), its step (6).** Miguel asked that session to rebuild the app UI. It applies this task to the redesigned screens, not the old ones. The strings and behaviour below are its spec. This plan's executor skips Task 6. Exception: the one-line call `acceptRisk(true)` from today's `AvisoScreen`, done in Task 5.

**Files:**
- Modify: `ui/screens/SettingsScreens.kt` (`AvisoScreen`, `AjustesScreen`), `ui/screens/SpellDialogs.kt` (`DescribirSheet`, `CambiarSheet`), `ui/WandApp.kt`, `res/values/strings.xml`, `res/values-es/strings.xml`
- Create: `ui/screens/CommunitySheets.kt` (`AvisoComunidadSheet`, `CommunityBadge`)

**Interfaces:**
- Consumes: state fields and VM functions from Task 5.
- `AvisoScreen(onAccept: (share: Boolean) -> Unit, canDismiss: Boolean)`.
- `AjustesScreen` gets three new parameters: `onShare: (Boolean) -> Unit`, `onErase: () -> Unit` and `onEraseResultSeen: () -> Unit`.

What each screen gets:
- **`AvisoScreen`** (new installs): under the risk text, a block titled `community_title`. It holds:
  - `community_sends`, `community_never` and `community_review`;
  - a `Switch` row `share_label` that starts on.

  The existing start button calls `onAccept(switchValue)`. The risk checkbox is unchanged; the community block is not a required checkbox (spec).
  *Ruling:* the mockup's two buttons become one switch, because this screen already has a single start button.
- **`AvisoComunidadSheet`** (people who update): shown from `WandApp` when `state.showCommunityNotice`. Content:
  - kicker `notice_new`, title `community_title`, body `notice_body`, `notice_body_never`;
  - primary button `notice_share` → `answerCommunityNotice(true)`;
  - text button `notice_decline` → `answerCommunityNotice(false)`;
  - footer `notice_where`.

  Swiping it away does not answer: it shows again on the next start, and nothing is sent meanwhile.
- **`AjustesScreen`:** a section `community_section` with:
  - a `Switch` `share_label`, whose hint is `share_hint_on` or `share_hint_off`;
  - a button `erase_button`, which opens an `AlertDialog` (`erase_title`, `erase_body`, confirm `erase_confirm`, cancel = the existing cancel string).

  While `erase == Working` the button shows a progress indicator and is disabled. `Done` and `Failed` show the line `erase_done` / `erase_failed` under the button until `onEraseResultSeen`.
- **`DescribirSheet`:** under Save, a line with a small icon and `describe_shared` (if `shareEnabled`) or `describe_local`. Input caps: `name` keeps at most 60 characters and `note` at most 500 (`onValueChange = { v = it.take(60) }`).
  *Ruling:* the mockup's post-save status card is left out, because the status shows in the list.
- **`CambiarSheet`:**
  - Under each named spell, the status text from `shareStatuses[spell.code]`: `status_queued` / `status_sent` / `status_failed` (colour: muted / `WandColors.Gilt` / error). No text when there is no status.
  - Next to a named spell's name, `CommunityBadge(count)` if `communityBadgeFor(code, lo)` is not null.
  - After the named list, if `communityOnlyEffects()` is not empty, a header `community_group` and one row per effect:
    - the name;
    - the description in plain text, `maxLines = 2`;
    - the badge.

    Tap → `onSelect(hi, lo)`. Rows have a minimum height of 52 dp, like the existing ones.
- **`CommunityBadge`:** an outlined pill in `WandColors.Gilt` with a people icon and `pluralStringResource(R.plurals.community_badge, n, n)`.

Strings (key → es / en). Keep the Spanish text exactly as written here:

| key | es | en |
|---|---|---|
| community_title | Construyamos el catálogo juntos. | Let's build the catalog together. |
| community_sends | Se envía: el código, lo que marcaste y el nombre o la nota que escribas. | Sent: the code, what you marked, and the name or note you write. |
| community_never | Nunca: tu nombre, una cuenta, tu ubicación ni los datos del chip de tu varita. | Never: your name, an account, your location or your wand's chip data. |
| community_review | Lo revisamos antes de publicarlo. Los toques que no describes no salen del teléfono. | We review it before publishing. Taps you don't describe never leave the phone. |
| share_label | Compartir lo que describo | Share what I describe |
| share_hint_on | Anónimo y solo cuando describes un efecto. Lo revisamos antes de publicarlo en el catálogo. | Anonymous, and only when you describe an effect. We review it before it goes into the catalog. |
| share_hint_off | Apagado: tus descripciones se quedan en este teléfono. | Off: your descriptions stay on this phone. |
| notice_new | NOVEDAD | NEW |
| notice_body | Desde esta versión, lo que describes llega al catálogo de la comunidad: el código, lo que marcas y el nombre o la nota que escribas. | From this version on, what you describe goes to the community catalog: the code, what you mark, and the name or note you write. |
| notice_body_never | Nunca se envía tu nombre, una cuenta, tu ubicación ni los datos del chip. Lo revisamos antes de publicarlo. Lo que ya tenías en tu cuaderno no se envía; solo lo que describas desde ahora. | Your name, an account, your location and chip data are never sent. We review it before publishing. What was already in your notebook is not sent; only what you describe from now on. |
| notice_share | Entendido, compartir | Got it, share |
| notice_decline | No compartir | Don't share |
| notice_where | Puedes cambiarlo en Ajustes › Comunidad. | You can change this in Settings › Community. |
| community_section | Comunidad | Community |
| erase_button | Borrar mis aportes enviados | Delete my sent contributions |
| erase_title | ¿Borrar tus aportes? | Delete your contributions? |
| erase_body | Se borra del servidor todo lo que enviaste desde este teléfono y aún no se publicó. De los efectos ya publicados solo quitamos tu nombre propuesto y tu nota; el conteo de varitas se mantiene. Tu cuaderno no cambia. | Everything you sent from this phone that isn't published yet is deleted from the server. From published effects we only remove your proposed name and note; the wand count stays. Your notebook doesn't change. |
| erase_confirm | Borrar mis aportes | Delete my contributions |
| erase_done | Aportes borrados del servidor | Contributions deleted from the server |
| erase_failed | No se pudo borrar. Revisa la conexión e inténtalo de nuevo. | Couldn't delete. Check your connection and try again. |
| describe_shared | Se compartirá con la comunidad, sin tu nombre | Will be shared with the community, without your name |
| describe_local | Se guarda solo en este teléfono | Saved only on this phone |
| status_queued | En cola | Queued |
| status_sent | Enviado | Sent |
| status_failed | No se pudo enviar | Couldn't send |
| community_group | Comunidad | Community |
| plurals community_badge | one: Comunidad · %d varita · other: Comunidad · %d varitas | one: Community · %d wand · other: Community · %d wands |

- [ ] **Step 1:** Add the strings (both files) and build: `./gradlew assembleDebug` → PASS.
- [ ] **Step 2:** Implement the screens above; `./gradlew testDebugUnitTest assembleDebug` → PASS.
- [ ] **Step 3: Visual check** (controller, not the implementer): install the debug APK on Miguel's phone or an emulator, and capture each screen against the approved mockups:
  - Aviso with the community block;
  - the update sheet (set `community_notice_seen=false` via `adb shell run-as`);
  - Ajustes › Comunidad, on and off, plus the erase dialog;
  - Describir, both lines;
  - CambiarSheet with statuses and badges.
- [ ] **Step 4: Commit** `feat: community notice, settings, share line and catalog badges`

---

### Task 7: PRODUCT.md y README

**Files:** Modify `PRODUCT.md` (principle 5, plus any line that says the community map "aún no existe"), `README.md` (privacy section).

- [ ] **Step 1:** In `PRODUCT.md`, keep principle 5's protocol-log text and put this sentence first, word for word: «Las descripciones de efectos se comparten con el catálogo comunitario, de forma anónima, salvo que la persona lo desactive en Ajustes. Los registros del protocolo siguen sin salir del teléfono sin una acción explícita.» Update any «aún no existe» line about the community catalog to say it is served from `wand.miguelluna.cloud` and reviewed by Miguel before publishing.
- [ ] **Step 2:** In `README.md`, add to the privacy section, in a few lines:
  - what is sent;
  - what is never sent;
  - that the server sits behind Cloudflare, which, as the network provider, sees the connection's IP; the server neither stores nor logs it;
  - the Settings switch;
  - «Borrar mis aportes enviados».
- [ ] **Step 3:** `grep -n "hechizo" PRODUCT.md README.md` → no new matches in the lines you wrote.
- [ ] **Step 4: Commit** `docs: community sharing in product principles and README`
