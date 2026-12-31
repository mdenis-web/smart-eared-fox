# Smart Eared Fox

An offline voice notebook for Android. Say it, and the fox writes it down.

The app is at the start of development: there is nothing to install yet.

## What it will do

- Recognize Russian and English speech on the phone, without the internet.
- Keep notes as Markdown on pages with your own names.
- Show the text for checking before it is saved.
- Share and export notes as ordinary files.

Voice and notes stay on the phone. The app does not ask for network access, and every build checks this.

## Build

You need JDK 21 or newer and the Android SDK with platform 37.2.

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
