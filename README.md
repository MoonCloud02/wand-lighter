# Wand Lighter

App Android nativa que enciende una varita interactiva Gen 2 (chip NTAG I2C Plus) por NFC,
replicando la secuencia que funciona en NFC Tools. Sirve para cualquier varita Gen 2: la
contraseña se calcula del UID de cada una.

## Qué hace
1. `60` — GET_VERSION y `30 E3` — lectura de la configuración (solo lectura, ver *Modo seguro*).
2. `1B <PWD>` — PWD_AUTH (la varita responde el PACK, p. ej. `3F A5`).
3. `A2 06 6E 00 00 11` — write base a la página 6.
4. `A2 06 6E HI LO 11` — write de los dos bytes del efecto (HI, LO) a la página 6.
5. `30 0A` ×15 — lecturas de la página 0A (igual que el batch del video).

## Contraseña automática
La contraseña se deriva del UID con el método de `external/Gen2Wand/Gen2PswdCalc.py`:
se toman los últimos 4 bytes del UID en orden inverso (`uid[6] uid[5] uid[4] uid[3]`) y se
hace XOR con KEY = `62 6A B7 C1`. Para el UID `04:B0:6E:7A:0E:14:90` da `F2 7E B9 BB`,
confirmado por el PACK real de la varita.

- **Automática** (por defecto): se calcula para cada varita que se acerca.
- Si la varita rechaza la contraseña, se puede probar **otra KEY** (botón *Por defecto* para volver).
- **Manual**: contraseña fija de 4 bytes, para una varita concreta.

## Modo seguro
- La app SOLO escribe la página 6 (bytes HI/LO). Hay un único constructor de comandos WRITE
  y la página va fija; además solo se puede llamar con un PWD_AUTH aceptado.
- Antes de mandar la contraseña solo envía lecturas, y **no la manda** si:
  - el chip no responde a GET_VERSION con la versión conocida de la varita Gen 2
    (`00 04 04 05 02 02 13 03`, NTAG I2C plus 1k), o
  - la configuración (AUTHLIM en la página E4) limita los intentos de contraseña: con
    AUTHLIM ≠ 0, contraseñas equivocadas cuentan para un bloqueo permanente.
- Si la contraseña es rechazada, no se envía ninguna escritura.
- El modo diagnóstico solo lee.

Si tu varita es Gen 2 y la app dice "chip no reconocido", corre el modo diagnóstico y comparte
el log: hay que agregar su GET_VERSION a `KNOWN_VERSIONS` en `WandProtocol.kt` tras verificarlo.

## Características
- Interfaz Jetpack Compose + Material 3 en español e inglés.
- Pantalla Lanzar con hechizo sorpresa, selección de código y registro local de efectos por describir.
- Hoja Describir con color, patrón, vibración, nombre y nota; exportación del registro NFC y las notas de efectos a CSV/JSON mediante el selector del sistema.
- La exportación del registro NFC redacta PWD_AUTH/PACK y todas las respuestas READ para que el UID y el volcado NDEF no salgan del teléfono.
- Ajustes de contraseña automática o manual, modo avanzado y aviso de riesgo.
- Diagnóstico NFC de solo lectura y registro de comandos en modo avanzado.
- Catálogo y Favoritos aparecen como secciones en preparación en esta versión alfa.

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

## Advertencia
Mandar comandos equivocados a la etiqueta NFC puede inutilizar la varita. Esta app está
acotada a escribir solo la página 6 con el comando ya verificado, pero úsala bajo tu propio riesgo.
