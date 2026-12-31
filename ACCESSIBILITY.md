# Accessibility

Smart Eared Fox should be usable by everyone. We aim for WCAG 2.2 level AA, applied to an Android app. This is a goal, not a certificate: nobody has audited the app independently.

## What every screen must support

- TalkBack: names, roles, states and errors are spoken, but not into the microphone during recording.
- Everything that works by voice also works by hand, and recording never needs a button to be held.
- System text up to 200%.
- Contrast of at least 4.5:1 for text and 3:1 for large text, icons and borders of controls, in the light and dark themes.
- Touch targets of at least 48 dp.
- Keyboard control with visible focus.
- The "Remove animations" system setting.
- Screens from 320 dp wide, both orientations, tablets and split screen. On phones "Do not turn the screen" in the settings keeps the app upright.

Automated tests check contrast and the screens. See the rules in [AGENTS.md](AGENTS.md).

## Report a barrier

Open an [accessibility issue](https://github.com/mdenis-web/smart-eared-fox/issues/new?template=accessibility.yml). Tell us the screen, the assistive technology, the phone and the version of Android.
