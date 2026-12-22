import { createClient } from "https://esm.sh/@supabase/supabase-js@2";
const cors = { "Access-Control-Allow-Origin": "*", "Access-Control-Allow-Methods": "GET, OPTIONS" };
Deno.serve(async (req: Request) => {
  if (req.method === "OPTIONS") return new Response("ok", { headers: cors });
  if (req.method !== "GET") return new Response("Method not allowed", { status: 405, headers: cors });
  try {
    const id = new URL(req.url).searchParams.get("file_id");
    if (!id) return new Response("Missing file id", { status: 400, headers: cors });
    const admin = createClient(Deno.env.get("SUPABASE_URL")!, Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")!, { auth: { persistSession: false } });
    const { data: file, error } = await admin.from("lockit_files").select("title,object_path,visibility,is_active,expires_at").eq("id", id).maybeSingle();
    if (error || !file || file.visibility !== "public" || !file.is_active || (file.expires_at && new Date(file.expires_at).getTime() <= Date.now()))
      return new Response("Public file unavailable", { status: 404, headers: cors });
    const { data: signed, error: signError } = await admin.storage.from("lockit-files").createSignedUrl(file.object_path, 300, { download: file.title });
    if (signError || !signed) throw signError ?? new Error("Could not sign file");
    return Response.redirect(signed.signedUrl, 302);
  } catch {
    return new Response("Unable to open public file", { status: 500, headers: cors });
  }
});
