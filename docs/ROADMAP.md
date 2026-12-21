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
