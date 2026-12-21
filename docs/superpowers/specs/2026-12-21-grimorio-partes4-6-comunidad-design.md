# Grimorio · Partes 4–6: Describir, Cuaderno, aviso de comunidad y Primer uso

**Fecha:** 2026-12-21
**Rama:** `feat/grimorio-comunidad`, desde `master` a11c61b.

**Referencia visual:** el lienzo «Wand Lighter · Grimorio contemporáneo» (artefacto `89067adc-f6e9-45ca-b592-96475efd8b15`). Miguel lo aprobó el 2026-12-21.
- Fila «Partes 4–5 · propuesta para decidir»: `P4Describir.dc.html`, `P4Cuaderno.dc.html`, `P4Lanzar.dc.html` y la nota n4.
- Primer uso sigue a `Onboarding.dc.html`.
- El aviso para quien actualiza sigue a `AvisoComunidad.dc.html`.
- Los textos en español se copian de esos artboards. El inglés lo traduce el builder.

**Partes anteriores:** 1 (`…parte1-lanzar-design.md`, tema y piezas en `ui/grimorio/`), 2 (Colección) y 3 (Ajustes, Laboratorio, Exportar), todas en master. El servidor y el formato de los aportes están en `2026-12-20-community-contributions-design.md`.

## Por qué
La app ya sabe enviar descripciones al catálogo comunitario y descargar lo publicado, pero a la interfaz le faltan cuatro cosas:
- **Describir lo que hizo la varita.** Hoy es una hoja pequeña que exige un nombre.
- **Un lugar para ver lo lanzado y lo descrito.** La pestaña Cuaderno dice «Próximamente».
- **Avisar a quien actualiza** de que ahora puede compartir.
- **Un primer uso que explique la app**, en lugar de una sola página de riesgo.

Miguel pidió juntar las partes 4, 5 y 6 en un solo spec y un solo plan. La parte 6 en la app se reduce a una prueba completa en el teléfono: el Panel es una web del servidor (`/admin`), y la descarga del catálogo y la marca «Comunidad · N varitas» ya existen.

## Objetivos
1. **Describir**, una pantalla completa: tres preguntas en chips, nombre y nota opcionales, y la regla «al menos una respuesta». Al guardar muestra la comparación con el catálogo y el estado del envío.
2. **Cuaderno**, en la tercera pestaña: «Por describir» y «Descritos», una fila por efecto, con el último toque y el estado del envío.
3. **Lanzar** cambia su lista «Por describir» por un enlace al Cuaderno.
4. **Aviso de comunidad**, una sola vez, para quien ya usaba la app.
5. **Primer uso** en cinco pasos, en lugar del aviso de riesgo del primer arranque.
6. **Los textos «Condiciones de uso» y «Qué datos se guardan»** en el repo público, enlazados desde la app.
7. **Prueba completa en el teléfono:** describir, ver el envío, publicar en `/admin` y ver el efecto descargado con su marca.

## No objetivos
- **El ritmo de la vibración** (corta, larga, dos, otro ritmo). Se queda `vibrates: Boolean?`; añadir el ritmo cambiaría el servidor, el catálogo y `/admin`.
- **Un historial por toque.** El Cuaderno tiene una fila por (HI, LO) con su último toque.
- **Reintentar un envío «No se pudo enviar»**, y detectar si hay conexión.
- **Cambios en el servidor o en `/admin`.** La otra sesión confirmó que ninguna decisión los necesita.
- **«Según el teléfono» en el paso de idioma del Primer uso.** El artboard solo tiene Español y English; Ajustes sigue ofreciendo las tres opciones.

## Antiobjetivos
- **Enviar algo sin que la persona haya respondido al aviso de comunidad.** `sharing` sigue exigiendo `shareNoticeSeen`.
- **Decir más de lo observado:**
  - «La varita respondió» solo describe el ACK.
  - Una diferencia con el catálogo nunca se presenta como un error.
- **Mostrar códigos HI/LO a un usuario casual** en cualquier pantalla nueva. Sin modo avanzado, un efecto sin nombre usa el nombre de respaldo que ya usa Colección.
- **Perder lo que se está escribiendo** al rotar o al cambiar de idioma en el Primer uso.

## Restricciones
- Las de las partes 1–3:
  - Kotlin + Compose M3, `minSdk 21`, JDK 17.
  - Textos en `values` y `values-es`.
  - Objetivos táctiles de al menos 48 dp; sin animaciones obligatorias.
  - Sin dependencias nuevas. La navegación es estado en `WandApp`, como `detailId` y `page`.
- Valores que el servidor acepta (`ObservationDto`):
  - Colores: `none, red, orange, yellow, green, cyan, blue, purple, white, multicolor`.
  - Patrones: `steady, pulse, blink, sequence, other`.
  - `name` puede ser null; si llega, tiene como máximo 60 caracteres.
  - `note` tiene como máximo 500 caracteres.
- **Coordinación:**
  - Commits a nombre de Miguel, sin líneas de atribución, y nada de push.
  - Los cuatro archivos de condiciones y datos se mandan a la otra sesión antes del push, para que los compare con la sección de privacidad del README y con las notas del servidor.

## Enfoques considerados
**Dónde vive Describir**
- **A. Agrandar la hoja actual (`DescribirSheet`).** Es lo que menos cambia, pero no cabe el estado «Guardado» con la comparación y el envío. Además, una hoja se cierra con facilidad sin querer.
- **B. Pantalla completa dibujada sobre todo, con estado en `WandApp`.** Es la elegida: es lo que aprobó Miguel en el lienzo y sigue el patrón de `detailId`.
- **C. Una librería de navegación.** Añade una dependencia sin que nada la necesite.

**Qué guarda el Cuaderno** (decisión 6 de Miguel)
- **A. Una fila por código, más dos campos nuevos en `Spell`.** Es la elegida: no hay formato nuevo y es barata.
- **B. Un historial de toques persistido.** Daría lo que la maqueta original llamaba «Cada toque queda aquí», a cambio de un almacén nuevo y de su tope.

## Decisiones de Miguel (2026-12-21)
1. **El nombre es opcional.** Para guardar basta una respuesta; «No estoy seguro» cuenta como respuesta.
2. **Color:** los 10 de la app, más «No estoy seguro».
3. **Vibración:** Vibró · No vibró · No estoy seguro.
4. **«El mapa dice»** sale del catálogo, sumando el de la app y lo descargado. Sin entrada para el código, la tarjeta no aparece.
5. **Al guardar se vuelve al origen.** «Volver a lanzar» solo aparece desde Lanzar o desde el Cuaderno.
6. **Cuaderno:** una fila por código, con su último toque, guardando si la varita respondió.
7. **Lanzar:** enlace «N efectos por describir» al Cuaderno.
8. **Condiciones y datos:** textos en el repo público, enlazados desde la app. Miguel revisa el texto.
9. **Las condiciones se aceptan una sola vez,** en el Primer uso. Quien ya había aceptado el aviso de riesgo no vuelve a verlas, y no habrá control de versión de las condiciones. Hoy nadie más usa la app.

## Datos
**`Spell`** gana dos campos opcionales. Los dos se guardan en `SpellBookJson` con los nombres `describedAt` y `lastConfirmed`. Un libro antiguo sin esos campos se lee con null en ambos, sin perder nada.
- **`describedAt: Long?`** es el momento del último guardado desde Describir.
- **`lastConfirmed: Boolean?`** es true si el último toque tuvo ACK y false si quedó sin confirmar.

**Reglas que cambian:**
- **`Spell.isDescribed`** = `describedAt != null || isNamed`. Un libro antiguo con nombre cuenta como descrito.
- **`porDescribir()`** filtra con `lastCastMillis != null && !isDescribed`.
- **`recordCast(code, lo, atMillis, wandId, confirmed: Boolean)`** guarda `lastConfirmed`.
  - `afterCast` pasa `outcome.confirmed`.
  - Conserva `describedAt`.
- **`describe(...)`:**
  - `name` pasa a `String?`; un nombre en blanco se guarda como null.
  - Recibe `atMillis` y guarda `describedAt`.
  - Conserva `lastConfirmed`.
- **`Observation.fromSpell`:**
  - Sigue devolviendo null si el código nunca se lanzó.
  - Ya no exige nombre.
  - Devuelve null solo si no hay nada que contar: nombre, color, patrón, vibración y nota todos null. Así, «No estoy seguro» en las tres preguntas, sin nombre ni nota, no envía nada; el código queda descrito en el teléfono y se llama a `store.forget`, como hoy.
  - El nombre limpio y vacío se envía como null.
- **Describir otra vez un código ya enviado** es lo que ya hace `CommunityStore` hoy: se encola una observación nueva y el estado del código vuelve a QUEUED, mostrando el del último guardado. `store.forget` solo borra el estado local; no retira lo ya enviado, que se borra con «Borrar mis aportes enviados». No cambia nada aquí.
- **`EffectView.described`** también cuenta `vibrates != null`, para que un efecto descrito solo con la vibración no tome el nombre del catálogo.

## Navegación
`WandApp` gana dos estados guardables:
- `describing`, con el código como `hi * 256 + lo` y -1 cuando está cerrado.
- `describeFrom`, un enum `LANZAR, CUADERNO, DETALLE, LAB`.

**Dibujo:** Describir se dibuja encima de todo, incluido Detalle y las páginas de Ajustes.

**Atrás:** el botón X y el gesto atrás cierran sin guardar y devuelven a lo que había debajo. En la cadena del `BackHandler`, Describir va primero.

**Quién abre Describir.** Sustituye a `DescribirSheet` en todos sus usos, y `DescribirSheet` se borra:
- Lanzar: la recuperación `Recovery.DESCRIBE`, con origen LANZAR.
- Cuaderno: el chip «Describir» de cada fila, con origen CUADERNO.
- Detalle: el botón «Anotar», con origen DETALLE.
- Laboratorio: las filas de «Esta sesión», con origen LAB.

**Botones tras guardar:**
- **LANZAR o CUADERNO:** «Volver a lanzar» cierra Describir, cierra Detalle y las páginas de Ajustes, y pone `destination = CAST`.
- **DETALLE:** «Volver al efecto» solo cierra Describir.
- **LAB:** «Volver al laboratorio» solo cierra Describir.
- **«Ver mi cuaderno»** cierra todo (Describir, Detalle y páginas de Ajustes) y pone `destination = NOTEBOOK`.

**«Cambiar»** en la línea de compartir cierra Describir y abre Ajustes (`page = AJUSTES`). Lo escrito se pierde; es el mismo comportamiento que la X.

**Seleccionar el código:** guardar con origen LANZAR selecciona el código (`select = true`, como hoy). Con los demás orígenes no.

## Describir
Sigue a `P4Describir.dc.html`.

**Estado del formulario:**
- **Barra:** X («Cerrar sin guardar») y el título «Describir».
- **Cabecera:** H1 «¿Qué hizo tu varita?» y un subtítulo `{nombre del efecto} · {hace cuánto}. Cuenta lo que viste, no lo que esperabas; «No estoy seguro» también sirve.`
  - El nombre es el de `effectViewOf`, o el de respaldo.
  - «Hace cuánto» se calcula sobre `lastCastMillis` con `DateUtils.getRelativeTimeSpanString`. Sin toque, el subtítulo omite esa parte.
- **Tres grupos de chips de una sola elección.** Tocar el chip elegido lo desmarca.
  - **Color** («Color»): los 10 ids en el orden del artboard (none, white, yellow, orange, red, green, cyan, blue, purple, multicolor) y después «No estoy seguro». Cada color lleva un punto de color; «Sin luz» y el de varios colores no lo llevan. Las etiquetas son las de `colorLabelRes`, que ya existen; en español, `multicolor` dice «Multicolor», no «Varios» como en el artboard.
  - **«Cómo se movió la luz»:** los 5 patrones y «No estoy seguro», con las etiquetas existentes.
  - **«Vibración»:** «Vibró», «No vibró» y «No estoy seguro». Las dos primeras son textos nuevos.
- **Campos:** «Nombre que propones · opcional» (máximo 60) y «Algo más · opcional» (máximo 500, con el placeholder del artboard).
- **Valores iniciales.** Todo empieza con lo que ya hay en el libro para ese código, así que volver a describir edita.
  - Un valor null empieza sin marcar.
  - Las respuestas «No estoy seguro» se recuerdan solo mientras la pantalla está abierta.
- **Pie:**
  - El botón «Guardar en mi cuaderno».
  - Si se intenta guardar con los tres grupos sin elegir, aparece encima en rojo y con `role=alert`: «Responde al menos una pregunta para guardar.»
  - Debajo va la línea de compartir:
    - Con `state.sharing`: icono de personas y «Se compartirá con la comunidad, sin tu nombre · Cambiar».
    - Sin compartir, o si el código nunca se lanzó (`fromSpell` no enviaría nada): icono de candado y «Se guarda solo en este teléfono · Cambiar». Lo del código sin lanzar es decisión mía.
- **Estado de la pantalla:** todo es `rememberSaveable`, incluidos «guardado» y las respuestas «No estoy seguro», así que sobrevive a la rotación.

**Estado «Guardado»** (misma pantalla):
- **Héroe LED** con el color y el patrón que se marcaron, usando las piezas LED de `ui/grimorio/`.
- **«Guardado.»** y una línea:
  - Si `communityCatalog.find(code, lo)` existe: «Ahora puedes compararlo con lo que dice el catálogo.»
  - Si no: «Este código aún no está en el catálogo: tu descripción ayuda a completarlo.»
- **Tarjeta de comparación**, solo si hay entrada en el catálogo:
  - «Tú viste» frente a «El mapa dice» para el color.
  - «Tú notaste» frente a «El mapa dice» para la vibración.
  - Valores de la persona: la etiqueta elegida, «No estoy seguro», o «Sin responder» si no eligió.
  - Valores del catálogo: su etiqueta, o «Sin dato» si el catálogo no lo trae. Se compara con la entrada cruda de `communityCatalog.find(code, lo)`, no con `effectViewOf`, que ya prefiere tu descripción.
  - Nota: «Una diferencia no es un error: varitas distintas pueden comportarse distinto.»
- **Tarjeta de envío**, solo si `state.sharing` y hay un estado para el código (`shareStatusFor`). Las palabras exactas son decisión mía; el lienzo mostraba «Enviando…», pero la app no sabe si hay conexión.

  | Estado | Título | Texto |
  |---|---|---|
  | QUEUED | «En cola» | «Se envía en cuanto haya conexión. Puedes seguir usando la varita.» |
  | SENT | «Enviado al catálogo comunitario» | «Lo revisamos antes de publicarlo. Si se publica, aparecerá en Colección con la marca Comunidad.» |
  | FAILED | «No se pudo enviar» | «El servidor no lo aceptó. Tu descripción sigue en tu cuaderno.» |

- **Botones:** los de la sección Navegación.

## Cuaderno
Sigue a `P4Cuaderno.dc.html` y sustituye a `ProximamenteScreen` en `Destination.NOTEBOOK`.
- **Barra:** «Cuaderno» y un icono «Exportar» que abre Exportar con el cuaderno (`page = EXPORT_NOTES`).
- **Introducción** según `state.sharing`:
  - «Cada efecto que lanzas queda aquí, una vez. Lo que describes se comparte con la comunidad, sin tu nombre.»
  - Sin compartir: «Cada efecto que lanzas queda aquí, una vez. Lo que describes se guarda solo en este teléfono.»
- **Filtro:** chips «Todos», «Por describir · N» y «Descritos», guardables.
- **«Por describir»**, con el texto «Descríbelos mientras lo recuerdas.»: `book.porDescribir()`.
  - Fila: muestra, nombre y `Último toque {tiempo} · {La varita respondió | Sin confirmar}`. Con `lastConfirmed` null, la parte del estado se omite.
  - Chip «Describir», que abre Describir con origen CUADERNO.
- **«Descritos»:** los efectos con `isDescribed`, también los que nunca se lanzaron (por ejemplo, anotados desde Detalle); decisión mía. Más reciente primero según el último toque y, si no hay, según `describedAt`.
  - Fila: muestra, nombre y un resumen con color · patrón · vibración. Solo entran los que existen, con las mismas etiquetas que Describir.
  - Después, «Último toque {tiempo}» si hubo toque, y una píldora de envío («En cola» / «Enviado» / «No se pudo enviar») si `state.sharing` y hay estado.
  - Tocar la fila abre Detalle.
- **Tiempo:** `DateUtils.getRelativeDateTimeString` o lo equivalente de `DateUtils`, sin formateador propio.
- **Nota al pie:** «Si la varita no respondió al último toque, el código aparece «sin confirmar»: descríbelo solo si viste algo.»
- **Vacío:** si no hay nada lanzado ni descrito, el texto «Aún no has lanzado ningún efecto.» y un botón «Elegir un efecto», que va a Colección.
- **Lógica fuera de la vista:** el reparto en listas y el resumen viven en una función pura (por ejemplo `notebookOf(book, catalog)` en `ui/grimorio/`) para poder probarlos sin Compose.

## Lanzar
- La sección «Por describir» se sustituye por una fila de borde redondeado, como en `P4Lanzar.dc.html`: icono de cuaderno, «N efectos por describir» (plural de Android), «Descríbelos en tu cuaderno» y «Abrir →». Lleva a `destination = NOTEBOOK`.
- Con N = 0 la fila no aparece.
- La recuperación «Sí hizo algo: describirlo» abre Describir con origen LANZAR.

## Aviso de comunidad para quien actualiza
Sigue a `AvisoComunidad.dc.html`.
- **Hoja inferior** sobre la pantalla principal cuando `state.showCommunityNotice`, es decir `riskAccepted && !shareNoticeSeen`. Nunca aparece durante el Primer uso.
- **Contenido:** héroe LED, «NOVEDAD», el H1 y los textos del artboard, los botones «Entendido, compartir» y «No compartir», y la línea «Puedes cambiarlo en Ajustes › Comunidad.»
- **Al responder:**
  - `vm.answerCommunityNotice(share)` deja `shareNoticeSeen = true` y `shareEnabled = share`, y con `share` programa el envío.
  - Se muestra el snackbar del artboard: «Listo. Lo que describas desde ahora se compartirá.» o «No se compartirá nada. Tus descripciones se quedan aquí.»
- **Cerrar sin responder** (gesto o atrás) la oculta hasta el próximo arranque. Mientras tanto no se envía nada. Es decisión mía.
- Desaparece el `acceptRisk(true, noticeShown = false)` de `WandApp` y su comentario.

## Primer uso
Sigue a `Onboarding.dc.html` y sustituye la rama `!state.riskAccepted -> AvisoScreen(...)` de `WandApp`.
- **Estructura:** cinco pasos con «Paso N de 5» y atrás.
  - Atrás, botón o gesto, vuelve al paso anterior. En el paso 1, el gesto sale de la app.
  - El paso y las respuestas son `rememberSaveable`, así que sobreviven a la rotación y al `recreate()` del cambio de idioma.
- **Paso 1, «¿En qué idioma?»:** tarjetas de radio Español / English.
  - Empieza marcado el idioma en uso.
  - Elegir llama a `AppLanguages.set` y el cambio se ve al momento.
  - Nota: «Puedes cambiarlo después en Ajustes.»
- **Paso 2:** la introducción y la tarjeta «Necesitas», con el texto del artboard.
- **Paso 3, «Antes del primer toque»:**
  - Lo que la app nunca hace.
  - Los enlaces «Leer las condiciones de uso» y «Qué datos se guardan», que abren el navegador.
  - Dos casillas, «Acepto las condiciones de uso» y «Entiendo que existe un riesgo y decido continuar.». Continuar se habilita con las dos; mientras falte una, se lee «Marca las dos casillas para continuar.»
  - La nota «Condiciones en borrador».
- **Paso 4, «Construyamos el catálogo juntos.»:** las tres filas Se envía / Nunca / Lo revisamos. «Entendido, compartir» o «No compartir mis descripciones» guardan la elección en el estado y pasan al paso 5.
- **Paso 5, «Apoya y no la muevas.»:** la ilustración y los tres pasos numerados del artboard.
  - La ilustración se dibuja con formas de Compose. Nada de imágenes nuevas.
  - «Elegir mi primer efecto» llama a `vm.acceptRisk(share, noticeShown = true)` y pone `destination = COLLECTION`.
- **Bandera:** aceptar las condiciones y el riesgo es una sola bandera, `riskAccepted`. No se guarda una bandera aparte para las condiciones.
- **Primer uso a medias:** el paso y las respuestas no se guardan en disco hasta el paso 5. Si el sistema cierra la app en medio, el Primer uso vuelve a empezar en el paso 1. Decisión mía.
- **AvisoScreen** queda solo para Ajustes › «Condiciones y aviso de riesgo» (el modo `canDismiss`). Gana los dos enlaces del paso 3.

## Condiciones y datos guardados
- **Archivos:** cuatro en la raíz del repo público, siguiendo la pareja de idiomas del README: `TERMS.md`, `TERMS.es.md`, `PRIVACY.md` y `PRIVACY.es.md`. Llevan el aviso de borrador.
- **Enlaces:** apuntan a `https://github.com/MoonCloud02/wand-lighter/blob/master/<archivo>`.
  - Se guardan como strings por idioma (`terms_url`, `privacy_url`) para que cada idioma abra el suyo.
  - Se abren como el Ko-fi en `Links.kt`.
- **Contenido de las condiciones:** proyecto independiente y sin garantía; el riesgo de escribir en la varita; solo se escribe la página 6; nunca se adivinan contraseñas; uso bajo tu responsabilidad.
- **Contenido de los datos guardados:**
  - Qué queda en el teléfono: el cuaderno y las preferencias.
  - Qué se envía al compartir: código HI/LO, lo marcado, el nombre o la nota que escribiste, un id de instalación al azar, un id de varita cifrado, la versión de la app, el idioma y la fecha.
  - Qué nunca se envía: tu nombre, tu cuenta, la ubicación, los datos crudos del chip.
  - Que Cloudflare ve la IP y el servidor no la guarda.
  - Qué borra «Borrar mis aportes enviados».
  - Los hechos salen de la sección de privacidad del README y del spec de comunidad.
- **Revisión:** Miguel revisa el texto, y la otra sesión lo coteja con el servidor antes del push.

## Parte 6 · Prueba completa en el teléfono
Sin código nuevo. Antes de fusionar, en un teléfono real y con la app de debug:
1. Primer uso completo, eligiendo compartir.
2. Lanzar un código, describirlo y ver «En cola» y después «Enviado» en Describir y en el Cuaderno.
3. Publicarlo en `wand.miguelluna.cloud/admin`; esto lo hace Miguel.
4. Forzar la actualización del catálogo y ver en Colección el efecto con «Comunidad · 1 varita». Para no esperar el intervalo, sirve borrar los datos del catálogo descargado o usar el mecanismo que ya tenga el código de debug.
5. Desde Ajustes, «Borrar mis aportes enviados».

El resultado se apunta en el ledger del plan. Si un paso falla, es un hallazgo para la revisión final, no un bloqueo del merge local.

## Pruebas
Pruebas unitarias de JVM, en la línea de las que ya hay:
- **`SpellBook`:**
  - `recordCast` guarda `lastConfirmed` y conserva `describedAt`.
  - `describe` con nombre null guarda `describedAt` y saca el código de `porDescribir`.
  - Un libro con nombre y sin `describedAt` cuenta como descrito.
- **`SpellBookJson`:** ida y vuelta con los dos campos nuevos; un JSON antiguo sin ellos se lee igual.
- **`Observation.fromSpell`:**
  - Sin nombre pero con color, se envía con `name = null`.
  - Con todo null, devuelve null.
  - Si nunca se lanzó, devuelve null.
- **`EffectView.described`** con solo la vibración.
- **`notebookOf`:** reparto, orden, resumen y el filtro de píldoras sin compartir.
- **`answerCommunityNotice`:** deja `shareNoticeSeen` y `shareEnabled`. Es una prueba de estado si hay patrón para ello; si no, una prueba de `WandUiState`.

Además, una prueba manual en el emulador de cada pantalla, con capturas, como en la parte 3.

## Lo que queda al builder
- El orden exacto de las tareas.
- Los nombres de los textos nuevos y su inglés.
- Cómo partir Describir y Primer uso en archivos de `ui/screens/`.
- Cómo se dibuja la ilustración del paso 5.
- El texto completo de las condiciones y de los datos guardados, dentro de los puntos de arriba.
