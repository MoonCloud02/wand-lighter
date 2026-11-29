# Registro avanzado sin censura

## Goal

Permitir que el usuario habilite explícitamente exportaciones, copias y compartidos completos del registro NFC en modo avanzado, conservando la redacción como valor inicial.

## Constraints

- El control completo solo aparece en modo avanzado y comienza desactivado.
- Cuando se activa, CSV/JSON, portapapeles y Sharesheet incluyen todos los comandos y respuestas, incluidos UID, PWD_AUTH/PACK y READ.
- Mostrar una advertencia clara antes de compartir datos sin censurar.
- No cambia el diagnóstico de solo lectura ni las reglas de escritura/authenticación del chip.
- Actualizar PRODUCT.md con la nueva preferencia de privacidad explícita.

## Steps

- [x] Añadir test RED; falló al compilar por la API con `redactSensitive` aún inexistente.
- [x] Añadir soporte de serialización segura por defecto y modo sin censura opt-in.
- [x] Añadir interruptor avanzado localizado y conectarlo a copiar, guardar y compartir.
- [x] Actualizar PRODUCT.md y el plan de Explorar con la nueva decisión de privacidad.
- [x] Ejecutar suite/assembleDebug con JDK 17: 64 tests, 0 fallos; captura normal y font_scale 1.3.
- [x] Ejecutar impeccable-finish-reviewer; veredicto `fix` por la semilla inválida preexistente `SEED UNKNOWN` del contrato de dirección. No se cambió el contrato ajeno a esta tarea.
- [x] Crear commit `b9a85dc` en rama nueva; no hacer merge a principal sin pedirlo.
