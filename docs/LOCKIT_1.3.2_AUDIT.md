# LOCKIT 1.3.2 – project audit and fixes

## Included changes
- Rebuilt the adaptive launcher foreground around a centered chain-link mark with transparent padding, so Android launcher masks can crop to the device's round or squircle shape without clipping the artwork.
- Kept separate adaptive and round launcher resource declarations; both use the same safe foreground and a deep-red background layer.
- Added a real monochrome silhouette asset for Android themed icons.
- Updated the in-app header logo to match the new chain-link identity.
- Bumped Android version to 1.3.2 / versionCode 7.
- Hardened replacement uploads: if the database switch fails, the newly uploaded replacement object is removed; after the database switch succeeds, the old object is cleaned up best-effort and the existing share link remains attached to the file record.
- Restricted replacement APK category to APK only, matching the create picker and server-side finalizer.

## Reviewed
- Supabase schema and RLS policies for `lockit_files`, `lockit_share_links`, `lockit_profiles`, `lockit_public_profiles`, and Storage objects.
- Live `lockit-finalize-upload` function version and recent function logs.
- The old upload failure was logged at `database-share-url` with Postgres `42501` (permission denied). The `service_role` now has column-level UPDATE permission on `lockit_files.share_url`; a privilege check confirmed this. No newer matching finalizer error was present in the inspected logs, and the user confirmed a later upload succeeded.
- Create upload remains restricted by category extension and file-signature checks, with a 50 MB mobile upload limit.
- Home and Public Feed pull-to-refresh implementations, profile edit flow, and adaptive icon manifest references.

## Verification limits
- ZIP integrity and Android XML parsing were checked.
- Kotlin source parsing reported no syntax/`expecting` errors in the edited source.
- A full Android Gradle build was not run in this environment because an Android SDK/Gradle build environment is not installed. GitHub Actions must be used for the authoritative APK build check.
- No existing database rows, Storage objects, buckets, or Supabase policies were deleted or reset by this source update.
- Found one additional rollback permission gap: `service_role` could not DELETE from `lockit_share_links`, which could leave a link row behind if the final `share_url` update failed. Granted only the required DELETE privilege to `service_role` in the live project and added a migration for reproducibility. A follow-up privilege query confirmed both required privileges.
