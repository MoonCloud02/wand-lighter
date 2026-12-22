# Qué datos se guardan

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

- Ni una cuenta ni tu ubicación.
- Tu nombre real, salvo que tú lo escribas en el nombre o la nota.
- El UID, la contraseña ni el PACK de la varita, ni nada derivado de ellos, ni siquiera un hash.
- Datos crudos del chip.

El nombre y la nota son texto libre. No pongas datos personales: lo que escribas puede publicarse, editado, en el catálogo de la comunidad.

## Adónde va

- El servidor es `wand.miguelluna.cloud`, detrás de Cloudflare. Cloudflare, como proveedor de red, ve la IP de tu conexión. El servidor solo la mantiene en memoria, un tiempo corto, para limitar cuántas descripciones puede enviar una conexión; nunca la guarda ni la registra.
- Cada descripción llega a un buzón que se revisa antes de que algo aparezca en el catálogo. La app descarga el catálogo publicado como mucho cada 12 horas.
- Al desactivar el envío se descarta lo que aún no salió.

Al abrirse (como mucho una vez por hora), o cuando tocas Versión en Ajustes, la app pregunta al mismo servidor si hay una versión nueva; esa consulta no lleva datos tuyos. Solo si tocas Actualizar se descarga el archivo desde GitHub, que ve tu IP, igual que si lo bajaras a mano.

## Borrar lo que enviaste

**Borrar mis aportes enviados** (en Ajustes) pide al servidor borrar tus descripciones que aún no se usaron, tanto las pendientes como las descartadas. De las que ya sirvieron para publicar un efecto, quita el nombre, la nota y el vínculo con esta instalación. Los datos del efecto se quedan: bytes, color, patrón, vibración, fecha, versión de la app, idioma y el id aleatorio de la varita.

Límites:

- El efecto publicado conserva el nombre y la descripción que escribió quien lo revisó, que pueden basarse en los tuyos, y el conteo de varitas no baja.
- Solo borra lo enviado desde esta instalación. Tras reinstalar, la app tiene un id de instalación nuevo y no puede borrar lo que envió la instalación anterior.
- Borrar necesita conexión.

## Cuánto tiempo se guarda

El servidor borra automáticamente las descripciones descartadas a los 90 días. Las pendientes y las usadas se guardan hasta que las borres. Las copias de seguridad de la base de datos se guardan hasta 30 días, así que algo que borraste puede seguir en ellas hasta que caduquen.

## Copias de seguridad

El id de instalación, la tabla que relaciona el UID de cada varita con su id aleatorio, la cola de envío y la caché del catálogo quedan fuera de las copias de seguridad de Android.

## Contacto

El servidor lo mantiene el autor de la app. Dudas o solicitudes: abre un issue en https://github.com/MoonCloud02/wand-lighter/issues.
