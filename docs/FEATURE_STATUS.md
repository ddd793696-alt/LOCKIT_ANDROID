# LOCKIT 1.1.0 feature status

## Implemented in this source update
- Five bottom tabs: Home, Create, Public Feed, Links, Profile.
- Public feed loads only public active file rows and requests short-lived signed preview/download URLs from `lockit-open-public-file`.
- Video preview uses Android `VideoView`; image preview uses Coil; audio uses Android media controls. PDF is linked to the secure browser preview page; unsupported document/app formats show category labels and manual download action.
- Private share endpoint returns a preview page with a user-initiated Download button.
- Links history lists owner uploads and supports copy/share, title edit, replace file, revoke link, delete file, and regenerate missing old share links.
- Profile supports username, bio, profile image upload, and logout.
- `FLAG_SECURE` is enabled for the app window to block normal Android screenshots and screen recording.
- Upload validation checks category extension and file signatures client-side; server verifies user ownership, object existence, size, category and extension; client also checks file signatures before upload.

## Supabase changes applied
- `lockit_profiles` owner-only profile table and RLS policies.
- `lockit_files.share_url` column for owner link history.
- Owner delete policy for `lockit_files`.
- Public `lockit-avatars` bucket with owner-folder write policies and public read.
- Edge Functions: `lockit-finalize-upload` v3, `lockit-resolve-share-link` v3, `lockit-open-public-file` v4, `lockit-create-share-link` v1.

## Known limitations / verify before production
- Android APK compilation and device testing have not been run in this environment. Run GitHub Actions before installing.
- PDF preview is currently through the secure share page rather than an embedded native PDF renderer.
- DOC/DOCX/XLS/XLSX/PPT/PPTX and APK/AAB do not have in-app content viewers; they show file-type metadata and manual download.
- Profile avatar picker supports JPG/PNG/WebP based on MIME; verify storage policy and image rendering on device.
- Screen capture blocking is best-effort Android `FLAG_SECURE`; it cannot prevent capture using an external camera or every modified/rooted device.
- New uploads store their share URL. Old links whose raw bearer token was never stored cannot be reconstructed; the app can generate a fresh share link for still-active files.
- Payment processing is not included. Download is currently a manual action, as requested for this phase.
