import { createClient } from "https://esm.sh/@supabase/supabase-js@2";
const cors={"Access-Control-Allow-Origin":"*","Access-Control-Allow-Headers":"authorization, x-client-info, apikey, content-type","Access-Control-Allow-Methods":"GET, POST, OPTIONS"};
Deno.serve(async(req:Request)=>{
 if(req.method==="OPTIONS")return new Response("ok",{headers:cors});
 if(req.method!=="GET"&&req.method!=="POST")return new Response("Method not allowed",{status:405,headers:cors});
 try{
  const token=req.method==="GET"?new URL(req.url).searchParams.get("token"):(await req.json()).token;
  if(typeof token!=="string"||token.length<32||token.length>256)return new Response("Invalid link",{status:400,headers:cors});
  const digest=await crypto.subtle.digest("SHA-256",new TextEncoder().encode(token));
  const hash=Array.from(new Uint8Array(digest)).map(v=>v.toString(16).padStart(2,"0")).join("");
  const admin=createClient(Deno.env.get("SUPABASE_URL")!,Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")!,{auth:{persistSession:false}});
  const {data:link}=await admin.from("lockit_share_links").select("file_id,expires_at,revoked_at").eq("token_hash",hash).maybeSingle();
  if(!link||link.revoked_at||(link.expires_at&&new Date(link.expires_at).getTime()<=Date.now()))return new Response("Link expired or unavailable",{status:404,headers:cors});
  const {data:f}=await admin.from("lockit_files").select("title,object_path,category,mime_type,file_size,is_active,expires_at").eq("id",link.file_id).maybeSingle();
  if(!f||!f.is_active||(f.expires_at&&new Date(f.expires_at).getTime()<=Date.now()))return new Response("File expired or unavailable",{status:404,headers:cors});
  const storage=admin.storage.from("lockit-files");
  const {data:preview,error:pe}=await storage.createSignedUrl(f.object_path,300);
  const {data:download,error:de}=await storage.createSignedUrl(f.object_path,300,{download:f.title});
  if(pe||!preview||de||!download)throw pe??de??new Error("Unable to sign file URLs");
  if(req.method==="POST")return new Response(JSON.stringify({title:f.title,category:f.category,preview_url:preview.signedUrl,download_url:download.signedUrl}),{headers:{...cors,"Content-Type":"application/json","Cache-Control":"no-store"}});
  const safe=String(f.title).replace(/[&<>"']/g,c=>({"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;","'":"&#39;"}[c]!));
  const media=f.category==="video"?`<video controls playsinline preload="metadata" src="${preview.signedUrl}"></video>`:f.category==="photo"?`<img alt="${safe}" src="${preview.signedUrl}">`:f.category==="audio"?`<audio controls src="${preview.signedUrl}"></audio>`:f.category==="pdf"?`<iframe title="${safe}" src="${preview.signedUrl}"></iframe>`:`<div class="file">${f.category.toUpperCase()} FILE<br><small>${Math.ceil(f.file_size/1024)} KB</small></div>`;
  const html=`<!doctype html><html><head><meta name="viewport" content="width=device-width,initial-scale=1"><title>${safe} · LOCKIT</title><style>body{margin:0;background:#090813;color:#fff;font:16px system-ui;padding:22px}.wrap{max-width:760px;margin:8vh auto;background:#211b35;border:1px solid #5b5077;border-radius:24px;padding:22px}video,img,.pdf{width:100%;max-height:65vh;object-fit:contain;background:#000;border-radius:14px}audio{width:100%}.file{padding:40px;text-align:center;background:#120f20;border-radius:14px;color:#c7b6ff}a{display:block;text-align:center;margin-top:22px;padding:17px;border-radius:16px;background:#b59aff;color:#171126;text-decoration:none;font-weight:700}</style></head><body><main class="wrap"><small>LOCKIT · PRIVATE CONTENT</small><h2>${safe}</h2>${media}<a href="${download.signedUrl}">Download</a></main></body></html>`;
  return new Response(html,{headers:{...cors,"Content-Type":"text/html; charset=utf-8","Cache-Control":"no-store"}});
 }catch{return new Response("Unable to open this link",{status:500,headers:cors});}
});
