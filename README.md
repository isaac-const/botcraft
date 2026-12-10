<p align="center"><img src="docs/imagens/icone.png" alt="BotCraft Studio" width="120"></p>

<h1 align="center">BotCraft Studio</h1>

<p align="center">A WhatsApp bot that runs <b>inside your own phone</b>, with your own number.<br>No server, no account: your session, messages and media never leave the device.</p>

<p align="center">
  <img src="docs/imagens/inicio.png" width="16%" alt="Home">
  <img src="docs/imagens/comandos.png" width="16%" alt="Commands">
  <img src="docs/imagens/menu.png" width="16%" alt="Menu">
  <img src="docs/imagens/grupos.png" width="16%" alt="Groups">
  <img src="docs/imagens/prank.png" width="16%" alt="Prank">
  <img src="docs/imagens/ajustes.png" width="16%" alt="Settings">
</p>

> **Disclaimer:** not affiliated with WhatsApp or Meta. The app uses an unofficial connection (the [Baileys](https://github.com/WhiskeySockets/Baileys) library), and WhatsApp may block numbers that use this kind of connection. Use at your own risk.

## Contents
- [Getting started](#getting-started)
- [Commands](#commands)
- [Features](#features)
- [Languages](#languages)
- [Privacy and support](#privacy-and-support)
- [How it works](#how-it-works)
- [Building](#building)
- [Licenses](#licenses)

## Getting started
1. Download the latest APK from the [releases page](https://github.com/isaac-const/botcraft/releases) and install it (Android 11 or newer, 64-bit ARM).
2. Open the app and connect your number: with a **pairing code** (type your number, then enter the 8-character code in WhatsApp on the same phone) or with a **QR code** (for an account that is on another phone).
3. Allow the app to run in the background (battery setting), so the bot keeps answering with the screen off.
4. Pick the groups where the bot should answer. In private chats it always answers; in groups only where you turn it on.
5. Send `!menu` in any chat to see what it can do.

## Commands
The default command names are in Portuguese. Every command also answers to its name in all supported languages at the same time (for example `!sorteio` and `!raffle`). You can turn each command on or off, rename its aliases and change the prefix (`!`, `.` or `/`).

| Area | Commands | What they do |
| --- | --- | --- |
| Stickers | `!s` `!fs` `!cs` | Image to sticker: keep the proportion, stretch to 1:1, crop to 1:1 |
| | `!sa` `!fsa` `!csa` | Video or GIF to animated sticker, with the video's sound (up to 10 s) |
| | `!midia` | Sticker back to a photo or video |
| Media | `!dl <link>` | Downloads a video from YouTube, TikTok, X, Reddit or Instagram |
| | `!t` | Transcribes a voice message to text, on the phone, with Whisper |
| Group | `!menu` | Shows the command menu (your own opening message and sections) |
| | `!lembretes` `!traduzir` | Reminders and translation of a quoted message |
| | `!ativar` `!desativar` | Turn the bot on or off in a group (owner only) |
| Fun | `!sorteio` `!ship` `!roleta` `!dado` `!moeda` `!escolher` `!bola` | Raffle, ship, roulette, dice, coin, choose, 8-ball |
| Games | `!saldo` `!diaria` `!ranking` `!apostas` `!termo` | Coins, daily bonus, ranking, bets and a daily word game |

Notes on the media commands:
- Stickers are saved with the pack name "BotCraft" and this repository as the author.
- `!dl`: up to 90 MB; files above about 15 MB are sent as a document. Instagram works for public posts only. On Reddit the phone merges the separate video and audio tracks into one MP4.
- `!t`: the first use downloads the speech model (about 190 MB). It transcribes in the bot's language.

## Features
- **Home**: bot status (on, connecting, paused, session expired) with pause and restart buttons, active commands and groups, latest uses and a setup checklist.
- **Commands**: turn each command or a whole pack on or off, with search, filters and list or grid view.
- **Menu**: build the `!menu` message with a live preview: prefix, opening message and section order (drag to reorder).
- **Groups**: list your WhatsApp groups and switch the bot on per group, or use `!ativar` and `!desativar` inside the group.
- **Prank**: the bot replies in a group or private chat quoting a sentence the chosen person never wrote. Pick the chat and the person, write the fake sentence and your reply, check the preview and confirm.
- **Settings**: theme (system, light, dark), accent color, text size, density, languages, quiet hours and battery.

## Languages
The app and the bot speak **Portuguese, English, Spanish, French, Hindi, Arabic, Indonesian, Russian, German and Italian** (Arabic with a mirrored right-to-left layout). Two separate choices in Settings: the app language and the bot's reply language, which follows the app by default. `!termo` has word lists in Portuguese, English and Spanish (other languages use the English list).

To add a language, copy `tools/i18n/en.json`, translate it and run `node tools/gerar-textos.cjs`.

## Privacy and support
Nothing leaves the device: no cloud, account or sign-up. BotCraft is free, with no ads, limits or subscription. If it helped you, Settings has a Pix key (Brazil) and a [Buy Me a Coffee](https://buymeacoffee.com/botcraft) button that accepts cards from any country.

## How it works
The app is native (Kotlin, Jetpack Compose, Material 3). A foreground service hosts the bot engine: Node 24 embedded with nodejs-mobile, running Baileys. The app and Node talk through files in the app's `work` folder (`cfg.json`, `estado.json`, `grupos.json`, `dados.json` and requests such as `pair.txt` and `qr.txt`). Images and videos are converted to WebP on the Kotlin side (`Figurinhas.kt`, `VideoFigurinha.kt`), merged when needed (`Juntar.kt`) and transcribed with whisper.cpp (`Transcricao.kt`); Node only sends the results.

```
app/        Android app (interface, service, sticker conversion)
engine/     bot engine (Node + Baileys) and the commands
prototipo/  HTML prototype of the interface (design reference)
spike/      feasibility test of Node with Baileys on Android
logo/       the logo and the scripts that draw the icons
tools/      texts for each language (tools/i18n) and the strings.xml generator
```

## Building
Requirements: JDK 17 and the Android SDK. The app itself needs Android 11 or newer (minSdk 30).

1. `spike/preparar.sh` downloads libnode and installs Baileys (`engine/` points to the files in `spike/`).
2. `./gradlew :app:assembleDebug` builds the debug APK with both architectures (about 330 MB).
3. `./gradlew :app:assembleRelease -Pabi=arm64-v8a` builds the light APK for phones (about 47 MB). The `prepararMotor` task copies `engine/assets` without maps, types, tests, docs and modules Node does not use. Most of the remaining weight is `libnode.so`.

To publish a version: tag `vX.Y.Z` and a GitHub release with the arm64 APK attached.

## Licenses
The Nunito font is under the OFL license (`licencas/Nunito-OFL.txt`). QR rendering uses the zxing library, only to draw the code.
