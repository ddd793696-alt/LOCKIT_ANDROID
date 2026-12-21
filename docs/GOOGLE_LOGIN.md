# Google Login configuration

Supabase Authentication > Providers > Google:
- Google provider enabled
- Web OAuth Client ID and Client Secret entered
- Skip nonce checks OFF for this browser OAuth flow
- Allow users without email OFF

Supabase Authentication > URL Configuration > Redirect URLs:
`com.haarismod.lockit://login-callback`

Google Cloud OAuth Web Client authorized redirect URI:
`https://ujlpgdaydzycanujfshr.supabase.co/auth/v1/callback`

Google Audience: External. While Publishing status is Testing, only listed Test users can authenticate.

Security: if the Google Client Secret was visible in a screenshot or shared chat, rotate it in Google Cloud and update Supabase. Never commit it to GitHub or the Android project.
