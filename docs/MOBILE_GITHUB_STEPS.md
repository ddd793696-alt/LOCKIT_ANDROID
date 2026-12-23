# Install LOCKIT 1.1.0 source from Android

1. Download the ZIP and extract it with the phone's Files app.
2. Open `github.com/ddd793696-alt/LOCKIT_ANDROID` in GitHub Mobile.
3. Open the `main` branch and replace the repository files with the extracted project files. Keep the repository root layout; do not upload the ZIP as a single file.
4. Commit the changes to `main`.
5. Open **Actions → LOCKIT Android Release → Run workflow**.
6. Wait for the workflow to finish. It must show a green successful run and the APK signature verification step must pass.
7. Open the run's **Artifacts** section and download `LOCKIT-Android-Release`.
8. Extract the artifact ZIP and install `LOCKIT-release.apk`.

Do not upload the keystore, passwords, Base64 signing key, or any Supabase service-role secret. The workflow reads the existing GitHub repository secrets.

The Supabase database additions and Edge Function deployments for this update have already been applied to project `ujlpgdaydzycanujfshr`. Do not manually rerun the SQL migration against the live database.
