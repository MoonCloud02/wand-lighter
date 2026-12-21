# What data is saved

> **Draft** · Not final. Written for a hobby project and still to be reviewed by the author.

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

- Your name, an account or your location.
- The wand's UID, password or PACK, or anything derived from them, not even a hash.
- Raw data from the chip.

## Where it goes

- The server is `wand.miguelluna.cloud`, behind Cloudflare. Cloudflare, as the network provider, sees your connection's IP address; the server neither stores nor logs it.
- Every description lands in a mailbox that is reviewed before anything appears in the catalog. The app downloads the published catalog at most every 12 hours.
- Turning sharing off drops anything not yet sent.

## Erasing what you sent

**Erase my contributions** (in Settings) asks the server to delete this install's unused descriptions. The ones already used to publish an effect lose their name, note and link to your install, and the published effect stays in the catalog.

## Backups

The install id, the table that links each wand's UID to its random id, the send queue and the catalog cache are left out of Android backups.
