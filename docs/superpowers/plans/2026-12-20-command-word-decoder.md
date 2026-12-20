# Decodificador editable de campos HI:LO — plan de implementación

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** En `CambiarSheet` (modo avanzado) se eligen los seis campos de la palabra de 16 bits `HI:LO` con menús desplegables; HI y LO se recalculan solos y siguen sincronizados con los ± y los sliders.

**Architecture:** Lógica pura `CommandWord` (decodifica y codifica, sin Android) más helpers puros de UI, ambos con tests JVM. Un composable sin estado de campos, `CommandFieldsEditor(hi, lo, onChange)`, que deriva todo de `hi`/`lo` y se inserta en `CambiarSheet`. Textos como `string-array` en inglés y español.

**Tech Stack:** Kotlin, Jetpack Compose Material 3 (BOM 2025.01.00), JUnit 4.

**Spec:** `docs/superpowers/specs/2026-12-20-command-word-decoder-design.md`

## Global Constraints

- Trabajar solo en el worktree `c:\Users\migue\dev\varita-universal-gen2\.worktrees\command-word-decoder`, rama `feat/command-word-decoder`.
- Formato de bits (de la spec): tipo = bits 15–14, vibración = 13–12, brillo = 11, color = 10–7 (los bits 10–8 están en HI y el bit 7 en LO), duración = 6–3, reservado = 2–0.
- No cambiar el protocolo NFC, la página escrita, los bytes `6E`/`11` ni la navegación «mismo color observado». Sin barridos automáticos.
- No modificar `WandUiState`/`WandViewModel`. Strings nuevos al final de `values/strings.xml` y `values-es/strings.xml`.
- No tocar `.gitignore`, `gradlew`, `ic_launcher.xml`, `docs/design/` ni `.impeccable/review/`.
- La app usa el tema actual (`WandColors`: Gilt, Muted, Ivory, Rule, Surface), no la paleta del rediseño Grimorio de la maqueta.
- Gradle en Windows: `gradlew.bat` desde la raíz del worktree.

## Review Focus

1. HI/LO en los extremos (`00`, `FF`), al llegar con ± o sliders: los selectores deben mostrar valores válidos, sin índices fuera de rango. Lo cubre el test de ida y vuelta de 65 536 pares (Task 1).
2. Un `string-array` con menos entradas que valores tiene el campo: el menú fallaría con un índice fuera de rango. Lo cubre el test de tamaños de arrays en ambos idiomas (Task 2).
3. Cambiar el color cuando el bit bajo cruza a LO: deben cambiar ambos bytes y nada más. Lo cubre el test `4B/38` → color 3 → `49/B8` (Task 1).
4. Colores 14 (IR) y 15 (sin luz) no tienen color visible: punto vacío, sin fallo. Lo cubre el test de `colorSwatchArgb` (Task 2).
5. Tocar ± tras elegir un campo: el selector debe reflejar el nuevo valor y no quedarse con el anterior. Se garantiza por diseño: `CommandFieldsEditor` no guarda campos en estado; los deriva de `hi`/`lo` en cada recomposición (Task 3).

---

### Task 1: Lógica pura `CommandWord`

**Files:**
- Create: `app/src/main/java/com/wand/lighter/CommandWord.kt`
- Test: `app/src/test/java/com/wand/lighter/CommandWordTest.kt`

**Interfaces:**
- Produces (paquete `com.wand.lighter`):
  - `enum class CommandField(val bits: Int) { TYPE(2), VIBRATION(2), BRIGHTNESS(1), COLOR(4), DURATION(4), RESERVED(3) }` con `val size: Int` = `1 shl bits`.
  - `data class CommandFields(val type: Int, val vibration: Int, val brightness: Int, val color: Int, val duration: Int, val reserved: Int)`. Su `init` exige cada valor en `0 until field.size` (si no, `IllegalArgumentException`). Además `operator fun get(field: CommandField): Int` y `fun with(field: CommandField, value: Int): CommandFields`.
  - `object CommandWord`: `fun decode(hi: Int, lo: Int): CommandFields`, `fun encode(fields: CommandFields): Pair<Int, Int>` (primero HI, luego LO) y `fun withField(hi: Int, lo: Int, field: CommandField, value: Int): Pair<Int, Int>`. `decode` y `withField` exigen `hi` y `lo` en `0..255`.

- [ ] **Step 0: Preparar el worktree**

Copiar `c:\Users\migue\dev\varita-universal-gen2\android-app\local.properties` a la raíz del worktree. Git lo ignora y sin él Gradle no encuentra el SDK. No se commitea.

- [ ] **Step 1: Escribir los tests que fallan**

```kotlin
class CommandWordTest {
    private fun f(t: Int, v: Int, b: Int, c: Int, d: Int, r: Int = 0) = CommandFields(t, v, b, c, d, r)

    @Test fun decodesCodesConfirmedOnTheWand() {
        assertEquals(f(1, 0, 1, 6, 7), CommandWord.decode(0x4B, 0x38))
        assertEquals(f(2, 0, 1, 3, 2), CommandWord.decode(0x89, 0x90))
        assertEquals(f(2, 0, 1, 1, 2), CommandWord.decode(0x88, 0x90))
        assertEquals(f(2, 0, 0, 3, 1), CommandWord.decode(0x81, 0x88))
        assertEquals(f(0, 2, 1, 4, 2), CommandWord.decode(0x2A, 0x10))
    }

    @Test fun encodeIsTheInverseOfDecodeForEveryPair() {
        for (hi in 0..255) for (lo in 0..255) {
            assertEquals(hi to lo, CommandWord.encode(CommandWord.decode(hi, lo)))
        }
    }

    @Test fun colorChangeCrossesTheHiLoBoundaryAndKeepsOtherFields() {
        assertEquals(0x49 to 0xB8, CommandWord.withField(0x4B, 0x38, CommandField.COLOR, 3))
        val (hi, lo) = CommandWord.withField(0x49, 0xB8, CommandField.TYPE, 2)
        assertEquals(0x89 to 0x90, CommandWord.withField(hi, lo, CommandField.DURATION, 2))
    }

    @Test fun eachFieldChangeLeavesTheOthersUntouched() {
        val start = CommandWord.decode(0x4B, 0x38)
        for (field in CommandField.values()) for (value in 0 until field.size) {
            val (hi, lo) = CommandWord.withField(0x4B, 0x38, field, value)
            assertEquals(start.with(field, value), CommandWord.decode(hi, lo))
        }
    }

    @Test fun rejectsOutOfRangeValues() {
        assertThrows(IllegalArgumentException::class.java) { CommandWord.decode(256, 0) }
        assertThrows(IllegalArgumentException::class.java) { CommandWord.decode(0, -1) }
        assertThrows(IllegalArgumentException::class.java) { f(4, 0, 0, 0, 0) }
        assertThrows(IllegalArgumentException::class.java) { CommandWord.withField(0, 0, CommandField.COLOR, 16) }
        assertThrows(IllegalArgumentException::class.java) { CommandWord.withField(0, 0, CommandField.RESERVED, -1) }
    }
}
```

- [ ] **Step 2: Ejecutar y comprobar que falla**

Run: `gradlew.bat testDebugUnitTest --tests "com.wand.lighter.CommandWordTest"`
Expected: falla la compilación porque `CommandWord` no existe.

- [ ] **Step 3: Implementar `CommandWord.kt`** con las firmas de Interfaces y las fórmulas de la spec: `color = ((hi and 7) shl 1) or (lo shr 7)`; al codificar, `hi = type shl 6 or vibration shl 4 or brightness shl 3 or (color shr 1)` y `lo = (color and 1) shl 7 or duration shl 3 or reserved`.

- [ ] **Step 4: Ejecutar y comprobar que pasa**

Run: `gradlew.bat testDebugUnitTest --tests "com.wand.lighter.CommandWordTest"`
Expected: PASS (5 tests).

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/wand/lighter/CommandWord.kt app/src/test/java/com/wand/lighter/CommandWordTest.kt
git commit -m "feat: decode and encode HI:LO command word fields"
```

### Task 2: Nombres de los valores y helpers de UI

**Files:**
- Create: `app/src/main/java/com/wand/lighter/ui/CommandFieldsUi.kt`
- Modify: `app/src/main/res/values/strings.xml`, `app/src/main/res/values-es/strings.xml` (al final)
- Test: `app/src/test/java/com/wand/lighter/ui/CommandFieldsUiTest.kt`

**Interfaces:**
- Consumes: `CommandField`, `CommandFields` (Task 1).
- Produces (paquete `com.wand.lighter.ui`, `internal`):
  - `fun colorSwatchArgb(color: Int): Long?`: ARGB del punto de color, o `null` para 14 y 15.
  - `fun showsSpeedHint(fields: CommandFields): Boolean` = `(type == 1 || type == 3) && vibration != 0`.
  - `fun optionLabel(index: Int, name: String): String` = `"$index · $name"`.
  - `val commandFieldArrayNames: Map<CommandField, String>`: nombre del `string-array` de cada campo (`command_type_names`, `command_vibration_names`, `command_brightness_names`, `command_color_names`, `command_duration_names`, `command_reserved_names`).
  - Seis `<string-array>` con esos nombres, en ambos idiomas.

Contenido de los arrays (texto fijado por la spec):

| Array | Español | Inglés |
|---|---|---|
| type | Sube y mantiene · Ondas · Todos a la vez · Destellos | Rise and hold · Waves · All at once · Random flashes |
| vibration | Ninguna · Larga + corta · Media + corta · Corta + corta | None · Long + short · Medium + short · Short + short |
| brightness | Tenue · Máximo | Dim · Full |
| color | Blanco cálido · Rojo · Azul · Verde · Amarillo · Verde claro · Rosa · Magenta · Naranja · Dorado · Cian · Amarillo claro · Rosa claro · Blanco · IR (invisible) · Sin luz | Warm white · Red · Blue · Green · Yellow · Light green · Pink · Magenta · Orange · Gold · Cyan · Light yellow · Light pink · White · IR (invisible) · No light |
| duration | Nula · ≈3 s · ≈2 s · ≈3 s · ≈4 s · ≈5 s · ≈7 s · ≈10–15 s · ≈15 s · ≈20 s · ≈30 s · ≈45 s · ≈60 s · ≈90 s · Nada · Más corta | Null · ≈3 s · ≈2 s · ≈3 s · ≈4 s · ≈5 s · ≈7 s · ≈10–15 s · ≈15 s · ≈20 s · ≈30 s · ≈45 s · ≈60 s · ≈90 s · Nothing · Shorter |
| reserved | Normal · Prueba ×7 | Normal · Test ×7 |

ARGB de `colorSwatchArgb`, índices 0–13: `F6E7C8 FF8A80 93B8F2 8FE0A0 F2D36B C8F0A8 F5A3C7 E58BE5 F4A76A DCB854 86E1E6 F7EBA8 F8C9DA F8F4EE`, todos con alfa `FF`.

- [ ] **Step 1: Escribir los tests que fallan**

```kotlin
class CommandFieldsUiTest {
    @Test fun everyFieldHasOneNamePerValueInBothLanguages() {
        for (path in listOf("src/main/res/values/strings.xml", "src/main/res/values-es/strings.xml")) {
            val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(File(path))
            val arrays = doc.getElementsByTagName("string-array")
            val sizes = (0 until arrays.length).associate { i ->
                val e = arrays.item(i) as Element
                e.getAttribute("name") to e.getElementsByTagName("item").length
            }
            for ((field, name) in commandFieldArrayNames) assertEquals("$path $name", field.size, sizes[name])
        }
    }

    @Test fun irAndNoLightHaveNoSwatchAndVisibleColorsDo() {
        assertNull(colorSwatchArgb(14)); assertNull(colorSwatchArgb(15))
        assertEquals(0xFF8FE0A0, colorSwatchArgb(3))
        for (c in 0..13) assertNotNull(colorSwatchArgb(c))
    }

    @Test fun speedHintOnlyForWavesAndFlashesWithVibrationBits() {
        assertTrue(showsSpeedHint(CommandWord.decode(0x5D, 0x10)))
        assertTrue(showsSpeedHint(CommandWord.decode(0xDE, 0x10)))
        assertFalse(showsSpeedHint(CommandWord.decode(0x4B, 0x38)))
        assertFalse(showsSpeedHint(CommandWord.decode(0x1A, 0x10)))
        assertFalse(showsSpeedHint(CommandWord.decode(0xAA, 0x10)))
    }

    @Test fun optionLabelPrefixesTheIndex() {
        assertEquals("6 · Rosa", optionLabel(6, "Rosa"))
    }
}
```

- [ ] **Step 2: Ejecutar y comprobar que falla**

Run: `gradlew.bat testDebugUnitTest --tests "com.wand.lighter.ui.CommandFieldsUiTest"`
Expected: falla la compilación porque los helpers no existen.

- [ ] **Step 3: Implementar `CommandFieldsUi.kt` y añadir los seis `string-array`** en ambos `strings.xml`, con el contenido de la tabla.

- [ ] **Step 4: Ejecutar y comprobar que pasa**

Run: `gradlew.bat testDebugUnitTest --tests "com.wand.lighter.ui.CommandFieldsUiTest"`
Expected: PASS (4 tests).

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/wand/lighter/ui/CommandFieldsUi.kt app/src/test/java/com/wand/lighter/ui/CommandFieldsUiTest.kt app/src/main/res/values/strings.xml app/src/main/res/values-es/strings.xml
git commit -m "feat: names and swatches for command word fields"
```

### Task 3: `CommandFieldsEditor` en `CambiarSheet`

**Files:**
- Create: `app/src/main/java/com/wand/lighter/ui/CommandFieldsEditor.kt`
- Modify: `app/src/main/java/com/wand/lighter/ui/screens/SpellDialogs.kt` (en `CambiarSheet`, modo avanzado: entre el `Slider` de LO y el `Button` «Usar código»)
- Modify: `app/src/main/res/values/strings.xml`, `app/src/main/res/values-es/strings.xml` (al final)

**Interfaces:**
- Consumes: `CommandWord`, `CommandField` (Task 1); `colorSwatchArgb`, `showsSpeedHint`, `optionLabel`, `commandFieldArrayNames` (Task 2).
- Produces: `@Composable fun CommandFieldsEditor(hi: Int, lo: Int, onChange: (hi: Int, lo: Int) -> Unit, modifier: Modifier = Modifier)` en `com.wand.lighter.ui`.

Strings nuevos (id → inglés / español):
- `command_fields_title`: «Code fields» / «Campos del código»
- `command_field_type`: «Type» / «Tipo»; `command_field_vibration`: «Vibration» / «Vibración»; `command_field_brightness`: «Brightness» / «Brillo»; `command_field_color`: «Color» / «Color»; `command_field_duration`: «Duration» / «Duración»; `command_field_reserved`: «Bits 2–0» / «Bits 2–0»
- `command_fields_unconfirmed`: «Durations and color names come from Reddit; not yet confirmed on your wand.» / «Duraciones y nombres de color vienen de Reddit; aún sin confirmar en tu varita.»
- `command_fields_speed_hint`: «In waves and flashes this field has not vibrated in your tests; it seems to change speed.» / «En ondas y destellos este campo no ha vibrado en tus pruebas; parece cambiar la velocidad.»

- [ ] **Step 1: Implementar `CommandFieldsEditor`**
  - Sin estado de campos: en cada recomposición calcula `CommandWord.decode(hi, lo)`. Solo cada desplegable guarda su `expanded`.
  - Elegir un valor llama a `onChange` con el resultado de `CommandWord.withField(hi, lo, field, value)`.
  - Layout: título `command_fields_title` (`titleSmall`) y tres filas de dos desplegables (`weight(1f)`, `spacedBy(12.dp)`), en el orden de la spec: tipo y vibración, brillo y color, duración y bits 2–0.
  - Debajo, `command_fields_unconfirmed` (`labelSmall`, `WandColors.Muted`). Si `showsSpeedHint`, también `command_fields_speed_hint` en `WandColors.Gilt`.
  - Cada desplegable es un `ExposedDropdownMenuBox` con un `OutlinedTextField` de solo lectura anclado con `menuAnchor(MenuAnchorType.PrimaryNotEditable)`. Su valor es `optionLabel(i, names[i])`, con `names = stringArrayResource(...)`; los items usan el mismo texto.
  - El campo de color pone en la etiqueta un punto de 10 dp con `colorSwatchArgb`. Para `null`, el punto es vacío: borde de 1 dp en `WandColors.Muted`, sin relleno. El punto es decorativo, sin `contentDescription`.
  - Colores del campo: los mismos que `fieldColors` de `DescribirSheet` (Ivory, Gilt, Rule, Muted).

- [ ] **Step 2: Integrar en `CambiarSheet`.** Llamar a `CommandFieldsEditor(hi = hi, lo = lo, onChange = { h, l -> hi = h; lo = l })` justo antes del `Button` «Usar código» del bloque `if (state.advanced)`. No tocar el bloque no avanzado.

- [ ] **Step 3: Añadir los strings de esta tarea** al final de ambos `strings.xml`.

- [ ] **Step 4: Suite completa y compilación**

Run: `gradlew.bat testDebugUnitTest assembleDebug`
Expected: BUILD SUCCESSFUL; pasan todos los tests (los existentes y los 9 nuevos). El APK queda en `app/build/outputs/apk/debug/app-debug.apk`.

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/wand/lighter/ui/CommandFieldsEditor.kt app/src/main/java/com/wand/lighter/ui/screens/SpellDialogs.kt app/src/main/res/values/strings.xml app/src/main/res/values-es/strings.xml
git commit -m "feat: editable command word fields in advanced code sheet"
```

- [ ] **Step 6: Comprobación física (Miguel).** Instalar el APK. En modo avanzado, elegir verde, «todos a la vez» y duración 2, y comprobar que HI/LO muestran `89/90`. Tocar LO + y comprobar que «Bits 2–0» pasa a «1 · Prueba».
