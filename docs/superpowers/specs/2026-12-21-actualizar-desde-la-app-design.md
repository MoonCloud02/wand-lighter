# Actualizar la app desde la app — diseño

Aprobado por Miguel el 2026-12-21:
- La opción 3 («descargar e instalar desde la app»).
- El reparto de trabajo con el servidor.
- Las pantallas `P7Lanzar` y `P7Ajustes` del lienzo «Actualizaciones · propuesta para decidir».

## Por qué

La app se instala desde un APK de GitHub, fuera de Google Play, así que hoy nadie se entera de que hay una versión nueva. Miguel quiere que actualizar cueste un toque más la confirmación de Android. Android no permite actualizar sin preguntar a una app instalada desde un APK.

## Objetivos

- **Comprobar.** Como mucho una vez al día, al abrir la app, preguntar al servidor si hay versión nueva.
- **Avisar.**
  - Una fila en Lanzar que se puede ocultar hasta la siguiente versión.
  - Una tarjeta arriba en Ajustes.
- **Actualizar con un toque.**
  1. Pedir el permiso de Android si falta.
  2. Descargar de GitHub.
  3. Comprobar tamaño, huella SHA-256 y firma.
  4. Abrir el instalador de Android.
- **No descargar ni instalar nada sin un toque.**

## No objetivos

- Botón «Buscar actualizaciones» a mano.
- Notas de versión dentro de la app: «Qué cambia» abre la página de la versión en GitHub.
- Descargar en segundo plano, notificaciones o WorkManager para la descarga.
- Canales (beta o estable).

## Antiobjetivos

- **Instalar algo que no sea nuestro.** Si falla el prefijo de la URL, el tamaño, la huella o la firma, no se abre el instalador.
- **Mandar datos del usuario al comprobar.** La comprobación es un GET sin cuerpo, con el mismo `User-Agent: WandLighter` del catálogo.
- **Bloquear el uso de la app** mientras se descarga.

## Contrato con el servidor (ya desplegado)

`GET https://wand.miguelluna.cloud/v1/app/latest`

| Respuesta | Significado |
|---|---|
| 200 | Cuerpo JSON y `ETag`. |
| 304 | Con `If-None-Match`, no hay cambios. |
| 204 | No hay versión publicada. Hoy no hay ninguna. |

Ejemplo del cuerpo (es el mismo que el fixture `wand-server/src/test/resources/app/latest-example.json`):

```json
{"versionCode":5,"versionName":"2.0-alpha2","apkUrl":"https://github.com/MoonCloud02/wand-lighter/releases/download/v2.0-alpha2/WandLighter-v2.0-alpha2.apk","sha256":"9f86d081884c7d659a2feaa0c55ad015a3bf4f1b2b0b822cd15d6c15b0f00a08","size":12345678,"notesUrl":"https://github.com/MoonCloud02/wand-lighter/releases/tag/v2.0-alpha2"}
```

La app vuelve a validar lo mismo que garantiza el servidor:

| Campo | Regla |
|---|---|
| `versionCode` | Mayor que 0. |
| `versionName` | De 1 a 20 caracteres, sin caracteres de control. |
| `apkUrl` | Empieza por `https://github.com/MoonCloud02/wand-lighter/releases/download/` y termina en `.apk`. |
| `sha256` | 64 caracteres hexadecimales en minúscula. |
| `size` | Entre 1 byte y 200 MiB. |
| `notesUrl` | Empieza por `https://github.com/MoonCloud02/wand-lighter/releases/`. |

Un cuerpo inválido cuenta como «no hay versión».

## Cómo funciona

- **Comprobación.**
  - Funciona como `CatalogCache`, con `UpdateCheck`: guarda JSON, ETag y hora en el mismo almacén `community`, y vuelve a preguntar a las 24 h. Si el reloj está atrasado, se considera vencida.
  - Un 204 borra lo guardado.
  - Se ofrece la versión solo si `versionCode > BuildConfig.VERSION_CODE`.
  - Se lanza en `WandViewModel.init`, como el catálogo, esté o no activado compartir.
- **Ocultar el aviso.** La × de Lanzar guarda el `versionCode` oculto. El aviso vuelve con una versión mayor. La tarjeta de Ajustes no se oculta.
- **Permiso.**
  - En API 26+, si `canRequestPackageInstalls()` es falso, al tocar Actualizar sale la hoja del lienzo. «Abrir ajustes de Android» abre `ACTION_MANAGE_UNKNOWN_APP_SOURCES` de nuestro paquete.
  - Al volver a la app, si ya hay permiso, la descarga empieza sola. Si no, no pasa nada.
  - En API < 26 no hay permiso por app: se descarga directamente y Android pide lo suyo al instalar.
- **Descarga.**
  - Dentro de la app, cancelable, sin WorkManager.
  - Antes de conectar se comprueba otra vez el prefijo.
  - Se descarga a `cacheDir/updates/` (un solo APK; el anterior se borra), calculando el SHA-256 mientras baja.
  - Se aborta si el `Content-Length` no coincide con `size` o si llegan más bytes que `size`.
  - Al terminar, se comprueban el tamaño exacto y la huella.
- **Firma.**
  - `getPackageArchiveInfo` del APK, con `GET_SIGNING_CERTIFICATES` en API 28+ y `GET_SIGNATURES` en las anteriores.
  - Exige el mismo paquete, `versionCode` igual al anunciado y los mismos certificados que la app instalada.
  - Si algo falla, se borra el archivo y se muestra «El archivo no coincide…».
- **Instalar.**
  - `ACTION_VIEW` con `application/vnd.android.package-archive`.
  - En API 24+, `FileProvider` (`androidx.core`, que ya llega con activity-compose) con lectura concedida. En API < 24, `file://`.
  - Manifiesto: `REQUEST_INSTALL_PACKAGES` y el `<provider>`.
- **Estados** (los del lienzo): sin versión / disponible / descargando N % / comprobando / lista (botón Instalar) / sin conexión (Reintentar) / firma distinta (enlace a GitHub). Cancelar vuelve a «disponible» y borra el archivo a medias.
- **Acerca de.**
  - «Versión X · hay una nueva» si hay oferta.
  - «Versión X · al día» si la última comprobación fue bien y no hay oferta.
  - Si no, el texto de hoy.

## Privacidad

PRIVACY (ES y EN), en «Adónde va»: la comprobación de versión va al mismo servidor y no envía datos. Solo al tocar Actualizar se descarga el APK de GitHub, que ve tu IP, igual que si lo bajaras a mano.

## Límites que hay que saber

- Un build de debug está firmado con la clave de debug. Al bajar el APK oficial siempre termina en «firma distinta». Es lo correcto.
- La prueba de punta a punta necesita dos versiones de release:
  1. Instalar `2.0-alpha1` de release.
  2. Publicar una versión mayor.
  3. Actualizar desde la app.
- Para que el aviso vea las versiones nuevas, cada release tiene que subir `versionCode`. CI ya falla si no sube.

## Lo que decide quien construye

- Nombres de clases internas.
- Cómo se pasa el progreso al estado.
- El tamaño del buffer.
- El texto en inglés, con el tono de la app.

El texto en español sale del lienzo tal cual.
