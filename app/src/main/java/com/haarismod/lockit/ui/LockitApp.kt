package com.haarismod.lockit.ui

import androidx.compose.animation.AnimatedContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.net.Uri
import android.content.Intent
import android.provider.OpenableColumns
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.haarismod.lockit.data.SupabaseClient
import com.haarismod.lockit.BuildConfig
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.storage.storage
import io.github.jan.supabase.auth.providers.Google
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerialName
import java.util.UUID
import java.net.HttpURLConnection
import java.net.URL
import org.json.JSONObject

private val Night = Color(0xFF090813)
private val Purple = Color(0xFFB59AFF)
private val Violet = Color(0xFF7854E8)
private val Muted = Color(0xFFAAA5BE)

@Composable
fun LockitApp() {
    var signedIn by remember { mutableStateOf(false) }
    var authReady by remember { mutableStateOf(false) }
    var selected by remember { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    // Observe the complete Supabase auth lifecycle. A one-time currentSessionOrNull()
    // check can run before OAuth/deep-link processing finishes and leave the UI on Login.
    LaunchedEffect(Unit) {
        SupabaseClient.client.auth.sessionStatus.collect { status ->
            when (status) {
                SessionStatus.Initializing -> authReady = false
                is SessionStatus.Authenticated -> {
                    signedIn = true
                    authReady = true
                    message = null
                }
                is SessionStatus.NotAuthenticated -> {
                    signedIn = false
                    authReady = true
                }
                is SessionStatus.RefreshFailure -> {
                    signedIn = false
                    authReady = true
                    message = "Your login session expired. Please sign in again."
                }
            }
        }
    }

    MaterialTheme(colorScheme = darkColorScheme(background = Night, surface = Color(0xFF171426), primary = Purple, onPrimary = Color(0xFF171126), onBackground = Color.White, onSurface = Color.White)) {
        Box(Modifier.fillMaxSize().background(Night)) {
            MagicBackground()
            AnimatedContent(targetState = authReady to signedIn, label = "auth") { authState ->
                val (ready, logged) = authState
                when {
                    !ready -> AuthLoadingScreen()
                    logged -> MainShell(selected, { selected = it }) {
                        scope.launch {
                            runCatching { SupabaseClient.client.auth.signOut() }
                                .onFailure { message = it.message ?: "Sign out failed." }
                            selected = 0
                        }
                    }
                    else -> LoginScreen(busy, message) {
                        scope.launch {
                            busy = true
                            message = null
                            runCatching { SupabaseClient.client.auth.signInWith(Google) }
                                .onFailure { message = it.message ?: "Google sign-in could not start." }
                            busy = false
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthLoadingScreen() {
    Column(
        Modifier.fillMaxSize().systemBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        CircularProgressIndicator(color = Purple)
        Spacer(Modifier.height(16.dp))
        Text("Checking secure session…", color = Muted, fontSize = 13.sp)
        Spacer(Modifier.height(24.dp))
        Text("Created by HAARIS MODS", color = Color(0xFF77718D), fontSize = 10.sp)
    }
}

@Composable
private fun MagicBackground() {
    val transition = rememberInfiniteTransition(label = "aurora")
    val x1 by transition.animateFloat(0.08f, 0.8f, infiniteRepeatable(tween(9000, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "x1")
    val y1 by transition.animateFloat(0.12f, 0.72f, infiniteRepeatable(tween(11000, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "y1")
    val x2 by transition.animateFloat(0.9f, 0.2f, infiniteRepeatable(tween(12000, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "x2")
    Canvas(Modifier.fillMaxSize()) {
        drawRect(Brush.verticalGradient(listOf(Color(0xFF090813), Color(0xFF100B20), Color(0xFF080711))))
        drawCircle(Brush.radialGradient(listOf(Color(0x777C4DDF), Color.Transparent)), size.minDimension * 0.52f, androidx.compose.ui.geometry.Offset(size.width * x1, size.height * y1))
        drawCircle(Brush.radialGradient(listOf(Color(0x5550B6D5), Color.Transparent)), size.minDimension * 0.48f, androidx.compose.ui.geometry.Offset(size.width * x2, size.height * 0.78f))
        drawCircle(Color(0x227D65C9), size.minDimension * 0.34f, androidx.compose.ui.geometry.Offset(size.width * 0.52f, size.height * 0.48f), style = Stroke(width = 1.2.dp.toPx()))
    }
}

@Composable
private fun GlassCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(30.dp))
            .background(Brush.linearGradient(listOf(Color(0xAA29223F), Color(0x77302A4B), Color(0x55201D32))))
            .border(1.dp, Brush.linearGradient(listOf(Color(0x66D7C8FF), Color(0x224E466B))), RoundedCornerShape(30.dp))
            .padding(22.dp), content = content
    )
}

@Composable
private fun LoginScreen(busy: Boolean, message: String?, onGoogle: () -> Unit) {
    val pulse by rememberInfiniteTransition(label = "pulse").animateFloat(0.96f, 1.04f, infiniteRepeatable(tween(1900), RepeatMode.Reverse), label = "pulseScale")
    Column(Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 26.dp, vertical = 20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceBetween) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(48.dp).clip(RoundedCornerShape(17.dp)).background(Brush.linearGradient(listOf(Purple, Violet))), Alignment.Center) { Text("L", color = Night, fontSize = 28.sp, fontWeight = FontWeight.Black) }
            Spacer(Modifier.width(12.dp))
            Text("L O C K I T", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
            Spacer(Modifier.weight(1f))
            Text("PRIVATE • SECURE", color = Muted, fontSize = 9.sp, letterSpacing = 1.4.sp)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(168.dp).scale(pulse).clip(CircleShape).background(Brush.radialGradient(listOf(Color(0x665F44A7), Color(0x22261C43), Color.Transparent))), Alignment.Center) {
                Box(Modifier.size(112.dp).clip(RoundedCornerShape(38.dp)).background(Brush.linearGradient(listOf(Color(0xFFE0D1FF), Color(0xFF8B68F4)))), Alignment.Center) { Icon(Icons.Default.Security, contentDescription = "LOCKIT secure", tint = Color(0xFF211637), modifier = Modifier.size(58.dp)) }
                Box(Modifier.size(150.dp).border(1.dp, Color(0x447F69B7), CircleShape))
            }
            Spacer(Modifier.height(28.dp))
            Text("Your files.\nYour control.", color = Color.White, fontSize = 35.sp, lineHeight = 40.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Spacer(Modifier.height(12.dp))
            Text("Create private links. Share only with the people you choose.", color = Muted, fontSize = 14.sp, lineHeight = 21.sp, textAlign = TextAlign.Center)
        }
        GlassCard {
            Text("WELCOME TO LOCKIT", color = Purple, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
            Spacer(Modifier.height(8.dp))
            Text("Sign in to your private space", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(18.dp))
            Button(onClick = onGoogle, enabled = !busy, modifier = Modifier.fillMaxWidth().height(58.dp), shape = RoundedCornerShape(20.dp), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF5F1FF), contentColor = Color(0xFF211936))) {
                if (busy) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp) else { Text("G", fontSize = 22.sp, fontWeight = FontWeight.Black); Spacer(Modifier.width(12.dp)); Text("Continue with Google", fontWeight = FontWeight.Bold, fontSize = 15.sp) }
            }
            if (message != null) { Spacer(Modifier.height(10.dp)); Text(message, color = Color(0xFFFFA6B5), fontSize = 12.sp) }
            Spacer(Modifier.height(14.dp))
            Text("By continuing, you agree to use LOCKIT responsibly.", color = Muted, fontSize = 10.sp, textAlign = TextAlign.Center)
        }
        Text("Created by HAARIS MODS", color = Color(0xFF77718D), fontSize = 11.sp, letterSpacing = 1.sp)
    }
}

@Composable
private fun MainShell(selected: Int, onSelect: (Int) -> Unit, onLogout: () -> Unit) {
    Scaffold(containerColor = Color.Transparent, bottomBar = {
        NavigationBar(containerColor = Color(0xDD100D1D), tonalElevation = 0.dp) {
            val labels = listOf("Home", "Create", "Links", "Profile")
            val icons = listOf(Icons.Default.Home, Icons.Default.Add, Icons.Default.Link, Icons.Default.Person)
            labels.forEachIndexed { i, label ->
                NavigationBarItem(selected = selected == i, onClick = { onSelect(i) }, icon = { Icon(icons[i], contentDescription = label) }, label = { Text(label) }, colors = NavigationBarItemDefaults.colors(selectedIconColor = Purple, selectedTextColor = Purple, indicatorColor = Color(0x443D2D68), unselectedIconColor = Muted, unselectedTextColor = Muted))
            }
        }
    }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).systemBarsPadding().padding(horizontal = 22.dp)) {
            Row(Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 26.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(42.dp).clip(RoundedCornerShape(15.dp)).background(Brush.linearGradient(listOf(Purple, Violet))), Alignment.Center) { Text("L", color = Night, fontWeight = FontWeight.Black, fontSize = 24.sp) }
                Spacer(Modifier.width(12.dp)); Text("LOCKIT", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp); Spacer(Modifier.weight(1f)); Text("HAARIS MODS", color = Muted, fontSize = 9.sp, letterSpacing = 1.sp)
            }
            when (selected) {
                0 -> HomeContent { onSelect(1) }
                1 -> CreateContent()
                2 -> LinksContent()
                else -> ProfileContent(onLogout)
            }
        }
    }
}

@Composable
private fun HomeContent(onCreate: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var publicFiles by remember { mutableStateOf<List<LockitPublicFile>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var feedError by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        runCatching {
            SupabaseClient.client.from("lockit_files").select {
                filter { eq("visibility", "public") }
            }.decodeList<LockitPublicFile>()
        }.onSuccess { publicFiles = it }.onFailure { feedError = it.message }
        loading = false
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("LOCKIT SPACE", color = Purple, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
        Text("Share your files.\nSet your rules.", color = Color.White, fontSize = 32.sp, lineHeight = 38.sp, fontWeight = FontWeight.Bold)
        Text("Choose Public for discovery or Private for link-only access.", color = Muted, fontSize = 14.sp, lineHeight = 21.sp)
        GlassCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.CloudUpload, contentDescription = null, tint = Purple, modifier = Modifier.size(38.dp))
                Spacer(Modifier.width(14.dp)); Column(Modifier.weight(1f)) { Text("Upload a file", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp); Text("Strict category checks + share link", color = Muted, fontSize = 12.sp) }
            }
            Spacer(Modifier.height(16.dp)); Button(onClick = onCreate, modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(18.dp)) { Text("Create upload") }
        }
        Text("PUBLIC DISCOVER", color = Purple, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
        when {
            loading -> CircularProgressIndicator(Modifier.size(24.dp), color = Purple)
            feedError != null -> Text("Public feed could not load. ${feedError}", color = Muted, fontSize = 12.sp)
            publicFiles.isEmpty() -> Text("No public uploads yet.", color = Muted, fontSize = 13.sp)
            else -> publicFiles.forEach { file ->
                GlassCard {
                    Text(file.category.uppercase(), color = Purple, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp)); Text(file.title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                    Text("Public LOCKIT upload", color = Muted, fontSize = 11.sp)
                    Spacer(Modifier.height(10.dp))
                    val previewUrl = "${BuildConfig.SUPABASE_URL}/functions/v1/lockit-open-public-file?file_id=${file.id}"
                    AndroidView(
                        modifier = Modifier.fillMaxWidth().height(if (file.category == "audio") 104.dp else 260.dp)
                            .clip(RoundedCornerShape(16.dp)),
                        factory = { viewContext ->
                            WebView(viewContext).apply {
                                settings.javaScriptEnabled = false
                                settings.domStorageEnabled = false
                                webViewClient = WebViewClient()
                                loadUrl(previewUrl)
                            }
                        },
                        update = { view -> if (view.url != previewUrl) view.loadUrl(previewUrl) }
                    )
                }
            }
        }
        GlassCard {
            Text("PRIVATE", color = Color(0xFFE2C477), fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Text("Private uploads stay out of the public feed. Only their share links can resolve them.", color = Color.White, fontSize = 13.sp)
        }
        Spacer(Modifier.height(12.dp))
    }
}

private enum class LockitCategory(val label: String, val mimeTypes: Array<String>, val extensions: Set<String>) {
    VIDEO("Video", arrayOf("video/*"), setOf("mp4", "webm", "mov", "m4v")),
    AUDIO("Audio", arrayOf("audio/*"), setOf("mp3", "m4a", "aac", "wav", "ogg", "flac")),
    PHOTO("Photos", arrayOf("image/*"), setOf("jpg", "jpeg", "png", "webp", "heic")),
    PDF("PDF", arrayOf("application/pdf"), setOf("pdf")),
    DOCUMENT("Documents", arrayOf("application/msword", "application/vnd.openxmlformats-officedocument.wordprocessingml.document", "application/vnd.ms-excel", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", "application/vnd.ms-powerpoint", "application/vnd.openxmlformats-officedocument.presentationml.presentation", "text/plain", "text/csv", "application/rtf"), setOf("doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "csv", "rtf")),
    APP("Apps", arrayOf("application/vnd.android.package-archive", "application/octet-stream"), setOf("apk", "aab"))
}

@Serializable
private data class LockitPublicFile(
    val id: String,
    val title: String,
    val category: String,
    @SerialName("created_at") val createdAt: String? = null
)

private data class PickedLockitFile(val uri: Uri, val name: String, val mime: String, val size: Long)

@Composable
private fun CreateContent() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    var category by remember { mutableStateOf(LockitCategory.VIDEO) }
    var visibility by remember { mutableStateOf("private") }
    var expiry by remember { mutableStateOf(1) }
    var title by remember { mutableStateOf("") }
    var picked by remember { mutableStateOf<PickedLockitFile?>(null) }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }
    var generatedLink by remember { mutableStateOf<String?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            val mime = context.contentResolver.getType(uri) ?: "application/octet-stream"
            val name = queryDisplayName(context, uri) ?: "upload"
            val size = context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: -1L
            val ext = name.substringAfterLast('.', "").lowercase()
            val valid = ext in category.extensions && mimeMatchesCategory(category, mime, ext)
            if (!valid) { picked = null; status = "Wrong file type. ${category.label} category only accepts ${category.extensions.joinToString().uppercase()} files." }
            else { picked = PickedLockitFile(uri, name, mime, size); title = name.substringBeforeLast('.', name); status = null; generatedLink = null }
        }
    }

    Text("CREATE CONTENT", color = Purple, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
    Spacer(Modifier.height(8.dp)); Text("Upload & share", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(16.dp))
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        GlassCard {
            Text("1 · FILE CATEGORY", color = Purple, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            var expanded by remember { mutableStateOf(false) }
            Box {
                OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) { Text(category.label, modifier = Modifier.weight(1f)); Text("⌄") }
                DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    LockitCategory.entries.forEach { item -> DropdownMenuItem(text = { Text(item.label) }, onClick = { category = item; picked = null; status = null; expanded = false }) }
                }
            }
            Spacer(Modifier.height(10.dp))
            OutlinedButton(onClick = { picker.launch(category.mimeTypes) }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.CloudUpload, null); Spacer(Modifier.width(8.dp)); Text(if (picked == null) "Choose ${category.label} file" else "Change file") }
            picked?.let { Text("Selected: ${it.name}", color = Color(0xFFB9E8C5), fontSize = 12.sp) }
        }
        GlassCard {
            Text("2 · CONTENT DETAILS", color = Purple, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp)); OutlinedTextField(value = title, onValueChange = { title = it.take(120) }, label = { Text("File title") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            Spacer(Modifier.height(10.dp)); Text("Visibility", color = Color.White, fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = visibility == "private", onClick = { visibility = "private" }, label = { Icon(Icons.Default.Lock, null); Spacer(Modifier.width(4.dp)); Text("Private") })
                FilterChip(selected = visibility == "public", onClick = { visibility = "public" }, label = { Icon(Icons.Default.Public, null); Spacer(Modifier.width(4.dp)); Text("Public") })
            }
            Text(if (visibility == "private") "Private: hidden from all feeds; link-only access." else "Public: appears in public feed and has a share link.", color = Muted, fontSize = 11.sp)
            Spacer(Modifier.height(10.dp)); Text("Link / file expiry", color = Color.White, fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                listOf(1, 2, 3, 5).forEach { days -> FilterChip(selected = expiry == days, onClick = { expiry = days }, label = { Text(if (days == 1) "24h" else "${days}d") }) }
            }
        }
        if (status != null) Text(status!!, color = Color(0xFFFFB4BE), fontSize = 12.sp)
        Button(onClick = {
            val file = picked
            if (file == null || title.isBlank()) { status = "Select a valid file and enter a title."; return@Button }
            busy = true; status = "Uploading securely…"; generatedLink = null
            scope.launch {
                try {
                    val session = SupabaseClient.client.auth.currentSessionOrNull() ?: error("Please sign in again.")
                    if (file.size > 100L * 1024L * 1024L) error("This build supports files up to 100 MB per upload.")
                    val bytes = withContext(Dispatchers.IO) { context.contentResolver.openInputStream(file.uri)?.use { it.readBytes() } ?: error("Cannot read selected file") }
                    if (bytes.size > 100 * 1024 * 1024) error("This build supports files up to 100 MB per upload.")
                    val ext = file.name.substringAfterLast('.', "").lowercase()
                    if (ext !in category.extensions || !mimeMatchesCategory(category, file.mime, ext) || !magicMatchesCategory(category, bytes, ext)) error("The file content does not match the selected category.")
                    val fileId = UUID.randomUUID().toString()
                    val objectPath = "${session.user?.id}/$fileId.$ext"
                    SupabaseClient.client.storage.from("lockit-files").upload(objectPath, bytes) {
    upsert = false
                    }
                    generatedLink = try {
                        finalizeLockitUpload(session.accessToken, objectPath, title.trim(), category.name.lowercase(), visibility, file.mime, expiry)
                    } catch (error: Exception) {
                        runCatching { SupabaseClient.client.storage.from("lockit-files").delete(objectPath) }
                        throw error
                    }
                    status = if (visibility == "public") "Published. Your public file has a share link." else "Uploaded privately. It is hidden from the public feed."
                } catch (e: Exception) { status = "Upload failed: ${e.message ?: "Please try again."}" }
                finally { busy = false }
            }
        }, enabled = !busy, modifier = Modifier.fillMaxWidth().height(54.dp), shape = RoundedCornerShape(18.dp)) {
            if (busy) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp) else Text("Upload & generate link")
        }
        generatedLink?.let { link ->
            GlassCard {
                Text("YOUR SHARE LINK", color = Color(0xFFB9E8C5), fontWeight = FontWeight.Bold)
                Text(link, color = Color.White, fontSize = 11.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { val cm = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager; cm.setPrimaryClip(android.content.ClipData.newPlainText("LOCKIT link", link)); status = "Link copied." }) { Text("Copy") }
                    Button(onClick = { context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, link), "Share LOCKIT link")) }) { Text("Share") }
                }
            }
        }
    }
}

@Composable
private fun LinksContent() {
    Text("YOUR LINKS", color = Purple, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
    Spacer(Modifier.height(8.dp)); Text("Share links", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(16.dp)); GlassCard {
        Text("New links are generated after each successful upload.", color = Color.White, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp)); Text("This screen is prepared for link history. Current links are shown immediately in the Create screen after upload.", color = Muted, fontSize = 12.sp, lineHeight = 18.sp)
    }
}

private suspend fun finalizeLockitUpload(
    accessToken: String,
    objectPath: String,
    title: String,
    category: String,
    visibility: String,
    mimeType: String,
    expiryDays: Int
): String = withContext(Dispatchers.IO) {
    val connection = (URL("${BuildConfig.SUPABASE_URL}/functions/v1/lockit-finalize-upload").openConnection() as HttpURLConnection).apply {
        requestMethod = "POST"
        connectTimeout = 30_000
        readTimeout = 60_000
        doOutput = true
        setRequestProperty("Content-Type", "application/json")
        setRequestProperty("apikey", BuildConfig.SUPABASE_PUBLISHABLE_KEY)
        setRequestProperty("Authorization", "Bearer $accessToken")
    }
    try {
        val body = JSONObject().apply {
            put("object_path", objectPath)
            put("title", title)
            put("category", category)
            put("visibility", visibility)
            put("mime_type", mimeType)
            put("expiry_days", expiryDays)
        }.toString()
        connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
        val responseCode = connection.responseCode
        val responseText = (if (responseCode in 200..299) connection.inputStream else connection.errorStream)
            ?.bufferedReader()?.use { it.readText() }.orEmpty()
        val json = runCatching { JSONObject(responseText) }.getOrElse { JSONObject() }
        if (responseCode !in 200..299) error(json.optString("error", "Server rejected the file."))
        json.getString("share_url")
    } finally {
        connection.disconnect()
    }
}

private fun queryDisplayName(context: android.content.Context, uri: Uri): String? =
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) cursor.getString(0) else null
    }

private fun mimeMatchesCategory(category: LockitCategory, mime: String, ext: String): Boolean = when (category) {
    LockitCategory.VIDEO -> mime.startsWith("video/") || ext in setOf("mp4", "webm", "mov", "m4v") && mime == "application/octet-stream"
    LockitCategory.AUDIO -> mime.startsWith("audio/") || ext in setOf("mp3", "m4a", "aac", "wav", "ogg", "flac") && mime == "application/octet-stream"
    LockitCategory.PHOTO -> mime.startsWith("image/") || ext in setOf("jpg", "jpeg", "png", "webp", "heic") && mime == "application/octet-stream"
    LockitCategory.PDF -> mime == "application/pdf" || (ext == "pdf" && mime == "application/octet-stream")
    LockitCategory.DOCUMENT -> ext in category.extensions && (mime == "application/octet-stream" || mime.startsWith("text/") || mime.startsWith("application/"))
    LockitCategory.APP -> ext in setOf("apk", "aab")
}

private fun magicMatchesCategory(category: LockitCategory, bytes: ByteArray, ext: String): Boolean {
    fun starts(vararg values: Int) = bytes.size >= values.size && values.indices.all { (bytes[it].toInt() and 0xFF) == values[it] }
    fun containsAscii(value: String, from: Int = 0, count: Int = minOf(bytes.size, 64)): Boolean {
        if (bytes.size < from + value.length) return false
        val text = bytes.copyOfRange(from, minOf(bytes.size, from + count)).toString(Charsets.ISO_8859_1)
        return text.contains(value)
    }
    return when (category) {
        LockitCategory.PDF -> containsAscii("%PDF-", 0, 16)
        LockitCategory.PHOTO -> when (ext) {
            "jpg", "jpeg" -> starts(0xFF, 0xD8, 0xFF)
            "png" -> starts(0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
            "webp" -> starts(0x52, 0x49, 0x46, 0x46) && containsAscii("WEBP", 8, 16)
            "heic" -> containsAscii("ftyp", 4, 16)
            else -> false
        }
        LockitCategory.VIDEO -> containsAscii("ftyp", 4, 20) || starts(0x1A, 0x45, 0xDF, 0xA3)
        LockitCategory.AUDIO -> when (ext) {
            "mp3" -> starts(0x49, 0x44, 0x33) || (bytes.size > 1 && (bytes[0].toInt() and 0xFF) == 0xFF && (bytes[1].toInt() and 0xE0) == 0xE0)
            "m4a", "aac" -> containsAscii("ftyp", 4, 20) || starts(0xFF, 0xF1) || starts(0xFF, 0xF9)
            "wav" -> starts(0x52, 0x49, 0x46, 0x46) && containsAscii("WAVE", 8, 16)
            "ogg" -> starts(0x4F, 0x67, 0x67, 0x53)
            "flac" -> starts(0x66, 0x4C, 0x61, 0x43)
            else -> false
        }
        LockitCategory.APP -> (ext == "apk" || ext == "aab") && starts(0x50, 0x4B, 0x03, 0x04)
        LockitCategory.DOCUMENT -> when (ext) {
            "doc", "xls", "ppt" -> starts(0xD0, 0xCF, 0x11, 0xE0, 0xA1, 0xB1, 0x1A, 0xE1)
            "docx", "xlsx", "pptx" -> starts(0x50, 0x4B, 0x03, 0x04)
            "rtf" -> containsAscii("{\\rtf", 0, 16)
            "txt", "csv" -> bytes.isNotEmpty() && bytes.take(128).all { (it.toInt() and 0xFF) >= 9 || it == 9.toByte() || it == 10.toByte() || it == 13.toByte() }
            else -> false
        }
    }
}

@Composable
private fun ProfileContent(onLogout: () -> Unit) {
    Text("ACCOUNT", color = Purple, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
    Spacer(Modifier.height(8.dp)); Text("Your profile", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold); Spacer(Modifier.height(18.dp))
    GlassCard { Text("LOCKIT account", color = Color.White, fontWeight = FontWeight.SemiBold); Spacer(Modifier.height(8.dp)); Text("Google account session is managed by Supabase Auth.", color = Muted, fontSize = 13.sp); Spacer(Modifier.height(18.dp)); OutlinedButton(onClick = onLogout, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) { Text("Sign out") } }
}
