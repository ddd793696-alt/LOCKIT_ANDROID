import { createClient } from "https://esm.sh/@supabase/supabase-js@2";

const cors = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type",
  "Access-Control-Allow-Methods": "GET, POST, OPTIONS",
};

Deno.serve(async (req: Request) => {
  if (req.method === "OPTIONS") return new Response("ok", { headers: cors });
  if (req.method !== "GET" && req.method !== "POST") {
    return new Response("Method not allowed", { status: 405, headers: cors });
  }

  try {
    const token = req.method === "GET"
      ? new URL(req.url).searchParams.get("token")
      : (await req.json()).token;
    if (typeof token !== "string" || token.length < 32 || token.length > 256) {
      return new Response("Invalid link", { status: 400, headers: cors });
    }

    const digest = await crypto.subtle.digest("SHA-256", new TextEncoder().encode(token));
    const tokenHash = Array.from(new Uint8Array(digest))
      .map((b) => b.toString(16).padStart(2, "0")).join("");

    const admin = createClient(
      Deno.env.get("SUPABASE_URL")!,
      Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")!,
      { auth: { persistSession: false } },
    );

    const { data: link } = await admin.from("lockit_share_links")
      .select("file_id,expires_at,revoked_at")
      .eq("token_hash", tokenHash).maybeSingle();
    if (!link || link.revoked_at || (link.expires_at && new Date(link.expires_at).getTime() <= Date.now())) {
      return new Response("Link expired or unavailable", { status: 404, headers: cors });
    }

    const { data: file } = await admin.from("lockit_files")
      .select("title,object_path,is_active,expires_at")
      .eq("id", link.file_id).maybeSingle();
    if (!file || !file.is_active || (file.expires_at && new Date(file.expires_at).getTime() <= Date.now())) {
      return new Response("File expired or unavailable", { status: 404, headers: cors });
    }

    const { data: signed, error } = await admin.storage.from("lockit-files")
      .createSignedUrl(file.object_path, 300, { download: file.title });
    if (error || !signed) throw error ?? new Error("Signing failed");

    if (req.method === "GET") return Response.redirect(signed.signedUrl, 302);
    return new Response(JSON.stringify({ title: file.title, download_url: signed.signedUrl, url_expires_in_seconds: 300 }), {
      headers: { ...cors, "Content-Type": "application/json", "Cache-Control": "no-store" },
    });
  } catch {
    return new Response("Unable to open this link", { status: 500, headers: cors });
  }
});
