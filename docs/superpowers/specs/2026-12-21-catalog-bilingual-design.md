# Catalog in Spanish and English — short design

Approved by Miguel on 2026-12-21.

## Intent
The app UI is already fully bilingual (every string key exists in `values` and `values-es`). The community catalog is not: each effect has one name and one description, all written in Spanish, so an English-language phone shows «Secuencia blanca». Miguel wants the whole app usable in both languages before announcing it.

## Goals
- Every catalog effect can carry an English name and description next to the Spanish ones.
- The app shows the catalog text in the app's language, falling back to the other language when one is missing.
- `/admin` lets Miguel write both languages when publishing, and find published effects that still lack English so they can be translated later (Miguel will ask Claude for help with that).
- The 50 effects bundled in `app/src/main/assets/catalog.json` get English now.

## Non-goals
- Machine translation in the server (option 2 was rejected: no external service).
- Translating what people type in their own notebook (names, notes): that text is theirs.
- Translating `/admin` itself (only Miguel uses it).

## Constraints
- Additive and backward compatible: `name` / `description` keep meaning Spanish, so the installed 2.0-alpha1 keeps working against the new server.
- Spanish name stays required; English fields are optional, same limits (name ≤ 60, description ≤ 500).

## Approaches
1. **Chosen: two optional columns/fields** (`name_en`, `description_en` → JSON `nameEn`, `descriptionEn`). Smallest change, old clients ignore the new fields.
2. Separate translations table keyed by locale: more general, unneeded for two languages.
3. Turn `name` into `{es, en}`: breaks alpha1's parser.

## Design
- **Server DB:** migration `V2` adds `name_en text NULL`, `description_en text NULL` to `catalog_effect`.
- **Server API:** `GET /v1/catalog` adds `nameEn`, `descriptionEn` per effect (null when absent). Publishing bumps the catalog version as today.
- **Server admin:** the publish form adds «Nombre (inglés)» and «Descripción (inglés)», optional, prefilled from the stored effect when re-publishing. The admin index adds «Publicados sin inglés»: published effects with no `name_en`, each linking to its effect page. Re-publishing must not change anything Miguel didn't edit.
- **App:** `CommunityEffect` gains `nameEn`, `descriptionEn`; the catalog parser reads them (absent → null). Display picks Spanish when the app's resolved language is Spanish, English otherwise, each falling back to the other.
- **Bundled catalog:** all 50 effects in `catalog.json` get `nameEn` and `descriptionEn`.
- **UI:** no visual change, so no mockup.

## Left to the builder
Exact names of helpers, where the language pick lives (one function used by every screen that shows a catalog name or description), test layout.
