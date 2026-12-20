# Decodificador editable de campos HI:LO — diseño corto

Estado: aprobado por Miguel el 2026-12-20 («La B me gusta más» y, sobre la maqueta, «me gusta»).

## Objetivo
`HI` y `LO`, los dos bytes de la escritura a la página 6 (`6E HI LO 11`), forman una palabra de 16 bits con campos: tipo, vibración, brillo, color, duración y 3 bits reservados. El formato salió de r/UniversalOrlando y está documentado en `../color-map.md`. Miguel confirmó en su varita `89/90`, `88/90`, `81/88` y `4B/38`. Hoy, para probar una combinación («verde, todos a la vez, sin vibración») hay que calcular los bits a mano. El objetivo es elegir los campos en la app y que HI/LO se recalculen solos, y al revés.

## Enfoques
- **Elegido: B, editable.** Seis selectores, uno por campo, que reescriben HI y LO. Los botones ± y los sliders siguen sincronizados.
- Descartado: A, solo lectura. Muestra los campos del código actual, pero no evita el cálculo a mano, que es el motivo del cambio.
- **Ubicación elegida:** en el rediseño «Grimorio» los ± viven en una pantalla «Laboratorio» que aún no existe en Compose. Hoy están en `CambiarSheet`, en modo avanzado. El decodificador va ahí como composable aislado, para moverlo tal cual al Laboratorio cuando exista. Lo recomendó la sesión que lleva el rediseño y Miguel aprobó la propuesta.
- Descartado: esperar al Laboratorio. No tiene plan ni fecha.

## Maqueta aprobada
Artboard `LaboratorioCampos.dc.html` del canvas «Wand Lighter · Grimorio contemporáneo» (https://claude.ai/artifact/HvPTgyQD25qttLiExsp5kp#artboard-LaboratorioCampos). En la app actual solo se implementa la parte del decodificador. La tira de bits y la tarjeta de vista previa con LEDs pertenecen al Laboratorio del rediseño y no entran en esta entrega (ver Exclusiones).

## Comportamiento
1. **Lógica pura** en `app/src/main/java/com/wand/lighter/CommandWord.kt`, sin dependencias de Android, reutilizable por la función de comunidad de la otra sesión:
   - `decode(hi, lo)` devuelve `type` (bits 15–14), `vibration` (13–12), `brightness` (11), `color` (10–7, cruza el límite HI/LO), `duration` (6–3) y `reserved` (2–0).
   - `encode(campos)` devuelve `hi` y `lo`.
   - Hay una función para cambiar un solo campo sin tocar los demás.
   - Los valores fuera de rango se rechazan; ningún campo invade otro.
2. **Composable aislado** `CommandFieldsEditor(hi, lo, onChange: (hi, lo) -> Unit)` en `ui/`, sin dependencia de `CambiarSheet` ni de `WandUiState`. Contiene seis `ExposedDropdownMenuBox`, en una rejilla de dos columnas: tipo y vibración, brillo y color, duración y bits 2–0.
   - Cada opción se muestra como «N · nombre».
   - Color lleva un punto con el color aproximado junto a la etiqueta. Los colores 14 (IR, invisible) y 15 (sin luz) muestran un punto vacío.
   - Debajo va una línea fija: «Duraciones y nombres de color vienen de Reddit; aún sin confirmar en tu varita».
   - Si el tipo es ondas o destellos y la vibración no es 0, aparece otra línea: «En ondas y destellos este campo no ha vibrado en tus pruebas; parece cambiar la velocidad».
3. **Integración:** `CambiarSheet` en modo avanzado, justo debajo del slider de LO y antes de «Usar código». Elegir un campo actualiza `hi` y `lo`, que mueven los ± y los sliders. Mover un ± o un slider actualiza los selectores. El modo no avanzado no cambia.
4. **Textos:** strings nuevos en `values/strings.xml` (inglés) y `values-es/strings.xml` (español), añadidos al final. Nombres por campo:
   - Tipo: sube y mantiene, ondas, todos a la vez, destellos.
   - Vibración: ninguna, larga + corta, media + corta, corta + corta.
   - Brillo: tenue, máximo.
   - Color: blanco cálido, rojo, azul, verde, amarillo, verde claro, rosa, magenta, naranja, dorado, cian, amarillo claro, rosa claro, blanco, IR (invisible), sin luz.
   - Duración: los valores de la tabla de PristinePapaya2672, con «≈»; el 7 es «≈10–15 s».
   - Bits 2–0: «Normal» para 0 y «Prueba» para 1–7.
5. **Accesibilidad:** cada selector tiene etiqueta visible y es un campo de texto de solo lectura con menú, como hace Material 3. Altura táctil ≥ 48 dp. El punto de color es decorativo: el nombre del color siempre va en texto.

## Verificación
- TDD de `CommandWord`: los ejemplos confirmados decodifican a los campos esperados (`4B/38`, `89/90`, `88/90`, `81/88` y `2A/10`); `encode(decode(hi, lo))` recupera los 65 536 pares; cambiar un campo deja los demás intactos; los valores fuera de rango se rechazan.
- Suite completa `testDebugUnitTest` y `assembleDebug`.
- La prueba en la varita la hace Miguel.

## Exclusiones
- No se añaden la tira de bits ni la vista previa animada de LEDs: pertenecen al Laboratorio del rediseño.
- No se cambian el protocolo NFC, la página escrita, los bytes `6E` y `11`, ni la navegación «mismo color observado».
- No se implementan barridos automáticos.
- No se tocan los cambios sin commit del checkout principal (`.gitignore`, `gradlew`, `ic_launcher.xml`), ni `docs/design/` ni `.impeccable/review/`.
- `WandUiState` no se modifica salvo necesidad. Si hace falta, primero se avisa a la sesión «Estado del desarrollo de la app».
