# Wand Lighter

App Android nativa que enciende una varita interactiva Gen 2 (chip NTAG I2C Plus) por NFC,
replicando la secuencia que funciona en NFC Tools. Verificada con la varita del autor;
solo acepta las revisiones de chip incluidas en `KNOWN_VERSIONS`. La contraseña se calcula del UID.

## Qué hace
1. `60` — GET_VERSION y `30 E3` — lectura de la configuración (solo lectura, ver *Modo seguro*).
2. `1B <PWD>` — PWD_AUTH; en modo automático se valida el PACK derivado del UID.
3. `A2 06 6E 00 00 11` — write base a la página 6.
4. `A2 06 6E HI LO 11` — write de los dos bytes del efecto (HI, LO) a la página 6.
5. Espera explícita de **500 ms** manteniendo la conexión abierta. Parámetro interno `pauseAfterWriteMs` entre 0 y 5000; sin nuevo ajuste visual.
6. `30 0A` ×15 — se conservan las lecturas del batch probado.
7. `30 0A`, `30 0E`, `30 12` — lectura de EPC y validación de sus 32 caracteres hexadecimales con prefijo `0934`. El evento `EPC validation` aparece en el registro avanzado.

El ACK confirma la respuesta a la escritura, no que se haya observado luz o vibración. Un EPC
inválido o no disponible se registra por separado y no borra el resultado de escritura.

## Contraseña automática
La contraseña se deriva del UID con el método de `external/Gen2Wand/Gen2PswdCalc.py`:
se toman los últimos 4 bytes del UID en orden inverso (`uid[6] uid[5] uid[4] uid[3]`) y se
hace XOR con KEY = `62 6A B7 C1`. Para el UID `04:B0:6E:7A:0E:14:90` da `F2 7E B9 BB`,
confirmado por el PACK real de la varita.

- **Automática** (por defecto): se calcula para cada varita que se acerca.
- Si la varita rechaza la contraseña, se puede probar **otra KEY** (botón *Por defecto* para volver).
- **Manual**: contraseña fija de 4 bytes, para una varita concreta; conserva el criterio anterior de respuesta PACK de exactamente dos bytes, sin imponer el esquema automático.
- **PACK automático**: `[UID[2] XOR 0x51, UID[1] XOR 0x15]`; para la varita documentada da `3F A5`. Un PACK distinto impide escribir, aunque tenga dos bytes. No prueba originalidad del chip.

## Modo seguro
- La app SOLO escribe la página 6 (bytes HI/LO). Hay un único constructor de comandos WRITE
  y la página va fija; además solo se puede llamar con un PWD_AUTH aceptado.
- Antes de mandar la contraseña solo envía lecturas, y **no la manda** si:
  - el chip no responde a GET_VERSION con la versión conocida de la varita Gen 2
    (`00 04 04 05 02 02 13 03`, NTAG I2C plus 1k), o
  - la configuración (AUTHLIM en la página E4) limita los intentos de contraseña: con
    AUTHLIM ≠ 0, contraseñas equivocadas cuentan para un bloqueo permanente.
- Si la contraseña es rechazada, no se envía ninguna escritura.
- El modo diagnóstico no escribe memoria; incluye autenticación para las lecturas existentes y añade la validación de EPC. El lector independiente `WandEpc.read` solo envía READ y no necesita autenticar.

Si tu varita es Gen 2 y la app dice "chip no reconocido", corre el modo diagnóstico y comparte
el log: hay que agregar su GET_VERSION a `KNOWN_VERSIONS` en `WandProtocol.kt` tras verificarlo.

## Características
- Interfaz Jetpack Compose + Material 3 en español e inglés.
- Pantalla Lanzar con hechizo sorpresa, selección de código y registro local de efectos por describir.
- Hoja Describir con color, patrón, vibración, nombre y nota; exportación del registro NFC y las notas de efectos a CSV/JSON mediante el selector del sistema.
- La exportación del registro NFC, con redacción activada (predeterminada en el exportador), censura PWD_AUTH/PACK, respuestas READ y el evento EPC. La opción sin censura conserva esos datos: no compartir ese archivo públicamente.
- Ajustes de contraseña automática o manual, modo avanzado y aviso de riesgo.
- Diagnóstico NFC de solo lectura y registro de comandos en modo avanzado.
- Catálogo y Favoritos aparecen como secciones en preparación en esta versión alfa.

## Privacidad y catálogo comunitario
- Al describir un efecto (y con el envío activado, que es lo predeterminado) se manda una observación anónima: un id aleatorio de observación, un `installId` aleatorio (se regenera al reinstalar), un `wandId` aleatorio por varita, los bytes HI y LO del efecto, el color, patrón y vibración observados, el nombre y la nota que escribiste, la fecha (aaaa-mm-dd, sin hora), la versión de la app y el idioma.
- Nunca se envía el UID, la contraseña (PWD) ni el PACK de la varita, ni nada derivado de ellos (ni siquiera un hash). Los registros del protocolo no salen del teléfono sin una acción explícita. Lanzar un efecto nunca usa la red.
- El servidor es `https://wand.miguelluna.cloud`, detrás de Cloudflare, que como proveedor de red ve la IP de la conexión; el servidor no la guarda ni la registra. Las observaciones llegan a un buzón que Miguel revisa antes de publicar nada en el catálogo; la app descarga el catálogo publicado como máximo cada 12 horas.
- En Ajustes puedes desactivar el envío (activado por defecto); al hacerlo se descarta lo que aún no se envió. «Borrar mis aportes enviados» pide al servidor borrar las observaciones de esta instalación que aún no se usaron; las que ya sirvieron para publicar un efecto pierden el nombre, la nota y el vínculo con esta instalación, y el efecto publicado se queda en el catálogo.
- El id de instalación, la tabla que relaciona el UID de cada varita con su id aleatorio, la cola y la caché del catálogo quedan fuera de las copias de seguridad de Android. El cuaderno de efectos sí entra en la copia y guarda con cada efecto el id aleatorio de la última varita que lo lanzó; ese id no está ligado al UID.

## Compilar
Requiere el Android SDK (platforms;android-35) y **JDK 17 o más nuevo**. El proyecto usa
Gradle 8.12, Android Gradle Plugin 8.8.0, Kotlin 2.1 y Jetpack Compose con Material 3.

```
./gradlew assembleDebug        # Linux/macOS
gradlew.bat assembleDebug      # Windows
```

Si tu `java` por defecto no es JDK 17+, apunta `JAVA_HOME` a un JDK compatible solo para el build, p. ej. en PowerShell:
```
$env:JAVA_HOME = "C:\ruta\a\jdk-17"; .\gradlew.bat assembleDebug
```

El APK queda en `app/build/outputs/apk/debug/app-debug.apk`.

Si Gradle no encuentra el SDK, crea un archivo `local.properties` con (barras normales, también en Windows):
```
sdk.dir=C:/Users/TU_USUARIO/AppData/Local/Android/Sdk
```

## Tests
La lógica de contraseña y protocolo (`Hex`, `WandPassword`, `WandProtocol`) es Kotlin puro y
tiene tests unitarios con una varita simulada:
```
gradlew.bat testDebugUnitTest
```

## Apoyar el proyecto

Si Wand Lighter te sirve, puedes invitarme un café en [Ko-fi](https://ko-fi.com/miguelluna02).

## Advertencia
Mandar comandos equivocados a la etiqueta NFC puede inutilizar la varita. Esta app está
acotada a escribir solo la página 6 con el comando ya verificado, pero úsala bajo tu propio riesgo.
