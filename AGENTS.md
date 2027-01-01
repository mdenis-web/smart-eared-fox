# Smart Eared Fox: rules for contributors and AI agents

Android app: an offline voice notebook. Speech is recognized on the device and saved as Markdown notes on pages.
Kotlin, Jetpack Compose, Hilt. Package `com.smartearedfox`, minSdk 29.

The project is at its start. Some tools and folders named below do not exist yet: they are added with the project base.
Follow the rules that already apply, and do not report a check as passed if it could not run.

## Commits

Every commit strictly follows [Conventional Commits 1.0.0](https://www.conventionalcommits.org/en/v1.0.0/):

```
<type>(<optional scope>): <description>
```

- Allowed types: `feat`, `fix`, `docs`, `style`, `refactor`, `perf`, `test`, `build`, `ci`, `chore`, `revert`.
- The description is in English, in the imperative mood, starts in lower case and has no final period.
- The first line is at most 72 characters long.
- A breaking change is marked with `!` before the colon and a `BREAKING CHANGE:` footer.
- One commit holds one logical change.

```
feat(speech): show the text while the user speaks
fix(notes): keep the draft after a crash
build: raise compileSdk to 37
```

AI agents commit and push only when the user explicitly asks.

## Pull requests

- Changes reach `master` only through a pull request.
- Never merge while a CI check is failing, still running or missing. GitHub blocks it too: do not bypass or weaken this protection.
- Fix the cause of a failed check. Do not switch the check off, skip the test or raise a limit just to make it pass.
- A new CI job that runs on pull requests is added to the required checks of the `master` ruleset. It must run on every pull request: a required check that is skipped by a path filter blocks the merge forever.
- AI agents merge only when the user explicitly asks.
- Delete branches that are no longer needed, locally and on GitHub. GitHub deletes the branch of a merged pull request itself; run `git fetch --prune` and delete the local copy.
- Before deleting a branch, make sure that its commits are in `master`. If they are not, ask the owner first.

## Language

Everything in Git is in English: documents, code, comments, commit messages, pull requests.
The only exceptions are content that makes the app multilingual, such as `values-ru/`, language packs, parser rules and tests for them, and the Russian pages in `docs/`.

## The repository is public

Never commit:

- keys, passwords, tokens, keystores, `local.properties`, `.env`, `google-services.json`;
- the contents of `ia-docs/` or quotes from it;
- voice recordings or notes of real people without their written consent;
- speech or language model files: the build downloads them;
- IDE settings, build output, logs, personal data.

If a secret has been pushed, revoke it first. Deleting it in a later commit is not enough.

## Project files stay local

Mockups, drafts, reports, notes and other working material are saved as files inside the project folder.
Private ones go to `ia-docs/`, which is not in Git.
AI agents do not create copies in cloud services, such as online artifacts, documents or file sharing, unless the user asks for it in the current message.
Pushing to this repository and publishing releases follow their own rules above.

## Privacy is the main promise

- Voice and notes never leave the device unless the user shares or exports them.
- The app does not request the `INTERNET` permission. A library that adds it to the merged manifest is not accepted. Changing this needs a decision of the owner.
- No analytics, ads or crash services. Records of crashes stay on the phone and have no error messages, because these may contain the text of notes.
- Sound is not saved: it stays in memory only while speech is being recognized.
- The text of notes, transcripts and page names never goes to logs or error reports.
- Android cloud backup is off for notes. Direct transfer to a new phone stays on. `backup_rules.xml` and `data_extraction_rules.xml` always change together.

## The user's text is never lost

- Recognized text is saved to a draft while the user speaks. Only "Save" or an explicit deletion removes the draft.
- Nothing recognized by voice becomes a note without confirmation.
- The original transcript is kept with the note, so cleaning can always be undone.
- Text corrected by hand is never overwritten by a voice result.
- Deleting can be undone, also after the app restarts.
- Every change of the database has a migration and a test for it. Destructive migrations are not allowed.

## Voice input

- One tap on the microphone starts recording, the next tap finishes it. Never require holding the button.
- The app listens only after that tap, and the screen always shows that it is listening.
- Everything that works by voice also works by hand.

## Speech engine and languages

- The rest of the app knows only the `SpeechRecognizer` and `NoteParser` interfaces, not the engine behind them.
- TinyASR is pinned to an exact commit, and model files are checked by SHA-256. Raise them in a separate pull request that shows the error rate before and after on the test recordings.
- `sh scripts/check-accuracy.sh` measures the error rate on open recordings. CI runs it when the engine changes and fails over the limit.
- A language is described by its `LanguagePack`: codes, model, parser rules, filler words. Do not write words of a language or checks such as `if (lang == "ru")` in the code.
- The interface language and the speech language are separate settings.

## Documentation

Every change in the app includes the documents it makes outdated, in the same pull request. Check:

- `README.md`, `ACCESSIBILITY.md`, `CONTRIBUTING.md`, `SECURITY.md` and the pages in `docs/`;
- the release texts in `fastlane/metadata/android/`, in English and Russian: descriptions, the changelog of the next version, and screenshots when the look changes;
- the local plan and release instructions in `ia-docs/`, if you have this folder. It is not in Git;
- the legal documents, see the next section.

If nothing needs a change, leave the documents alone.

## Legal documents

`docs/legal/` holds the published terms of use and privacy policy. They must always describe what the app really does.

Check them, and the texts of the first launch, in every change that affects:

- data the app stores, backs up, exports or shares;
- permissions, network access, or libraries that collect data;
- features the documents describe or rule out, such as recording, the calendar, accounts, ads, analytics or payments.

When a document needs a change:

- edit the English and Russian versions together, in the same pull request as the code; the Russian text is the original, the English one is its translation;
- update the effective date in both;
- raise `TERMS_VERSION` when the change is significant: the app then asks to accept the documents again;
- say in the pull request what changed, so that the owner can review the wording.

## Export format

- A note is stored as Markdown. What the user sees on a page and what is exported must match. Lists stay in the Markdown text, `- [ ] milk`, not in a separate table.
- Keys of the YAML front matter are in English.
- Old files still open: a missing value gets its default, an unknown one is ignored. Cover both cases with tests.
- When a field of a page or a note is added, renamed or removed, add it to the exported file or say in the pull request why it is left out.

## Every screen is adaptive and accessible

- It works from 320 dp wide, on phones, foldables, tablets and in split screen, in both orientations. Choose the layout by window size, not by device.
- Below 480 dp of window height the bar with the microphone moves from the bottom to the side.
- "Do not turn the screen" in the settings is off by default and works only on phones. Landscape must work anyway.
- Rotation and resizing keep the entered text, open panels, the place in a list and a running recording.
- System text at 200% cuts nothing important. Touch targets are at least 48 dp.
- Contrast follows WCAG 2.2 AA: 4.5:1 for text, 3:1 for large text, icons and borders of controls. Color is never the only sign, including the colors of page tabs.
- Text on the brand orange `#E8752A` is dark: white on it has a contrast of only 3:1.
- TalkBack reads names, roles, states and errors. It must not speak into the microphone during recording. Everything works from a keyboard, and focus is visible.
- Moving content stops when animations are removed in the system settings.

Add a new screen or dialog to `AccessibilityTest`, and new colors to `ContrastTest`.

## Architecture

- Modules: `:app` for screens, data and logic, `:speech` for the engine and its JNI wrapper, `:parser` in plain Kotlin without Android.
- Layers in `:app`: `presentation -> domain <- data`. `domain` does not depend on Android or on other layers.
- Library versions live only in `gradle/libs.versions.toml`.
- User-visible text goes to string resources: `values/` in English, `values-ru/` in Russian.
- Log with Timber only. Do not use `Log.*`, `println`, `GlobalScope` or `runBlocking` in app code.

## Checks before a commit

```bash
./gradlew detekt ktlintCheck lintDebug testDebugUnitTest checkNoNetwork assembleDebug
```

Every fixed bug gets a test that fails without the fix, if it is possible. A phrase that was parsed wrongly is added to the parser tests.

## Git hooks

Install [lefthook](https://lefthook.dev) and [gitleaks](https://github.com/gitleaks/gitleaks), then run once:

```bash
lefthook install
```

The hooks look for secrets, run ktlint and check the commit message. CI repeats these checks. Do not bypass them with `--no-verify`.

## License

The project is licensed under GPL-3.0. Add only dependencies with a compatible license, such as Apache-2.0, MIT or BSD.
Closed libraries, such as store billing, need a decision of the owner and an exception in the license.
Code of outside contributors is accepted only with an agreement that lets the owner license it on other terms.
