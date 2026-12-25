# LOCKIT 1.2.0 audit and fixes

## Android source changes
- Replaced the purple accent palette with a red / near-black palette.
- Added a moving red ambient background animation.
- Replaced the header letter tile and adaptive launcher foreground with the new red LOCKIT icon.
- Added vertical feed pull-to-refresh and a visible Refresh action; refresh reloads latest public posts without killing the Android process.
- File picker MIME types now follow the selected category instead of `*/*` for the main upload flow.
- Upload and replacement validation checks file signatures; APK/AAB and Office ZIP containers require their expected internal entries rather than accepting any ZIP.
- Mobile upload size capped at 50 MB; failed finalization attempts trigger cleanup of the just-uploaded storage object.
- Public feed creator lookup uses a separate public-card table containing username/avatar only; private profile bio is not exposed.

## Supabase audit findings (live project inspected 2026-12-24)
- Project status was ACTIVE_HEALTHY.
- `lockit-files` is private; `lockit-avatars` is public. Owner-folder Storage policies are present.
- Storage logs show a recent 18 MB MP4 object upload returned HTTP 200, but no matching `lockit_files` row existed. The object was left untouched; this isolates the issue to the finalization/database stage rather than the Storage upload request.
- Several `lockit-create-share-link` calls returned HTTP 400; investigate their response body in app UI / function logs when reproducing.
- The live migration history did not include public creator cards. A separate `lockit_public_profiles` table was created with public SELECT and owner-only writes; only username/avatar are copied, never bio.
- Supabase advisor reported leaked-password protection disabled and two unindexed foreign keys on share links.

## Verification status
- Live migration was applied and the new table/policies were queried successfully. Existing public-card rows were backfilled from profile username/avatar only.
- `lockit-finalize-upload` is deployed as ACTIVE version 5 with JWT verification enabled.
- Android XML resources parse and Kotlin parser diagnostics contain no syntax errors; full Android Gradle compilation and device testing have not been run in this environment.
- Do not delete or reset existing tables, buckets, or uploaded objects.
