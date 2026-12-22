# What data is saved

Spanish: [PRIVACY.es.md](PRIVACY.es.md)

## On your phone

Your notebook (the effects you described and cast) and your preferences stay on your phone. Casting never uses the network, and the NFC log never leaves your phone unless you export it yourself.

## What is sent when you share

Describing an effect shares it, anonymously, with the community catalog. You can turn this off in Settings. What is sent:

- the effect's two bytes (HI and LO) and the colour, pattern and vibration you marked;
- the name and note you wrote;
- a random observation id and a random install id (a new one after reinstalling);
- a random id for each wand, not derived from the wand's UID;
- the date (no time), the app version and the app's language.

## What is never sent

- An account or your location.
- Your real name, unless you type it yourself in the name or the note.
- The wand's UID, password or PACK, or anything derived from them, not even a hash.
- Raw data from the chip.

The name and the note are free text. Don't put personal information in them: what you write may be published, edited, in the community catalog.

## Where it goes

- The server is `wand.miguelluna.cloud`, behind Cloudflare. Cloudflare, as the network provider, sees your connection's IP address. The server only holds it in memory, for a short time, to limit how many descriptions one connection can send; it never stores or logs it.
- Every description lands in a mailbox that is reviewed before anything appears in the catalog. The app downloads the published catalog at most every 12 hours.
- Turning sharing off drops anything not yet sent.

When you open it (at most once an hour), or when you tap Version in Settings, the app asks the same server whether a new version exists; that request carries none of your data. Only if you tap Update is the file downloaded from GitHub, which sees your IP, as if you downloaded it by hand.

## Erasing what you sent

**Erase my sent contributions** (in Settings) asks the server to delete your descriptions that were not yet used, both pending and discarded. From the ones already used to publish an effect, it removes the name, the note and the link to this install. The effect data stays: bytes, colour, pattern, vibration, date, app version, language, plus the wand's random id.

Limits:

- The published effect keeps the name and description the reviewer wrote, which may be based on yours, and the wand count does not go down.
- It only erases what was sent from this install. After a reinstall the app has a new install id and cannot erase what the previous install sent.
- Erasing needs a connection.

## How long it is kept

The server deletes discarded descriptions automatically after 90 days. Pending and used ones are kept until you erase them. Database backups are kept for up to 30 days, so something you erased can stay in them until they expire.

## Backups

The install id, the table that links each wand's UID to its random id, the send queue and the catalog cache are left out of Android backups.

## Contact

The server is run by the app's author. Questions or requests: open an issue at https://github.com/MoonCloud02/wand-lighter/issues.
