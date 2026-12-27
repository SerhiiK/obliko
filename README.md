# Obliko

Obliko is a personal income and expense tracker for Android. The local build lets you open accounts, record and edit expenses in UAH, and review monthly spending offline. The target domain is `obliko.app`.

## Run Android

For a test install, open a successful **Checks** run in GitHub Actions and download the **obliko-debug** artifact. Extract the ZIP and open `app-debug.apk` on Android 8 or later. The artifact is available for 14 days. Each hosted build uses a temporary debug signing key. Android may reject an in-place upgrade from another build. Uninstalling the app erases its local ledger, so use sample data for testing.

Open [android/](android/) in Android Studio with JDK 17 and Android SDK 36. Run the `app` configuration on an emulator or device with API 26 or later. To build and test from the command line, configure the Android SDK path and run these commands from the repository root.

```sh
cd android
./gradlew testDebugUnitTest assembleDebug lintDebug
```

Run `./gradlew connectedDebugAndroidTest` from `android/` with a fresh test emulator to exercise account creation and expense editing. CI uses an Android 17 emulator for this check.

Add an account with an opening balance of 1,000 UAH. Select **Add expense**, enter **Fuel** and **250.01**, then save. Reopen the app and check for a balance of 749.99 UAH. The app accepts a comma or a decimal point and reuses a category when its trimmed name matches exactly.

Browse months with the arrows and filter expenses by account and category. The total reflects the visible rows. Account balances include all dates. Tap an expense to change its amount, category, account, or date. Move the Fuel expense to a second account and check that the first account returns to 1,000 UAH.

This build uses a single local profile. The first schema covers accounts, categories, and expenses. Income, deletion, and cloud sync are upcoming [milestones](docs/ROADMAP.md). The Android app runs independently of the API.

## Run the local API

Use Node.js 24 and npm. From the repository root, run the following commands.

```sh
cd backend
npm ci
npm run typecheck
npm test
npm run build
npm run dev
```

The build runs Wrangler in dry-run mode. The dev server serves [GET /health](api/openapi.yaml) at `http://localhost:8787/health` and returns `{"status":"ok"}`. The local Worker has no cloud resource bindings.

## Documentation

- [PRD 0.2](docs/PRD.md) covers the agreed MVP scope, requirements, and acceptance criteria.
- [Data model](docs/DATA_MODEL.md) describes the proposed entities, rules, and constraints for Room and D1.
- [Architecture](docs/ARCHITECTURE.md), [synchronization](docs/SYNCHRONIZATION.md), and [security](docs/SECURITY.md) describe the planned cloud integration.
- [Infrastructure](infrastructure/README.md), [observability](docs/OBSERVABILITY.md), and [backup and restore](docs/BACKUP.md) cover operational responsibilities.
- [Web](web/README.md) outlines the client planned after the Android release.
- [Repository instructions](AGENTS.md) describe how to work on Obliko.
