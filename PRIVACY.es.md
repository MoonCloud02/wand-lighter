# Qué datos se guardan

> **Borrador** · No es definitivo. Escrito para un proyecto de aficionado y pendiente de revisión por el autor.

English: [PRIVACY.md](PRIVACY.md)

## En tu teléfono

Tu cuaderno (los efectos que describiste y lanzaste) y tus preferencias se quedan en tu teléfono. Lanzar nunca usa la red, y el registro NFC no sale del teléfono salvo que tú lo exportes.

## Qué se envía al compartir

Al describir un efecto se comparte, de forma anónima, con el catálogo de la comunidad. Puedes desactivarlo en Ajustes. Se envía:

- los dos bytes del efecto (HI y LO) y el color, el patrón y la vibración que marcaste;
- el nombre y la nota que escribiste;
- un id aleatorio de observación y un id aleatorio de instalación (uno nuevo al reinstalar);
- un id aleatorio por varita, que no se deriva del UID de la varita;
- la fecha (sin hora), la versión de la app y el idioma de la app.

## Qué nunca se envía

- Tu nombre, una cuenta ni tu ubicación.
- El UID, la contraseña ni el PACK de la varita, ni nada derivado de ellos, ni siquiera un hash.
- Datos crudos del chip.

## Adónde va

- El servidor es `wand.miguelluna.cloud`, detrás de Cloudflare. Cloudflare, como proveedor de red, ve la IP de tu conexión; el servidor no la guarda ni la registra.
- Cada descripción llega a un buzón que se revisa antes de que algo aparezca en el catálogo. La app descarga el catálogo publicado como mucho cada 12 horas.
- Al desactivar el envío se descarta lo que aún no salió.

## Borrar lo que enviaste

**Borrar mis aportes enviados** (en Ajustes) pide al servidor borrar las descripciones de esta instalación que aún no se usaron. Las que ya sirvieron para publicar un efecto pierden el nombre, la nota y el vínculo con tu instalación, y el efecto publicado se queda en el catálogo.

## Copias de seguridad

El id de instalación, la tabla que relaciona el UID de cada varita con su id aleatorio, la cola de envío y la caché del catálogo quedan fuera de las copias de seguridad de Android.
