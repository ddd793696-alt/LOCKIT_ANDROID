package com.haarismod.lockit.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.media.MediaPlayer
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.VideoView
import java.util.zip.ZipInputStream
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.Image
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.haarismod.lockit.BuildConfig
import com.haarismod.lockit.data.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.Google
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonArray
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID
import org.json.JSONObject

private val Night = Color(0xFF090607)
private val Purple = Color(0xFFFF3045)
private val Muted = Color(0xFFB9A9AC)

@Serializable private data class LockitFile(
    val id: String, val title: String, val category: String, val visibility: String,
    @SerialName("owner_id") val ownerId: String = "",
    @SerialName("object_path") val objectPath: String,
    @SerialName("mime_type") val mimeType: String = "application/octet-stream",
    @SerialName("file_size") val fileSize: Long = 0,
    @SerialName("share_url") val shareUrl: String? = null,
    @SerialName("expires_at") val expiresAt: String? = null,
    @SerialName("created_at") val createdAt: String? = null
)
@Serializable private data class PublicFile(val id:String,val title:String,val category:String,val mimeType:String="application/octet-stream",val previewUrl:String="")
@Serializable private data class LockitProfile(@SerialName("user_id") val userId:String,val username:String="",val bio:String="",@SerialName("avatar_url") val avatarUrl:String?=null)
@Serializable private data class PublicCreatorProfile(@SerialName("user_id") val userId:String,val username:String="",@SerialName("avatar_url") val avatarUrl:String?=null)
private data class Picked(val uri:Uri,val name:String,val mime:String,val size:Long)
private enum class Category(val label:String,val mime:Array<String>,val ext:Set<String>){
    VIDEO("Video",arrayOf("video/mp4","video/webm","video/quicktime"),setOf("mp4","webm","mov","m4v")), AUDIO("Audio",arrayOf("audio/mpeg","audio/mp4","audio/aac","audio/wav","audio/ogg","audio/flac"),setOf("mp3","m4a","aac","wav","ogg","flac")), PHOTO("Photos",arrayOf("image/jpeg","image/png","image/webp","image/heic"),setOf("jpg","jpeg","png","webp","heic")), PDF("PDF",arrayOf("application/pdf"),setOf("pdf")), DOCUMENT("Documents",arrayOf("application/msword","application/vnd.openxmlformats-officedocument.wordprocessingml.document","application/vnd.ms-excel","application/vnd.openxmlformats-officedocument.spreadsheetml.sheet","application/vnd.ms-powerpoint","application/vnd.openxmlformats-officedocument.presentationml.presentation","text/plain","text/csv","application/rtf"),setOf("doc","docx","xls","xlsx","ppt","pptx","txt","csv","rtf")), APP("Apps",arrayOf("application/vnd.android.package-archive"),setOf("apk"))
}

@Composable fun LockitApp(){
    var logged by remember { mutableStateOf(false) }; var selected by remember { mutableIntStateOf(0) }; var busy by remember { mutableStateOf(false) }; var error by remember { mutableStateOf<String?>(null) }
    val scope= rememberCoroutineScope()
    LaunchedEffect(Unit){ SupabaseClient.client.auth.sessionStatus.collect { status -> logged = SupabaseClient.client.auth.currentSessionOrNull()!=null } }
    MaterialTheme(colorScheme=darkColorScheme(background=Night,surface=Color(0xFF1A0D11),primary=Purple,onPrimary=Night)) {
        Box(Modifier.fillMaxSize().background(Night)) {
            AnimatedBackdrop(Modifier.fillMaxSize())
            if(!logged) LoginScreen(busy,error){ scope.launch { busy=true;error=null;runCatching{SupabaseClient.client.auth.signInWith(Google)}.onFailure{error=it.message};busy=false } }
            else MainShell(selected,{selected=it}) { scope.launch { SupabaseClient.client.auth.signOut();logged=false;selected=0 } }
        }
    }
}

@Composable private fun AnimatedBackdrop(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "lockit-red-motion")
    val drift by transition.animateFloat(0f, 1f, infiniteRepeatable(tween(8500), RepeatMode.Reverse), label = "red-drift")
    val pulse by transition.animateFloat(0.72f, 1.08f, infiniteRepeatable(tween(4200), RepeatMode.Reverse), label = "red-pulse")
    val wave by transition.animateFloat(0f, 1f, infiniteRepeatable(tween(12500), RepeatMode.Reverse), label = "red-wave")
    Canvas(modifier) {
        drawRect(Brush.verticalGradient(listOf(Color(0xFF050304), Color(0xFF180309), Color(0xFF080406))))
        val radius = size.minDimension * 0.66f * pulse
        val p1 = Offset(size.width * (0.08f + 0.30f * drift), size.height * (0.20f + 0.05f * wave))
        val p2 = Offset(size.width * (0.92f - 0.26f * drift), size.height * (0.72f - 0.06f * wave))
        drawCircle(Brush.radialGradient(listOf(Color(0x77FF1738), Color(0x22C90025), Color.Transparent), p1, radius), radius, p1)
        drawCircle(Brush.radialGradient(listOf(Color(0x66FF263F), Color(0x18B50020), Color.Transparent), p2, radius * 0.92f), radius, p2)
        val ribbon = Path().apply {
            moveTo(-size.width * 0.15f, size.height * (0.42f + 0.08f * wave))
            cubicTo(size.width * (0.22f + 0.10f * drift), size.height * 0.22f,
                size.width * (0.58f - 0.08f * drift), size.height * 0.66f,
                size.width * 1.15f, size.height * (0.40f - 0.08f * wave))
        }
        drawPath(ribbon, Brush.linearGradient(listOf(Color.Transparent, Color(0x66FF1738), Color(0x22FF5367), Color.Transparent)), style = Stroke(width = size.minDimension * 0.12f))
        val ribbon2 = Path().apply {
            moveTo(-size.width * 0.1f, size.height * (0.78f - 0.06f * drift))
            cubicTo(size.width * 0.28f, size.height * (0.56f + 0.05f * wave),
                size.width * 0.72f, size.height * (0.96f - 0.06f * wave),
                size.width * 1.1f, size.height * 0.70f)
        }
        drawPath(ribbon2, Brush.linearGradient(listOf(Color.Transparent, Color(0x44E0002D), Color(0x55FF3045), Color.Transparent)), style = Stroke(width = size.minDimension * 0.075f))
        for (i in 0..10) {
            val x = size.width * (((i * 0.137f + drift * 0.18f) % 1f))
            val y = size.height * (((i * 0.173f + wave * 0.12f) % 1f))
            drawCircle(Color(0x66FF5266), radius = 2.2f + (i % 3) * 1.1f, center = Offset(x, y))
        }
    }
}

@Composable private fun GlassCard(content:@Composable ColumnScope.()->Unit){ Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(Brush.linearGradient(listOf(Color(0xAA32151C),Color(0x773D111A)))).border(1.dp,Color(0x446D2632),RoundedCornerShape(26.dp)).padding(18.dp),content=content) }
@Composable private fun LoginScreen(busy:Boolean,error:String?,onLogin:()->Unit){ Column(Modifier.fillMaxSize().padding(24.dp),verticalArrangement=Arrangement.SpaceBetween,horizontalAlignment=Alignment.CenterHorizontally){ Text("L O C K I T",color=Color.White,fontSize=22.sp,fontWeight=FontWeight.Bold); Column(horizontalAlignment=Alignment.CenterHorizontally){Text("Your files.\nYour control.",color=Color.White,fontSize=34.sp,fontWeight=FontWeight.Bold);Text("Create private links. Share only with people you choose.",color=Muted)};GlassCard{Button(onClick=onLogin,enabled=!busy,modifier=Modifier.fillMaxWidth()){if(busy)CircularProgressIndicator(Modifier.size(18.dp)) else Text("Continue with Google")};error?.let{Text(it,color=Color.Red)} };Text("Created by HAARIS MODS",color=Muted,fontSize=11.sp)} }

@Composable private fun MainShell(selected:Int,onSelect:(Int)->Unit,onLogout:()->Unit){
    val labels=listOf("Home","Create","Public Feed","Links","Profile"); val icons=listOf(Icons.Default.Home,Icons.Default.Add,Icons.Default.Public,Icons.Default.Link,Icons.Default.Person)
    Scaffold(containerColor=Color.Transparent,bottomBar={NavigationBar(containerColor=Color(0xEE1A080C)){labels.forEachIndexed{i,label->NavigationBarItem(selected=selected==i,onClick={onSelect(i)},icon={Icon(icons[i],contentDescription=label)},label={Text(label,fontSize=9.sp)},colors=NavigationBarItemDefaults.colors(selectedIconColor=Purple,selectedTextColor=Purple,indicatorColor=Color(0x44B51A2B),unselectedIconColor=Muted,unselectedTextColor=Muted))}}}){pad->Column(Modifier.fillMaxSize().padding(pad).padding(horizontal=18.dp)){Row(Modifier.fillMaxWidth().padding(vertical=14.dp),verticalAlignment=Alignment.CenterVertically){Image(painter = painterResource(com.haarismod.lockit.R.drawable.lockit_logo), contentDescription = "LOCKIT app icon", modifier = Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)));Spacer(Modifier.width(10.dp));Text("LOCKIT",color=Color.White,fontWeight=FontWeight.Bold,letterSpacing=2.sp);Spacer(Modifier.weight(1f));Text("HAARIS MODS",color=Muted,fontSize=9.sp)};Box(Modifier.weight(1f)){when(selected){0->HomeScreen{onSelect(2)};1->CreateScreen();2->PublicFeedScreen();3->LinksScreen();else->ProfileScreen(onLogout)}}}}
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable private fun HomeScreen(openFeed:()->Unit){
    val scope = rememberCoroutineScope()
    var refreshing by remember { mutableStateOf(false) }
    var recentUploads by remember { mutableStateOf<List<LockitFile>>(emptyList()) }
    var refreshMessage by remember { mutableStateOf<String?>(null) }
    suspend fun reloadHome() {
        refreshing = true
        refreshMessage = null
        runCatching {
            SupabaseClient.client.from("lockit_files").select {
                filter { eq("visibility", "public"); eq("is_active", true) }
                order(column = "created_at", order = Order.DESCENDING)
            }.decodeList<LockitFile>().take(5)
        }.onSuccess { recentUploads = it }
            .onFailure { refreshMessage = it.message ?: "Could not refresh home" }
        refreshing = false
    }
    LaunchedEffect(Unit) { reloadHome() }
    PullToRefreshBox(isRefreshing = refreshing, onRefresh = { scope.launch { reloadHome() } }, modifier = Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 18.dp),verticalArrangement=Arrangement.spacedBy(14.dp)) {
            Text("LOCKIT SPACE",color=Purple,fontSize=10.sp,fontWeight=FontWeight.Bold,letterSpacing=2.sp)
            Text("Share your files.\nSet your rules.",color=Color.White,fontSize=31.sp,fontWeight=FontWeight.Bold)
            Text("Choose Public for discovery or Private for link-only access.",color=Muted)
            GlassCard { Row(verticalAlignment=Alignment.CenterVertically) { Icon(Icons.Default.CloudUpload,null,tint=Purple); Spacer(Modifier.width(10.dp)); Column { Text("Upload a file",fontWeight=FontWeight.Bold,color=Color.White); Text("Private sharing and public discovery",color=Muted,fontSize=12.sp) } } }
            Button(onClick=openFeed,modifier=Modifier.fillMaxWidth()) { Text("Explore All Public Feed") }
            Text("RECENT PUBLIC UPLOADS",color=Purple,fontSize=10.sp,fontWeight=FontWeight.Bold,letterSpacing=1.5.sp)
            if (recentUploads.isEmpty()) Text("No public uploads yet. Pull down to refresh.",color=Muted,fontSize=12.sp)
            recentUploads.forEach { file ->
                GlassCard { Row(verticalAlignment=Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) { Text(file.title,color=Color.White,fontWeight=FontWeight.SemiBold,maxLines=1,overflow=TextOverflow.Ellipsis); Text("${file.category.uppercase()} · Public",color=Muted,fontSize=10.sp) }
                    Text("NEW",color=Purple,fontSize=10.sp,fontWeight=FontWeight.Bold)
                } }
            }
            refreshMessage?.let { Text("Refresh issue: $it",color=Color(0xFFFFA9B5),fontSize=11.sp) }
            Text("Tip: Pull down anywhere on Home to load the latest uploads.",color=Muted,fontSize=11.sp)
            Text("Private uploads are only available through their share links.",color=Muted,fontSize=12.sp)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable private fun PublicFeedScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var files by remember { mutableStateOf<List<LockitFile>>(emptyList()) }
    var previews by remember { mutableStateOf<Map<String, Pair<String, String>>>(emptyMap()) }
    var creatorProfiles by remember { mutableStateOf<Map<String, PublicCreatorProfile>>(emptyMap()) }
    var loading by remember { mutableStateOf(true) }
    var refreshing by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }

    suspend fun reloadFeed() {
        refreshing = true
        message = null
        runCatching {
            SupabaseClient.client.from("lockit_files").select {
                filter { eq("visibility", "public"); eq("is_active", true) }
                order(column = "created_at", order = Order.DESCENDING)
            }.decodeList<LockitFile>()
        }.onSuccess {
            files = it
            previews = emptyMap()
            creatorProfiles = emptyMap()
        }.onFailure { message = it.message ?: "Could not load public posts" }
        loading = false
        refreshing = false
    }

    LaunchedEffect(Unit) { reloadFeed() }
    LaunchedEffect(files) {
        files.forEach { file ->
            if (file.id !in previews) runCatching { fetchPublicPreview(file.id) }
                .onSuccess { previews = previews + (file.id to it) }
        }
    }
    LaunchedEffect(files) {
        files.forEach { file ->
            if (file.id !in creatorProfiles && file.ownerId.isNotBlank()) {
                runCatching {
                    SupabaseClient.client.from("lockit_public_profiles").select {
                        filter { eq("user_id", file.ownerId) }
                    }.decodeList<PublicCreatorProfile>().firstOrNull()
                }.onSuccess { profile ->
                    if (profile != null) creatorProfiles = creatorProfiles + (file.id to profile)
                }
            }
        }
    }

    PullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = { scope.launch { reloadFeed() } },
        modifier = Modifier.fillMaxSize()
    ) {
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("PUBLIC DISCOVERY", color = Purple, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                    Text("Explore creators", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                }
                TextButton(onClick = { scope.launch { reloadFeed() } }, enabled = !refreshing) { Text("Refresh", color = Purple) }
                Text("${files.size} POSTS", color = Muted, fontSize = 10.sp)
            }
            when {
                loading -> Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator(color = Purple) }
                message != null -> Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Feed error: $message", color = Color(0xFFFFA9B5))
                    TextButton(onClick = { scope.launch { reloadFeed() } }) { Text("Try again") }
                }
                files.isEmpty() -> Box(Modifier.fillMaxSize(), Alignment.Center) {
                    Text("No public uploads yet. Pull down to refresh.", color = Muted)
                }
                else -> {
                    val pagerState = rememberPagerState(pageCount = { files.size })
                    VerticalPager(state = pagerState, modifier = Modifier.weight(1f).fillMaxWidth(), pageSpacing = 12.dp) { page ->
                        val file = files[page]
                        val pair = previews[file.id]
                        Column(
                            Modifier.fillMaxSize().clip(RoundedCornerShape(24.dp))
                                .background(Color(0xDD211015))
                                .border(1.dp, Color(0x66FF3045), RoundedCornerShape(24.dp)).padding(12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                val creator = creatorProfiles[file.id]
                                if (!creator?.avatarUrl.isNullOrBlank()) {
                                    AsyncImage(model = creator?.avatarUrl, contentDescription = "Creator avatar",
                                        modifier = Modifier.size(36.dp).clip(CircleShape))
                                } else {
                                    Box(Modifier.size(36.dp).clip(CircleShape).background(Color(0xFF8E1426)), Alignment.Center) {
                                        Text(creator?.username?.take(1)?.uppercase().orEmpty().ifBlank { "L" }, color = Color.White, fontWeight = FontWeight.Bold)
                                    }
                                }
                                Spacer(Modifier.width(9.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(creator?.username?.ifBlank { "LOCKIT CREATOR" } ?: "LOCKIT CREATOR", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    Text("Public upload", color = Muted, fontSize = 10.sp)
                                }
                                Surface(color = Color(0x553B0B14), shape = RoundedCornerShape(50)) {
                                    Text(categoryBadge(file), color = Purple, fontSize = 10.sp, fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp))
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Box(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color(0xFF080405)), Alignment.Center) {
                                if (pair != null && file.category in setOf("video", "photo", "audio", "pdf")) MediaPreview(file.category, pair.first)
                                else if (pair == null) CircularProgressIndicator(color = Purple)
                                else Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.Default.CloudUpload, null, tint = Purple, modifier = Modifier.size(48.dp))
                                    Text(categoryBadge(file), color = Color.White, fontWeight = FontWeight.Bold)
                                    Text("File preview", color = Muted, fontSize = 11.sp)
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(file.title, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold,
                                maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text("${file.category.uppercase()} · Public post", color = Muted, fontSize = 10.sp)
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text("Swipe up for next post", color = Muted, fontSize = 10.sp, modifier = Modifier.weight(1f))
                                pair?.second?.let { url ->
                                    Button(onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }) { Text("Download") }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun categoryBadge(f:LockitFile)=when(f.category){"app"->if(f.objectPath.endsWith(".aab"))"AAB" else "APK";"audio"->f.objectPath.substringAfterLast('.',"AUDIO").uppercase();"document"->f.objectPath.substringAfterLast('.',"DOCUMENT").uppercase();"pdf"->"PDF";"photo"->"PHOTO";"video"->"VIDEO";else->f.category.uppercase()}
@Composable private fun MediaPreview(category: String, url: String) {
    when (category) {
        "video" -> AndroidView(
            factory = { ctx -> VideoView(ctx).apply {
                setVideoURI(Uri.parse(url))
                setOnPreparedListener { it.isLooping = false; start() }
            } },
            modifier = Modifier.fillMaxWidth().height(220.dp).clip(RoundedCornerShape(16.dp))
        )
        "photo" -> AsyncImage(model = url, contentDescription = "Photo preview",
            modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp).clip(RoundedCornerShape(16.dp)))
        "audio" -> {
            var prepared by remember(url) { mutableStateOf(false) }
            var playing by remember(url) { mutableStateOf(false) }
            val player = remember(url) { MediaPlayer() }
            DisposableEffect(player) {
                runCatching {
                    player.setDataSource(url)
                    player.setOnPreparedListener { prepared = true }
                    player.setOnCompletionListener { playing = false }
                    player.prepareAsync()
                }.onFailure { prepared = false }
                onDispose { runCatching { player.release() } }
            }
            Button(enabled = prepared, onClick = {
                if (playing) { player.pause(); playing = false }
                else { player.start(); playing = true }
            }) { Text(if (!prepared) "Loading audio…" else if (playing) "Pause audio" else "Play audio") }
        }
        "pdf" -> Text("PDF file · Open its preview from the share page.", color = Muted, fontSize = 12.sp)
    }
}
private suspend fun fetchPublicPreview(id:String):Pair<String, String> = withContext(Dispatchers.IO){val c=URL("${BuildConfig.SUPABASE_URL}/functions/v1/lockit-open-public-file?file_id=$id&format=json").openConnection() as HttpURLConnection;c.connectTimeout=20000;c.readTimeout=30000;c.setRequestProperty("apikey",BuildConfig.SUPABASE_PUBLISHABLE_KEY);try{val code=c.responseCode;val raw=(if(code in 200..299)c.inputStream else c.errorStream).bufferedReader().use{it.readText()};if(code !in 200..299)error(raw);JSONObject(raw).let{it.getString("preview_url") to it.getString("download_url")}}finally{c.disconnect()}}

@Composable private fun CreateScreen(){val context=LocalContext.current;val scope=rememberCoroutineScope();var cat by remember{mutableStateOf(Category.VIDEO)};var visibility by remember{mutableStateOf("private")};var expiry by remember{mutableIntStateOf(1)};var title by remember{mutableStateOf("")};var picked by remember{mutableStateOf<Picked?>(null)};var busy by remember{mutableStateOf(false)};var status by remember{mutableStateOf<String?>(null)};var link by remember{mutableStateOf<String?>(null)}
 val picker=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->if(uri!=null){val name=queryName(context,uri)?:"upload";val ext=name.substringAfterLast('.',"").lowercase();val mime=context.contentResolver.getType(uri)?:"application/octet-stream";if(ext !in cat.ext){status="Wrong file type for ${cat.label}.";picked=null}else{val size=context.contentResolver.openAssetFileDescriptor(uri,"r")?.use{it.length}?:-1L;picked=Picked(uri,name,mime,size);title=name.substringBeforeLast('.',name);status=null;link=null}}}
 Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(12.dp)){Text("CREATE CONTENT",color=Purple,fontSize=10.sp,fontWeight=FontWeight.Bold);Text("Upload & share",color=Color.White,fontSize=28.sp,fontWeight=FontWeight.Bold);GlassCard{var expanded by remember{mutableStateOf(false)};Text("FILE CATEGORY",color=Purple,fontSize=10.sp,fontWeight=FontWeight.Bold);Box{OutlinedButton(onClick={expanded=true},modifier=Modifier.fillMaxWidth()){Text(cat.label);Spacer(Modifier.weight(1f));Text("⌄")};DropdownMenu(expanded,{expanded=false}){Category.entries.forEach{DropdownMenuItem(text={Text(it.label)},onClick={cat=it;picked=null;expanded=false})}}};OutlinedButton(onClick={picker.launch(cat.mime)},modifier=Modifier.fillMaxWidth()){Text(picked?.name?:"Choose file")}};GlassCard{OutlinedTextField(title,{title=it.take(120)},label={Text("File title")},modifier=Modifier.fillMaxWidth());Text("Visibility",color=Color.White,fontWeight=FontWeight.Bold);Row{FilterChip(visibility=="private",{visibility="private"},{Text("Private")});Spacer(Modifier.width(8.dp));FilterChip(visibility=="public",{visibility="public"},{Text("Public")})};Text("Private files stay out of the public feed.",color=Muted,fontSize=11.sp);Text("Expiry",color=Color.White);Row{listOf(1,2,3,5).forEach{d->FilterChip(expiry==d,{expiry=d},{Text(if(d==1)"24h" else "${d}d")})}}};status?.let{Text(it,color=Color(0xFFFFA9B5),fontSize=12.sp)};Button(enabled=!busy,onClick={val f=picked;if(f==null||title.isBlank()){status="Choose a file and enter a title.";return@Button};busy=true;scope.launch{var uploadedPath:String?=null;try{val session=SupabaseClient.client.auth.currentSessionOrNull()?:error("Please sign in again");if(f.size>50L*1024*1024)error("Maximum file size is 50 MB for stable mobile uploads");val bytes=withContext(Dispatchers.IO){context.contentResolver.openInputStream(f.uri)?.use{it.readBytes()}?:error("Cannot read file")};if(bytes.isEmpty())error("Selected file is empty");if(bytes.size>50*1024*1024)error("Maximum file size is 50 MB for stable mobile uploads");val ext=f.name.substringAfterLast('.',"").lowercase();if(ext !in cat.ext || !magicMatchesCategory(cat,bytes,ext))error("File content does not match the selected category.");val id=UUID.randomUUID().toString();val ownerId=session.user?.id?:error("Session user missing");val path="$ownerId/$id.${f.name.substringAfterLast('.',"").lowercase()}";uploadedPath=path;SupabaseClient.client.storage.from("lockit-files").upload(path,bytes){upsert=false};link=finalizeUpload(session.accessToken,path,title,cat.name.lowercase(),visibility,f.mime,expiry);status="Upload successful. Share link generated."}catch(e:Exception){uploadedPath?.let{path->runCatching{SupabaseClient.client.storage.from("lockit-files").delete(path)}};status="Upload failed: ${e.message ?: e::class.simpleName ?: "Unknown error"}. Check connection and try again."}finally{busy=false}}},modifier=Modifier.fillMaxWidth()){if(busy)CircularProgressIndicator(Modifier.size(18.dp))else Text("Upload & generate link")};link?.let{GlassCard{Text("SHARE LINK",color=Purple,fontWeight=FontWeight.Bold);Text(it,color=Color.White,fontSize=11.sp);Row{OutlinedButton(onClick={copyText(context,it)}){Text("Copy")};Button(onClick={shareText(context,it)}){Text("Share")}}}}}}

private suspend fun finalizeUpload(token:String,path:String,title:String,category:String,visibility:String,mime:String,days:Int)=withContext(Dispatchers.IO){val c=URL("${BuildConfig.SUPABASE_URL}/functions/v1/lockit-finalize-upload").openConnection() as HttpURLConnection;c.requestMethod="POST";c.doOutput=true;c.setRequestProperty("Content-Type","application/json");c.setRequestProperty("apikey",BuildConfig.SUPABASE_PUBLISHABLE_KEY);c.setRequestProperty("Authorization","Bearer $token");try{val body=JSONObject().put("object_path",path).put("title",title).put("category",category).put("visibility",visibility).put("mime_type",mime).put("expiry_days",days).toString();c.outputStream.use{it.write(body.toByteArray())};val code=c.responseCode;val raw=(if(code in 200..299)c.inputStream else c.errorStream).bufferedReader().use{it.readText()};val j=JSONObject(raw);if(code !in 200..299)error(j.optString("error", "Upload finalization failed (HTTP $code)")+j.optString("phase").takeIf{it.isNotBlank()}?.let{" [$it]"}.orEmpty());j.getString("share_url")}finally{c.disconnect()}}

private suspend fun createShareLink(token: String, fileId: String): String = withContext(Dispatchers.IO) {
    val c = URL("${BuildConfig.SUPABASE_URL}/functions/v1/lockit-create-share-link").openConnection() as HttpURLConnection
    c.requestMethod = "POST"; c.doOutput = true
    c.setRequestProperty("Content-Type", "application/json")
    c.setRequestProperty("apikey", BuildConfig.SUPABASE_PUBLISHABLE_KEY)
    c.setRequestProperty("Authorization", "Bearer $token")
    try {
        c.outputStream.use { it.write(JSONObject().put("file_id", fileId).toString().toByteArray()) }
        val code = c.responseCode
        val raw = (if (code in 200..299) c.inputStream else c.errorStream).bufferedReader().use { it.readText() }
        val json = JSONObject(raw)
        if (code !in 200..299) error(json.optString("error", "Could not create link"))
        json.getString("share_url")
    } finally { c.disconnect() }
}

@Composable private fun LinksScreen() {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var rows by remember { mutableStateOf<List<LockitFile>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var message by remember { mutableStateOf<String?>(null) }
    var editing by remember { mutableStateOf<LockitFile?>(null) }
    var newTitle by remember { mutableStateOf("") }
    var replacing by remember { mutableStateOf<LockitFile?>(null) }
    var refresh by remember { mutableIntStateOf(0) }

    val replacePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val target = replacing
        if (uri != null && target != null) {
            scope.launch {
                runCatching {
                    val name = queryName(context, uri) ?: error("File name unavailable")
                    val ext = name.substringAfterLast('.', "").lowercase()
                    val allowed = when (target.category) {
                        "video" -> setOf("mp4", "webm", "mov", "m4v")
                        "audio" -> setOf("mp3", "m4a", "aac", "wav", "ogg", "flac")
                        "photo" -> setOf("jpg", "jpeg", "png", "webp", "heic")
                        "pdf" -> setOf("pdf")
                        "document" -> setOf("doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "csv", "rtf")
                        else -> setOf("apk", "aab")
                    }
                    if (ext !in allowed) error("Replacement must use the same file category")
                    val bytes = withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: error("Cannot read file")
                    }
                    val replacementCategory = Category.valueOf(target.category.uppercase())
                    if (bytes.isEmpty() || bytes.size > 50 * 1024 * 1024) error("File must be between 1 byte and 50 MB")
                    if (!magicMatchesCategory(replacementCategory, bytes, ext)) error("Replacement file content does not match ${target.category} category")
                    val user = SupabaseClient.client.auth.currentSessionOrNull()?.user ?: error("Sign in again")
                    val newPath = "${user.id}/${UUID.randomUUID()}.$ext"
                    SupabaseClient.client.storage.from("lockit-files").upload(newPath, bytes) { upsert = false }
                    SupabaseClient.client.from("lockit_files").update({
                        set("object_path", newPath)
                        set("mime_type", context.contentResolver.getType(uri) ?: "application/octet-stream")
                        set("file_size", bytes.size.toLong())
                    }) { filter { eq("id", target.id) } }
                    runCatching { SupabaseClient.client.storage.from("lockit-files").delete(target.objectPath) }
                    refresh++
                }.onFailure { message = it.message }
                replacing = null
            }
        }
    }

    LaunchedEffect(refresh) {
        loading = true
        runCatching {
            SupabaseClient.client.from("lockit_files").select { order(column = "created_at", order = Order.DESCENDING) }.decodeList<LockitFile>()
        }.onSuccess { rows = it }.onFailure { message = it.message }
        loading = false
    }

    Column(Modifier.fillMaxSize()) {
        Text("YOUR LINKS", color = Purple, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        Text("My uploads", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        if (loading) CircularProgressIndicator(color = Purple)
        message?.let { Text(it, color = Color(0xFFFF9BAA)) }
        if (!loading && rows.isEmpty()) Text("Your uploads will appear here.", color = Muted)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 20.dp)) {
            items(rows, key = { it.id }) { file ->
                GlassCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(categoryBadge(file), color = Purple, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                            Text(file.title, color = Color.White, fontWeight = FontWeight.Bold)
                            Text("${file.visibility.uppercase()} · ${file.expiresAt ?: "No expiry"}", color = Muted, fontSize = 10.sp)
                        }
                        TextButton(onClick = { editing = file; newTitle = file.title }) { Text("Edit") }
                    }
                    if (!file.shareUrl.isNullOrBlank()) {
                        Text(file.shareUrl, color = Muted, fontSize = 10.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Row {
                            OutlinedButton(onClick = { copyText(context, file.shareUrl) }) { Text("Copy") }
                            OutlinedButton(onClick = { shareText(context, file.shareUrl) }) { Text("Share") }
                        }
                    } else {
                        Text("No active share link. Generate a fresh link for this upload.", color = Muted, fontSize = 11.sp)
                        OutlinedButton(onClick = {
                            scope.launch {
                                runCatching {
                                    val session = SupabaseClient.client.auth.currentSessionOrNull() ?: error("Sign in again")
                                    val newLink = createShareLink(session.accessToken, file.id)
                                    rows = rows.map { if (it.id == file.id) it.copy(shareUrl = newLink) else it }
                                }.onFailure { message = it.message }
                            }
                        }) { Text("Generate link") }
                    }
                    Row {
                        TextButton(onClick = { replacing = file }) { Text("Replace file") }
                        TextButton(onClick = {
                            scope.launch {
                                runCatching {
                                    SupabaseClient.client.from("lockit_share_links").update({ set("revoked_at", java.time.Instant.now().toString()) }) { filter { eq("file_id", file.id) } }
                                    SupabaseClient.client.from("lockit_files").update({ set("share_url", "") }) { filter { eq("id", file.id) } }
                                    refresh++
                                }.onFailure { message = it.message }
                            }
                        }) { Text("Revoke link") }
                        TextButton(onClick = {
                            scope.launch {
                                runCatching {
                                    SupabaseClient.client.from("lockit_files").delete { filter { eq("id", file.id) } }
                                    SupabaseClient.client.storage.from("lockit-files").delete(file.objectPath)
                                    refresh++
                                }.onFailure { message = it.message }
                            }
                        }) { Text("Delete", color = Color(0xFFFF9BAA)) }
                    }
                }
            }
        }
    }

    if (replacing != null) AlertDialog(
        onDismissRequest = { replacing = null },
        title = { Text("Replace file") },
        text = { Text("Choose a replacement file. The existing share link will continue to point to the new file.") },
        confirmButton = { TextButton(onClick = { replacePicker.launch(when (replacing?.category) { "video" -> Category.VIDEO.mime; "audio" -> Category.AUDIO.mime; "photo" -> Category.PHOTO.mime; "pdf" -> Category.PDF.mime; "document" -> Category.DOCUMENT.mime; else -> Category.APP.mime }) }) { Text("Choose file") } },
        dismissButton = { TextButton(onClick = { replacing = null }) { Text("Cancel") } }
    )
    if (editing != null) AlertDialog(
        onDismissRequest = { editing = null },
        title = { Text("Edit title") },
        text = { OutlinedTextField(newTitle, { newTitle = it }, label = { Text("Title") }) },
        confirmButton = {
            TextButton(onClick = {
                val file = editing!!
                scope.launch {
                    runCatching {
                        SupabaseClient.client.from("lockit_files").update({ set("title", newTitle) }) { filter { eq("id", file.id) } }
                        refresh++
                    }.onFailure { message = it.message }
                    editing = null
                }
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = { editing = null }) { Text("Cancel") } }
    )
}

@Composable private fun ProfileScreen(onLogout:()->Unit) {
    val scope = rememberCoroutineScope()
    val user = SupabaseClient.client.auth.currentSessionOrNull()?.user
    val context = LocalContext.current
    var username by remember { mutableStateOf("") }
    var bio by remember { mutableStateOf("") }
    var avatar by remember { mutableStateOf("") }
    var status by remember { mutableStateOf<String?>(null) }
    var loaded by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf(false) }
    var avatarBusy by remember { mutableStateOf(false) }
    val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null && user != null) scope.launch {
            avatarBusy = true
            runCatching {
                val mime = context.contentResolver.getType(uri) ?: "image/jpeg"
                if (mime !in setOf("image/jpeg", "image/png", "image/webp")) error("Choose a JPG, PNG or WEBP image.")
                val bytes = withContext(Dispatchers.IO) { context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: error("Cannot read image") }
                if (bytes.isEmpty() || bytes.size > 5 * 1024 * 1024) error("Profile image must be between 1 byte and 5 MB")
                val ext = when (mime) { "image/png" -> "png"; "image/webp" -> "webp"; else -> "jpg" }
                val path = "${user.id}/${UUID.randomUUID()}.$ext"
                SupabaseClient.client.storage.from("lockit-avatars").upload(path, bytes) { upsert = false }
                avatar = "${BuildConfig.SUPABASE_URL}/storage/v1/object/public/lockit-avatars/$path?updated=${System.currentTimeMillis()}"
                status = "Photo ready. Save your profile to apply it."
            }.onFailure { status = it.message ?: "Photo upload failed" }
            avatarBusy = false
        }
    }
    LaunchedEffect(user?.id) {
        if (user != null) runCatching {
            SupabaseClient.client.from("lockit_profiles").select { filter { eq("user_id", user.id) } }.decodeList<LockitProfile>().firstOrNull()
        }.onSuccess { p -> if (p != null) { username = p.username; bio = p.bio; avatar = p.avatarUrl.orEmpty() } }
            .onFailure { status = it.message ?: "Profile could not be loaded" }
        loaded = true
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("ACCOUNT", color = Purple, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
        Text(if (editing) "Edit profile" else "Your profile", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        GlassCard {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                if (avatar.isNotBlank()) AsyncImage(model = avatar, contentDescription = "Profile photo", modifier = Modifier.size(112.dp).clip(CircleShape).border(2.dp, Purple, CircleShape))
                else Box(Modifier.size(112.dp).clip(CircleShape).background(Brush.linearGradient(listOf(Color(0xFFFF3045), Color(0xFF7A071C)))), Alignment.Center) {
                    Text(username.take(1).uppercase().ifBlank { "L" }, color = Color.White, fontSize = 38.sp, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(10.dp))
            if (editing) {
                OutlinedTextField(username, { username = it.take(32) }, label = { Text("Username") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(bio, { bio = it.take(160) }, label = { Text("Bio") }, modifier = Modifier.fillMaxWidth(), minLines = 3)
                OutlinedButton(onClick = { avatarPicker.launch(arrayOf("image/jpeg", "image/png", "image/webp")) }, modifier = Modifier.fillMaxWidth(), enabled = !avatarBusy) {
                    Text(if (avatarBusy) "Uploading photo…" else "Change profile photo")
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = { editing = false; status = null }, modifier = Modifier.weight(1f)) { Text("Cancel") }
                    Button(enabled = loaded && !avatarBusy && username.isNotBlank(), onClick = {
                        scope.launch {
                            runCatching {
                                val p = LockitProfile(user!!.id, username.trim(), bio.trim(), avatar.ifBlank { null })
                                SupabaseClient.client.from("lockit_profiles").upsert(Json.encodeToJsonElement(LockitProfile.serializer(), p))
                                val publicProfile = PublicCreatorProfile(p.userId, p.username, p.avatarUrl)
                                SupabaseClient.client.from("lockit_public_profiles").upsert(Json.encodeToJsonElement(PublicCreatorProfile.serializer(), publicProfile))
                                status = "Profile saved successfully."
                                editing = false
                            }.onFailure { status = it.message ?: "Profile save failed" }
                        }
                    }, modifier = Modifier.weight(1f)) { Text("Save profile") }
                }
            } else {
                Text(username.ifBlank { "LOCKIT Creator" }, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text(user?.email ?: "LOCKIT account", color = Muted, fontSize = 12.sp)
                Spacer(Modifier.height(8.dp))
                Text("Bio", color = Purple, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Text(bio.ifBlank { "No bio added yet." }, color = if (bio.isBlank()) Muted else Color.White, fontSize = 14.sp)
                Spacer(Modifier.height(10.dp))
                Button(onClick = { editing = true; status = null }, modifier = Modifier.fillMaxWidth(), enabled = loaded) { Text("Edit Profile") }
            }
            status?.let { Text(it, color = if (it.contains("failed", true)) Color(0xFFFFA9B5) else Purple, fontSize = 12.sp) }
        }
        if (!editing) OutlinedButton(onClick = onLogout, modifier = Modifier.fillMaxWidth()) { Text("Log out") }
        Text("Created by HAARIS MODS", color = Muted, fontSize = 10.sp)
    }
}

private fun zipContainsEntry(bytes: ByteArray, expected: String): Boolean {
    return runCatching {
        ZipInputStream(bytes.inputStream()).use { zip ->
            var entry = zip.nextEntry
            var found = false
            while (entry != null) {
                if (entry.name == expected || entry.name.endsWith("/$expected")) found = true
                if (found) break
                entry = zip.nextEntry
            }
            found
        }
    }.getOrDefault(false)
}

private fun magicMatchesCategory(category: Category, bytes: ByteArray, ext: String): Boolean {
    fun starts(vararg values: Int) = bytes.size >= values.size && values.indices.all { (bytes[it].toInt() and 0xFF) == values[it] }
    fun containsAscii(value: String, from: Int = 0, count: Int = minOf(bytes.size, 64)): Boolean {
        if (bytes.size < from + value.length) return false
        return bytes.copyOfRange(from, minOf(bytes.size, from + count)).toString(Charsets.ISO_8859_1).contains(value)
    }
    return when (category) {
        Category.PDF -> containsAscii("%PDF-", 0, 16)
        Category.PHOTO -> when (ext) { "jpg", "jpeg" -> starts(0xFF,0xD8,0xFF); "png" -> starts(0x89,0x50,0x4E,0x47,0x0D,0x0A,0x1A,0x0A); "webp" -> starts(0x52,0x49,0x46,0x46) && containsAscii("WEBP",8,16); "heic" -> containsAscii("ftyp",4,16); else -> false }
        Category.VIDEO -> containsAscii("ftyp",4,24) || starts(0x1A,0x45,0xDF,0xA3)
        Category.AUDIO -> when(ext){"mp3"->starts(0x49,0x44,0x33)||(bytes.size>1&&(bytes[0].toInt() and 0xFF)==0xFF&&(bytes[1].toInt() and 0xE0)==0xE0);"wav"->starts(0x52,0x49,0x46,0x46)&&containsAscii("WAVE",8,16);"ogg"->starts(0x4F,0x67,0x67,0x53);"flac"->starts(0x66,0x4C,0x61,0x43);"aac"->starts(0xFF,0xF1)||starts(0xFF,0xF9);else->containsAscii("ftyp",4,24)}
        Category.APP -> zipContainsEntry(bytes, if (ext == "apk") "AndroidManifest.xml" else "BundleConfig.pb")
        Category.DOCUMENT -> when(ext){"doc","xls","ppt"->starts(0xD0,0xCF,0x11,0xE0,0xA1,0xB1,0x1A,0xE1);"docx","xlsx","pptx"->starts(0x50,0x4B,0x03,0x04) && zipContainsEntry(bytes, "[Content_Types].xml");"rtf"->containsAscii("{\\rtf",0,16);"txt","csv"->bytes.isNotEmpty()&&bytes.take(128).all{(it.toInt() and 0xFF)>=9||it==9.toByte()||it==10.toByte()||it==13.toByte()};else->false}
    }
}

private fun queryName(context:Context,uri:Uri):String?=context.contentResolver.query(uri,arrayOf(OpenableColumns.DISPLAY_NAME),null,null,null)?.use{if(it.moveToFirst())it.getString(0)else null}
private fun copyText(context:Context,value:String){val cm=context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager;cm.setPrimaryClip(ClipData.newPlainText("LOCKIT link",value))}
private fun shareText(context:Context,value:String){context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,value),"Share LOCKIT link"))}
