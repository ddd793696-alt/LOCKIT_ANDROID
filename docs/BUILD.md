# GitHub mobile workflow

1. Create a private GitHub repository named `LOCKIT-Android`.
2. Upload the contents of this ZIP to the repository root (do not upload the ZIP as a single file).
3. Open Actions and run `LOCKIT Android Release`.
4. The workflow requires all four signing secrets and verifies the APK signature. Configure `LOCKIT_KEYSTORE_BASE64`, `LOCKIT_STORE_PASSWORD`, `LOCKIT_KEY_ALIAS`, and `LOCKIT_KEY_PASSWORD` as repository Actions secrets before expecting an installable APK.
5. Reuse the same keystore for every later release.
