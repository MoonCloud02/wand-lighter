# NFC Official Alignment Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Añadir validación PACK, espera explícita y diagnóstico EPC sin retirar la secuencia probada.
**Architecture:** Lógica pura Kotlin en protocolo y sesión; NfcA y Compose existentes sin nuevas pantallas. Resultado EPC independiente del ACK de escritura; espera inyectada para tests rápidos.
**Tech Stack:** Kotlin 2.1, Android/AGP 8.8, Gradle wrapper 8.12, JUnit 4.
**Spec:** `docs/superpowers/specs/2026-12-07-nfc-official-alignment-design.md`

## Global Constraints
- Página WRITE fija 6; mantener base, efecto y 15 READ p0A.
- PACK esperado solo para PasswordSource.FromUid; preservar modo Fixed.
- Espera predeterminada 500 ms; parámetro de código 0..5000 ms, sin ajuste visual.
- Conservar GET_VERSION, KNOWN_VERSIONS y AUTHLIM; no añadir dependencias.
- No escribir hardware, abrir la varita, ejecutar barridos ni cambiar códigos durante verificación.
- Respetar cambios preexistentes en .gitignore, launcher, gradlew y documentación no relacionada.
- No commits ni cambios de rama hasta que Miguel los solicite; revisar diffs al terminar cada tarea.

## Review Focus
- PACK de dos bytes incorrectos debe impedir escrituras automáticas, pero no alterar el modo manual.
- EPC fallido tras ACK debe seguir siendo fallo de identificación, no prueba de fallo físico.
- EPC solo lectura no puede enviar PWD_AUTH ni WRITE.
- Espera válida y orden garantizados incluso sin ACK; parámetros inválidos deben fallar antes de comandos.
- EPC en logs nuevos no debe escapar a redacción de CSV/JSON cuando esté activada; exportación sin censura sigue disponible.

### Task 1: Validación PACK automática
**Files:** `app/src/main/java/com/wand/lighter/WandPassword.kt`, `WandProtocol.kt`; tests `app/src/test/java/com/wand/lighter/WandPasswordTest.kt`, `WandProtocolTest.kt`, `cast/WandSessionTest.kt`.
**Interfaces:** Añadir `WandPassword.expectedPack(uid: ByteArray): ByteArray`, UID exactamente 7 bytes. Conservar tipos de resultado; PACK incorrecto produce AuthResult.Rejected.
- [ ] Añadir tests: UID 04 B0 6E 7A 0E 14 90 → PACK 3F A5; UID inválido rechazado; FakeWand(pack=00 00) rechazado en FromUid sin A2; Fixed conserva aceptación de dos bytes arbitrarios.
- [ ] Ejecutar tests y comprobar fallo por comportamiento ausente; implementar fórmula XOR 51/15 y comprobación de primeros dos bytes en modo automático (conservar tamaño exacto 2 actual).
- [ ] Ejecutar tests de contraseña/protocolo/sesión, revisar diff de tarea.

### Task 2: Lector EPC sin efectos laterales
**Files:** crear `app/src/main/java/com/wand/lighter/WandEpc.kt` y `app/src/test/java/com/wand/lighter/WandEpcTest.kt`.
**Interfaces:** `sealed interface EpcResult` con `Valid(value: String)`, `Invalid`, `ReadFailed(page: Int)`; `WandEpc.read(t: Transceiver): EpcResult`.
- [ ] Escribir tests con transceiver de memoria que responde READ 0A/0E/12: EPC de muestra 09340404b06e7a0e1490000006250000 normalizado; prefijo incorrecto, caracteres no hex y no ASCII inválidos; null/NAK/respuesta distinta de 16 bytes → ReadFailed y parada temprana. Verificar lista completa de comandos exclusivamente 30 0A / 30 0E / 30 12.
- [ ] Observar tests fallar, implementar concatenación 48 bytes, slice [3,35), ASCII estricto y regex ^0934[0-9A-Fa-f]{28}$ con mayúsculas Locale.ROOT.
- [ ] Ejecutar tests y revisar diff.

### Task 3: Sesión, espera y registro privado
**Files:** `cast/WandSession.kt`, `cast/RecordingTransceiver.kt`, `ui/WandViewModel.kt`, `spells/SpellExport.kt`; tests `cast/WandSessionTest.kt`, `spells/SpellExportTest.kt`.
**Interfaces:** Añadir `epc: EpcResult? = null` a CastOutcome.Sent y DiagnosticOutcome.Done para compatibilidad con consumidores. `WandSession.cast(..., pauseAfterWriteMs: Long = 500, wait: (Long) -> Unit = { Thread.sleep(it) })`; validar rango al inicio. Añadir `RecordingTransceiver.recordEpc(result: EpcResult)` como evento de diagnóstico explícito con cmd `EPC`, label fijo sin datos privados y resp con EPC/estado; redacción de resp para cmd EPC cuando redactSensitive=true.
- [ ] Tests red: línea temporal escrituras → wait(500) → 15 lecturas → 3 lecturas EPC; parámetro 0 y 5000 aceptados, -1 y 5001 rechazados antes de cualquier comando; sin esperas ni escrituras tras auth rechazada. Inyectar wait vacío en tests existentes.
- [ ] Tests red: ACK con EPC inválido mantiene confirmed=true; NAK con EPC fallido mantiene confirmed=false; diagnose usa lector sin añadir WRITE. Ajustar simulador si hace falta para responder bloques EPC sin falsear pruebas de autenticación.
- [ ] Tests red: recordEpc muestra valor local; exportación CSV/JSON censura valor con redacción y lo conserva sin censura; etiquetas siempre fijas.
- [ ] Implementar espera y EPC conservando base y 15 lecturas. Conectar registro EPC desde ViewModel con resultado tipado tras cast/diagnose, sin añadir pantallas ni sustituir estados existentes de tag perdido. No registrar identificadores en etiquetas.
- [ ] Ejecutar suite completa y revisar diff.

### Task 4: Documentación y APK verificable
**Files:** `README.md`; raíz `../FINDINGS.md`; notas de verificación en este plan.
- [ ] Documentar PACK automático, espera 500 ms, EPC, compatibilidad por KNOWN_VERSIONS y diferencia ACK/efecto físico; corregir inferencia de app exclusivamente lectora en FINDINGS sin atribuir a 2026.10.1 el comportamiento de 2026.12.1.
- [ ] Ejecutar wrapper con JDK compatible instalado: `testDebugUnitTest assembleDebug`. Si JDK 25 no funciona con Gradle 8.12, localizar JDK 17/21 existente antes de instalar nada.
- [ ] Parsear XML JUnit para contar tests/fallos/errores/omitidos; verificar APK producido y SHA-256. Revisar `git diff --check`, diff completo y estado contra línea base.
- [ ] Entregar APK por MEDIA con cambios verificados y prueba física pendiente. Luego discutir mapeo: extracción de catálogo oficial vs experimentación estructurada vs firmware, sin prometer cobertura total ni lanzar barridos.

## Resultado de ejecución

Implementación conservadora terminada en el checkout existente, sin commits ni integración de ramas. Cambios preexistentes preservados. PACK automático, espera y EPC tienen pruebas unitarias y de integración.

- `JAVA_HOME=C:/Users/migue/.jdks/jdk-17.0.21.1+2 ./gradlew testDebugUnitTest assembleDebug`: exit 0.
- JUnit XML: **83 tests, 0 failures, 0 errors, 0 skipped**.
- `git diff --check`: exit 0; avisos de conversión LF/CRLF, no errores de whitespace.
- Revisión independiente: Opus bloqueado por cuota semanal; fallback explícito Codex `gpt-6.2-sol`, esfuerzo `high`. Detectó un hallazgo Important: tag perdido durante EPC ocultaba el ACK. Corregido mediante prueba RED→GREEN y suite completa verde. No pendientes menores reportados.
- El ACK previo ahora se conserva en pantalla e historial aunque falle el EPC; sin ACK, pérdida de tag sigue mostrando Moved. Esto preserva la distinción entre escritura reconocida y efecto físico observado.
- APK final: 16832299 bytes; SHA-256 `5696a8969b010515a3ececbd80c9eebf6b8c26e465676dbd938d2374868ac4f0`.
- Pendiente: prueba manual en varita. No se ejecutó ningún comando sobre hardware.

## Self-review
Cobertura: PACK en tarea 1, EPC en 2, tiempo/integración/privacidad en 3, documentación/build en 4. Se preservan tipos existentes mediante parámetros predeterminados; el fallo de PACK se adapta a Rejected ya manejado por la UI. Se conserva la secuencia original y no se introduce configuración visual.
