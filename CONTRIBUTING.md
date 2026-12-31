# Contributing to Smart Eared Fox

Thank you for your help. Everyone here follows the [Code of Conduct](CODE_OF_CONDUCT.md).

## Report a problem or suggest an idea

- Search the [issues](https://github.com/mdenis-web/smart-eared-fox/issues) first, then open a new one from a template.
- Report a security problem privately, see [SECURITY.md](SECURITY.md).

Issues are public. Do not post personal data, voice recordings, notes, keys or passwords there.

## Change the code

Code of outside contributors is not accepted yet: the agreement described below is not ready. Ideas and bug reports are welcome.

When it is ready:

1. Open an issue first, so that we can agree on the change.
2. Fork the repository and create a branch from `master`, for example `feature/search`.
3. Follow the rules in [AGENTS.md](AGENTS.md). They are for people as well as for AI agents.
4. Install the Git hooks and run the checks:

   ```bash
   lefthook install
   ./gradlew detekt ktlintCheck lintDebug testDebugUnitTest checkNoNetwork assembleDebug
   ```

5. Open a pull request and fill in its template.

## License

The project is licensed under [GPL-3.0](LICENSE). Contributors will also sign an agreement that lets the owner license their code on other terms. It is needed for a possible paid version in app stores.
