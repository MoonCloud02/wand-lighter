# Wand Lighter

App Android nativa que enciende una varita interactiva Gen 2 (chip NTAG I2C Plus) por NFC,
replicando la secuencia que funciona en NFC Tools.

## Qué hace
1. `1B F2 7E B9 BB` — PWD_AUTH (la varita responde el PACK `3F A5`).
2. `A2 06 6E 00 00 11` — write base a la página 6.
3. `A2 06 6E HI LO 11` — write de los dos bytes de color (HI, LO) a la página 6.
4. `30 0A` ×15 — lecturas de la página 0A (igual que el batch del video).

La contraseña se deriva del UID con el método de `external/Gen2Wand/Gen2PswdCalc.py`
(KEY = `62 6A B7 C1`, XOR con los últimos 4 bytes del UID invertidos). Para el UID
`04:B0:6E:7A:0E:14:90` da `F2 7E B9 BB`, confirmado por el PACK real de la varita.

La app SOLO escribe la página 6 (bytes HI/LO). No toca ninguna otra página del chip.

## Características
- Deslizadores HI / LO (color libre, 0–255 cada uno).
- Guardar / cargar / borrar combinaciones de color favoritas.
- Campo de contraseña editable (por si se prueba con otra varita).

## Compilar
Requiere JDK 11+ y el Android SDK (platforms;android-33, build-tools;33.0.2).

```
./gradlew assembleDebug        # Linux/macOS
gradlew.bat assembleDebug      # Windows
```

El APK queda en `app/build/outputs/apk/debug/app-debug.apk`.

Si Gradle no encuentra el SDK, crea un archivo `local.properties` con:
```
sdk.dir=RUTA_DE_TU_ANDROID_SDK
```

## Advertencia
Mandar comandos equivocados a la etiqueta NFC puede inutilizar la varita. Esta app está
acotada a escribir solo la página 6 con el comando ya verificado, pero úsala bajo tu propio riesgo.
