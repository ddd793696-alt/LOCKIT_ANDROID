# LOCKIT 1.3.1 updates

- Home now supports pull-down refresh and reloads the newest active public uploads from Supabase.
- Home displays a short recent-public-upload list after refresh.
- Public Feed retains its explicit Refresh action and its pull-to-refresh gesture.
- Launcher icon uses Android adaptive icon resources for both `android:icon` and `android:roundIcon`; the launcher applies the device's mask (round, squircle, or other supported shape). Foreground artwork is transparent and kept within the adaptive safe zone.
- Profile remains read-only by default; username, bio, and avatar controls are shown only after tapping Edit Profile.
- Version bumped to 1.3.1 (versionCode 6).

The Supabase `lockit-finalize-upload` permission correction was applied to the connected project separately. No storage bucket or existing upload was reset by this source update.
