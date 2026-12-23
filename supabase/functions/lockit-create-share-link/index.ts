import { createClient } from "https://esm.sh/@supabase/supabase-js@2";
const cors={"Access-Control-Allow-Origin":"*","Access-Control-Allow-Headers":"authorization, x-client-info, apikey, content-type","Access-Control-Allow-Methods":"POST, OPTIONS"};
Deno.serve(async(req:Request)=>{
 if(req.method==="OPTIONS")return new Response("ok",{headers:cors});
 if(req.method!=="POST")return new Response("Method not allowed",{status:405,headers:cors});
 try{
  const jwt=req.headers.get("Authorization")?.replace(/^Bearer\s+/i,"");if(!jwt)throw new Error("Authentication required");
  const url=Deno.env.get("SUPABASE_URL")!,anon=Deno.env.get("SUPABASE_ANON_KEY")!,service=Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")!;
  const userClient=createClient(url,anon,{global:{headers:{Authorization:"Bearer "+jwt}},auth:{persistSession:false}});
  const {data:auth,error:authErr}=await userClient.auth.getUser(jwt);if(authErr||!auth.user)throw new Error("Invalid session");
  const {file_id}=await req.json();if(typeof file_id!=="string")throw new Error("Missing file id");
  const admin=createClient(url,service,{auth:{persistSession:false}});
  const {data:file,error}=await admin.from("lockit_files").select("id,owner_id,is_active,expires_at").eq("id",file_id).maybeSingle();
  if(error||!file||file.owner_id!==auth.user.id||!file.is_active)throw new Error("File not found or unavailable");
  if(file.expires_at&&new Date(file.expires_at).getTime()<=Date.now())throw new Error("File has expired");
  const bytes=crypto.getRandomValues(new Uint8Array(32));const token=btoa(String.fromCharCode(...bytes)).replace(/\+/g,"-").replace(/\//g,"_").replace(/=+$/g,"");
  const digest=await crypto.subtle.digest("SHA-256",new TextEncoder().encode(token));const hash=Array.from(new Uint8Array(digest)).map(v=>v.toString(16).padStart(2,"0")).join("");
  const {error:insertErr}=await admin.from("lockit_share_links").insert({file_id,owner_id:auth.user.id,token_hash:hash,expires_at:file.expires_at});if(insertErr)throw insertErr;
  const shareUrl=url+"/functions/v1/lockit-resolve-share-link?token="+token;
  const {error:updateErr}=await admin.from("lockit_files").update({share_url:shareUrl}).eq("id",file_id).eq("owner_id",auth.user.id);if(updateErr)throw updateErr;
  return new Response(JSON.stringify({share_url:shareUrl}),{headers:{...cors,"Content-Type":"application/json","Cache-Control":"no-store"}});
 }catch(e){return new Response(JSON.stringify({error:e instanceof Error?e.message:"Could not create link"}),{status:400,headers:{...cors,"Content-Type":"application/json"}});}
});
