# Tarea 2 · Explorar — Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** permitir anotar los efectos tras cada toque con color, patrón, vibración, nombre y nota, y exportar el registro NFC y el libro de efectos a CSV/JSON desde el selector del sistema.

**Architecture:** `Spell` y `SpellBookJson` guardan las observaciones en el teléfono con campos opcionales compatibles con preferencias previas. `SpellExport` serializa el libro y `LogEntry` a CSV/JSON; el registro usa redacción por defecto y admite salida completa con opt-in avanzado. Compose presenta una hoja «Describir» y usa SAF `CreateDocument` para guardar el formato elegido.

**Tech Stack:** Kotlin, Jetpack Compose + Material 3, `ActivityResultContracts.CreateDocument`, `org.json` existente, JUnit 4.

**Spec:** `PRODUCT.md`, `DESIGN.md`, `.impeccable/design.json`, `.impeccable/surfaces/app-src-main-java-com-wand-lighter-mainactivity-kt.md`, `../FINDINGS.md`, `../color-map.md`.

## Global Constraints

- Solo se escribe la página 6; diagnóstico solo lee; no se intenta contraseña con chip desconocido o `AUTHLIM ≠ 0`; el aviso de riesgo permanece visible.
- Privacidad por defecto: UID y datos de autenticación/READ se censuran en exportaciones normales. Decisión actualizada 2026-11-29: el modo avanzado permite optar por incluir el registro completo, incluso al copiar o compartir; el usuario ejecuta explícitamente la acción externa.
- Encender no necesita cuenta ni Internet; esta fase no añade permisos de red ni cambia `WandSession`/`WandProtocol`.
- Mantener el mundo «Escaparate de noche», sin referencias de franquicia, y los componentes Material 3 con objetivos táctiles ≥48 dp.
- Todo texto de interfaz se añade a `values/strings.xml` (EN) y `values-es/strings.xml` (ES).
- El color, patrón y vibración son observaciones que el usuario selecciona; no inferirlos de HI/LO ni presentar como hecho lo desconocido.

## Review Focus

1. JSON de preferencias anterior sin campos de observación → abre sin crash y deja los tres campos en `null` (`oldJsonLoadsWithUnspecifiedEffectMetadata`).
2. ID de color/patrón desconocido o tipo incorrecto → descarta el libro corrupto y usa el fallback (`invalidEffectMetadataFallsBackToSeed`).
3. Campo de usuario con coma, comilla, CR o LF → CSV RFC 4180 conserva el valor (`spellBookCsvEscapesCommasQuotesAndNewlines`).
4. Exportación segura del registro con UID en página 00 o NDEF → las respuestas READ salen redactadas; el opt-in avanzado puede incluirlas íntegramente (`logExportsRedactAllReadResponsesIncludingUidAndNdef`, `unredactedExportRetainsEveryProtocolCommandAndResponse`).
5. Registro con `PWD_AUTH`/PACK → comando y respuesta quedan `[REDACTED]` (`logJsonPreservesNullResponseAndRedactsPwdAuth`, `logCsvEscapesFieldsAndRedactsPwdAuth`).
6. Copiar el registro al portapapeles aplica exactamente la misma redacción (`clipboardCopyUsesTheSameCredentialAndReadRedaction`).

---

### Task 1: Modelo y persistencia de observaciones

**Files:**
- Modify: `app/src/main/java/com/wand/lighter/spells/SpellBook.kt`
- Modify: `app/src/main/java/com/wand/lighter/spells/SpellBookJson.kt`
- Test: `app/src/test/java/com/wand/lighter/spells/SpellBookTest.kt`

**Interfaces:**
- `Spell` añade `observedColor: String?`, `observedPattern: String?`, `vibrates: Boolean?`; `null` significa «sin determinar».
- IDs de color: `none`, `red`, `orange`, `yellow`, `green`, `cyan`, `blue`, `purple`, `white`, `multicolor`.
- IDs de patrón: `steady`, `pulse`, `blink`, `sequence`, `other`.
- `SpellBook.describe(code, name, note, observedColor, observedPattern, vibrates)` conserva defaults existentes para llamadas previas de tres parámetros.
- `SpellBookJson` escribe los tres campos y acepta JSON anterior como `null`.

- [x] **Step 1: Write failing tests.** Round-trip de observaciones; false distinto de null; un nuevo toque conserva observaciones; JSON viejo queda con null; IDs inválidos usan fallback.
- [x] **Step 2: Run tests and capture RED.** `gradlew.bat testDebugUnitTest --no-daemon` contra fuentes `HEAD` anteriores: falla `compileDebugUnitTestKotlin` por referencias no resueltas a `SpellExport` y a la interfaz nueva de metadatos.
- [x] **Step 3: Implement.** Campos opcionales/validados; preservar observaciones en `recordCast`; serialización nullable backward-compatible.
- [x] **Step 4: Run tests GREEN.** JDK 17 + `testDebugUnitTest` (suite completa): PASS.
- [x] **Step 5: Review.** Revisión de código cumplida; commit único de fase queda en Task 4.

### Task 2: Serializadores CSV/JSON con redacción

**Files:**
- Create: `app/src/main/java/com/wand/lighter/spells/SpellExport.kt`
- Test: `app/src/test/java/com/wand/lighter/spells/SpellExportTest.kt`

**Interfaces:**
- `SpellExport.spellBookJson(book: SpellBook): String`
- `SpellExport.spellBookCsv(book: SpellBook): String` con columnas `code,lo,name,note,lastCastMillis,observedColor,observedPattern,vibrates`; code/LO en HEX.
- `SpellExport.logJson(entries: List<LogEntry>): String`
- `SpellExport.logCsv(entries: List<LogEntry>): String` con `atMillis,label,cmd,resp` y escape RFC 4180.
- Para opcode `1B`, exportar comando y respuesta como `[REDACTED]`. Para opcode `30`, preservar comando pero exportar toda respuesta como `[REDACTED]` para excluir UID/NDEF.

- [x] **Step 1: Write failing tests.** Serialización de efectos; escape de CSV/JSON; NAK null; redacción de PWD/PACK y READ; fixtures con UID binario/texto; lista vacía; redacción común al copiar.
- [x] **Step 2: Run tests and capture RED.** En el mismo estado preimplementación del paso Task 1: errores de compilación por `SpellExport` no definido.
- [x] **Step 3: Implement.** Funciones puras, sin acceso Android ni protocolo.
- [x] **Step 4: Run tests GREEN.** JDK 17 + `testDebugUnitTest` (suite completa): PASS.
- [x] **Step 5: Review.** Revisión de código cumplida; commit único de fase queda en Task 4.

### Task 3: Hoja «Describir» y guardado SAF

**Files:**
- Modify: `app/src/main/java/com/wand/lighter/ui/screens/SpellDialogs.kt`
- Modify: `app/src/main/java/com/wand/lighter/ui/screens/LanzarScreen.kt`
- Modify: `app/src/main/java/com/wand/lighter/ui/WandViewModel.kt`
- Modify: `app/src/main/res/values/strings.xml` (EN)
- Modify: `app/src/main/res/values-es/strings.xml` (ES)

**Interfaces:**
- `WandViewModel.describe(code, name, note, observedColor, observedPattern, vibrates)` guarda metadatos nullable.
- `DescribirSheet` conserva el nombre obligatorio y permite nota opcional, chips para IDs de color/patrón y opciones de vibración sí/no/sin determinar.
- `CreateDocument("text/csv")` y `CreateDocument("application/json")` guardan tanto log NFC como libro de efectos. Los nombres de archivo no contienen identidad.
- El feedback de escritura usa Snackbar; cancelación del selector no altera datos.

- [x] **Step 1: Write failing tests.** Task 1 cubre la persistencia/edición de observaciones; Task 2 cubre los cuatro formatos y privacidad.
- [x] **Step 2: Run tests and capture RED.** Task 1/2 registran las referencias no resueltas en estado preimplementación.
- [x] **Step 3: Implement.** Hoja Compose y dos pares de exportación SAF; no cambiar NFC/protocolo.
- [x] **Step 4: Run tests and assemble.** `JAVA_HOME=...jdk-17...; gradlew.bat testDebugUnitTest assembleDebug --no-daemon`: BUILD SUCCESSFUL.
- [x] **Step 5: Review rendered UI.** Emulador API 35, captura normal y `font_scale 1.3`; finish-reviewer `ship` tras ajuste de inset inferior.

### Task 4: Documentación y entrega

**Files:**
- Modify: `README.md`
- Modify: este plan con ledger de estado y revisión.

- [x] **Step 1:** Documentar anotaciones, exportación y redacción de identidad.
- [x] **Step 2:** Revisar capturas normal/1.3 y corregir hallazgos.
- [x] **Step 3:** Ejecutar verificación final y finish-reviewer.
- [x] **Step 4:** Commit único de la fase en `feat/explorar-registro`; no merge a `master`.

## Execution Notes

- Rama nueva: `feat/explorar-registro` desde `feat/compose-escaparate`; no se fusiona a `master`.
- Superpowers `writing-plans` y `subagent-driven-development` están disponibles en el cache oficial de Claude de este equipo; se sigue el flujo de implementación y revisión con subagentes.
- Las primeras invocaciones de Gradle en sandbox fallaron antes de compilar por red. La ejecución autorizada con JDK 17 resolvió toolchain; el RED funcional quedó capturado con fuentes anteriores.
- Ruling: exportar también el libro de efectos, además del log de protocolo — «registro» puede referirse a ambos datos locales útiles tras explorar — requiere dos categorías visibles para evitar confundir resultados de la varita con comandos NFC.
- Code review Important: Copiar aún enviaba comandos `PWD_AUTH` y respuestas READ sin sanitizar. Fix: `SpellExport.redactLogEntries` es ahora la frontera común para clipboard y archivos; test rojo por referencia no resuelta y verde con el test enfocado.
- Revisión de código: redacción en portapapeles `ADDRESSED`; sin hallazgos nuevos en los hunks del fix. Finish-review: `ship` tras capturas inferiores en escala 1.0 y 1.3.
- Revisión final de rama: aprobada, sin hallazgos Critical/Important/Minor. Verificación final: 61 tests + `assembleDebug`, JDK 17.
