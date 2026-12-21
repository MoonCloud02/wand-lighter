# Aportes de la comunidad al catálogo de efectos — diseño

Fecha: 2026-12-20 · Estado: aprobado por Miguel (2026-12-20)

## Intención

Hoy cada observación («qué hizo mi varita con este código») se queda en el teléfono de quien la hizo. Miguel quiere que el catálogo de efectos lo construya toda la comunidad. Cuando alguien describe un efecto, la descripción llega a un servidor propio. Miguel la revisa, y lo que aprueba vuelve a todas las apps como catálogo publicado.

Éxito: los efectos que la gente describe llegan a Miguel ordenados por código. Él publica un efecto en pocos toques desde el móvil. Al día siguiente, otra persona ve ese efecto en su Colección con la marca «Comunidad · N varitas».

## Objetivos

- Enviar cada descripción guardada al servidor, sin cuenta y sin datos que identifiquen a la persona.
- Avisar del envío en el primer uso. El envío viene **encendido por defecto** y se puede apagar en Ajustes.
- Ofrecer a Miguel un panel de revisión, usable desde el teléfono, agrupado por código HI/LO.
- Publicar un catálogo que la app descarga, guarda y muestra sin conexión.

## No objetivos

- Telemetría de toques: un toque sin describir **no** sale del teléfono, ni sus fallos, ni datos del chip.
- Cuentas, perfiles, rankings, comentarios entre usuarios, notificaciones push.
- Publicación automática por consenso: todo pasa por la revisión de Miguel (opción A elegida).
- Llevar el rediseño «Grimorio» completo a Compose. Esta función se integra en la UI actual.

## Anti-objetivos (fracaso aunque funcione)

- Que salga del teléfono el UID, la contraseña PWD, el PACK o algo derivado de ellos.
- Que la app muestre conteos o efectos «de la comunidad» que nadie aprobó o que no existen (PRODUCT.md: no inventar datos).
- Que encender la varita dependa de la red, o se haga más lento por ella.
- Que un envío falle en silencio y la persona crea que se compartió.
- Que el servidor guarde direcciones IP.

## Decisiones de Miguel

| Tema | Decisión |
|---|---|
| Modelo | **A. Buzón con revisión**: la app envía, Miguel revisa y publica, la app descarga el catálogo publicado. |
| Cuándo se envía | Solo al **guardar una descripción** (Describir). |
| Consentimiento | El onboarding avisa. Interruptor en Ajustes, **encendido por defecto**. |
| Qué se envía | **Todo**, incluido el texto libre (nombre propuesto y nota). |
| Servidor | **Kotlin (Ktor) + Postgres** en el VPS de OCI con Dokploy. |
| Proceso visual | Todo cambio visual se maqueta primero en el canvas «Wand Lighter · Grimorio contemporáneo» y se aprueba antes de pasar a Compose. |

## Enfoques considerados (servidor)

1. **Kotlin (Ktor) + Postgres. Elegido.** Mismo lenguaje que la app. Reutiliza `CommandWord.kt` (el decodificador HI:LO, otra sesión) y los modelos. Postgres gestionado por Dokploy, con respaldos. A cambio, la API, el límite de envíos y el panel se escriben a mano.
2. **PocketBase.** Lo más rápido de arrancar, con un panel genérico incluido. Pero ese panel no agrupa por código ni muestra la predicción, y la lógica quedaría en JavaScript, fuera de Kotlin.
3. **Node (Hono) + SQLite.** Pequeño, pero suma un tercer lenguaje sin reutilizar nada.

Descartado: Supabase autoalojado, por ser demasiados contenedores para el VPS y el volumen esperado.

## Privacidad (propuesta, aceptada por Miguel)

- **Sin cuenta, sin nombre, sin correo.**
- **Identificador de varita**: la app genera un identificador aleatorio de 128 bits la primera vez que ve un UID, y guarda en el teléfono la relación UID→identificador. Solo el identificador aleatorio sale del teléfono. Ni el UID ni un hash del UID salen nunca: el UID permite calcular la contraseña de la varita, y un hash de 7 bytes con sal fija se revierte por fuerza bruta.
  - Consecuencia aceptada: una misma varita usada con dos teléfonos cuenta como dos varitas.
- **Identificador de instalación**: aleatorio, solo para el límite de envíos y para detectar spam. Se regenera si se borra la app.
- **IP**: el servidor la usa en memoria para limitar envíos y no la guarda. Los registros del proxy (Traefik de Dokploy) no deben registrar IP del endpoint de envíos, o se acortan; ver «Para quien construye».
- **Texto libre**: se envía tal cual. En Describir, una línea fija recuerda que se comparte. Miguel lo lee antes de publicar.
- PRODUCT.md principio 5 se reescribe: «Las descripciones de efectos se comparten con el catálogo comunitario, de forma anónima, salvo que la persona lo desactive en Ajustes. Los registros del protocolo siguen sin salir del teléfono sin una acción explícita.»

## Qué se envía (una observación)

```json
{
  "id": "uuid generado en el teléfono (idempotencia)",
  "installId": "uuid aleatorio de la instalación",
  "wandId": "uuid aleatorio por varita, o null si no se conoce el UID",
  "hi": 137, "lo": 144,
  "color": "green",           // SpellMetadata.colorIds o null
  "pattern": "steady",        // SpellMetadata.patternIds o null
  "vibrates": true,           // true / false / null («no sé»)
  "name": "Verde bosque",     // texto libre, ≤ 60
  "note": "…",                // texto libre, ≤ 500
  "observedOn": "2026-12-20", // solo la fecha, sin hora
  "appVersion": "1.3.0",
  "locale": "es"
}
```

La hora exacta no se envía; la fecha basta para ordenar. El servidor calcula la predicción con `CommandWord.decode(hi, lo)`; la app no la envía.

## Componentes

### 1. App (Android)

- **Permiso `INTERNET`** en el manifiesto. Encender la varita no lo usa.
- **Preferencia** `community_share` (SharedPreferences `wand`), por defecto `true`.
- **Aviso**:
  - Instalación nueva: en `AvisoScreen` (la pantalla actual de riesgo y consentimiento), un bloque «Construyamos el catálogo juntos» explica que lo que describas se envía, sin tu nombre, y se revisa antes de publicarse. No es una casilla obligatoria; dice dónde desactivarlo.
  - Quien actualiza: la primera vez que abre la versión nueva, una hoja única con el mismo texto y dos botones: «Entendido» y «Desactivar». Se marca como vista.
- **Describir** (`DescribirSheet`): con el envío activo, una línea junto a Guardar: «Se compartirá con la comunidad · Cambiar en Ajustes». Con el envío apagado: «Se guarda solo en este teléfono».
- **Cola de envío**: al guardar, la observación se agrega a una cola persistente. Un trabajo de WorkManager con restricción de red la envía en lotes, con reintentos y espera exponencial. Si el envío se desactiva, la cola pendiente se descarta.
- **Estado en el Cuaderno**: cada descripción muestra «En cola» o «Enviado». Un error permanente, por ejemplo un 4xx por validación, muestra «No se pudo enviar» sin repetir el intento.
- **Catálogo comunitario**:
  - Al abrir la app con red, como mucho una vez cada 12 h, hace `GET /v1/catalog` con ETag y lo guarda en un archivo local.
  - Colección lo muestra con la marca «Comunidad · N varitas».
  - Las observaciones propias no se mezclan ni se sobrescriben.
  - Sin catálogo descargado no aparece ninguna marca ni conteo.
- **Ajustes**: sección «Comunidad» con el interruptor «Compartir lo que describo» y el texto «Anónimo. Solo cuando describes un efecto.»

### 2. Servidor (Ktor + Postgres, Docker en Dokploy)

- `POST /v1/observations`:
  - Recibe un lote de 1 a 20 observaciones y valida tipos, rangos (hi y lo de 0 a 255), ids de color y patrón, y longitudes.
  - Inserta con `id` como clave, así un reintento no duplica.
  - Responde `202`.
  - Límite en memoria por IP y por `installId`, por ejemplo 60 por hora; responde `429`.
- `GET /v1/catalog`: el catálogo publicado vigente, `{version, effects:[{hi, lo, name, description, color, pattern, vibrates, wandCount}]}`, con `ETag`.
- `/admin` (panel de revisión, HTML servido por Ktor, pensado para móvil):
  - Acceso con usuario y contraseña de Miguel (variables de entorno), sesión por cookie, solo HTTPS.
  - Lista de códigos con envíos pendientes, ordenada por número de varitas distintas.
  - Por código:
    - predicción de `CommandWord`;
    - envíos con color, patrón, vibración, nombre y nota;
    - campos editables de nombre, descripción, color, patrón y vibración;
    - botones «Publicar» y «Descartar envíos».
  - Publicar crea o actualiza la entrada del catálogo e incrementa `version`.
- **Tablas** (borrador): `observation` (los campos del envío, `received_at` y `status` pendiente, usado o descartado) y `catalog_effect` (`hi`, `lo` como clave, campos publicados, `wand_count`, `published_at`), más `catalog_meta(version)`.
- **Despliegue**: Dockerfile en el repo, una app de Dokploy con dominio y HTTPS (Traefik), Postgres como servicio de Dokploy con respaldo programado. Los secretos (URL de BD, credenciales del panel) van en variables de entorno de Dokploy.

### 3. Repositorios y código compartido (decisión de Miguel)

- **Dos repos.** El servidor vive **fuera** de `android-app`, en `C:/Users/migue/dev/varita-universal-gen2/wand-server/`, con su propio repositorio git **privado**. La app es pública.
- **Dominio** (decisión de Miguel): `https://wand.miguelluna.cloud`, ya creado y apuntando al VPS. La app usa esa base URL fija.
- **Código compartido.** No se comparte ningún módulo Gradle entre repos. El servidor lleva una **copia** de `CommandWord.kt` (Kotlin puro, rama `feat/command-word-decoder` de la app). Un comentario en la copia indica de qué commit viene.
- **El contrato JSON** (envío y catálogo) es la frontera entre los dos repos. Cada lado tiene tests contra ejemplos JSON fijos.

## Orden de trabajo

1. **Maqueta en el canvas** y aprobación de Miguel:
   - el paso del onboarding;
   - la hoja para quien actualiza;
   - la sección Comunidad en Ajustes;
   - la línea en Describir;
   - los estados en el Cuaderno;
   - la marca en Colección;
   - el panel de revisión, como artboard móvil.
2. Servidor con tests, desplegado en Dokploy.
3. App: preferencia, aviso, cola de envío, catálogo, estados.
4. Actualizar PRODUCT.md (principio 5, mapa comunitario ya no «aún no existe»).

## Reglas precisas (resueltas tras la revisión del constructor; decisiones de Claude salvo que se indique)

- **Clave de un efecto.** El catálogo comunitario usa `(hi, lo)`. El `SpellBook` local sigue con clave `code` (= HI), con `lo` = último LO lanzado; no se reestructura. Al enviar se usa `hi = spell.code` y `lo = spell.lo`. Solo se envía si el efecto se lanzó alguna vez (`lastCastMillis != null`), para que `lo` sea real.
- **Dónde se ve el catálogo comunitario.** En la app actual la lista de efectos es `CambiarSheet` (no existe una pantalla Colección).
  - Se añade un grupo «Comunidad» con los efectos publicados. Tocar uno selecciona ese HI/LO para lanzarlo.
  - Si la persona tiene su propia entrada con el mismo HI y LO, su entrada muestra la marca «Comunidad · N varitas» y no se duplica.
  - Los textos publicados no reemplazan su nombre ni su nota.
- **Ediciones repetidas.** Cada «Guardar» en Describir es una observación nueva, con un `id` nuevo.
  - El servidor cuenta varitas distintas, así que varias ediciones de la misma varita cuentan una vez.
  - El Cuaderno muestra el estado del último guardado.
- **wandId.** Al lanzar, la app guarda en el `Spell` el `wandId` aleatorio de la varita del toque (campo nuevo, `lastWandId`). Los efectos antiguos quedan sin él y se envían con `wandId = null`. El servidor no cuenta las observaciones con `wandId` nulo en `wandCount`, pero las muestra en el panel.
- **wandCount.** Es el número de `wandId` distintos no nulos entre las observaciones no descartadas de ese `(hi, lo)`.
  - Se calcula al publicar y se guarda en `catalog_effect`.
  - Si llegan envíos nuevos para un efecto ya publicado, el panel lo vuelve a mostrar con «N aportes nuevos». El conteo publicado solo cambia cuando Miguel vuelve a publicar.
- **Retirar aportes.** En Ajustes › Comunidad hay un botón «Borrar mis aportes enviados». Llama a `DELETE /v1/observations` con el `installId` del teléfono; el `installId` nunca se muestra y solo lo conoce ese teléfono.
  - Borra las observaciones pendientes y descartadas de esa instalación.
  - Las ya usadas en un efecto publicado se desvinculan: se borra su texto libre y su `installId`, y se conserva solo lo estructurado que sostiene el conteo.
- **Aviso antes del primer envío.** No se envía nada hasta que la persona haya visto el aviso: el paso del onboarding o la hoja para quien actualiza. Lo guardado antes queda en cola y sale después de verlo, salvo que elija «Desactivar».
- **Spam y texto.**
  - Sin HTML en ninguna dirección: el panel escapa todo el texto recibido y la app muestra los textos del catálogo como texto plano.
  - Límites: por IP y por `installId`, más un tope global por hora. Por encima del tope global, se responde `429` a todos.
  - Se acepta el riesgo residual porque nada se publica sin la revisión de Miguel.
  - El panel permite descartar todos los envíos de un `installId`.
- **Retención.** Las observaciones descartadas se borran a los 90 días. Las usadas se conservan.
- **Catálogo en la app.**
  - Si una entrada viene mal formada, se ignora esa entrada, no el archivo entero.
  - Si `version` baja, por ejemplo tras restaurar el servidor, se reemplaza igual.
  - Un catálogo vacío borra las marcas.
  - Solo HTTPS, sin firma.
- **Predicción.** El primer despliegue puede salir sin la predicción de `CommandWord`. Se añade copiando el archivo cuando esa rama se fusione.
- **Servidor.** Proyecto Gradle Kotlin JVM (JDK 17) independiente, con su Dockerfile, en el repo privado `wand-server`.

## Para quien construye (decisiones abiertas a su criterio)

- Librerías concretas: Exposed o JDBC directo, motor de plantillas del panel, versión de Ktor.
- Cifras exactas del límite de envíos, tamaño de lote, intervalo de refresco del catálogo.
- Cómo evitar que Traefik registre IPs del endpoint (desactivar access log para ese router o anonimizar).
- Formato exacto del archivo local del catálogo.
