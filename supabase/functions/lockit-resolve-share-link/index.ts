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
      .select("title,object_path,category,mime_type,file_size,is_active,expires_at")
      .eq("id", link.file_id).maybeSingle();
    if (!file || !file.is_active || (file.expires_at && new Date(file.expires_at).getTime() <= Date.now())) {
      return new Response("File expired or unavailable", { status: 404, headers: cors });
    }

    const storage = admin.storage.from("lockit-files");
    const { data: preview, error: previewError } = await storage.createSignedUrl(file.object_path, 300);
    const { data: download, error: downloadError } = await storage.createSignedUrl(file.object_path, 300, { download: file.title });
    if (previewError || !preview || downloadError || !download) throw previewError ?? downloadError ?? new Error("Signing failed");

    if (req.method === "GET") {
      const safeTitle = String(file.title).replace(/[&<>\"']/g, (c) => ({"&":"&amp;","<":"&lt;",">":"&gt;",'\"':"&quot;","'":"&#39;"}[c]!));
      const media = file.category === "video"
        ? `<video controls playsinline preload="metadata" src="${preview.signedUrl}"></video>`
        : file.category === "photo"
          ? `<img alt="${safeTitle}" src="${preview.signedUrl}" />`
          : file.category === "audio"
            ? `<audio controls preload="metadata" src="${preview.signedUrl}"></audio>`
            : file.category === "pdf"
              ? `<iframe title="${safeTitle}" src="${preview.signedUrl}" class="pdf"></iframe>`
              : `<div class="file">${file.category.toUpperCase()} FILE<br/><small>${Math.ceil(file.file_size / 1024)} KB</small></div>`;
      const html = `<!doctype html><html><head><meta name="viewport" content="width=device-width,initial-scale=1"><title>${safeTitle} · LOCKIT</title><style>body{margin:0;background:#090813;color:#fff;font:16px system-ui;padding:22px}.wrap{max-width:760px;margin:8vh auto;background:#211b35;border:1px solid #5b5077;border-radius:24px;padding:22px}h1{font-size:22px}video,img,.pdf{width:100%;max-height:65vh;object-fit:contain;background:#000;border-radius:14px}audio{width:100%}.file{padding:40px;text-align:center;background:#120f20;border-radius:14px;color:#c7b6ff}a{display:block;text-align:center;margin-top:22px;padding:17px;border-radius:16px;background:#b59aff;color:#171126;text-decoration:none;font-weight:700}</style></head><body><main class="wrap"><small>LOCKIT · PRIVATE SHARE</small><h1>${safeTitle}</h1>${media}<a href="${download.signedUrl}">Download</a></main></body></html>`;
      return new Response(html, { headers: { ...cors, "Content-Type": "text/html; charset=utf-8", "Cache-Control": "no-store" } });
    }
    return new Response(JSON.stringify({ title: file.title, preview_url: preview.signedUrl, download_url: download.signedUrl, category: file.category, mime_type: file.mime_type, url_expires_in_seconds: 300 }), {
      headers: { ...cors, "Content-Type": "application/json", "Cache-Control": "no-store" },
    });
  } catch {
    return new Response("Unable to open this link", { status: 500, headers: cors });
  }
});
