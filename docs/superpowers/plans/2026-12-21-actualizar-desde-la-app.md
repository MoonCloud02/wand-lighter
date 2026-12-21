# In-app updater Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** The app checks once a day for a newer release, shows it in Lanzar and Ajustes, and on a tap downloads, verifies and hands the APK to Android's installer.

**Architecture:** There is a new package `com.wand.lighter.update`:
- a parser and cache for `/v1/app/latest`, modelled on `CatalogCache`;
- a blocking verified download;
- an Android-only signer check and installer intent.

`HttpCommunityApi` gains one GET. `WandViewModel` owns the state, and the UI follows the P7 artboards.

**Tech Stack:** Kotlin 2.5, Compose M3, minSdk 21, JUnit 4 + org.json in tests, androidx.core FileProvider (already transitive).

**Spec:** `docs/superpowers/specs/2026-12-21-actualizar-desde-la-app-design.md`

## Global Constraints

- **Endpoint:** `GET https://wand.miguelluna.cloud/v1/app/latest`, returning 200 with a body and `ETag`, 304 when `If-None-Match` matches, 204 when there is no release. Send `User-Agent: WandLighter`, with no body and no ids.
- **Validation:** all of these, otherwise the release counts as none.
  - `versionCode > 0`.
  - `versionName` is 1–20 chars with no control chars.
  - `apkUrl` starts with `https://github.com/MoonCloud02/wand-lighter/releases/download/` and ends with `.apk`.
  - `sha256` is `^[0-9a-f]{64}$`.
  - `1 <= size <= 209715200`.
  - `notesUrl` starts with `https://github.com/MoonCloud02/wand-lighter/releases/`.
- **When to offer:** only if `versionCode > BuildConfig.VERSION_CODE`. Check at most every 24 h, in `WandViewModel.init` like the catalog. A clock set back counts as due.
- **Nothing is downloaded or installed without a tap.** The installer opens only after the URL prefix, the size (Content-Length and the final byte count), the SHA-256, the package name, the `versionCode` and the signing certificates all match.
- **Spanish copy is verbatim from the canvas** (`P7Lanzar` and `P7Ajustes`). English is the implementer's translation in the app's tone.
- **Accessibility:** touch targets ≥ 48 dp. Progress goes through a live region.
- **Commits:** `git -c core.filemode=false commit`, with no Co-Authored-By and no push.

## Review Focus

1. **Debug build vs official APK:** a debug build that downloads the official APK must end in «firma distinta» and must never open the installer.
2. **Leaving and coming back:** rotating or going to background mid-download must leave no stuck state. Going back to Ajustes shows progress or «disponible».
3. **Permission denied on API 26+:** coming back from Settings without granting it starts nothing, and shows no error.
4. **304 after an upgrade:** once the installed `versionCode` reaches the offered one, the notice and the card disappear.
5. **Bad bodies:** a 200 with a malformed or hostile body, such as another host or http, means no offer and no crash.

---

### Task 1: Release model, parser, daily check

**Files:**
- Create: `app/src/main/java/com/wand/lighter/update/AppRelease.kt`
- Create: `app/src/main/java/com/wand/lighter/update/UpdateCheck.kt`
- Modify: `app/src/main/java/com/wand/lighter/community/CommunityApi.kt`
- Modify: `app/src/main/java/com/wand/lighter/community/HttpCommunityApi.kt`
- Test: `app/src/test/java/com/wand/lighter/update/AppReleaseTest.kt` and `UpdateCheckTest.kt`

**Interfaces:**
- Produces:
  - `data class AppRelease(val versionCode: Int, val versionName: String, val apkUrl: String, val sha256: String, val size: Long, val notesUrl: String)`
  - `object AppReleaseJson { fun parse(json: String): AppRelease? }`
  - `sealed interface LatestFetch { data class Updated(val body: String, val etag: String?); data object NotModified; data object None; data object Failed }`
  - `CommunityApi.fetchLatest(etag: String?): LatestFetch`
  - `class UpdateCheck(kv: KeyValueStore)` with:
    - `isDue(nowMillis: Long): Boolean` (24 h)
    - `refresh(api: CommunityApi, nowMillis: Long): AppRelease?`
    - `load(): AppRelease?`
    - `offer(installedCode: Int): AppRelease?`
    - `checkedOk(): Boolean`
    - `hiddenCode(): Int?`
    - `hide(code: Int)`
  - `internal fun latestResultFor(code: Int, body: String, etag: String?): LatestFetch`. 200 maps to Updated, 304 to NotModified, 204 to None, anything else to Failed.

- [ ] **Step 1: Write failing tests.**
  - `parsesServerFixture`: the spec's fixture JSON, verbatim, parses to `AppRelease(5, "2.0-alpha2", …, 12345678, …)`.
  - `rejects…` tests, one per rule, each with a single field broken: `http://` URL, other host, no `.apk`, uppercase sha, 63-char sha, size 0, size 209715201, versionCode 0, 21-char name, name with `\n`, notesUrl on another repo. Also malformed JSON. Each must return null.
  - `UpdateCheckTest`, using `MemoryKeyValue` and a fake `CommunityApi`:
    - `dueAfter24h`, and `dueWhenClockSetBack`.
    - Updated is stored.
    - `noneClearsStored`: a 204 after a stored release makes `load()` null.
    - `notModifiedKeepsStoredAndTouchesTime`.
    - `failedKeepsStored`.
    - `offerOnlyWhenNewer`: installed 5 with offered 5 gives null; installed 4 with offered 5 gives the release.
    - `hideRemembersCode`.
    - `checkedOkFalseUntilFirstSuccess`.
  - In `HttpCommunityApiTest`, `latestResultFor` maps 200, 304, 204 and 500.
- [ ] **Step 2: Run red.** Run `./gradlew.bat testDebugUnitTest`. Expected: compile failure on the missing classes.
- [ ] **Step 3: Implement.**
  - `fetchLatest` reuses `open()`, a GET with `If-None-Match`, the same way `fetchCatalog` does.
  - Store keys `update_json`, `update_etag`, `update_fetched_at`, `update_hidden_code`, all in the existing `community` prefs.
  - Fakes of `CommunityApi` in other tests gain `fetchLatest`.
- [ ] **Step 4: Run green.** Run the build command. Expected: BUILD SUCCESSFUL, 0 failures.
- [ ] **Step 5: Commit** with `feat: daily check for a newer app release`.

### Task 2: Verified download, signer check, installer intent

**Files:**
- Create: `app/src/main/java/com/wand/lighter/update/UpdateDownload.kt`
- Create: `app/src/main/java/com/wand/lighter/update/UpdateInstall.kt`
- Create: `app/src/main/res/xml/update_paths.xml`
- Modify: `app/src/main/AndroidManifest.xml`
- Test: `app/src/test/java/com/wand/lighter/update/UpdateDownloadTest.kt`

**Interfaces:**
- Consumes: `AppRelease` (Task 1).
- Produces:
  - `sealed interface DownloadResult { data class Ok(val file: File); data object NetError; data object Mismatch }`
  - `internal fun copyVerified(input: InputStream, out: OutputStream, expectedSize: Long, expectedSha256: String, onProgress: (Int) -> Unit, isCancelled: () -> Boolean): Boolean`. It returns true only when the byte count equals `expectedSize` and the hex SHA-256 matches. It stops early once the count exceeds `expectedSize` or `isCancelled()` is true. Progress is 0–100.
  - `fun downloadRelease(release: AppRelease, dir: File, onProgress: (Int) -> Unit, isCancelled: () -> Boolean): DownloadResult`. It is blocking.
    - Before connecting, it rechecks the prefix.
    - A Content-Length that differs from `size` gives Mismatch.
    - An IOException gives NetError.
    - It deletes every other file in `dir`, and deletes the partial file on any non-Ok result.
  - `fun signedLikeMe(context: Context, apk: File, expectedCode: Int): Boolean`. It checks the package name, the version code and an equal certificate set. It uses `GET_SIGNING_CERTIFICATES` on API 28+ and `GET_SIGNATURES` below.
  - `fun canInstall(context: Context): Boolean`. Below API 26 it is always true.
  - `fun unknownSourcesIntent(context: Context): Intent`
  - `fun installIntent(context: Context, apk: File): Intent`. Below API 24 it uses `file://`; from API 24 it uses a FileProvider with authority `${applicationId}.updates` and `FLAG_GRANT_READ_URI_PERMISSION`.
- [ ] **Step 1: Write failing tests for `copyVerified`.**
  - `exactBytesAndShaPass`.
  - `wrongShaFails`.
  - `shortStreamFails`.
  - `longStreamStopsAtSizePlusOneAndFails`, using a stream that counts reads.
  - `cancelStopsAndFails`.
  - `progressEndsAt100`.
- [ ] **Step 2: Run red.**
- [ ] **Step 3: Implement.**
  - Manifest:
    - `<uses-permission android:name="android.permission.REQUEST_INSTALL_PACKAGES"/>`.
    - The `<provider android:name="androidx.core.content.FileProvider" android:authorities="${applicationId}.updates" android:exported="false" android:grantUriPermissions="true">`, with meta-data that points at `@xml/update_paths`.
    - `update_paths.xml` declares `<cache-path name="updates" path="updates/"/>`.
  - If `androidx.core` is not on the compile classpath, add `implementation 'androidx.core:core-ktx:1.15.0'`. Check first; do not add it otherwise.
- [ ] **Step 4: Run green.** Run the build command.
- [ ] **Step 5: Commit** with `feat: verified update download and installer handoff`.

### Task 3: State and ViewModel

**Files:**
- Modify: `app/src/main/java/com/wand/lighter/ui/WandUiState.kt`
- Modify: `app/src/main/java/com/wand/lighter/ui/WandViewModel.kt`
- Modify: `app/src/main/java/com/wand/lighter/community/Community.kt` (add `val update = UpdateCheck(kv)`)
- Test: `app/src/test/java/com/wand/lighter/ui/WandUiStateTest.kt`

**Interfaces:**
- Consumes: Tasks 1–2.
- Produces:
  - `sealed interface UpdatePhase { Idle; data class Downloading(val pct: Int); Verifying; data class Ready(val file: File); NetError; Mismatch }`
  - `data class UpdateUi(val offer: AppRelease? = null, val phase: UpdatePhase = UpdatePhase.Idle, val noticeHidden: Boolean = false, val checkedOk: Boolean = false)`
  - `WandUiState.update: UpdateUi`
  - `val WandUiState.showUpdateNotice: Boolean`, which is `update.offer != null && !update.noticeHidden`.
  - ViewModel functions: `startUpdate()`, `cancelUpdate()`, `hideUpdateNotice()`, and `consumeReady(): File?`. The UI calls `consumeReady()` to get the file for `installIntent`.
  - `startUpdate()` runs the download and then `signedLikeMe` on `Dispatchers.IO`, in a Job kept by the ViewModel. Cancel uses that Job.
  - `noticeHidden` is true when `hiddenCode() == offer.versionCode`.
- [ ] **Step 1: Write failing tests** for `showUpdateNotice`: true with an offer and not hidden; false when hidden; false with no offer.
- [ ] **Step 2: Run red.**
- [ ] **Step 3: Implement.** In init, mirror the catalog block: `if (community.update.isDue(now)) launch { refresh }`. After that, and at startup, set `offer = community.update.offer(BuildConfig.VERSION_CODE)`.
- [ ] **Step 4: Run green.**
- [ ] **Step 5: Commit** with `feat: update state in the view model`.

### Task 4: UI — Lanzar notice, Ajustes card, permission sheet

**Files:**
- Modify: `app/src/main/java/com/wand/lighter/ui/screens/LanzarScreen.kt`
- Modify: `app/src/main/java/com/wand/lighter/ui/screens/SettingsScreens.kt`
- Modify: `app/src/main/java/com/wand/lighter/ui/WandApp.kt`
- Modify: strings, in both languages.

**Interfaces:**
- Consumes: Task 3.
- Copy: the Spanish is verbatim from the P7 artboards. Fill its version and size parameters from the release; size is `size` in MB, rounded.
  - **Lanzar notice:** «Versión nueva disponible», «%1$s · Actualizar en Ajustes», and the × with the label «Ocultar hasta la próxima versión».
  - **Ajustes card:**
    - «Versión nueva · %1$s»
    - «Tienes la %1$s · %2$d MB desde GitHub»
    - buttons «Actualizar» and «Qué cambia» (opens `notesUrl`)
    - «Descargando… %1$d %», «Comprobando que es la versión oficial…», «Cancelar»
    - «Descargada y comprobada. Android te pedirá confirmar la instalación.» with the button «Instalar»
    - «No se pudo descargar. Revisa la conexión y vuelve a intentarlo.» with «Reintentar»
    - «El archivo no coincide con la versión publicada, así que no se instaló. Tu app sigue igual.» with «Ver la versión en GitHub» (opens `notesUrl`)
  - **Permission sheet:**
    - «Permite instalar la actualización»
    - «Android pide este permiso una sola vez para que Wand Lighter pueda instalar sus propias versiones.»
    - «En la pantalla que se abre, activa «Permitir de esta fuente» y vuelve aquí. La descarga sigue sola.»
    - buttons «Abrir ajustes de Android» and «Ahora no»
  - **Acerca de:** «Versión %1$s · hay una nueva» and «Versión %1$s · al día». With neither, keep `about_hint`.
- [ ] **Step 1: Lanzar.** Add the notice as the first item, in the same row style as the notebook link row. It opens Ajustes (`page = SettingsPage.AJUSTES`). The × calls `hideUpdateNotice()`.
- [ ] **Step 2: Ajustes.**
  - Put the card above GENERAL when `offer != null`, and give it a progress bar with a live region.
  - Tapping Actualizar runs `canInstall(context)`. If true, call `vm.startUpdate()`. If false, open the sheet.
  - «Abrir ajustes de Android» launches `unknownSourcesIntent` and sets a saveable `awaitingPermission`.
  - On `ON_RESUME`, if `awaitingPermission && canInstall`, clear it and call `startUpdate()`. If the permission is still missing, just clear the flag.
  - «Instalar» calls `consumeReady()`, then `startActivity(installIntent(...))` inside `runCatching`.
- [ ] **Step 3: Run the build command.** Expected: BUILD SUCCESSFUL, 0 failures.
- [ ] **Step 4: Emulator check on API 32 and 35.**
  - Without a release, the server returns 204: no notice and no card, and «Acerca de» shows «al día».
  - To see the states, point a debug build at a local fake. Run a tiny HTTP server on the host machine that serves a JSON whose `apkUrl` is the real prefix, then reach it through `adb reverse`, or temporarily change `HttpCommunityApi`'s base URL. Do not commit that change.
    - The card appears.
    - The permission sheet appears, and coming back denied does nothing.
    - The download fails with «sin conexión» because the GitHub URL does not exist.
  - Screenshots `pu-*.png`.
- [ ] **Step 5: Commit** with `feat: update notice in Lanzar and update card in Ajustes`.

### Task 5: Privacy text

**Files:** `PRIVACY.md`, `PRIVACY.es.md`

- [ ] **Step 1:** Add one paragraph to «Adónde va» / "Where it goes". Spanish: «Una vez al día la app pregunta al mismo servidor si hay una versión nueva; esa consulta no lleva datos tuyos. Solo si tocas Actualizar se descarga el archivo desde GitHub, que ve tu IP, igual que si lo bajaras a mano.» English carries the same meaning.
- [ ] **Step 2: Commit** with `docs: privacy mentions the update check`.
