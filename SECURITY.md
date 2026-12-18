# Security Policy

## Supported versions

No formal version-support or security-maintenance schedule is currently declared. Users should prefer the latest available source and release, while recognizing that a newer build is not a guarantee that every vulnerability has been fixed.

## Reporting a vulnerability

Please do not publish credentials, exploit details or an unpatched vulnerability in a public issue.

If GitHub private vulnerability reporting is enabled for this repository, use **Security → Advisories → Report a vulnerability** to contact the maintainer privately. If private vulnerability reporting is not enabled, use a private contact method published by the repository owner. Do not guess or use an unverified email address.

Include, where possible:

- A concise description and potential impact.
- The affected platform, component and version/commit.
- Steps to reproduce or a minimal proof of concept.
- Any relevant logs, with tokens, personal data and other secrets removed.
- A suggested mitigation, if known.

Please allow reasonable time for investigation and a fix before public disclosure. The maintainer may ask for additional information to validate and resolve the report.

## Scope and security-sensitive areas

Areas that deserve particular care include:

- OAuth authorization, redirect handling, tokens and provider permissions.
- Local databases, browser storage, backup archives and restore/import paths.
- PDF/document parsing and file import/export.
- The local offline HTTP server and its network binding.
- Android release signing and GitHub Actions workflows.
- Third-party packages and build tooling.

## Security practices for contributors and deployers

- Never commit API secrets, OAuth client secrets, refresh/access tokens, keystores, signing passwords, private keys or real user backups.
- Use test accounts and synthetic data in issues, screenshots and tests.
- Keep dependencies and build tools reasonably current; review dependency updates before merging.
- Restrict local development/offline servers to `127.0.0.1` unless LAN access is intentionally required on a trusted network.
- Store release-signing credentials in a secure secret manager or CI secret store, not in source control.
- Review OAuth scopes, redirect URIs and provider configuration before deployment.

## Security is not guaranteed

EXAMSET is provided under the terms of its license and without a warranty. This policy describes a reporting process; it is not a promise of response time, support availability or a particular security-maintenance period.
