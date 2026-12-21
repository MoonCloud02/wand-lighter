<div align="center">

# Wand Lighter

**Light up your Gen 2 interactive wand with your Android phone's NFC.**

[![Android 5.0+](https://img.shields.io/badge/Android-5.0%2B-3DDC84?logo=android&logoColor=white)](#requirements)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.5-7F52FF?logo=kotlin&logoColor=white)](#build-from-source)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)](#build-from-source)
[![CI](../../actions/workflows/ci.yml/badge.svg)](../../actions/workflows/ci.yml)
[![Latest release](https://img.shields.io/badge/download-APK-success?logo=android&logoColor=white)](../../releases/latest)
[![License: GPL-3.0](https://img.shields.io/badge/license-GPL--3.0-blue)](LICENSE)
[![Support me on Ko-fi](https://img.shields.io/badge/Ko--fi-Support%20me-FF5E5B?logo=ko-fi&logoColor=white)](https://ko-fi.com/miguelluna02)

English · [Español](README.es.md)

</div>

<!--
Screenshots: add three phone captures after the Collection redesign lands, then uncomment.
<p align="center">
  <img src="docs/images/cast.png" width="240" alt="Cast screen with the wand ready">
  <img src="docs/images/describe.png" width="240" alt="Describing the effect you saw">
  <img src="docs/images/catalog.png" width="240" alt="Community catalog">
</p>
-->

Hold your wand against the back of your phone and Wand Lighter sends it the same short NFC sequence that NFC Tools uses to trigger an effect. Pick an effect, tap, and watch it glow. Then note down what you saw, so everyone can build the catalog of effects together.

## Features

- **Cast** a chosen effect, or a surprise one, with a single tap.
- **Describe** what the wand did: colour, light pattern, vibration, a name and a note.
- **Community catalog** of effects other people have seen, reviewed before it is published.
- **Export** your notes and the NFC log as CSV or JSON.
- **Safe by design:** the app writes a single page of the chip and refuses chips it does not recognise.
- **Lab** to try any code byte by byte or field by field, and describe each one as you go.
- **Advanced mode** with a read-only diagnostic and a full command log.
- English and Spanish: follows the phone, or pick one in Settings.

## Requirements

- An Android phone with **NFC**, running Android 5.0 or newer.
- A **Gen 2 interactive wand** with an NTAG I2C plus chip (1k or 2k).

## Install

1. On your phone, download `WandLighter-<version>.apk` from the [latest release](../../releases/latest).
2. Open it and allow installing apps from your browser or file manager when Android asks.
3. Open Wand Lighter, read the safety notice and bring your wand close.

Every release is built and signed by GitHub Actions straight from this repository. Versions marked *pre-release* are alphas and betas.

Prefer to build it yourself? See [Build from source](#build-from-source).

## Safety

Sending the wrong command to an NFC tag can disable the wand for good. Wand Lighter keeps that risk as small as it can:

- It only ever writes **page 6** (the two effect bytes). There is one write command in the code and its page is fixed.
- Before sending a password it only reads, and it **does not send one** if the chip is not an NTAG I2C plus, or if the chip's configuration counts wrong password attempts towards a permanent lock.
- If the wand rejects the password, nothing is written.
- The diagnostic mode never writes memory.

Use it at your own risk, and keep the wand still while casting.

## Privacy and the community catalog

Describing an effect shares it, anonymously, with the community catalog. You can turn this off in Settings.

**What is sent** when you describe an effect: a random observation id, a random install id (a new one after reinstalling), a random id for each wand, the effect's two bytes, the colour, pattern and vibration you saw, the name and note you wrote, the date (no time), the app version and the app's language.

**What is never sent:** the wand's UID, password or PACK, or anything derived from them, not even a hash. Casting never uses the network, and the NFC log never leaves your phone unless you export it yourself.

- The server is `wand.miguelluna.cloud`, behind Cloudflare. Cloudflare, as the network provider, sees your connection's IP address; the server neither stores nor logs it.
- Every description lands in a mailbox that is reviewed before anything appears in the catalog. The app downloads the published catalog at most every 12 hours.
- Turning sharing off drops anything not yet sent. **Erase my sent contributions** asks the server to delete this install's unused descriptions; the ones already used to publish an effect lose their name, note and link to your install, and the published effect stays in the catalog.
- The install id, the table that links each wand's UID to its random id, the send queue and the catalog cache are left out of Android backups.

The full texts (drafts): [Terms of use](TERMS.md) · [What data is saved](PRIVACY.md).

## How it works

<details>
<summary>The NFC sequence</summary>

1. `60` GET_VERSION, then `30 E3` to read the configuration (read-only, see [Safety](#safety)).
2. `1B <PWD>` PWD_AUTH. In automatic mode the PACK the wand returns is checked against the one derived from the UID.
3. `A2 06 6E 00 00 11` writes the base value to page 6.
4. `A2 06 6E HI LO 11` writes the effect's two bytes (HI, LO) to page 6.
5. A 500 ms pause with the connection kept open.
6. `30 0A` fifteen times, as in the tested sequence.
7. `30 0A`, `30 0E`, `30 12` read the EPC and check it is 32 hex characters starting with `0934`.

An ACK confirms the chip accepted the write, not that the wand lit up or vibrated.

</details>

<details>
<summary>The password</summary>

The password comes from the UID, using the method from [SlyFoy/Gen2Wand](https://github.com/SlyFoy/Gen2Wand): take the last four UID bytes in reverse order (`uid[6] uid[5] uid[4] uid[3]`) and XOR them with the key `62 6A B7 C1`. The expected PACK is `[uid[2] XOR 51, uid[1] XOR 15]`.

For a made-up UID `04:11:22:33:44:55:66` this gives the password `04 3F F3 F2` and the PACK `73 04`.

- **Automatic** (default): worked out for every wand you tap.
- If a wand rejects it, you can try **another key**.
- **Manual**: a fixed 4-byte password for one specific wand.

</details>

## Build from source

You need the Android SDK (`platforms;android-35`) and **JDK 17 or newer**. The project uses Gradle 9.9, Android Gradle Plugin 9.5, Kotlin 2.5 and Jetpack Compose with Material 3.

```bash
./gradlew assembleDebug        # Linux / macOS
gradlew.bat assembleDebug      # Windows
```

The APK ends up in `app/build/outputs/apk/debug/app-debug.apk`.

If your default `java` is older than 17, point `JAVA_HOME` at a JDK 17+ just for the build:

```powershell
$env:JAVA_HOME = "C:\path\to\jdk-17"; .\gradlew.bat assembleDebug
```

If Gradle cannot find the SDK, create `local.properties` (forward slashes, also on Windows):

```properties
sdk.dir=C:/Users/YOUR_USER/AppData/Local/Android/Sdk
```

### Tests

The password and protocol logic is plain Kotlin and is tested against a simulated wand:

```bash
./gradlew testDebugUnitTest
```

## Contributing

- **Describe the effects you see.** Every description helps fill in the catalog.
- **Wand not recognised?** If the app says "Chip not recognized" on a Gen 2 wand, its chip is not an NTAG I2C plus. Run the diagnostic in advanced mode and open an issue with the log, exported **redacted** (the default), which hides the password and PACK.
- Bug reports and pull requests are welcome.

## Support the project

If Wand Lighter brightens your day, you can buy me a coffee:

<a href="https://ko-fi.com/miguelluna02"><img src="https://ko-fi.com/img/githubbutton_sm.svg" alt="Support me on Ko-fi" height="36"></a>

## License

Wand Lighter is free software under the [GNU General Public License v3.0](LICENSE). You may use, study, share and modify it; if you publish a modified version, it must stay under the same license with its source code available.

## Disclaimer

Wand Lighter is an independent fan project. It is not affiliated with, endorsed by or connected to the maker of the wand or any theme park. All trademarks belong to their owners.
