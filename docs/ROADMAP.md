# LOCKIT roadmap

## Included in this ZIP
- Native Compose app shell and animated login background
- Supabase Google OAuth PKCE deep-link integration
- Adaptive launcher icon
- GitHub Actions Release-variant build workflow

## Required before real private file sharing
- Private Storage bucket + tested RLS policies
- Upload picker and signed upload flow
- Private link creation and recipient authorization
- Expiry enforcement on every access and scheduled file/preview deletion
- Admin moderation, audit logs and storage monitoring

Never unlock a file based only on a client-side success signal. Verify access on the backend.

## Preview-first sharing update
- Public feed cards now embed the public preview page inside the Android app.
- Public and private share-link Edge Function GET routes now return a LOCKIT preview page instead of redirecting directly to a download.
- Video, photo, audio, and PDF use inline preview elements. Other file categories show file details.
- The Download action is a separate button/link and uses a signed URL with download disposition.
- Private content remains excluded from the public feed; private preview is only available through a valid share token.
- Deploy the updated `lockit-open-public-file` and `lockit-resolve-share-link` Edge Functions from the `supabase/functions` directory before expecting the browser share-page behavior on the live project. Build and install a new Android APK to get the in-app public feed preview.
