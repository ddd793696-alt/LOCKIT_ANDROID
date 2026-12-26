# LOCKIT – Native Android Gradle project

- App: LOCKIT
- Package: `com.haarismod.lockit`
- Developer credit: Created by HAARIS MODS
- UI: Native Kotlin + Jetpack Compose (no HTML/WebView)
- Auth: Supabase Kotlin SDK, Google OAuth, PKCE, Android deep link
- Build: GitHub Actions `assembleRelease`

## Supabase / Google values
Supabase URL: `https://ujlpgdaydzycanujfshr.supabase.co`
Supabase publishable key: configured in `app/build.gradle.kts` from the value supplied in chat. Publishable keys are intended for client apps; never add a service-role or secret key here.

Android callback URL: `com.haarismod.lockit://login-callback`
Google Web OAuth authorized redirect URI: `https://ujlpgdaydzycanujfshr.supabase.co/auth/v1/callback`
Google Client Secret must remain only in Supabase Dashboard > Authentication > Providers > Google. It is not included in this ZIP.

## What's implemented
- Native dark/purple login screen with animated aurora background.
- Glass-style cards and native bottom navigation.
- Google OAuth launch via Supabase, PKCE flow and app deep-link handling.
- Session check and sign-out.
- Adaptive launcher icon resources for round and squircle launcher masks.
- Home, Create, Links and Profile app shell.

## Important: remaining backend work
This is the native app foundation and Google OAuth integration stage, **not yet a production-ready private file-sharing app**. Create and Links screens are marked as pending. Before real file uploads, implement and test:
- private Supabase Storage bucket and Storage RLS policies;
- signed upload/download URLs created by a trusted backend;
- owner/recipient-bound share-link authorization;
- database records, expiry checks on every access, scheduled deletion of original and preview;
- moderation/reporting and audit logs.

Do not make the bucket public. Do not put Google Client Secret or Supabase service-role key in the Android app.

## Build
Requirements: JDK 17, Android SDK 36, Gradle 8.13.
GitHub Actions workflow: `.github/workflows/android-release.yml`.
It runs `assembleRelease`, not `assembleDebug`.

### Release signing
For an installable APK and future in-place updates, use one persistent release keystore. Add these GitHub Actions repository secrets:
- `LOCKIT_KEYSTORE_BASE64` (base64-encoded `.jks` file)
- `LOCKIT_STORE_PASSWORD`
- `LOCKIT_KEY_ALIAS`
- `LOCKIT_KEY_PASSWORD`

If these are absent, Actions still builds a Release-variant APK but it is **unsigned and cannot be installed** until signed. The workflow decodes `LOCKIT_KEYSTORE_BASE64` to a temporary JKS file and exports `LOCKIT_KEYSTORE_PATH` for Gradle; the same keystore must be retained for future updates. Keep the same keystore for every future update; losing it prevents normal in-place app updates.

## Google OAuth testing
When Google OAuth publishing status is Testing, only emails added under Google Auth Platform > Audience > Test users can sign in. Your listed Gmail can sign in; another Gmail must also be added to Test users. Production access may require completing Google's publishing/verification requirements.

## Public / Private upload update
See `docs/FEATURE_STATUS.md` for exact implementation status and remaining release gaps. The upload screen now includes Public/Private selection, six file categories, client-side type/signature checks, private-bucket upload, generated share links, and a public feed query. The Supabase project also has the `lockit-finalize-upload`, `lockit-resolve-share-link`, and `lockit-open-public-file` Edge Functions deployed.

**This is not yet a production-complete release.** Automatic expired-object deletion, link-history/revocation UI, recipient binding, admin/moderation, deeper archive validation/malware scanning, and payment processing remain outstanding. The finalization function verifies common signatures server-side; do not treat filename or MIME checks alone as a security boundary.


## LOCKIT 1.1.0 update
- Five-tab navigation: Home, Create, Public Feed, Links, Profile.
- Public feed fetches signed preview URLs and renders video/photo/audio previews instead of showing raw HTML source.
- Owner upload history with copy/share, title editing, file replacement, link revocation, and delete actions.
- Editable profile username, bio, and avatar image URL.
- Secure-window flag blocks normal Android screenshots and screen recording in the app (external camera capture cannot be prevented).
- Supabase migration adds owner-only profile data and stores new share URLs for owner link history.

### Build and test 1.1.0
Run the `LOCKIT Android Release` GitHub Actions workflow after pushing this source. The workflow requires all four signing secrets (`LOCKIT_KEYSTORE_BASE64`, `LOCKIT_STORE_PASSWORD`, `LOCKIT_KEY_ALIAS`, `LOCKIT_KEY_PASSWORD`) and verifies the produced APK signature before publishing the artifact. See `docs/FEATURE_STATUS.md` for feature scope and limitations.


Current source update: LOCKIT 1.3.3 adds real TUS upload progress and chunked file transfer. See `docs/LOCKIT_1.3.3_UPLOAD_PROGRESS.md`.
