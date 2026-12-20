# Alineación NFC con el APK oficial — diseño corto

Estado: aprobado por Miguel mediante «Aprobar el diseño conservador».

## Objetivo
Aprovechar la evidencia estática de Universal Orlando 2026.12.1 para mejorar consistencia y diagnóstico de Wand Lighter sin perder la secuencia que ya produjo efectos físicos. Kotlin/Android y arquitectura existentes; sin nuevas dependencias ni pantallas.

## Enfoques
- Recomendado: cambios conservadores. Mantener escritura de base y efecto; añadir PACK esperado en modo automático, espera explícita y lectura EPC. Preservar las 15 lecturas existentes en esta primera versión para no mezclar la mejora de diagnóstico con retirar pasos probados.
- Alternativa no recomendada ahora: replicar exactamente la operación Android oficial, retirando base y reemplazando las 15 lecturas. Simplifica el flujo, pero su equivalencia física aún no está probada y no conocemos llamadas adicionales desde Flutter.

La selección del enfoque conservador fue aprobada por Miguel.

## Comportamiento
1. Conservar los controles GET_VERSION, AUTHLIM y página de escritura fija 6.
2. En PasswordSource.FromUid, tras PWD_AUTH comprobar PACK esperado: [UID[2] XOR 0x51, UID[1] XOR 0x15]. Un PACK incorrecto impide todas las escrituras. Mantener sin cambios el criterio actual del modo Fixed; no inferir que una contraseña manual implica el esquema de PACK oficial.
3. Mantener escritura base y efecto. Tras intentar la escritura del efecto, esperar 500 ms con conexión NFC abierta; parámetro interno acotado y mecanismo de espera inyectable para tests. No añadir ajustes visuales en esta entrega.
4. Mantener las 15 lecturas posteriores existentes. Añadir lectura EPC mediante READ 0A/0E/12 (páginas decimales 10/14/18), exigir respuestas de 16 bytes, concatenar 48 bytes, extraer [3,35), decodificar ASCII y validar ^0934[0-9A-Fa-f]{28}$ tras normalizar a mayúsculas.
5. La lectura EPC será reutilizable sin autenticación ni escrituras. Usarla en el lanzamiento y en diagnóstico. EPC ausente, inválido o lectura fallida no borra el resultado de escritura ni se traduce en prueba de que no hubo efecto: registrar diagnóstico independiente. Conservar el tratamiento de pérdida de tag existente y no presentar el ACK como confirmación de luz/vibración.
6. Exponer EPC y resultado de validación en el registro avanzado existente, sin nuevas pantallas; preservar las reglas de privacidad que realmente implemente la exportación. Evitar filtrar el identificador mediante nuevas etiquetas de comandos o metadatos que el exportador no redacte.
7. Actualizar documentación para distinguir evidencia del APK, observaciones físicas y compatibilidad limitada por KNOWN_VERSIONS.

## Verificación
TDD para PACK incorrecto/correcto y modo manual, orden y duración solicitada de espera, EPC válido/inválido/truncado/no disponible, y ausencia de escrituras en lectura independiente. Ejecutar suite completa testDebugUnitTest y compilar assembleDebug. Entregar APK con ruta exacta. La comprobación física queda para Miguel; no conectar ni escribir hardware automáticamente.

## Exclusiones
No modificar mapas de efectos ni inferencias de color. No barridos automáticos, nuevos códigos de efecto, registros de configuración ni intentos de contraseña repetidos. No cambios a los archivos previamente modificados por el usuario salvo necesidad explicitada.

## Investigación posterior de efectos
Separada de esta implementación: evaluar una extracción de constantes/catálogos desde la app oficial (puede revelar solo un subconjunto), experimentos físicos estructurados con valores ya acotados, o identificación/lectura del firmware del MCU con autorización específica. Ninguna de estas vías garantiza conocer todos los efectos de una vez. No implementar un explorador ni ensayar códigos durante esta entrega.
