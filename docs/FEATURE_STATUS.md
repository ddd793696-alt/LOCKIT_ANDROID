# LOCKIT feature status (22 Dec 2026)

## Added in this update
- Compose auth UI observes Supabase `sessionStatus` instead of relying on a one-time session snapshot; it waits for auth initialization and responds to completed OAuth/deep-link sign-in and sign-out.
- Release workflow now requires all four signing secrets and verifies the generated APK signature before publishing the artifact.
- Native Compose upload screen with Video, Audio, Photos, PDF, Documents and Apps (APK/AAB) categories.
- Category-specific Android document picker filters, filename-extension/MIME checks, and client-side file-signature checks for common formats.
- Authenticated `lockit-finalize-upload` Edge Function independently checks ownership, file extension/category, actual file signatures, and a 100 MB upload cap before creating file metadata and a hashed share token.
- Public/Private visibility selection.
- Supabase private `lockit-files` bucket with owner-folder Storage RLS.
- `lockit_files` metadata table with owner/public-feed RLS.
- Random share tokens are generated client-side; only SHA-256 hashes are stored.
- `lockit_share_links` table with owner-scoped RLS.
- `lockit-resolve-share-link` Edge Function validates link/file expiry and revocation, then issues a five-minute signed download URL. GET links redirect to the signed URL.
- `lockit-open-public-file` Edge Function opens public feed files through a five-minute signed URL; private objects are never made public.
- Public feed query in Home screen.
- Copy/share actions for the generated link.

## Important security and release gaps
- Client-side signature checks are useful validation but are not sufficient against a modified client. A production upload-finalization Edge Function must independently inspect file signatures and enforce per-category limits before making metadata visible.
- Expiry blocks future link resolution, but scheduled deletion of expired Storage objects/previews has not yet been configured.
- Link history/revoke UI, recipient email/account binding, admin dashboard, moderation/reporting, audit trail, commission settlement, creator pricing controls and payment provider integration remain incomplete.
- The reference motion video was not present in the uploaded ZIP, so its exact animation timing and stop-to-screen behavior have not been recreated.
- The launcher resources remain the existing generic LOCKIT icon; the new horse artwork has not been integrated into adaptive/round/legacy mipmaps.
- A local Gradle/Android SDK build could not be run in this environment. Run the GitHub Actions workflow before treating this archive as release-ready.

## Public vs Private behavior
- Public metadata is queryable by signed-in and anonymous users only while active and unexpired. Public uploads also get an opaque share link.
- Private metadata is visible only to its owner; the private Storage bucket is never public. A share token is required to obtain a short-lived signed download URL.
- Do not expose the Supabase service-role key in the Android app. The Edge Function uses the platform-provided server secret.
