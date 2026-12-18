# Contributing to EXAMSET

Thank you for considering a contribution. Bug reports, focused fixes, documentation improvements and carefully scoped feature proposals are welcome.

## Before you start

1. Read the [README](README.md) to understand the Android, web and offline components.
2. Check existing issues and pull requests to avoid duplicate work.
3. For a significant feature or architectural change, open an issue or discussion first so the intended behavior can be agreed before substantial implementation.
4. Do not include personal data, private backups, credentials, copyrighted material without permission or generated signing files.

## Development setup

### Web

```bash
npm ci
npm run dev
```

Useful checks:

```bash
npm run typecheck
npm run build
```

Run the relevant tests using the test runner/script configured by the repository. Keep test fixtures synthetic and deterministic.

### Android

Use Android Studio and the JDK/Android SDK versions compatible with the checked-in Gradle configuration.

```bash
./gradlew test
./gradlew assembleDebug
```

On Windows, use `gradlew.bat` instead of `./gradlew`.

## Pull request expectations

- Keep each pull request focused on one logical change.
- Explain the problem, the proposed change and any user-visible impact.
- Link related issues where applicable.
- Include or update tests for behavior changes when practical.
- Update relevant documentation when setup, permissions, storage, cloud behavior or user workflows change.
- Preserve compatibility between Android, web and standalone behavior where the feature is shared; document intentional differences.
- Avoid unrelated formatting or large generated-file changes.
- Do not commit build outputs, local databases, exported backups, credentials or machine-specific configuration.

## Commit and code style

Follow the conventions already used in the files you edit. Prefer clear names, small functions and explicit error handling. Avoid introducing new dependencies when the existing stack can reasonably support the change.

## Security and privacy

Report security vulnerabilities privately as described in [SECURITY.md](SECURITY.md), not in a public issue. Do not add analytics, remote services, permissions or new data transfers without documenting the behavior in [PRIVACY.md](PRIVACY.md).

## Licensing contributions

By submitting a contribution intended for inclusion in this repository, you agree that it is submitted under the repository's Apache License 2.0, unless a separate written agreement says otherwise. You must have the right to submit the contribution under those terms. Third-party code must retain its original license and attribution notices.

## Review process

A maintainer may request changes, tests, documentation or clarification before merging. A pull request may be declined if it is out of scope, unsafe, difficult to maintain or incompatible with the project's direction.
