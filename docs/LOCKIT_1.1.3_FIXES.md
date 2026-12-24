# LOCKIT 1.1.3 source fixes

- Adds a softly animated purple ambient background behind the app screens.
- Changes Public Feed to a vertical swipe pager with media previews, creator display name/avatar, category badge, title and download action.
- Uses the Android document picker with a broad `*/*` filter, then validates the selected extension and file signature in the app/backend.
- Uses unique avatar object paths rather than overwriting a fixed avatar object, avoiding dependence on storage UPDATE permission.
- Restricts avatar uploads to JPG, PNG and WEBP, matching the configured bucket MIME allow-list.
- Uses MediaPlayer for audio previews instead of VideoView.

## Supabase migration

Apply `supabase/migrations/20261224120000_lockit_public_creator_profiles.sql` in the existing Supabase SQL Editor to allow public feed cards to read creator usernames and avatar URLs. It grants public read only; profile insert/update remain owner-only.

## Validation

The source ZIP can be integrity-tested. An Android Gradle build has not been run in this environment because this archive does not include a Gradle wrapper and no Android SDK/Gradle installation is available here. Run the repository's GitHub Actions release workflow to perform the authoritative Android build.
