import { createClient } from "https://esm.sh/@supabase/supabase-js@2";
const cors={"Access-Control-Allow-Origin":"*","Access-Control-Allow-Headers":"authorization, x-client-info, apikey, content-type","Access-Control-Allow-Methods":"GET, OPTIONS"};
Deno.serve(async(req:Request)=>{
 if(req.method==="OPTIONS")return new Response("ok",{headers:cors});
 if(req.method!=="GET")return new Response("Method not allowed",{status:405,headers:cors});
 try{
  const u=new URL(req.url),id=u.searchParams.get("file_id");
  if(!id)return new Response("Missing file id",{status:400,headers:cors});
  const admin=createClient(Deno.env.get("SUPABASE_URL")!,Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")!,{auth:{persistSession:false}});
  const {data:f,error}=await admin.from("lockit_files").select("title,object_path,category,mime_type,file_size,visibility,is_active,expires_at").eq("id",id).maybeSingle();
  if(error||!f||f.visibility!=="public"||!f.is_active||(f.expires_at&&new Date(f.expires_at).getTime()<=Date.now()))return new Response("Public file unavailable",{status:404,headers:cors});
  const storage=admin.storage.from("lockit-files");
  const {data:s,error:se}=await storage.createSignedUrl(f.object_path,300);
  const {data:d,error:de}=await storage.createSignedUrl(f.object_path,300,{download:f.title});
  if(se||!s||de||!d)throw se??de??new Error("Signing failed");
  if(u.searchParams.get("format")==="json")return new Response(JSON.stringify({title:f.title,category:f.category,mime_type:f.mime_type,preview_url:s.signedUrl,download_url:d.signedUrl}),{headers:{...cors,"Content-Type":"application/json","Cache-Control":"no-store"}});
  const safe=String(f.title).replace(/[&<>"']/g,c=>({"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;","'":"&#39;"}[c]!));
  const media=f.category==="video"?`<video controls playsinline preload="metadata" src="${s.signedUrl}"></video>`:f.category==="photo"?`<img alt="${safe}" src="${s.signedUrl}">`:f.category==="audio"?`<audio controls src="${s.signedUrl}"></audio>`:f.category==="pdf"?`<iframe src="${s.signedUrl}"></iframe>`:`<p>${f.category.toUpperCase()} file. Open in LOCKIT to view file details.</p>`;
  const html=`<!doctype html><html><head><meta name="viewport" content="width=device-width,initial-scale=1"><title>${safe} · LOCKIT</title><style>body{background:#090813;color:white;font:16px system-ui;padding:20px}main{max-width:760px;margin:5vh auto;background:#211b35;border:1px solid #5b5077;border-radius:24px;padding:20px}video,img,iframe{width:100%;max-height:70vh;background:#000;border:0;border-radius:14px}audio{width:100%}</style></head><body><main><small>LOCKIT · PUBLIC CONTENT</small><h2>${safe}</h2>${media}<a href="${d.signedUrl}">Download</a></main></body></html>`;
  return new Response(html,{headers:{...cors,"Content-Type":"text/html; charset=utf-8","Cache-Control":"no-store"}});
 }catch{return new Response("Unable to open public file",{status:500,headers:cors});}
});
