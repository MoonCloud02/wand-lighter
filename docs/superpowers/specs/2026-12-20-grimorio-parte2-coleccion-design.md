# Grimorio · Parte 2 — Colección (Catálogo, Detalle, Favoritos)

**Fecha:** 2026-12-20 · **Rama:** `feat/grimorio-coleccion`, desde `master` d8d237a (ya incluye `feat/community-contributions`).
**Referencia visual:** lienzo «Wand Lighter · Grimorio contemporáneo» (artefacto `89067adc-f6e9-45ca-b592-96475efd8b15`), artboards `Catalogo.dc.html`, `Detalle.dc.html`, `Favoritos.dc.html`. Parte 1: `docs/superpowers/specs/2026-12-20-grimorio-parte1-lanzar-design.md` (tema y piezas en `ui/grimorio/`).

## Por qué
Miguel eligió la barra del lienzo: **Lanzar · Colección · Cuaderno**. Hoy la app tiene Lanzar · Catálogo · Favoritos, y Catálogo y Favoritos son pantallas «Próximamente». Colección es donde se exploran los efectos conocidos y se guardan los favoritos. Para que sirva desde la primera instalación, la app trae un **catálogo inicial** con lo que Miguel ya observó en su varita (`color-map.md`). Cuando exista el catálogo comunitario (parte 6, servidor en otra sesión), lo reemplaza con el mismo formato.

## Objetivos
1. Barra inferior Lanzar · Colección · Cuaderno.
2. Catálogo inicial empaquetado en la app, con el formato de `GET /v1/catalog`.
3. Colección con dos pestañas: **Catálogo** (buscar, filtrar, abrir detalle) y **Favoritos** (lanzar, quitar con deshacer).
4. **Detalle** de un efecto: ficha, datos observados, tu nota, «Anotar» y «Usar este efecto».
5. Lanzar y Cambiar muestran el nombre y los trazos del catálogo cuando el efecto elegido no tiene descripción propia.

## No objetivos
- Cuaderno: parte 4. La pestaña existe y muestra «Próximamente». «Por describir» sigue en Lanzar.
- De la interfaz de comunidad (Task 6 del plan `2026-12-20-community-contributions-app.md`, repartida por decisión de Miguel), esta parte solo trae lo que vive en Colección: la marca «Comunidad · N varitas» y los efectos que solo publicó la comunidad (entran solos por la unión de catálogos). El aviso, el interruptor, el botón de borrar y las etiquetas de envío van en las partes 3 y 4.
- «Evidencia: Confirmado N veces» e historial de notas con fecha (el lienzo los muestra): no hay datos hasta la parte 6. El lienzo queda como objetivo final; no se edita.
- Cambiar no gana un grupo «Catálogo»: Colección es el sitio para explorar.

## Antiobjetivos
- Inventar atributos: cada entrada del catálogo es una observación real de `color-map.md`; nada se deduce del formato HI:LO ni de «familias». Las predicciones del documento no entran.
- Decir que tu varita hará lo mismo: el catálogo se presenta como «observado en una sola varita».
- Sobrescribir lo que describiste: tu nombre y tu nota siempre ganan.
- Romper los invariantes de PRODUCT.md (solo página 6, etc.). Esta parte no toca el protocolo.

## Restricciones
- Las de la parte 1: Kotlin + Compose M3, `minSdk 21`, JDK 17, textos en `values` y `values-es`, objetivos táctiles ≥ 48 dp, todo estático con animaciones desactivadas.
- Coordinación con la sesión de comunidad: `WandUiState.kt` y `WandViewModel.kt` solo con cambios pequeños y aditivos. `SpellBook.kt` cambia de clave (ver abajo): avisar antes de commitearlo; avisarle del formato del archivo del catálogo y de dónde vive en el estado.
- Cambios visuales: el lienzo ya tiene estas pantallas; lo que no se implementa (ver No objetivos) no requiere editarlo.

## Enfoques considerados (origen de los efectos del Catálogo)
- **A. Solo tu libro.** Simple, pero una instalación nueva ve un catálogo casi vacío.
- **B. Catálogo inicial empaquetado (elegido por Miguel).** Los efectos de `color-map.md` en un archivo con el formato de `/v1/catalog`; tus efectos con nombre se suman encima. La parte 6 solo cambia de dónde sale el archivo.
- **C. Esperar al servidor.** Colección vacía hasta la parte 6.

## Catálogo inicial
- Archivo `app/src/main/assets/catalog.json`, mismo formato que `GET /v1/catalog` del diseño de comunidad:
  `{"version": 1, "effects": [{"hi": 42, "lo": 16, "name": "…", "description": "…", "color": "yellow", "pattern": "sequence", "vibrates": true, "wandCount": 1}]}`.
  - `color` usa los ids de `SpellMetadata.colorIds`; `pattern` los de `SpellMetadata.patternIds` (steady, pulse, blink, sequence, other); `vibrates` true/false/null.
- Contenido: una entrada por fila de «Observaciones por código (LO=10)» y de «Observaciones con otros valores de LO» de `color-map.md` (versión del 2026-12-20), **excepto** las filas sin luz visible (`27/10`, `2F/10`). Unas 50 entradas. `10/10` entra: blanco, secuencia con la punta mantenida, una vibración (confirmado por Miguel; `color-map.md` actualizado).
- Reglas de traducción de cada fila:
  - **Nombre** (español, propuesto): patrón + color, distinto entre entradas cuando el patrón observado difiere («Secuencia amarilla», «Rebote amarillo», «Pulsos de atardecer» para `DE`). Si dos entradas observan lo mismo (p. ej. `CA` y `DA`), el nombre puede repetirse; la descripción y el código las distinguen.
  - **Descripción** (español): una o dos frases con lo observado (patrón y vibración tal como dice la fila, p. ej. «Dos vibraciones: a mitad y al terminar»). Sin notas de proceso («CSV de efectos», «confirmaste…»).
  - **Color:** el primero que nombra la fila → id. «Rojo/rosado» → `red`; «Rosado/morado» → `purple`; «Naranja pálido/rosado» → `orange`; varias zonas de color distintas («Rosado, punta amarilla/blanca», «Blanco azulado en la base, más blanco en la punta», «Naranja en la punta, más rosado hacia abajo») → `multicolor`.
  - **Patrón:** secuencia → `sequence`; continuo → `steady`; pulsos → `pulse`; parpadeo → `blink`; pulsos asincrónicos, rebote, mezcla de secuencia y pulsos, «extraño» → `other`.
  - **Vibración:** «No» → false; cualquier vibración → true; «Pendiente confirmar» / «Sin confirmar» → null.
  - `wandCount`: 0 (marca «del archivo incluido»; ver abajo).
- **Un solo catálogo en el estado** (acordado con la sesión de comunidad): no se crea un tipo nuevo. Se usa `CommunityCatalog` / `CommunityEffect` / `CommunityCatalogJson.parse` de `com.wand.lighter.community` y el campo existente `WandUiState.communityCatalog`. El catálogo del estado es la **unión**: las entradas del servidor (caché) ganan en el mismo `(hi, lo)` y se añaden las del archivo incluido que el servidor no tenga. Así un catálogo del servidor con pocas entradas no borra las observaciones de Miguel. Se hace con `CommunityCatalog.plus(bundled)` (pocas líneas, con test); sin caché, solo el incluido.
  - Límites del lector existente que el archivo debe cumplir: `name` no vacío y ≤ 60 caracteres, `description` ≤ 500, `wandCount` ≥ 0. Entradas mal formadas se ignoran solas.
  - Las entradas del archivo incluido llevan `"wandCount": 0` (el servidor siempre publica ≥ 1, porque cuenta varitas distintas). `communityBadgeFor` pasa a `communityCatalog?.find(code, lo)?.wandCount?.takeIf { it > 0 }`, con test: la marca «Comunidad · N varitas» solo sale para datos de la comunidad. Acordado con la sesión de comunidad.
- Estados de envío: usar `WandUiState.shareStatusFor(code, lo)` (la rama de comunidad los pasa a `(hi, lo)`).

## Cómo se combina con tu libro
**El libro pasa a guardar cada efecto por `(HI, LO)`** (decisión de Miguel: el LO cambia el efecto, y la comunidad mapeará combinaciones que nadie ha probado). Esto revierte el «no se reestructura» del diseño de comunidad; el envío sigue siendo `hi = code`, `lo = lo`.
- `SpellBook.spells` se indexa por la pareja `(code, lo)`. `recordCast`, `describe`, `toggleFavorite` reciben y respetan el LO; lanzar `88/90` ya no pisa `88/10`.
- Datos guardados: cada fila del JSON ya trae `code` y `lo`, y hoy no puede haber dos con el mismo código, así que se leen sin migración. Dos filas con el mismo `(code, lo)` siguen invalidando el archivo, como hoy con el mismo código.
- `WandUiState` ya selecciona `(selectedCode, selectedLo)`; «Repetir», «Por describir» y Cambiar listan parejas.
- La semilla inicial sigue siendo `10/10`.
- Al cambiar la clave se respetan los campos de la rama de comunidad: `Spell.lastWandId`, `wandId` en `recordCast`/`afterCast`, `SpellBookJson.encode(book, includeWandIds)` y `Observation.fromSpell` en `WandViewModel.describe` (que pasa a buscar por `(code, lo)`).

`effectViewOf(book, catalog, code, lo)` (amplía la de la parte 1):
1. Si tu libro tiene `(code, lo)` y lo describiste (nombre, color o patrón) ⇒ todo sale de tu entrada.
2. Si no, y el catálogo tiene `(code, lo)` ⇒ nombre, color, patrón, vibración y descripción del catálogo.
3. Si no ⇒ «Código 2A», trazos desconocidos (parte 1).
- `favorite` sale siempre de tu entrada `(code, lo)`.
- La nota de tu libro se muestra aparte en Detalle («Tus notas»), aunque los demás campos vengan del catálogo.

Lista de Colección `collection(book, catalog)`: todas las entradas del catálogo más tus efectos con nombre que no estén en el catálogo con el mismo `(code, lo)`; cada una resuelta con `effectViewOf`. Orden: por nombre mostrado (sin distinguir mayúsculas), luego por código y LO.

## Barra inferior
Lanzar (varita) · Colección (libro abierto) · Cuaderno (cuaderno). Cuaderno muestra la pantalla «Próximamente» existente con título «Cuaderno».

## Colección
- Barra superior: «Colección» (Bodoni). Pestañas Material: «Catálogo» y «Favoritos · N» (N = cantidad de favoritos).
- **Catálogo:**
  - Campo de búsqueda redondo «Nombre, color o patrón». Busca en nombre, color, patrón (textos del idioma del teléfono) y código, sin distinguir mayúsculas.
  - Chips de color en fila horizontal: «Todos» + los colores presentes en la lista, en el orden de `SpellMetadata.colorIds`, con punto de color.
  - Chip «Solo con vibración» (solo `vibrates == true`).
  - Contador: «N efectos observados» sin filtros; «N de M efectos» con filtros.
  - Filas `EffectRow` (miniatura de trazos, nombre, «color · patrón · vibración»), corazón relleno si es favorito. Tocar abre Detalle.
  - Vacío por filtros: «Nada por aquí.» + «Ningún efecto observado coincide. Quita un filtro o prueba otra palabra.» + botón «Quitar filtros».
  - Bajo el subtítulo de la fila, `CommunityBadge` (píldora de contorno latón con icono de personas y el plural `community_badge`: «Comunidad · %d varita(s)») cuando `communityBadgeFor(code, lo)` no es null.
  - Nota al pie: si alguna entrada lleva marca, «La marca Comunidad indica que lo revisamos a partir de lo que describieron varias varitas. Los demás vienen de una sola varita; la tuya puede comportarse distinto.»; si no, «Observado en una sola varita. Nombres propuestos; tu varita puede comportarse distinto.»
  - Búsqueda y filtros viven mientras la pestaña está abierta (no se guardan).
- **Favoritos:**
  - «Guardados en este teléfono. Tócalo para lanzarlo.»
  - Filas con los favoritos (resueltos con `effectViewOf`), orden por nombre. Tocar ⇒ selecciona ese `(code, lo)` y va a Lanzar.
  - Corazón a la derecha ⇒ quita el favorito y muestra snackbar «Quitado: <nombre>» con «Deshacer» (vuelve a marcarlo).
  - Vacío: corazón grande, «Tus favoritos viven aquí.», «Toca el corazón de un efecto para tenerlo a un toque, incluso sin conexión.», botón «Explorar el catálogo» (cambia a la pestaña Catálogo).
- Al marcar como favorito un efecto del catálogo que no está en tu libro se crea su entrada con ese LO (comportamiento de la parte 1).

## Detalle
Pantalla completa sobre Colección (sin barra inferior), con botón atrás del sistema.
- Barra: volver · corazón (snackbar «Guardado en favoritos» / «Quitado de favoritos», con «Deshacer» al quitar).
- Ficha: `EffectHero` sin sello ni estado (punto + «color · patrón», nombre grande, trazos animados, descripción, vibración).
- Datos: Color, Luz (patrón), Vibración («Vibra», «No observada», o «Sin confirmar» si null).
- Avanzado: HI / LO y comando `A2 06 6E HI LO 11` en monoespaciada.
- «Tus notas»: tu nota del libro si existe (sin fecha). Si no hay, la sección no aparece.
- Pie: «Anotar» (abre la hoja Describir actual para ese código) y «Usar este efecto» (selecciona `(code, lo)` y va a Lanzar).
  - Describir **no se rellena** con los datos del catálogo: se anota lo que hizo tu varita, no lo esperado (principio de verdad). Si ya tienes entrada, se rellena con la tuya, como hoy.
  - La entrada se guarda con el `(code, lo)` de la fila.
- Si tiene marca de comunidad, `CommunityBadge` junto a los datos.
- Nota final: «Nombre propuesto, basado en lo observado en una varita. La luz animada es una guía de color y ritmo, no una reproducción exacta del hardware.» Solo si los datos vienen del catálogo.

## Lanzar y Cambiar
Pasan a usar `effectViewOf(book, catalog, …)`; nada más cambia. Ejemplo: elegir «Pulsos de atardecer» en Colección ⇒ Lanzar muestra ese nombre y sus trazos naranja en pulsos. «Por describir» sigue listando lo lanzado sin nombre propio, aunque esté en el catálogo: pide lo que hizo **tu** varita.

## Pruebas
- El asset real, leído con `CommunityCatalogJson.parse` desde `src/main/assets/catalog.json`, todas las entradas válidas, ninguna de `27/10` ni `2F/10`, `10/10` presente, al menos 40 entradas.
- `SpellBook` por `(code, lo)`: lanzar, describir y marcar `88/90` no tocan `88/10`; un JSON guardado de antes se lee igual; `(code, lo)` duplicado invalida el archivo.
- `effectViewOf` con catálogo: entrada propia descrita gana; propia sin describir ⇒ catálogo; LO distinto ⇒ no mezcla; favorito siempre del libro.
- `collection`: une catálogo + propios con nombre sin duplicar; orden.
- Filtros y contador (función pura): texto, color, vibración, combinados.
- Lista de favoritos (función pura): solo favoritos, resueltos y ordenados.

## Idioma del catálogo
Nombres y descripciones del catálogo solo en español (aprobado por Miguel), igual que hará el catálogo comunitario. Con el teléfono en inglés se ven en español; la búsqueda encuentra el texto en español y las etiquetas de color y patrón del idioma del teléfono.

## Lo que queda al constructor
- Estructura de navegación (estado en `WandApp`, como hoy), nombres de funciones y archivos, reparto en tareas.
- Redacción exacta de los nombres y descripciones del catálogo, siguiendo las reglas de arriba.
- Textos en inglés de las cadenas nuevas.
- Si las piezas de la parte 1 necesitan un parámetro más (p. ej. `EffectHero` sin estado de lanzamiento), añadirlo sin cambiar su uso en Lanzar.
