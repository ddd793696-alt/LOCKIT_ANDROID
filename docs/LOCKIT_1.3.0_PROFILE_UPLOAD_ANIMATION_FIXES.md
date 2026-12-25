# LOCKIT 1.3.0 update

- Reworked the red animated backdrop with visible moving glow ribbons, drifting light particles and pulsing red gradients.
- Replaced launcher logo artwork with the new glossy red lock/link mark and deep black adaptive icon background.
- Changed Profile to a view-first screen; Edit Profile opens the username, bio and photo editor. Saving synchronizes private and public creator profile rows.
- Restricted Apps picker to APK MIME type only; removed generic application/octet-stream from that picker.
- Upload finalization no longer downloads the entire object just to repeat byte-signature checks already performed by the Android app. It still checks authenticated ownership, category/extension allow-list, object existence and 50 MB limit before creating the database record and share link.

The Android Gradle build must be verified by GitHub Actions.
