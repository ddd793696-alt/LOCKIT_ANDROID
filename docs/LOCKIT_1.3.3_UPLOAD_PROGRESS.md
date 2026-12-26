# LOCKIT 1.3.3 — Upload progress and streaming

## Changes
- Replaced whole-file-in-memory upload with Supabase Storage TUS resumable upload in 6 MiB chunks.
- Added full-screen live transfer UI showing actual transferred bytes, percentage, speed, and estimated remaining time.
- Added upload cancellation and cleanup of the unfinalized storage object on failure.
- Share link is displayed only after `lockit-finalize-upload` returns successfully.
- The finalize function now inspects only the first 64 KiB for file signatures instead of loading the entire uploaded object into memory.
- Raised the `lockit-files` bucket limit to 500 MiB via a migration. Supabase project/plan-level limits still apply.

## Required Supabase step
Apply `supabase/migrations/20261226130000_lockit_upload_limit_500mb.sql` in the existing project's SQL Editor. Do not delete existing rows, buckets, or objects.

## Important limit note
The project-level Supabase plan may impose a lower maximum upload size. The migration cannot override a plan-level limit. If Supabase returns a size/plan error, that limit must be checked in the Supabase dashboard.

## Build verification
This ZIP has been checked for archive integrity and source-level consistency. A full Android Gradle release build was not run in this environment; GitHub Actions must verify compilation and packaging.
