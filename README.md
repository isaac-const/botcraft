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
The default command names are in Portuguese. Every command also answers to its name in all supported languages at the same time (for example `!sorteio` and `!raffle`). You can turn each command on or off, rename its aliases and change the prefix (`!`, `.` or `/`). If two commands end up with the same name, the Commands screen flags it so you can fix it.

Slow commands (stickers, `!midia`, `!dl`, `!t`, `!roleta`) react to your message: ⏳ while working, ✅ when done, ❌ if it failed.

| Area | Commands | What they do |
| --- | --- | --- |
| Stickers | `!s` `!fs` `!cs` | Image to sticker: keep the proportion, stretch to 1:1, crop to 1:1 |
| | `!sa` `!fsa` `!csa` | Video or GIF to animated sticker, with the video's sound (up to 30 s) |
| | `!midia` | Sticker back to a photo or video |
| Media | `!dl <link>` | Downloads a video from YouTube, TikTok, X, Reddit or Instagram |
| | `!t` | Transcribes a voice message to text, on the phone, with Whisper |
| Group | `!menu` | Shows the command menu (your own opening message and sections) |
| | `!ping` | Shows how fast the bot answers and how long it has been running |
| | `!lembretes` `!traduzir` | Reminders and translation of a quoted message |
| | `!regras` | Shows the group rules (admins set them with `!regras <text>`) |
| | `!topativos` | Ranking of who talks the most, with levels (counts from when the bot was turned on) |
| | `!ativar` `!desativar` | Turn the bot on or off in a group (owner only) |
| Fun | `!sorteio` `!ship` `!aleatorio` `!roleta` `!dado` `!moeda` | Raffle, ship, random person, a spinning wheel with your own options (`!roleta Ana, Bia, Caio` sends an animated sticker), dice, coin |
| Games | `!saldo` `!diaria` `!ranking` `!apostas` `!blackjack` `!termo` | Coins, daily bonus, ranking, bets, blackjack against the dealer (`!blackjack 50`, then `!pedir`, `!parar` or `!dobrar`) and a daily word game |
| | `!velha` | Tic-tac-toe between two people, with an optional coin bet (`!velha @person 50`, then `!velha 1` to `!velha 9`) |
| | `!transferir` `!roubar` | Send coins to someone, or try to steal them (40% chance, fine if it fails, 30 min wait) |
| Moderation | `!boasvindas` `!despedida` `!antilink` `!bloquear` `!desbloquear` `!todos` | Welcome and goodbye messages, link and word filter, tag everyone (admins only) |
| | `!banir` `!promover` `!rebaixar` | Remove someone, make them admin, take admin away (tag the person or reply to their message; the bot must be an admin) |
| | `!advertir` `!perdoar` | Warnings: the third one removes the person; `!perdoar` takes one back |
| | `!fantasmas` | Lists who has not sent a message in N days (`!fantasmas 7`) |

Notes on the media commands:
- Stickers are saved with the pack name "BotCraft" and this repository as the author.
- `!dl`: up to 90 MB; files above about 15 MB are sent as a document. Instagram works for public posts only. On Reddit the phone merges the separate video and audio tracks into one MP4.
- `!t`: the first use downloads the speech model (about 190 MB). It transcribes in the bot's language.

## Features
- **Home**: bot status (on, connecting, paused, session expired) with pause and restart buttons, active commands and groups, latest uses and a setup checklist.
- **Commands**: turn each command or a whole pack on or off, with search, filters and list or grid view.
- **Menu**: build the `!menu` message with a live preview: prefix, opening message and section order (drag to reorder).
- **Groups**: list your WhatsApp groups and switch the bot on per group, or use `!ativar` and `!desativar` inside the group.
- **Group moderation** (admin-only commands): welcome and goodbye messages, anti-link, blocked words and `!todos` to tag everyone. Deleting messages needs the bot's number to be a group admin.
- **Prank**: the bot replies in a group or private chat quoting a sentence the chosen person never wrote. Pick the chat and the person (search by name or number, private chats use your WhatsApp contacts), write the fake sentence and your reply, check the preview and confirm.
- **Updates**: the app checks GitHub releases, downloads the new APK with progress and installs it in place (Android asks once to allow installs from BotCraft). A daily background check notifies you when a new version is out (can be turned off in Settings). **What's new** lists every release by version, grouped as new, improvements, fixes and notices.
- **Settings**: theme (system, light, dark), accent color, text size, density, languages, quiet hours and battery.

## How it works
```mermaid
flowchart LR
  UI["Compose UI<br/>(Loja / ViewModel)"] -- "cfg.json, pair.txt, qr.txt" --> W[("filesDir/work")]
  W -- "estado.json, grupos.json" --> UI
  S["Servico<br/>(foreground)"] --> N["Node 24<br/>nodejs-mobile + Baileys"]
  N <-- "in/*.s .sa .t .mux, out/*" --> K["Kotlin workers<br/>WebP, MediaCodec, whisper.cpp"]
  N <--> WA(("WhatsApp"))
  N --- W
```

- **UI**: Kotlin, Jetpack Compose, Material 3. State lives in `Loja`, which writes `cfg.json` on every change.
- **Engine**: `Servico` starts Node once per process and `engine/assets/nodeapp/main.js` runs Baileys, the command handlers (`comandos.js`) and the downloaders (`dl.js`: youtubei.js, tikwm, fxtwitter, Reddit and Instagram endpoints).
- **IPC**: plain files in `filesDir/work`, written atomically (`.tmp` then rename). Node drops jobs in `in/` and Kotlin answers in `out/`, picked by file extension.
- **Native work** (`motor/`): stickers to WebP (`Figurinhas`, `VideoFigurinha`), Reddit audio and video muxing with `MediaMuxer` (`Juntar`), speech to text with whisper.cpp over JNI (`Transcricao`, `Whisper`).
- **Restart**: Node cannot restart inside a process, so `Reinicio` runs in a separate process, relaunches the app and kills the old one.
- **i18n**: `tools/i18n/<lang>.json` is the single source. `node tools/gerar-textos.cjs` generates `strings.xml` for every language and the engine's `idiomas.json`. To add a language, copy `en.json`, translate it and run the script.

```
app/        Android app (UI, service, native workers)
engine/     bot engine (Node + Baileys) and the commands
tools/      i18n sources and the strings generator
prototipo/  HTML prototype of the UI (design reference)
spike/      Node + Baileys feasibility test on Android
logo/       logo and the scripts that draw the icons
```

## Building
Requirements: JDK 17 and the Android SDK. The app itself needs Android 11 or newer (minSdk 30).

1. `spike/preparar.sh` downloads libnode and installs Baileys (`engine/` points to the files in `spike/`).
2. `./gradlew :app:assembleDebug` builds the debug APK with both architectures (about 330 MB).
3. `./gradlew :app:assembleRelease -Pabi=arm64-v8a` builds the light APK for phones (about 47 MB). The `prepararMotor` task copies `engine/assets` without maps, types, tests, docs and modules Node does not use. Most of the remaining weight is `libnode.so`.

To publish a version: tag `vX.Y.Z` and a GitHub release with the arm64 APK attached.

## Licenses
The Nunito font is under the OFL license (`licencas/Nunito-OFL.txt`). QR rendering uses the zxing library, only to draw the code.
