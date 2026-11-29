# Explorar · controles HI/LO

## Goal

En modo avanzado, permitir elegir los dos bytes HI y LO de un efecto mediante sliders en vez de exigir que se escriban en hexadecimal.

## Constraints

- Mantener Material 3, el diseño «Escaparate de noche» y localización EN/ES.
- Mostrar HI y LO como valores hexadecimales y permitir todos los valores `00`–`FF`.
- Los bytes siguen afectando solo a la escritura existente de la página 6.
- No cambiar el registro/exportación hasta resolver cómo mostrar lecturas READ sin sacar UID ni contraseña del teléfono.

## Steps

- [x] Añadir test de rango/normalización; ejecutar antes de implementar y confirmar RED por referencia sin resolver a `sliderByte`.
- [x] Implementar selectores Material 3 para HI y LO, inicializados con la selección actual.
- [x] Ejecutar suite y compilación con JDK 17 (`testDebugUnitTest assembleDebug`: BUILD SUCCESSFUL).
- [ ] Capturar la hoja en emulador y hacer la revisión visual final; el entorno no permite acceder a `adb`.
- [x] Crear un commit para esta tarea; no hacer merge a `master`.
