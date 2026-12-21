# Condiciones de uso

> **Borrador** · No es definitivo. Escrito para un proyecto de aficionado y pendiente de revisión por el autor.

English: [TERMS.md](TERMS.md)

## Qué es esto

Wand Lighter es un proyecto independiente de la comunidad. No tiene relación con el fabricante de la varita ni con el parque, y no es su app oficial.

## Sin garantía

La app es software libre bajo la [Licencia Pública General de GNU v3.0](LICENSE) y no tiene garantía de ningún tipo. Se ofrece tal como está.

## El riesgo de escribir en la varita

Mandar un comando equivocado a una etiqueta NFC puede inutilizar la varita para siempre. La app reduce ese riesgo, pero no puede eliminarlo.

- Solo escribe la **página 6** (los dos bytes del efecto).
- Solo identifica y lee el chip antes de mandar la contraseña. No la manda si el chip no es un NTAG I2C plus o si cuenta los intentos fallidos para un bloqueo permanente.
- El modo diagnóstico nunca escribe.
- Nunca se adivinan contraseñas. La app deriva la contraseña del UID de la varita y, si tú lo eliges, prueba una clave o una contraseña que introduces en el modo avanzado.

## Tu responsabilidad

Usas la app bajo tu propio riesgo. Mantén la varita quieta mientras lanzas. El autor no se hace responsable de una varita que deje de funcionar.

## Compartir descripciones

Al describir un efecto se comparte de forma anónima con el catálogo de la comunidad, salvo que lo desactives en Ajustes. Cada descripción se revisa antes de publicar nada. Al compartir, aceptas que el nombre y la nota que escribas puedan publicarse, editados o no, en el catálogo de la comunidad. Qué se envía y qué no se explica en [PRIVACY.es.md](PRIVACY.es.md).
