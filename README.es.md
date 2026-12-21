<div align="center">

# Wand Lighter

**Enciende tu varita interactiva Gen 2 con el NFC de tu teléfono Android.**

[![Android 5.0+](https://img.shields.io/badge/Android-5.0%2B-3DDC84?logo=android&logoColor=white)](#requisitos)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.5-7F52FF?logo=kotlin&logoColor=white)](#compilar-desde-el-código)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)](#compilar-desde-el-código)
[![CI](../../actions/workflows/ci.yml/badge.svg)](../../actions/workflows/ci.yml)
[![Última versión](https://img.shields.io/badge/descargar-APK-success?logo=android&logoColor=white)](../../releases/latest)
[![Licencia: GPL-3.0](https://img.shields.io/badge/licencia-GPL--3.0-blue)](LICENSE)
[![Apóyame en Ko-fi](https://img.shields.io/badge/Ko--fi-Ap%C3%B3yame-FF5E5B?logo=ko-fi&logoColor=white)](https://ko-fi.com/miguelluna02)

[English](README.md) · Español

</div>

<!--
Capturas: añadir tres capturas del teléfono cuando termine el rediseño de la Colección y quitar este comentario.
<p align="center">
  <img src="docs/images/cast.png" width="240" alt="Pantalla Lanzar con la varita lista">
  <img src="docs/images/describe.png" width="240" alt="Describiendo el efecto observado">
  <img src="docs/images/catalog.png" width="240" alt="Catálogo de la comunidad">
</p>
-->

Acerca la varita a la parte trasera del teléfono y Wand Lighter le manda la misma secuencia NFC corta que usa NFC Tools para lanzar un efecto. Elige un efecto, acércala y mira cómo se enciende. Después apunta lo que viste, para que entre todos construyamos el catálogo de efectos.

## Funciones

- **Lanza** el efecto que elijas, o uno sorpresa, con un solo toque.
- **Describe** lo que hizo la varita: color, patrón de luz, vibración, un nombre y una nota.
- **Catálogo de la comunidad** con los efectos que otras personas han visto, revisado antes de publicarse.
- **Exporta** tus notas y el registro NFC en CSV o JSON.
- **Segura por diseño:** la app escribe una sola página del chip y rechaza los chips que no reconoce.
- **Laboratorio** para probar cualquier código byte a byte o por campos, y describir cada uno sobre la marcha.
- **Modo avanzado** con un diagnóstico de solo lectura y el registro completo de comandos.
- En español e inglés: sigue al teléfono, o elige uno en Ajustes.

## Requisitos

- Un teléfono Android con **NFC**, con Android 5.0 o más nuevo.
- Una **varita interactiva Gen 2** con chip NTAG I2C plus (1k o 2k).

## Instalar

1. Desde el teléfono, descarga `WandLighter-<versión>.apk` de la [última versión](../../releases/latest).
2. Ábrelo y, cuando Android lo pida, permite instalar apps desde tu navegador o gestor de archivos.
3. Abre Wand Lighter, lee el aviso de seguridad y acerca la varita.

Cada versión la compila y firma GitHub Actions directamente desde este repositorio. Las marcadas como *pre-release* son alfas y betas.

¿Prefieres compilarla tú? Mira [Compilar desde el código](#compilar-desde-el-código).

## Seguridad

Mandar un comando equivocado a una etiqueta NFC puede inutilizar la varita para siempre. Wand Lighter reduce ese riesgo todo lo posible:

- Solo escribe la **página 6** (los dos bytes del efecto). Hay un único comando de escritura en el código y su página es fija.
- Antes de mandar la contraseña solo hace lecturas, y **no la manda** si el chip no es un NTAG I2C plus o si su configuración cuenta los intentos fallidos para un bloqueo permanente.
- Si la varita rechaza la contraseña, no se escribe nada.
- El modo diagnóstico nunca escribe en la memoria.

Úsala bajo tu propio riesgo y mantén la varita quieta mientras lanzas.

## Privacidad y catálogo de la comunidad

Al describir un efecto se comparte, de forma anónima, con el catálogo de la comunidad. Puedes desactivarlo en Ajustes.

**Qué se envía** al describir un efecto: un id aleatorio de observación, un id aleatorio de instalación (uno nuevo al reinstalar), un id aleatorio por varita, los dos bytes del efecto, el color, el patrón y la vibración que viste, el nombre y la nota que escribiste, la fecha (sin hora), la versión de la app y el idioma de la app.

**Qué nunca se envía:** el UID, la contraseña ni el PACK de la varita, ni nada derivado de ellos, ni siquiera un hash. Lanzar nunca usa la red, y el registro NFC no sale del teléfono salvo que tú lo exportes.

- El servidor es `wand.miguelluna.cloud`, detrás de Cloudflare. Cloudflare, como proveedor de red, ve la IP de tu conexión; el servidor no la guarda ni la registra.
- Cada descripción llega a un buzón que se revisa antes de que algo aparezca en el catálogo. La app descarga el catálogo publicado como mucho cada 12 horas.
- Al desactivar el envío se descarta lo que aún no salió. **Borrar mis aportes enviados** pide al servidor borrar las descripciones de esta instalación que aún no se usaron; las que ya sirvieron para publicar un efecto pierden el nombre, la nota y el vínculo con tu instalación, y el efecto publicado se queda en el catálogo.
- El id de instalación, la tabla que relaciona el UID de cada varita con su id aleatorio, la cola de envío y la caché del catálogo quedan fuera de las copias de seguridad de Android.

Los textos completos (borradores): [Condiciones de uso](TERMS.es.md) · [Qué datos se guardan](PRIVACY.es.md).

## Cómo funciona

<details>
<summary>La secuencia NFC</summary>

1. `60` GET_VERSION y `30 E3` para leer la configuración (solo lectura, ver [Seguridad](#seguridad)).
2. `1B <PWD>` PWD_AUTH. En modo automático se comprueba que el PACK que devuelve la varita coincide con el derivado del UID.
3. `A2 06 6E 00 00 11` escribe el valor base en la página 6.
4. `A2 06 6E HI LO 11` escribe los dos bytes del efecto (HI, LO) en la página 6.
5. Una pausa de 500 ms con la conexión abierta.
6. `30 0A` quince veces, como en la secuencia probada.
7. `30 0A`, `30 0E`, `30 12` leen el EPC y comprueban que tiene 32 caracteres hexadecimales y empieza por `0934`.

Un ACK confirma que el chip aceptó la escritura, no que la varita se encendiera o vibrara.

</details>

<details>
<summary>La contraseña</summary>

La contraseña sale del UID con el método de [SlyFoy/Gen2Wand](https://github.com/SlyFoy/Gen2Wand): se toman los últimos cuatro bytes del UID en orden inverso (`uid[6] uid[5] uid[4] uid[3]`) y se hace XOR con la clave `62 6A B7 C1`. El PACK esperado es `[uid[2] XOR 51, uid[1] XOR 15]`.

Para un UID inventado `04:11:22:33:44:55:66` da la contraseña `04 3F F3 F2` y el PACK `73 04`.

- **Automática** (por defecto): se calcula para cada varita que acercas.
- Si una varita la rechaza, puedes probar **otra clave**.
- **Manual**: una contraseña fija de 4 bytes para una varita concreta.

</details>

## Compilar desde el código

Necesitas el Android SDK (`platforms;android-35`) y **JDK 17 o más nuevo**. El proyecto usa Gradle 9.9, Android Gradle Plugin 9.5, Kotlin 2.5 y Jetpack Compose con Material 3.

```bash
./gradlew assembleDebug        # Linux / macOS
gradlew.bat assembleDebug      # Windows
```

El APK queda en `app/build/outputs/apk/debug/app-debug.apk`.

Si tu `java` por defecto es anterior a 17, apunta `JAVA_HOME` a un JDK 17+ solo para compilar:

```powershell
$env:JAVA_HOME = "C:\ruta\a\jdk-17"; .\gradlew.bat assembleDebug
```

Si Gradle no encuentra el SDK, crea `local.properties` (con barras normales, también en Windows):

```properties
sdk.dir=C:/Users/TU_USUARIO/AppData/Local/Android/Sdk
```

### Tests

La lógica de contraseña y protocolo es Kotlin puro y se prueba contra una varita simulada:

```bash
./gradlew testDebugUnitTest
```

## Contribuir

- **Describe los efectos que veas.** Cada descripción ayuda a completar el catálogo.
- **¿No reconoce tu varita?** Si la app dice «Chip no reconocido» con una varita Gen 2, su chip no es un NTAG I2C plus. Ejecuta el diagnóstico en modo avanzado y abre un issue con el registro, exportado **censurado** (lo predeterminado), que oculta la contraseña y el PACK.
- Los reportes de errores y los pull requests son bienvenidos.

## Apoyar el proyecto

Si Wand Lighter te alegra el día, puedes invitarme un café:

<a href="https://ko-fi.com/miguelluna02"><img src="https://ko-fi.com/img/githubbutton_sm.svg" alt="Apóyame en Ko-fi" height="36"></a>

## Licencia

Wand Lighter es software libre bajo la [Licencia Pública General de GNU v3.0](LICENSE). Puedes usarla, estudiarla, compartirla y modificarla; si publicas una versión modificada, debe seguir bajo la misma licencia y con su código disponible.

## Aviso

Wand Lighter es un proyecto independiente hecho por fans. No está afiliado, respaldado ni relacionado con el fabricante de la varita ni con ningún parque temático. Todas las marcas pertenecen a sus dueños.
