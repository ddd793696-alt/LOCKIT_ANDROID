# LOCKIT USER — Liquid Glass Android project

This is a refreshed Android Gradle/WebView UI prototype for the LOCKIT User app.

## Included
- Premium dark / Liquid Glass-inspired responsive UI.
- No public marketplace feed or sample public creator cards.
- Private Vault / My Links empty states.
- Creator form with file picker support in Android WebView.
- Expiry choices: 24 hours, 2 days, 3 days, 5 days.
- `Created by HAARIS MODS` credit.
- GitHub Actions builds the Android **release variant** and uploads `LOCKIT-USER-release.apk`.

## Important: backend is not connected yet
The UI does not upload real files, generate real share links, authenticate users, charge payments, or enforce expiry yet. The form explicitly tells the user this. Do not distribute this as a working private file-sharing service.

The intended secure implementation is:
1. Supabase Auth.
2. A private Storage bucket (never public).
3. An Edge Function that authenticates the creator and accepts upload metadata.
4. Store a random share-token hash in the database, not a public object URL.
5. Recipient access goes through an Edge Function that checks token, payment state if applicable, and `expires_at > now()` before returning a short-lived signed URL.
6. Scheduled cleanup deletes both original and preview objects after expiry; access is denied immediately once expired.
7. Never place a Supabase service-role or payment secret in the Android app.

## Build from GitHub on mobile
1. Create a **private** repository named `LOCKIT-USER`.
2. Extract this ZIP and upload all files/folders to the repository root (not the ZIP file itself).
3. Open the repository's Actions tab. Enable Actions if GitHub asks.
4. Push to `main` or run `LOCKIT User Release Build` manually.
5. Open the successful run → Artifacts → `LOCKIT-USER-RELEASE-APK`.
6. Download and install `LOCKIT-USER-release.apk`.

## Signing warning
The workflow uses the runner's temporary debug signing key to sign the **release build variant** for install testing. The APK is a release-variant APK, not `app-debug.apk`, but this is NOT a permanent production signing identity. A future build from another runner may have a different signature and Android may reject it as an in-place update. Before public distribution, create a persistent upload keystore and configure it with GitHub Actions Secrets (`LOCKIT_KEYSTORE_BASE64`, `LOCKIT_KEYSTORE_PASSWORD`, `LOCKIT_KEY_ALIAS`, `LOCKIT_KEY_PASSWORD`), then change `signingConfig` to the persistent release signing config. Keep the keystore and passwords private and backed up.

## App identity
- Application ID: `com.haarismod.lockit.user`
- App label: `LOCKIT`
- Version: 1.1.0 (versionCode 2)
- Creator credit: HAARIS MODS
