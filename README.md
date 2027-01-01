# Smart Eared Fox

An offline voice notebook for Android. Say it, and the fox writes it down.

The app is at the start of development: there is nothing to install yet.

## What it will do

- Recognize Russian and English speech on the phone, without the internet.
- Keep notes as Markdown on pages with your own names.
- Show the text for checking before it is saved.
- Share and export notes as ordinary files, and import Markdown files.
- Save a copy of the whole notebook as a ZIP with Markdown files, and restore it on another phone.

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
