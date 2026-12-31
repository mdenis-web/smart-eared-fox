## What changes and why

<!-- Link the issue if there is one: Closes #123 -->

## How it was checked

<!-- Devices, Android versions, tests. Add screenshots when the interface changes. -->

## Checklist

- [ ] `./gradlew detekt ktlintCheck lintDebug testDebugUnitTest checkNoNetwork assembleDebug` passes
- [ ] New behavior has tests, or it is clear why not
- [ ] No text of the user can be lost, also after a crash or rotation
- [ ] Changed screens work at 320 dp, with 200% text and with TalkBack
- [ ] New fields of pages and notes are added to the exported file, or it is clear why not
- [ ] Texts are in English and Russian
- [ ] The legal documents still describe what the app does, or this pull request updates them
- [ ] There are no keys, passwords, voice recordings or personal data
