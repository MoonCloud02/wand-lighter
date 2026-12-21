# Grimorio · Parte 1 — tema, Lanzar y Cambiar

**Fecha:** 2026-12-20 · **Rama:** `feat/grimorio-lanzar` (desde `master` 71968f8)
**Referencia visual:** lienzo «Wand Lighter · Grimorio contemporáneo» (artefacto `89067adc-f6e9-45ca-b592-96475efd8b15`), artboards `Main.dc.html` (Lanzar) y `Cambiar.dc.html`. Tokens: `docs/design/grimorio-design-tokens.json`. Sistema: `docs/design/GRIMORIO-DESIGN.md`.

## Por qué
Miguel eligió la dirección «Grimorio contemporáneo» y aprobó el lienzo. La app sigue con el tema anterior («Escaparate de noche»: verde y dorado). El rediseño se hace en seis partes, cada una usable por sí sola; esta es la primera porque Lanzar y Cambiar son lo que más usa. Mientras tanto otra sesión construye el servidor de comunidad.

## Objetivos
1. Toda la app pasa a la paleta ciruela del Grimorio (las pantallas aún no rediseñadas cambian de color, no de maquetación).
2. Piezas reutilizables del Grimorio en un paquete propio, para que las partes 2–5 las reutilicen.
3. Lanzar y la hoja de Cambiar se ven y se comportan como en el lienzo, con los datos reales de la app.
4. Favoritos: marcar/desmarcar un efecto desde Lanzar y verlos agrupados en Cambiar.

## No objetivos (otras partes)
- Pestañas nuevas (Lanzar · Colección · Cuaderno): parte 2/4. Se mantienen Lanzar · Catálogo · Favoritos, con el estilo nuevo; Catálogo y Favoritos siguen siendo «Próximamente».
- Hoja rápida «¿Qué hizo tu varita?», enlace «Cuaderno», pantalla Describir nueva: parte 4. La hoja Describir actual sigue igual (solo hereda colores).
- Laboratorio: parte 3. Hasta entonces «Otro código» (± HI/LO, sliders, decodificador de campos) sigue dentro de la hoja Cambiar, en modo avanzado.
- Registro de protocolo y exportaciones: se quedan al final de Lanzar con el estilo nuevo hasta que la parte 3 los lleve a Exportar.
- Estado «NFC apagado»: la app no lo detecta hoy; no se añade en esta parte.
- Nada de comunidad (insignias, compartir): parte 6.

## Antiobjetivos
- Mostrar atributos que nadie observó: un código sin describir nunca hereda color, patrón ni vibración (ni de otro código ni del formato HI:LO).
- Decir que la varita «hizo» el efecto: el ACK solo confirma que el chip respondió.
- Ornamento de franquicia, degradados decorativos o métricas inventadas.
- Romper los invariantes de seguridad de PRODUCT.md (solo página 6, diagnóstico de solo lectura, sin adivinar contraseñas).

## Restricciones
- Kotlin + Compose Material 3 (BOM 2025.01.00), `minSdk 21`, JDK 17 para Gradle.
- Textos en `values/strings.xml` (inglés) y `values-es/strings.xml`.
- Tamaños en `sp`; objetivos táctiles ≥ 48 dp; botones ≥ 52 dp.
- Animaciones desactivadas en el sistema (escala de animación 0) ⇒ todo estático, incluido el sello.
- Coordinación con la sesión de comunidad: `WandUiState.kt`, `WandViewModel.kt`, `SpellBook.kt`, `SpellBookJson.kt` y el manifiesto solo reciben cambios pequeños y aditivos; avisar antes de commitearlos. No renombrar `acceptRisk`.

## Enfoques considerados
1. **Piezas reutilizables primero (elegido por Miguel).** Componentes del Grimorio en `ui/grimorio/` y luego Lanzar y Cambiar armados con ellos. Las partes siguientes los reutilizan.
2. Retocar las pantallas actuales en sitio: más rápido hoy, pero cada parte vuelve a copiar estilos y las pantallas divergen.
3. UI nueva en paralelo con interruptor: duplica trabajo; Miguel es el único que prueba.

## Tema
- `WandColors` cambia de valores (no de nombres de uso) y se añaden los que faltan:
  fondo `#261C31`, superficie `#34263F`, elevada `#41304D`, texto marfil `#FBF4E8`, secundario `#CFBFD6`, latón `#E6C584`, sobre latón `#302238`, líneas `#56415F`, error `#FFB6AE`, respuesta reconocida `#B8D8BA`.
- El `ColorScheme` de Material 3 se mapea a esos tokens para que los componentes estándar (barra inferior, hojas, campos, menús, snackbar, interruptores) salgan en la paleta sin estilos a mano.
- Tipografía: Bodoni Moda medium para títulos y nombres de efecto (ya en `res/font`), Old Standard TT cursiva para voz editorial, Roboto (sistema) para todo lo demás, monoespaciada solo para bytes.
- Formas: botones en píldora (radio 26 dp, alto mínimo 52 dp), tarjetas de estado radio 14 dp, campos radio 12 dp, hojas radio superior 28 dp.

## Piezas (`ui/grimorio/`)
| Pieza | Qué es (lienzo) |
|---|---|
| `WandMark` | Logo de 4 trazos de alturas crecientes en latón, junto a «Wand Lighter» en la barra superior. |
| `LedStrokes` | Los 4 trazos de LED, tamaños pequeño/mediano/grande, con modos: secuencia, pulsos, asíncrono, continuo, ondas, destello en la punta, encendido (ACK), apagado (contorno) y desconocido (contorno discontinuo, estático). |
| `ListenRing` | Icono circular del estado: ondas en reposo, anillos rápidos leyendo, check verde tras ACK. |
| `StatusLine` | Estado tranquilo: anillo + título + explicación (+ barra de progreso indeterminada al leer). |
| `ErrorCard` | Tarjeta de alerta: icono, título en color error, explicación y acción de recuperación opcional. |
| `EffectHero` | Ficha del efecto: halo de color difuso detrás, punto de color + «color · patrón», insignia del código (solo avanzado), corazón de favorito, nombre grande, trazos, sello «Respondió · HH:mm» tras ACK, descripción y línea de vibración. |
| `EffectRow` | Fila de lista: miniatura de trazos, nombre, subtítulo «color · patrón · vibración», insignia «Elegido». |
| `GrimorioButton` | Relleno latón / contorno / texto. |
| `GrimorioChip` | Chip seleccionable con punto de color. |
| `GrimorioSearchField` | Campo de búsqueda redondeado con lupa. |

## Del libro de hechizos a la ficha (`EffectView`)
Función pura `effectViewOf(spell or null, code, lo, favorite)` con tests:
- **Nombre:** el que puso Miguel; si no hay, «Código 2A» (o «Código 2A/90» si LO ≠ 10).
- **Color:** del `observedColor` (none, red, orange, yellow, green, cyan, blue, purple, white, multicolor) a una muestra de color; `none` ⇒ trazos apagados; sin observación ⇒ trazos desconocidos y color neutro marfil.
- **Patrón:** del `observedPattern` al modo de los trazos: steady→continuo, pulse→pulsos, blink→destello, sequence→secuencia, other→asíncrono; sin observación ⇒ desconocido.
- **Subtítulo:** «Amarillo · Secuencia» con lo observado; si falta todo, «Sin describir todavía».
- **Vibración:** true «Vibra», false «Sin vibración observada», null no se muestra.
- **Descripción:** la nota de Miguel, si hay.

## Lanzar
De arriba abajo:
1. Barra: `WandMark` + «Wand Lighter» (Bodoni 22 sp), botón de ajustes.
2. Estado: `StatusLine` en estados tranquilos; `ErrorCard` en errores (ver tabla).
3. `EffectHero` del efecto seleccionado.
4. Fila de botones de contorno: «Cambiar» (abre la hoja) y «Sorpresa».
5. «Repetir»: chips horizontales con los últimos efectos lanzados (hasta 4, del más reciente al más antiguo, según `lastCastMillis`), el elegido marcado. Sin enlace a Cuaderno todavía. Si no hay lanzamientos, la sección no aparece.
6. Registro de protocolo y exportación (lo actual), con el estilo nuevo, al final.

### Estados
| Estado de la app | Presentación | Recuperación |
|---|---|---|
| Ready | Tranquilo: «Listo · acerca la varita» | — |
| Casting | Tranquilo, anillos rápidos + progreso: «Leyendo… no la muevas» | — |
| Launched | Tranquilo, check verde: «La varita respondió · mira la luz: el chip no confirma el efecto»; trazos «encendido», halo y sello «Respondió · HH:mm» | — |
| Unconfirmed | Error: «Sin respuesta del chip» | «Sí hizo algo: describirlo» → hoja Describir actual |
| Moved | Error: «Se perdió el contacto» | Solo texto («vuelve a apoyarla y no la muevas») |
| Blocked (chip desconocido, UID, versión, config) | Error: «Chip no reconocido · no se intentó escribir» | «Ver ajustes» |
| Blocked (AUTH_LIMITED) | Error: «Detenido por seguridad» | «Ver ajustes» |
| Rejected | Error: «Contraseña no aceptada · no pruebes al azar» | «Revisar contraseña» → ajustes |
| InvalidPassword | Error: «Contraseña no válida» | «Revisar contraseña» → ajustes |
| Diagnóstico (hecho/parcial) | Tranquilo, con el texto actual | — |

**Ficha durante cada estado** (del lienzo): leyendo ⇒ trazos con el modo del efecto y halo normal; ACK ⇒ trazos «encendido», halo que destella y sello; error ⇒ trazos apagados y halo atenuado; la ficha nunca se oculta. El sello y el «encendido» solo aparecen si el `Launched` corresponde al efecto que se muestra (mismo HI y LO); si Miguel elige otro efecto después, la ficha se presenta como en reposo, sin tocar el ViewModel *(decisión mía)*.

Todos los motivos de `Blocked` salvo AUTH_LIMITED usan la fila «Chip no reconocido»; el texto «no se intentó escribir» vale también para un diagnóstico bloqueado, que nunca escribe. «Ver ajustes» y «Revisar contraseña» abren la misma pantalla de Ajustes (no tiene secciones) *(decisión mía)*. Rejected conserva la distinción automática/manual del texto actual.

Los textos exactos salen del lienzo; donde el lienzo no tiene uno (InvalidPassword, diagnóstico) se reutiliza el texto actual de la app.

## Cambiar (hoja)
- Título «Elegir efecto» + cerrar; campo «Buscar por nombre o color».
- Grupos, sin repetir un efecto en dos grupos *(decisión mía)*: «FAVORITOS» (por código); «USADOS HACE POCO» (lanzados que no son favoritos, del más reciente, hasta 20); «DESCRITOS» (con nombre, nunca lanzados, no favoritos; así el efecto inicial 10 es alcanzable antes del primer lanzamiento hasta que exista la Colección). Filas con `EffectRow`; el seleccionado lleva «Elegido». Tocar una fila lo selecciona y cierra la hoja.
- Búsqueda: por nombre, color, patrón o código («2A»); sin coincidencias ⇒ mensaje del lienzo.
- Sin lanzamientos ni favoritos ⇒ texto vacío que invita a «Sorpresa» o a lanzar.
- Modo avanzado: debajo, «Otro código» con los controles actuales (± HI/LO, sliders, color observado anterior/siguiente, decodificador de campos y «Usar código»), con el estilo nuevo.
- «Ver la colección completa» no aparece hasta que exista la Colección (parte 2).

## Favoritos (datos)
Cambio aditivo: `Spell.favorite: Boolean = false`, serializado en `SpellBookJson` (ausente ⇒ false), y `SpellBook.toggleFavorite(code)`. Marcar como favorito un código nunca lanzado crea su entrada. `recordCast` y `describe` conservan `favorite` (hoy reconstruyen `Spell` campo a campo). Nueva acción aditiva `WandViewModel.toggleFavorite(code)` que persiste como las demás. Las exportaciones (`SpellExport`) no cambian de formato *(decisión mía)*. Se avisa a la sesión de comunidad antes de commitear.

## Decisiones del constructor
- Valores exactos de las muestras de color por color observado (con contraste suficiente sobre ciruela).
- Cómo detectar «animaciones desactivadas» en Compose.
- Si `EffectHero` usa `Canvas` o `Box` para el halo y los trazos.
- Duraciones y curvas de animación (el lienzo da referencias: secuencia 2,8 s, pulsos 1,9 s, sello ≤ 320 ms).

## Verificación
- Tests de `effectViewOf`, de los favoritos (`toggleFavorite`, JSON ida y vuelta, JSON antiguo sin el campo), de los «recientes» y del filtro de búsqueda.
- La suite completa en verde y el APK compila.
- El emulador no tiene NFC: en compilaciones debug, `MainActivity` acepta un extra de intent (`adb shell am start … --es preview_status launched|casting|moved|unconfirmed|blocked|rejected`) que inyecta ese estado para las capturas; ignorado en release *(decisión mía)*.
- Capturas en el emulador: Lanzar en reposo, leyendo, tras ACK y con un error; Cambiar con favoritos y búsqueda sin coincidencias; texto grande (escala 1,3) sin cortes.
