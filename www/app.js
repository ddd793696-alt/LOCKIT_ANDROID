document.addEventListener('DOMContentLoaded',()=>{
 const file=document.getElementById('file'), fileName=document.getElementById('fileName');
 if(file&&fileName) file.addEventListener('change',()=>{fileName.textContent=file.files&&file.files[0]?file.files[0].name:'Choose a file to upload';});
 const form=document.getElementById('creatorForm');
 if(form) form.addEventListener('submit',e=>{e.preventDefault();const msg=document.getElementById('formMessage');if(msg)msg.textContent='Secure upload is not connected yet. No file was uploaded, no public post was created, and no share link was generated.';});
 const profile=document.getElementById('profileBtn');if(profile)profile.addEventListener('click',()=>location.href='profile.html');
});