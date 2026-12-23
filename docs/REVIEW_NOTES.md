# LOCKIT source review notes

## Changes in this archive
- Replaced the one-time `currentSessionOrNull()` login decision with collection of Supabase Auth `sessionStatus`. The UI now waits for session initialization and switches to the signed-in shell when the OAuth deep-link callback establishes a session.
- Added a session-check loading state and a user-facing message for refresh failure.
- Release workflow now requires all four configured signing secrets and verifies the APK signature before uploading the artifact. It no longer silently publishes an unsigned release APK.

## Backend safety
- No Supabase SQL migration was added or changed as part of this source-only repair. Existing project tables, policies, buckets, and deployed Edge Functions are not modified by uploading this Android source ZIP.
- Never place Google OAuth Client Secret or Supabase service-role key in this repository or Android app.

## Still not complete / not verified
- Link history and revoke UI, recipient identity binding, admin/moderation tools, payment processing, and scheduled deletion of expired Storage objects are not implemented in this archive.
- APK/AAB archive validation is not a substitute for malware scanning.
- No Android SDK/Gradle installation was available in the review environment, so a local Gradle build and device OAuth test could not be performed. Run the GitHub Actions workflow and test Google sign-in on the installed APK before treating it as release-ready.
