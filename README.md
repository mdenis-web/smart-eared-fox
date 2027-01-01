# Smart Eared Fox

An offline voice notebook for Android. Say it, and the fox writes it down.

<p>
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1_notes.png" width="200" alt="Notes on the page Home: a shopping list with check boxes and two notes">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2_listening.png" width="200" alt="Recording: the recognized text and a large button that finishes it">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3_checking.png" width="200" alt="Checking the text before saving: page, title and text">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/4_dark.png" width="200" alt="The same notes in the dark theme">
</p>

The app is in development. There are no releases yet, but you can build it yourself.

## What it does

- Recognizes Russian and English speech on the phone, without the internet.
- Shows the text while you speak, and lets you check it before it is saved.
- Keeps notes as Markdown on pages with names and colors of your own.
- Shares and exports notes as ordinary files, and imports Markdown files.
- Saves a copy of the whole notebook as a ZIP with Markdown files, and restores it on another phone.

It needs Android 10 or newer.

Voice and notes stay on the phone. The app does not ask for network access, and every build checks this.
Read the [Privacy Policy](docs/legal/privacy-policy.en.md) and the [Terms of Use](docs/legal/terms-of-use.en.md).

## Build

You need:

- JDK 21 or newer;
- the Android SDK with platform 37.2 and NDK 30.0.16248370;
- [Rust](https://rustup.rs) with `rustup`. Run `rustup toolchain install` in the `speech` folder once.

The first build downloads the speech models, about 35 MB, and checks them by SHA-256.

```bash
./gradlew assembleDebug
```

| Module | What is inside |
|---|---|
| `:app` | screens, data and logic |
| `:speech` | the speech engine |
| `:parser` | rules that turn speech into notes, plain Kotlin |

## Take part

See [CONTRIBUTING.md](CONTRIBUTING.md), [ACCESSIBILITY.md](ACCESSIBILITY.md) and [SECURITY.md](SECURITY.md).

## License

[GPL-3.0](LICENSE)

Speech recognition: [TinyASR](https://github.com/dkaraush/tinyasr), Apache-2.0. Its source code is in `speech/tinyasr`.
The app shows the licenses of all libraries and models in "Settings", "About", "Open source licenses".
