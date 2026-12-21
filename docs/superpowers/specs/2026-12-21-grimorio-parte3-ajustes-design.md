# Grimorio · Parte 3 — Ajustes, Laboratorio y Exportar

**Fecha:** 2026-12-21 · **Rama:** `feat/grimorio-ajustes`, desde `master` 8320cea.
**Referencia visual (aprobada por Miguel el 2026-12-21):** lienzo «Wand Lighter · Grimorio contemporáneo» (artefacto `89067adc-f6e9-45ca-b592-96475efd8b15`), fila «Parte 3 · propuesta para decidir»: `P3Ajustes.dc.html`, `P3Laboratorio.dc.html`, `P3Cambiar.dc.html`. Exportar sigue el artboard `Exportar.dc.html` de la fila «Ajustes y herramientas». Partes anteriores: `2026-12-20-grimorio-parte1-lanzar-design.md` (tema, piezas en `ui/grimorio/`) y `2026-12-20-grimorio-parte2-coleccion-design.md`.

## Por qué
Las herramientas avanzadas viven hoy repartidas: Lanzar lleva la tarjeta «Registro» (exportar, copiar, compartir) y la hoja Cambiar lleva los pasos de byte HI/LO y el editor de campos. Miguel decidió **moverlas a Ajustes** («mover»): Lanzar y Cambiar quedan para lanzar efectos, y quien investiga códigos tiene un Laboratorio propio. Además, esta parte trae de la interfaz de comunidad lo que vive en Ajustes: el interruptor de compartir y el botón de borrar aportes. Y el Ko-fi de Miguel.

## Objetivos
1. Ajustes con el aspecto del lienzo: secciones General, Varita, Comunidad, Tus datos y Proyecto.
2. Laboratorio: elegir HI y LO byte a byte o por campos, ver lo que ya se sabe del código y lo lanzado en esta sesión.
3. Exportar: el cuaderno o el registro NFC, en CSV o JSON, con vista previa, guardar y compartir.
4. Comunidad en Ajustes: interruptor «Compartir lo que describo» y «Borrar mis aportes enviados» con su resultado.
5. Lanzar pierde la tarjeta Registro; Cambiar pierde los pasos de byte y el editor de campos.

## No objetivos
- «Cómo apoyar la varita»: llega con Primer uso (parte 5).
- «Privacidad»: no hay pantalla por ahora.
- Copiar al portapapeles en Exportar (el lienzo no lo tiene; Compartir cubre el caso).
- Vaciar el registro NFC: el registro vive solo en memoria y tiene un tope de 500 entradas, así que se vacía solo al cerrar la app.
- Cuaderno, etiquetas de envío y aviso de comunidad en AvisoScreen: parte 4.
- «Repetir» en «Esta sesión» y estados de contacto perdido en esa lista.

## Antiobjetivos
- Decir más de lo observado: una respuesta del chip (ACK) solo dice que el chip respondió. Una fila de «Esta sesión» nunca dice «la varita respondió» ni qué hizo la luz.
- Romper los invariantes de PRODUCT.md: solo se escribe la página 6, el diagnóstico solo lee y nunca se adivinan contraseñas. El Laboratorio no hace barridos: un toque, un código.
- Exportar datos sin censurar por defecto: el interruptor empieza apagado en cada visita.
- Que un usuario casual vea códigos: sin modo avanzado no hay HI/LO en ninguna pantalla nueva.

## Restricciones
- Las de las partes 1 y 2: Kotlin + Compose M3, `minSdk 21`, JDK 17, textos en `values` y `values-es`, objetivos táctiles ≥ 48 dp, todo estático con animaciones desactivadas.
- Coordinación: la otra sesión solo toca documentación (PRODUCT.md) mientras se hacen las partes 3 y 4. Commits a nombre de Miguel, sin líneas de atribución; nada de push.
- Lo que el lienzo muestra con datos inventados (nombres de ejemplo, «2.0-alpha1» en el lienzo) sale en la app de los datos reales.

## Enfoques considerados (dónde viven las herramientas avanzadas)
- **A. Dejarlas donde están** (Lanzar y Cambiar). Sin trabajo nuevo, pero Lanzar y Cambiar siguen cargados para todos.
- **B. Moverlas a Ajustes (elegido por Miguel).** Ajustes › Modo avanzado da paso a Laboratorio, Registro NFC (Exportar) y Diagnóstico. Cambiar conserva solo «Otro código».
- **C. Pestaña propia en la barra.** Rompe la barra de tres que Miguel eligió en la parte 2.

## Navegación
- Ajustes se abre desde Lanzar, como hoy. Laboratorio y Exportar son subpantallas de Ajustes. Atrás (botón o gesto) vuelve de Laboratorio o Exportar a Ajustes, y de Ajustes a la pantalla principal.
- La pantalla abierta sobrevive a la rotación (`rememberSaveable`, como `destination` y `detailId` en la parte 2). Es un cambio: hoy `settingsOpen` y `showRisk` usan `remember` y la rotación devuelve a la pantalla principal. El nuevo estado entra en la cadena del `BackHandler` existente (riesgo antes que Ajustes).
- «Condiciones y aviso de riesgo» abre AvisoScreen como hoy (`showRisk`); atrás vuelve a Ajustes.

## Ajustes
Barra superior con atrás y «Ajustes» (Bodoni). Filas como en `P3Ajustes`: icono dorado, título, subtítulo atenuado, separador.

**General**
- **Idioma** (todas las versiones; decisión de Miguel: se elige dentro de la app, sin ir a los ajustes de Android). Subtítulo: la opción elegida; con «Según el teléfono», «Según el teléfono · {idioma en uso}». Al tocar abre la hoja «Idioma de la app» («Solo cambia Wand Lighter; el resto del teléfono sigue igual.») con tres opciones de radio: «Según el teléfono» («Usa el idioma de Android»), «Español», «English». Elegir aplica el idioma al momento (la actividad se recrea) y cierra la hoja.
  - Cómo se aplica (decisión del autor del diseño, sin dependencias nuevas): en Android 13 o más, `LocaleManager.setApplicationLocales` (vacío = según el teléfono), con `res/xml/locales_config.xml` (en, es) y `android:localeConfig` en el manifiesto para que Android lo recuerde. Por debajo de 13, la elección se guarda en las preferencias y `MainActivity.attachBaseContext` envuelve el contexto con esa configuración; después `recreate()`.

**Varita**
- **Contraseña automática**: fila informativa, sin acción. Si `passwordAuto` es false, el título pasa a «Contraseña manual activa» y el subtítulo a «Se usa la que escribiste en modo avanzado.»
- **Modo avanzado**: interruptor (`setAdvanced`). Con él encendido aparecen, sangradas:
  - **Laboratorio** → abre Laboratorio.
  - **Registro NFC** → abre Exportar con «Registro NFC» elegido.
  - **Diagnóstico**: al tocar llama `armDiagnostic()`. Subtítulo «Lee la varita en el próximo toque. No escribe nada.»; con `diagnoseNext` true, «Armado: acerca la varita para leerla» en verde (`ok`).
  - **Contraseña manual**: se despliega y repliega (chevron). Dentro van los controles de hoy: Automática / Manual (`setPasswordAuto`), con Automática el campo KEY (`setKey`) y «Por defecto» (`resetKey`), con Manual el campo de contraseña (`setManualPwd`).

**Comunidad**
- **Compartir lo que describo**: interruptor con `shareEnabled`. Subtítulo encendido: «Anónimo y solo cuando describes un efecto. Lo revisamos antes de publicarlo en el catálogo.»; apagado: «Apagado: tus descripciones se quedan en este teléfono.»
  - Tocarlo con `shareNoticeSeen` false cuenta como responder el aviso de comunidad: `answerCommunityNotice(nuevoValor)`. Con el aviso ya visto: `setShare(nuevoValor)`.
- **Borrar mis aportes enviados** (subtítulo «Lo que aún no se publicó se borra entero»). Abre una hoja de confirmación con el texto del lienzo: «¿Borrar tus aportes?», los dos párrafos, «Borrar mis aportes» (botón de peligro) y «Cancelar».
  - Confirmar llama `eraseMyContributions()`. Snackbar según `erase`: `Working` → «Borrando tus aportes…»; `Done` → «Aportes borrados del servidor»; `Failed` → «No se pudo borrar. Revisa la conexión.» con acción «Reintentar» (vuelve a llamar `eraseMyContributions()`). Al cerrarse el snackbar de `Done` o `Failed` se llama `dismissEraseResult()`.
  - Con `erase == Working` la fila no se puede tocar.

**Tus datos**
- **Exportar el cuaderno** (subtítulo «JSON o CSV, con datos sensibles ocultos») → abre Exportar con «Mis observaciones» elegido.

**Proyecto**
- **Condiciones y aviso de riesgo** (subtítulo «Qué escribe la app y qué nunca hace») → AvisoScreen descartable. En esa vista descartable se añade, debajo del aviso, la sección «Modo seguro» con las cuatro reglas que hoy están en Ajustes (`safe_mode`, `safe_rule_one`…`safe_rule_four`). La vista del primer arranque no cambia.
- **Apoyar el proyecto**: «Invítame un café en Ko-fi · ko-fi.com/miguelluna02»; abre `https://ko-fi.com/miguelluna02` en el navegador. El enlace Ko-fi al pie de Lanzar **se queda** (decisión de Miguel): la URL pasa a un solo sitio que usen las dos pantallas.
- **Acerca de Wand Lighter**: «Versión {VERSION_NAME} · código abierto en GitHub»; abre `https://github.com/MoonCloud02/wand-lighter` en el navegador (decisión de Miguel; se cambia si la app pasa a otro repo público).

## Laboratorio
Barra con atrás y «Laboratorio». Texto: «Un código, un toque, una observación. Ajusta los bytes o elige los campos: cada cambio actualiza lo otro.»

- **Qué código edita:** la selección de Lanzar (`selectedCode`, `selectedLo`). Cada cambio llama `selectCode(hi, lo)`, así el siguiente toque con la varita lanza ese código desde cualquier pantalla (como hoy).
- **Bytes:** dos tarjetas HI y LO con el valor en hex grande y botones − y + (paso de 1, topes en 00 y FF como hoy). Se reutilizan los `ByteStepButtons` que hoy viven en `SpellDialogs.kt`, movidos a donde los use el Laboratorio, **con la navegación al mismo color en HI tal como hoy** (decisión del autor del diseño: es una función existente que Miguel pidió; el lienzo no la dibuja).
- **Bits:** franja de 16 bits del código, agrupados y coloreados por campo: TIPO (15–14), VIB (13–12), B (11), COLOR (10–7), DURACIÓN (6–3), 000 (2–0). Solo lectura.
- **Tarjeta de lo conocido** (con `effectViewOf(book, code, lo, catalog)`):
  - Si lo describiste: tu nombre en verde y «En tu cuaderno: {tu nota}» (o solo el nombre si no hay nota), trazos de tu efecto.
  - Si está en el catálogo: su nombre en verde y «Del catálogo. Repetirlo sirve para confirmar; tu varita puede comportarse distinto.», trazos del catálogo.
  - Si no: «Sin observaciones · HI/LO», trazos desconocidos (punteados) y «Nadie lo ha descrito aún. Una respuesta del chip no dice qué hará la luz.»
- **Campos:** el `CommandFieldsEditor` existente, sin cambios de comportamiento.
- **Se enviará:** las dos escrituras reales de `WandProtocol.writeEffect`, en mono, una por línea: `A2 06 6E 00 00 11` (base) y `A2 06 6E HI LO 11` (efecto), con «· solo página 6» (decisión del autor del diseño: mostrar todo lo que se envía). Los bytes salen de una función pura nueva en `WandProtocol` (p. ej. `page6Write(hi, lo): ByteArray`) que `writePage6` pasa a usar, para que siga habiendo un solo constructor de comandos WRITE.
- **Estado:** la misma tarjeta de estado que Lanzar (`castPresentation(state.status, …)`), con su recuperación.
- **Esta sesión:** «Lo que lanzaste desde que abriste el laboratorio. Toca uno para describirlo.»
  - Filas: los efectos de tu libro con `lastCastMillis` ≥ el momento en que se abrió el Laboratorio, el más reciente primero. Incluye un lanzamiento de ese (HI, LO) hecho desde cualquier pantalla mientras el Laboratorio sigue abierto. Ese momento lo guarda la pantalla que aloja el Laboratorio con `rememberSaveable` al abrirlo: sobrevive a la rotación, y salir a Ajustes y volver empieza una sesión nueva (decisión del autor del diseño).
  - Cada fila: «HI/LO» en mono, tu nombre si lo describiste, y la etiqueta «Descrito» (verde) o «Por describir» (dorado). Sin texto sobre lo que hizo la varita.
  - Tocar una fila abre la hoja Describir de ese (HI, LO) con `describe(..., select = false)`.
  - Vacía: no se muestra la sección.

## Exportar
Como `Exportar.dc.html`: barra con atrás y «Exportar»; «Nada sale del teléfono hasta que tú lo compartes.»
- **Qué exportar:** chips de opción única «Mis observaciones» / «Registro NFC». El elegido al entrar depende de la fila que lo abrió.
- **Formato:** «CSV · hoja de cálculo» / «JSON».
- **Con Registro NFC:** interruptor «Incluir datos sin censurar» («UID, autenticación y lecturas. Solo para depurar.»), apagado al entrar. Encendido muestra el aviso de error «Contiene datos que identifican tu varita» / «No lo publiques ni lo compartas en grupos abiertos.»
- **Vista previa · {archivo}**: el texto real que se exportaría (`SpellExport.effects` o `SpellExport.log(..., redactSensitive = !sinCensura)`), en caja mono con scroll. Nombre de archivo: `wand-lighter-effects-{ms}.{ext}` o `wand-lighter-log-{ms}.{ext}`, como hoy.
- **Pie:** «Guardar archivo» (documento nuevo con el selector de Android, como hoy) y «Compartir…» (`ACTION_SEND` con el asunto de hoy). Los snackbars de guardado, fallo y fallo al compartir son los de hoy.
- Registro vacío: la vista previa dice el texto actual de registro vacío y los dos botones quedan deshabilitados.

## Cambiar (hoja)
- Hoy: con modo avanzado, pasos de byte HI/LO, sliders y `CommandFieldsEditor`; sin modo avanzado, el campo «Código (2 hex)». **Se invierte** (decisión 11 de Miguel sobre el lienzo): se quitan los pasos, los sliders y el editor, y la sección «Otro código» (campo «Código (2 hex)» + «Usar código», que usa el LO elegido) **solo aparece con el modo avanzado**. Debajo: «Para elegir HI y LO byte a byte, usa Ajustes › Laboratorio.» Sin modo avanzado no hay forma de escribir un código, a propósito.
- Sin modo avanzado la hoja termina en «Ver la colección completa».

## Lanzar
- Se quita la tarjeta Registro (`RegistroCard`, `ExportActionMenu`, `writeExport` se mueven a Exportar o se borran si ya no se usan). `onClearLog` y `WandViewModel.clearLog` quedan sin uso y se borran.

## Pruebas
- Lógica nueva con tests unitarios: la lista de «Esta sesión» a partir del libro y el instante de apertura; la elección entre `answerCommunityNotice` y `setShare` según `shareNoticeSeen`; el texto que va a la vista previa de Exportar para cada combinación de tipo, formato y censura.
- Revisión en el emulador: cada fila de Ajustes, el borrado con servidor caído, rotación en Laboratorio y Exportar, y que el toque NFC lanza el código del Laboratorio.

## Lo que decide quien construye
- Nombres de archivos y composables, y si Ajustes/Laboratorio/Exportar viven en uno o varios archivos.
- Cómo se modela la subpantalla abierta (enum guardable u otro).
- Textos en inglés, siguiendo el tono de los existentes.
- Limpieza de strings que dejen de usarse.
