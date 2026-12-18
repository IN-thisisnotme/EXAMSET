# EXAMSET Privacy and Data Handling

**Status:** Repository-level privacy information. This document describes behavior visible in this source snapshot; it is not a substitute for a deployment-specific privacy notice or legal review.

## Overview

EXAMSET includes Android, web and standalone offline application components. The application supports local study/examination workflows and optional backup or synchronization features. The exact data flow depends on the platform, features used, browser/device settings and integrations configured by the user.

## Data that may be stored

Depending on the features used, EXAMSET may store or process:

- Questions, examination papers, answers, attempts and related study records.
- Study notes, documents, vocabulary entries, flashcards and planning information.
- Application preferences, theme and accessibility settings, reminders and usage state.
- Imported documents and PDF-related working data.
- Backup archives or exported data created by the user.
- Cloud-account identifiers and OAuth authentication material needed for an enabled integration.

This list describes categories represented by application functionality; it does not mean every category is collected from every user.

## Local storage

The Android application uses a local Room database and Android application storage for relevant app data. Android cloud authentication tokens are handled by the app's `CloudAuthStore`, which encrypts token bundles using an Android Keystore-backed AES-GCM key where available.

The web application uses browser-side storage mechanisms, including local storage, session storage and IndexedDB in relevant features. Browser data is associated with the browser profile and origin. Clearing site data, using private browsing, changing browsers or uninstalling an application may affect locally stored information. Users should export or back up important information before clearing storage or changing devices.

The standalone HTML build runs in a browser context. Browser support and storage behavior may differ from a normal hosted web application.

## Optional cloud backup and synchronization

Cloud features are optional and require user action/configuration. The source includes integrations for:

- Google Drive.
- Microsoft OneDrive.
- User-selected local files and folders, including folders synchronized by a cloud-drive desktop client.

When a user connects a provider and initiates or enables backup/synchronization, the selected backup content and the information required to perform the operation may be sent to that provider. The provider then processes that information under its own terms and privacy policy.

The Android Google Drive flow requests the `drive.file`, `email` and `profile` scopes. The Android Microsoft flow requests `Files.ReadWrite.AppFolder`, `offline_access` and `User.Read`. The web flows request provider scopes defined in the web source. Provider APIs, scopes and consent screens can change; users should review the current consent screen before authorizing access.

EXAMSET does not operate the Google or Microsoft cloud services. Disconnecting an account in EXAMSET should not be assumed to delete copies already uploaded to the provider. Review and delete remote backups separately in the relevant provider account if desired.

## Authentication and credentials

- Do not share OAuth tokens, refresh tokens, client secrets, signing keys or backup archives.
- Android token bundles are encrypted using Android Keystore-backed encryption in the current implementation.
- Browser OAuth flows use browser storage for parts of the authentication process. Browser storage is not equivalent to a server-side secret vault; protect access to the browser profile and device.
- OAuth client IDs may be configured by the user/operator for provider integrations. Never embed a confidential OAuth client secret in a public client application or commit it to this repository.

## Permissions

The Android manifest declares permissions including internet/network state, microphone recording, notifications, notification policy access, vibration, exact alarms and boot-completed handling. The operating system and app features determine when permissions are requested or used. Users can review and revoke permissions in Android settings; some features may stop working when a required permission is denied.

## Network activity

Network access is used for configured cloud integrations and relevant external services/dependencies. The presence of the Android `INTERNET` permission does not by itself mean that all personal study data is continuously uploaded. Review the source and the enabled features for the behavior of a particular build.

## Data sharing and analytics

This repository documentation does not assert that every third-party library, operating-system service or hosting provider has no diagnostics or telemetry. Any deployment that adds analytics, crash reporting, advertising, a backend service or additional integrations must update this notice to identify the data involved, purposes, recipients and applicable controls.

## User choices and data management

Users should:

1. Keep devices and browser profiles protected with device-level access controls.
2. Use local export/backup features before clearing application or browser data.
3. Enable cloud backup only when they understand the selected provider and destination.
4. Review provider permissions and remove an integration when it is no longer needed.
5. Manage already-uploaded copies directly with the relevant cloud provider.

## Children's privacy

The repository does not establish a dedicated child-directed service or age-verification process. Anyone distributing EXAMSET in a context involving children must assess applicable legal requirements and provide any required notices and controls.

## Changes to this document

This notice should be reviewed whenever storage, permissions, cloud providers, analytics, backend services or other data-processing behavior changes. The source code for the exact release being distributed should be checked before relying on this document.
