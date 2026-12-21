# Product

<!-- impeccable:product-schema 1 -->

## Platform

android

## Stack

Kotlin + **Jetpack Compose + Material 3** (AndroidX permitido; decidido 2026-11-28, reemplaza la regla anterior "sin AndroidX"). La capa NFC/protocolo (`WandProtocol`, `WandPassword`, `Hex`) sigue siendo Kotlin puro con tests.

## Users

Dos públicos primarios, confirmados por el autor (2026-11-28):

- **Dueños casuales** de una varita interactiva Gen 2: quieren encenderla en casa, elegir un efecto con nombre y que funcione con un toque. No necesitan ver bytes.
- **Investigadores / tinkerers** (como el autor): mapean qué hace cada valor HI/LO, hacen barridos, anotan cada toque, leen volcados del chip y exportan logs.

La app es simple por defecto y un **modo avanzado** revela hex, barrido, logs y diagnóstico.

Sin entrar al modo avanzado, un dueño casual puede: elegir de una **galería de efectos** con nombre, guardar y repetir **favoritos**, pedir un **efecto sorpresa** y **contar qué hizo** la varita en lenguaje simple (aporte al mapa).

## Product Purpose

Wand Lighter enciende la varita interactiva "Second Generation" (luz + vibración) desde un teléfono Android por NFC, sin contraseña manual, y permite a la comunidad descubrir, nombrar y compartir qué efecto produce cada valor.

Éxito: cualquier varita Gen 2 funciona al primer toque; los efectos tienen nombre y se comparten; ninguna varita queda inutilizada.

## Positioning

Hasta noviembre de 2026 no se encontró ningún proyecto público que controle esta varita fuera del parque. Wand Lighter escribe el registro de control (página 6) con contraseña derivada del UID de cada varita, detrás de una compuerta de seguridad, y une los hallazgos de todos en un mapa de efectos comunitario.

## Operating Context

- Se usa sosteniendo la varita contra la parte trasera del teléfono: una mano ocupada y el toque debe quedarse quieto ~1 s. Los toques fallan a menudo si la varita se mueve (observado en el log del 2026-11-28).
- Cada toque es un evento discreto: el resultado (enviado, rechazado, bloqueado, sin confirmar) debe leerse de un vistazo.
- Los investigadores pasan los logs al PC o a otros (copiar, exportar CSV/JSON).

## Capabilities and Constraints

- Android nativo, UI en Jetpack Compose (Material 3) en una sola Activity. minSdk 24.
- **Encender la varita nunca exige cuenta ni Internet.** Lo comunitario (mapa, envíos) puede pedir red, siempre opcional.
- Protocolo confirmado: GET_VERSION de un NTAG I2C plus (1k `00 04 04 05 02 02 13 03` o 2k; se acepta toda la familia, cualquier tamaño o versión mayor) → READ E3 (AUTH0, ACCESS/AUTHLIM) → `1B` PWD (UID invertido XOR KEY `62 6A B7 C1`) → PACK → `A2 06 6E 00 00 11` + `A2 06 6E HI LO 11`.
- **Invariantes de seguridad (no negociables):** solo se escribe la página 6; el diagnóstico solo lee; no se intenta contraseña si el chip no es un NTAG I2C plus o AUTHLIM ≠ 0; aviso visible del riesgo de inutilizar la varita.
- Idiomas: **español + inglés**, siguiendo el idioma del teléfono.
- Mapa comunitario: **servidor propio** (decidido 2026-11-28). Se sirve desde `wand.miguelluna.cloud` y Miguel revisa lo recibido antes de publicarlo en el catálogo. Abierto: identidad/cuentas, uso sin conexión. Requiere el permiso de Internet.
- Vocabulario: efecto, toque, barrido, HI/LO, KEY, PWD, PACK, AUTHLIM, página 6.
- Distribución: APK firmado en las versiones de GitHub (repo público `MoonCloud02/wand-lighter`, licencia GPL-3.0); el servidor vive en un repo privado aparte. Play Store queda sin decidir.

## Brand Commitments

- Nombre actual: **Wand Lighter**.
- Proyecto de la comunidad, sin relación con el fabricante ni con el parque: la UI no usa nombres, logos, tipografías ni imágenes de Universal ni de la franquicia, y **no debe poder confundirse con la app oficial del parque** (confirmado 2026-11-28).
- Lo temático no está vetado: el autor no marcó "parecer un juguete" ni "herramienta técnica fría" como problemas.

## Evidence on Hand

- Reales: UID `04:B0:6E:7A:0E:14:90`, PWD `F2 7E B9 BB`, PACK `3F A5`, efecto HI `10` LO `10` = patrón + vibración; efecto `DE/10` = pulsos naranjas/rosados sin vibración (confirmado por el usuario el 2026-11-29); volcados del chip (`../evidence/`), registro de efectos en curso (`../color-map.md`), `../FINDINGS.md`.
- El catálogo comunitario empieza con los efectos del registro propio (sin conteo de varitas) y crece con lo que Miguel publica desde `wand.miguelluna.cloud`; la app nunca inventa reportes, conteos ni efectos ajenos.

## Product Principles

1. **Nunca inutilizar una varita.** Las invariantes de seguridad ganan a cualquier función o atajo.
2. **Simple primero, profundidad a pedido.** Un dueño casual nunca necesita ver hex; un investigador siempre puede llegar al byte crudo.
3. **Cada toque enseña algo.** Todo toque puede convertirse en un efecto anotado, y todo efecto anotado puede llegar al mapa comunitario.
4. **Estado honesto.** Se informa lo que respondió el chip, en lenguaje claro; nunca se declara éxito sin confirmación.
5. **Privacidad por defecto, depuración a elección:** Las descripciones de efectos se comparten con el catálogo comunitario, de forma anónima, salvo que la persona lo desactive en Ajustes. Los registros del protocolo siguen sin salir del teléfono sin una acción explícita. Copias y exportaciones del registro del protocolo censuran UID, PWD_AUTH/PACK y respuestas READ por defecto. En modo avanzado, el usuario puede activar «Incluir datos sin censurar»; con esa opción, copiar, guardar o compartir incluye todos los bytes, incluidos UID, autenticación y lecturas. Compartir el registro del protocolo fuera del teléfono siempre requiere una acción explícita del usuario.

## Accessibility & Inclusion

- Uso con una mano (la otra sostiene la varita): controles principales al alcance del pulgar *(inferido del contexto de uso)*.
- Bilingüe español/inglés.
