import { createClient } from "https://esm.sh/@supabase/supabase-js@2";

const cors = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type",
  "Access-Control-Allow-Methods": "POST, OPTIONS",
};
const allowed: Record<string, Set<string>> = {
  video: new Set(["mp4", "webm", "mov", "m4v"]),
  audio: new Set(["mp3", "m4a", "aac", "wav", "ogg", "flac"]),
  photo: new Set(["jpg", "jpeg", "png", "webp", "heic"]),
  pdf: new Set(["pdf"]),
  document: new Set(["doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "csv", "rtf"]),
  app: new Set(["apk", "aab"]),
};
function has(b: Uint8Array, a: number[]) { return b.length >= a.length && a.every((v, i) => b[i] === v); }
function ascii(b: Uint8Array, s: string, start = 0, count = 64) {
  return new TextDecoder("latin1").decode(b.slice(start, Math.min(b.length, start + count))).includes(s);
}
function zipHasName(b: Uint8Array, name: string): boolean {
  const needle = new TextEncoder().encode(name);
  outer: for (let i = 0; i <= b.length - needle.length; i++) {
    for (let j = 0; j < needle.length; j++) if (b[i + j] !== needle[j]) continue outer;
    return true;
  }
  return false;
}
function signatureOk(category: string, ext: string, b: Uint8Array): boolean {
  if (category === "pdf") return ascii(b, "%PDF-", 0, 16);
  if (category === "photo") return ext === "jpg" || ext === "jpeg" ? has(b,[255,216,255]) : ext === "png" ? has(b,[137,80,78,71,13,10,26,10]) : ext === "webp" ? has(b,[82,73,70,70]) && ascii(b,"WEBP",8,16) : ext === "heic" && ascii(b,"ftyp",4,16);
  if (category === "video") return ascii(b,"ftyp",4,24) || has(b,[26,69,223,163]);
  if (category === "audio") return ext === "mp3" ? has(b,[73,68,51]) || (b.length>1 && b[0]===255 && (b[1]&224)===224) : ext === "wav" ? has(b,[82,73,70,70]) && ascii(b,"WAVE",8,16) : ext === "ogg" ? has(b,[79,103,103,83]) : ext === "flac" ? has(b,[102,76,97,67]) : ext === "aac" ? has(b,[255,241]) || has(b,[255,249]) : ascii(b,"ftyp",4,24);
  if (category === "app") return has(b,[80,75,3,4]) && zipHasName(b, ext === "apk" ? "AndroidManifest.xml" : "BundleConfig.pb");
  if (["docx","xlsx","pptx"].includes(ext)) return has(b,[80,75,3,4]) && zipHasName(b,"[Content_Types].xml");
  if (["doc","xls","ppt"].includes(ext)) return has(b,[208,207,17,224,161,177,26,225]);
  if (ext === "rtf") return ascii(b,"{\\rtf",0,16);
  if (ext === "txt" || ext === "csv") return b.length > 0 && b.slice(0,128).every((v)=>v>=9 || v===9 || v===10 || v===13);
  return false;
}

Deno.serve(async (req: Request) => {
  if (req.method === "OPTIONS") return new Response("ok", { headers: cors });
  if (req.method !== "POST") return new Response("Method not allowed", { status: 405, headers: cors });
  try {
    const authHeader = req.headers.get("Authorization") ?? "";
    const jwt = authHeader.replace(/^Bearer\s+/i, "");
    if (!jwt) return new Response("Authentication required", { status: 401, headers: cors });
    const url = Deno.env.get("SUPABASE_URL")!;
    const anon = Deno.env.get("SUPABASE_ANON_KEY")!;
    const service = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")!;
    const userClient = createClient(url, anon, { global: { headers: { Authorization: `Bearer ${jwt}` } }, auth: { persistSession: false } });
    const { data: authData, error: authError } = await userClient.auth.getUser(jwt);
    if (authError || !authData.user) return new Response("Invalid session", { status: 401, headers: cors });
    const userId = authData.user.id;
    const body = await req.json();
    const { object_path, title, category, visibility, mime_type, expiry_days } = body;
    if (typeof object_path !== "string" || !object_path.startsWith(`${userId}/`)) throw new Error("Invalid storage path");
    if (typeof title !== "string" || title.trim().length < 1 || title.trim().length > 120) throw new Error("Invalid title");
    if (!(category in allowed) || !["public", "private"].includes(visibility)) throw new Error("Invalid category or visibility");
    if (![1,2,3,5].includes(expiry_days)) throw new Error("Invalid expiry period");
    const ext = object_path.split(".").pop()?.toLowerCase() ?? "";
    if (!allowed[category].has(ext)) throw new Error("Extension does not match category");

    const admin = createClient(url, service, { auth: { persistSession: false } });
    const { data: blob, error: downloadError } = await admin.storage.from("lockit-files").download(object_path);
    if (downloadError || !blob) throw new Error("Uploaded object could not be verified");
    if (blob.size <= 0 || blob.size > 50 * 1024 * 1024) throw new Error("File must be between 1 byte and 50 MB");
    const bytes = new Uint8Array(await blob.arrayBuffer());
    if (!signatureOk(category, ext, bytes)) throw new Error("File content does not match selected category");

    const expiresAt = new Date(Date.now() + expiry_days * 86400000).toISOString();
    const fileId = crypto.randomUUID();
    const { error: insertError } = await admin.from("lockit_files").insert({
      id: fileId, owner_id: userId, title: title.trim(), category, visibility,
      object_path, mime_type: typeof mime_type === "string" ? mime_type : "application/octet-stream",
      file_size: blob.size, expires_at: expiresAt,
    });
    if (insertError) throw insertError;

    const tokenBytes = crypto.getRandomValues(new Uint8Array(32));
    const token = btoa(String.fromCharCode(...tokenBytes)).replace(/\+/g,"-").replace(/\//g,"_").replace(/=+$/g,"");
    const tokenHashBytes = await crypto.subtle.digest("SHA-256", new TextEncoder().encode(token));
    const tokenHash = Array.from(new Uint8Array(tokenHashBytes)).map((v)=>v.toString(16).padStart(2,"0")).join("");
    const shareUrl = `${url}/functions/v1/lockit-resolve-share-link?token=${token}`;
    const { error: linkError } = await admin.from("lockit_share_links").insert({ file_id: fileId, owner_id: userId, token_hash: tokenHash, expires_at: expiresAt });
    if (linkError) {
      await admin.from("lockit_files").delete().eq("id", fileId);
      throw linkError;
    }
    const { error: saveError } = await admin.from("lockit_files").update({ share_url: shareUrl }).eq("id", fileId).eq("owner_id", userId);
    if (saveError) {
      await admin.from("lockit_share_links").delete().eq("file_id", fileId);
      await admin.from("lockit_files").delete().eq("id", fileId);
      throw saveError;
    }
    return new Response(JSON.stringify({ file_id: fileId, share_url: shareUrl, expires_at: expiresAt }), {
      status: 200, headers: { ...cors, "Content-Type": "application/json", "Cache-Control": "no-store" },
    });
  } catch (error) {
    const message = error instanceof Error ? error.message : "Upload validation failed";
    return new Response(JSON.stringify({ error: message }), { status: 400, headers: { ...cors, "Content-Type": "application/json" } });
  }
});
