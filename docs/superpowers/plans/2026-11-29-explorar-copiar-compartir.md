# Explorar · copiar y compartir exportaciones

## Goal

Dar acceso directo a guardar, copiar al portapapeles o compartir por el selector nativo de Android tanto el registro del protocolo como el libro de efectos, en CSV y JSON.

## Constraints

- Copiar, compartir y guardar usan los mismos serializadores probados.
- El registro protocolario conserva las redacciones de UID, contraseña y respuestas READ.
- Compartir usa Android Sharesheet con contenido de texto; no añade permisos de red ni envía datos automáticamente.
- Interfaz localizada en inglés y español, dentro del «Escaparate de noche».

## Steps

- [x] Añadir pruebas para las funciones de selección de formato/payload; RED confirmó las funciones aún inexistentes.
- [x] Añadir menú de acciones Guardar/Copiar/Compartir por formato en las dos secciones.
- [x] Mostrar confirmación al copiar y manejar fallo al abrir el selector de compartir.
- [x] Ejecutar suite y `assembleDebug` con JDK 17 (63 tests, 0 fallos; BUILD SUCCESSFUL).
- [x] Capturar las vistas del emulador a escala normal, font_scale 1.3 y Sharesheet de Android.
- [x] Ejecutar impeccable-finish-reviewer. Veredicto `fix` por una semilla inválida preexistente en el contrato de superficie; el revisor confirma que las acciones y capturas de esta tarea coinciden con la dirección. No alteré el contrato porque es una corrección de dirección ajena a esta tarea.
- [x] Crear un commit en rama nueva; no hacer merge a `master`.
