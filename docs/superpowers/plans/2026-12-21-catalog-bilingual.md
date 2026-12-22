# Bilingual Catalog Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Catalog effects carry an optional English name and description, `/admin` edits both, and the app shows the catalog in its own language.

**Architecture:** Additive fields end to end: DB columns `name_en`/`description_en` → JSON `nameEn`/`descriptionEn` → `CommunityEffect.nameEn`/`descriptionEn`. The app localizes the catalog once in `WandApp` (by the resolved UI locale) so no screen changes.

**Tech Stack:** Server: Ktor 3, kotlinx.serialization, Flyway, Postgres, kotlinx.html (repo `../wand-server`, JDK 17 as `JAVA_HOME`). App: Kotlin, Compose, org.json (repo `android-app`).

**Spec:** `docs/superpowers/specs/2026-12-21-catalog-bilingual-design.md`

## Global Constraints

- `name` / `description` keep meaning Spanish everywhere; the installed 2.0-alpha1 must keep parsing `/v1/catalog`.
- Spanish `name` stays required; `nameEn` and `descriptionEn` are optional.
- Limits: name and nameEn ≤ 60 characters; description and descriptionEn ≤ 500.
- A blank English field is stored and sent as null.
- Text Miguel or users typed (notebook names, notes, observation names) is never translated.
- Commits as Miguel Luna <198395586+MoonCloud02@users.noreply.github.com>, no Co-Authored-By trailers.

## Review Focus

1. Re-publishing an already-published effect from «Publicados sin inglés», with no observations left, must open the page and keep description, color, pattern and vibrates as stored.
2. A server effect whose `nameEn` is too long or not a string: the app keeps the effect, drops only the bad English field.
3. The app language is neither Spanish nor English (phone in French, app following the phone): the app shows English.
4. An effect with Spanish only shows Spanish in an English app, and vice versa: never an empty name.
5. Old clients: `/v1/catalog` still has `name`, `description`, `color`, `pattern`, `vibrates`, `wandCount` with the same meaning.

---

### Task 1: Server store and API carry English fields

**Files (in `../wand-server`):**
- Create: `src/main/resources/db/migration/V2__catalog_english.sql`
- Modify: `src/main/kotlin/wand/server/store/CatalogStore.kt`
- Modify: `src/main/kotlin/wand/server/admin/AdminRoutes.kt` (only the `PublishInput(...)` call, passing `null, null` for now)
- Test: `src/test/kotlin/wand/server/api/CatalogApiTest.kt`

**Interfaces:**
- Produces: `PublishedEffect(hi, lo, name, description, color, pattern, vibrates, wandCount, nameEn: String? = null, descriptionEn: String? = null)` (new fields last, so JSON order stays and existing callers compile); `PublishInput(..., nameEn: String? = null, descriptionEn: String? = null)`; `CatalogStore.effect(hi: Int, lo: Int): PublishedEffect?`; `CatalogStore.missingEnglish(): List<PublishedEffect>` (published effects with `name_en IS NULL`, ordered by hi, lo).

- [ ] **Step 1: Failing tests in `CatalogApiTest`**
  - `catalogCarriesEnglish`: publish (hi 0x10, lo 0x10, name «Ascenso amarillo», nameEn «Yellow rise», descriptionEn «Rises.») then GET `/v1/catalog`; the effect JSON has `"nameEn":"Yellow rise"`, `"descriptionEn":"Rises."` and still `"name":"Ascenso amarillo"`.
  - `englishIsOptional`: publish without English; JSON has `"nameEn":null` and `"descriptionEn":null`; `store.missingEnglish()` returns that effect; after re-publishing with nameEn it returns empty.
  - `englishOverLimitIsRejected`: `publish` with a 61-char nameEn or 501-char descriptionEn throws `IllegalArgumentException`.
  - `blankEnglishIsNull`: publish with nameEn `"  "` → `store.effect(hi, lo)!!.nameEn == null`.
- [ ] **Step 2: Run** `JAVA_HOME=C:/Users/migue/.jdks/jdk-17.0.21.1+2 ./gradlew test --tests 'wand.server.api.CatalogApiTest'` → FAIL (unresolved fields).
- [ ] **Step 3: Implement.** `V2__catalog_english.sql`: `ALTER TABLE catalog_effect ADD COLUMN name_en text NULL, ADD COLUMN description_en text NULL;`. In `publish`: normalize blank English to null, `require` the limits, write both columns in the INSERT and the `ON CONFLICT` update. `catalog()`, `effect()` and `missingEnglish()` read them.
- [ ] **Step 4: Run** the full server suite → all pass.
- [ ] **Step 5: Commit** `feat: catalog effects carry an optional English name and description`

### Task 2: `/admin` edits English and lists effects missing it

**Files (in `../wand-server`):**
- Modify: `src/main/kotlin/wand/server/admin/AdminPages.kt`, `src/main/kotlin/wand/server/admin/AdminRoutes.kt`
- Test: `src/test/kotlin/wand/server/admin/AdminTest.kt`

**Interfaces:**
- Consumes: Task 1's `PublishInput.nameEn/descriptionEn`, `CatalogStore.effect`, `CatalogStore.missingEnglish`.
- Produces: `PublishForm(..., nameEn: String = "", descriptionEn: String = "")`; `listPage(codes, version, flash, missingEnglish: List<PublishedEffect>)`.

- [ ] **Step 1: Failing tests in `AdminTest`** (logged-in client, same helpers the file already uses)
  - `publishSavesEnglish`: POST publish with `nameEn=Yellow rise`, `descriptionEn=Rises.` → `store.effect(hi, lo)` has both.
  - `englishTooLongShowsError`: `nameEn` of 61 chars → 400 and the page contains «El nombre en inglés admite hasta 60 caracteres.»; `descriptionEn` of 501 → «La descripción en inglés admite hasta 500 caracteres.»
  - `listShowsPublishedWithoutEnglish`: after publishing without English, GET `/admin` contains «Publicados sin inglés» and a link `/admin/effect/{hi}/{lo}`; after adding English the heading is gone.
  - `publishedEffectOpensWithoutObservations`: publish an effect straight through `CatalogStore.publish` (no observations exist for that code), GET `/admin/effect/{hi}/{lo}` → 200, and the form fields hold the stored name, description, color, pattern and vibrates.
- [ ] **Step 2: Run** `./gradlew test --tests 'wand.server.admin.AdminTest'` → FAIL.
- [ ] **Step 3: Implement.**
  - Form: after «Nombre» add label «Nombre (inglés)» with input `id="pne" name="nameEn" maxlength=60`, not required; after «Descripción» add «Descripción (inglés)» textarea `id="pde" name="descriptionEn" maxlength=500`.
  - Validation messages exactly as in the tests; pass the English fields to `PublishInput`.
  - GET detail: if `catalog.effect(hi, lo)` exists, the form is prefilled from it (stored values win over observation suggestions); redirect to `/admin` only when there are no observations and no published effect.
  - List page: when `missingEnglish` is not empty, a section headed «Publicados sin inglés» with one link card per effect (code as `HI/LO` hex and the Spanish name), shown whether or not anything is pending.
- [ ] **Step 4: Run** the full server suite → all pass.
- [ ] **Step 5: Commit** `feat: admin edits the English name and description and lists effects missing them`

### Task 3: The app reads English and shows the catalog in its language

**Files (in `android-app`):**
- Modify: `app/src/main/java/com/wand/lighter/community/CommunityCatalog.kt`, `app/src/main/java/com/wand/lighter/ui/WandApp.kt`
- Test: `app/src/test/java/com/wand/lighter/community/CommunityCatalogTest.kt`

**Interfaces:**
- Produces: `CommunityEffect(..., wandCount, nameEn: String? = null, descriptionEn: String? = null)`; `fun CommunityCatalog.localized(spanish: Boolean): CommunityCatalog` (name/description replaced by the chosen language, each falling back to the other; nameEn/descriptionEn kept).

- [ ] **Step 1: Failing tests in `CommunityCatalogTest`**
  - `parsesEnglish`: `{"version":1,"effects":[{"hi":16,"lo":16,"name":"Secuencia blanca","nameEn":"White sequence","description":"Sube.","descriptionEn":"Rises.","wandCount":0}]}` → `nameEn == "White sequence"`, `descriptionEn == "Rises."`.
  - `badEnglishDropsOnlyTheField`: `nameEn` of 61 chars → effect kept, `nameEn == null`; `"nameEn":null` and `"nameEn":5` → null.
  - `localizedPicksLanguage`: `localized(false)` gives name «White sequence», description «Rises.»; `localized(true)` gives «Secuencia blanca», «Sube.».
  - `localizedFallsBack`: an effect with only Spanish → `localized(false).name == "Secuencia blanca"`; English description only → `localized(true).description == "Rises."`.
- [ ] **Step 2: Run** `JAVA_HOME=C:/Users/migue/.jdks/jdk-17.0.21.1+2 ./gradlew testDebugUnitTest --tests 'com.wand.lighter.community.CommunityCatalogTest'` → FAIL.
- [ ] **Step 3: Implement.** Parser reads `nameEn` (non-blank, ≤ 60, else null) and `descriptionEn` (non-empty, `take(500)`), by type like the existing fields. In `WandApp`, derive `spanish = LocalConfiguration.current.locales[0].language == "es"` and hand every screen `state.copy(communityCatalog = state.communityCatalog?.localized(spanish))` via `remember(state, spanish)`; nothing else changes. (Below API 33 the activity context is already wrapped by `AppLanguages.wrap`, so the configuration locale is the app's language.)
- [ ] **Step 4: Run** the full app suite and `assembleDebug` → all pass.
- [ ] **Step 5: Commit** `feat: the app shows catalog names and descriptions in its language`

### Task 4: English for the 50 bundled effects

**Files (in `android-app`):**
- Modify: `app/src/main/assets/catalog.json`
- Test: `app/src/test/java/com/wand/lighter/community/BundledCatalogTest.kt`

- [ ] **Step 1: Failing test** `everyEntryHasEnglish`: every bundled effect has a non-blank `nameEn` ≤ 60, and `descriptionEn` is non-null exactly when `description` is.
- [ ] **Step 2: Run** `./gradlew testDebugUnitTest --tests 'com.wand.lighter.community.BundledCatalogTest'` → FAIL.
- [ ] **Step 3: Add** `nameEn` and `descriptionEn` to all 50 entries: natural English with the same facts as the Spanish (colors, sequence/pulse wording, durations, vibration), names in the app's existing English register (e.g. «Secuencia blanca» → «White sequence», «Ascenso amarillo» → «Yellow rise»). Keep entry order and every other field unchanged.
- [ ] **Step 4: Run** the full app suite → all pass.
- [ ] **Step 5: Commit** `feat: English names and descriptions for the bundled catalog`
