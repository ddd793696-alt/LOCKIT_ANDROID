# Mobile-only GitHub Actions build

1. GitHub app or github.com mobile browser -> create a **private** repository named `LOCKIT-USER`.
2. Upload all files and folders from this project so `settings.gradle`, `build.gradle`, `app/`, and `.github/` are at repository root.
3. In repository Settings -> Actions -> General, ensure Actions are allowed.
4. Actions -> LOCKIT Android Build -> Run workflow.
5. Wait for the green successful run. Open it and download the `LOCKIT-USER-debug-apk` artifact.
6. Extract the ZIP artifact and install `app-debug.apk` on the Android phone.

If the build fails, open the failed job and share the first red error section. Do not share any passwords or secret keys.
