# Terms of use

> **Draft** · Not final. Written for a hobby project and still to be reviewed by the author.

Spanish: [TERMS.es.md](TERMS.es.md)

## What this is

Wand Lighter is an independent, community project. It has no relation to the wand's maker or to the theme park, and it is not their official app.

## No warranty

The app is free software under the [GNU General Public License v3.0](LICENSE) and comes with no warranty of any kind. It is offered as it is.

## The risk of writing to the wand

Sending the wrong command to an NFC tag can disable the wand for good. The app keeps that risk small, but cannot remove it.

- It only ever writes **page 6** (the two effect bytes).
- It only identifies and reads the chip before sending a password. It does not send one if the chip is not an NTAG I2C plus, or if the chip counts wrong password attempts towards a permanent lock.
- The diagnostic mode never writes.
- Passwords are never guessed. The app derives the password from the wand's UID and, if you choose, tries a key or a password you enter in advanced mode.

## Your responsibility

You use the app at your own risk. Keep the wand still while casting. The author is not responsible for a wand that stops working.

## Sharing descriptions

When you describe an effect, it is shared anonymously with the community catalog, unless you turn this off in Settings. Every description is reviewed before anything is published. By sharing, you agree that the name and note you write may be published, edited or not, in the community catalog. What is sent and what is not is explained in [PRIVACY.md](PRIVACY.md).
