# LOCKIT_USER Android project

This is the first Android Gradle project for the LOCKIT **User App**. It packages the existing LOCKIT HTML/CSS/JS prototype inside a native Android WebView shell and builds a debug APK using GitHub Actions.

## Build on GitHub Actions
1. Create a private GitHub repository named `LOCKIT-USER`.
2. Upload/push the contents of this folder to the repository root (not the parent folder).
3. Open the repository's **Actions** tab and enable Actions if prompted.
4. Run **LOCKIT Android Build** using **Run workflow**, or push to `main`/`master`.
5. Open the completed workflow run, scroll to **Artifacts**, and download `LOCKIT-USER-debug-apk`.
6. Extract `app-debug.apk` on Android and install it. Allow installation from that file manager/browser when Android asks.

## Project details
- App label: LOCKIT
- Package: `com.haarismod.lockit.user`
- Version: `1.0.0` (prototype build)
- Min Android: 6.0 (API 23)
- Build: Android Gradle Plugin 8.7.3, Gradle 8.9, JDK 17

## Current limitations
This is a buildable **UI prototype wrapper**, not the finished marketplace. Sample listings are demo content. Supabase Auth, real database reads, secure uploads, signed preview/download URLs, Cashfree order/webhook verification, expiry cleanup, and update scheduling/install flow are not implemented yet. Do not use it for real payments or private content until those features and security policies are completed and tested.

The Supabase project URL and publishable key previously supplied by the owner are not embedded in this starter because the UI has no Supabase client integration yet. The publishable key is safe for client use when RLS and backend policies are correctly configured; never put secret/service-role keys in the app.

The admin app will be a separate Android project/repository after the user app is established.
