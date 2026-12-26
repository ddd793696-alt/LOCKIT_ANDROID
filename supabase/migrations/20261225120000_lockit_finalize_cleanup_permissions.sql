-- Minimal service-role permissions required by lockit-finalize-upload.
-- The Edge Function runs with the service role only after validating the user's JWT.
-- Keep these as narrow column/table grants; do not grant broad table UPDATE.
grant update (share_url) on table public.lockit_files to service_role;
grant delete on table public.lockit_share_links to service_role;
