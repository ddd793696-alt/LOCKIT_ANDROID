-- Raise the LOCKIT bucket-level limit to 500 MB.
-- Supabase project/plan-level upload limits still take precedence.
UPDATE storage.buckets
SET file_size_limit = 524288000
WHERE id = 'lockit-files';
