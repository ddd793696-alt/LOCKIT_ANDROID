package com.haarismod.lockit.ui

import androidx.compose.animation.AnimatedContent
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Security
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
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.Google
import kotlinx.coroutines.launch

private val Night = Color(0xFF090813)
private val Purple = Color(0xFFB59AFF)
private val Violet = Color(0xFF7854E8)
private val Muted = Color(0xFFAAA5BE)

@Composable
fun LockitApp() {
    var signedIn by remember { mutableStateOf(false) }
    var selected by remember { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        signedIn = runCatching { SupabaseClient.client.auth.currentSessionOrNull() != null }.getOrDefault(false)
    }

    MaterialTheme(colorScheme = darkColorScheme(background = Night, surface = Color(0xFF171426), primary = Purple, onPrimary = Color(0xFF171126), onBackground = Color.White, onSurface = Color.White)) {
        Box(Modifier.fillMaxSize().background(Night)) {
            MagicBackground()
            AnimatedContent(targetState = signedIn, label = "auth") { logged ->
                if (logged) {
                    MainShell(selected, { selected = it }) {
                        scope.launch {
                            runCatching { SupabaseClient.client.auth.signOut() }
                            signedIn = false
                            selected = 0
                        }
                    }
                } else {
                    LoginScreen(busy, message) {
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
                1 -> PendingContent("CREATE", "Make a private link", "Private Storage upload, signed share links, recipient restrictions and expiry cleanup will be connected in the next backend stage.")
                2 -> PendingContent("YOUR LINKS", "Private link library", "Your created links will appear here after secure storage and database integration.")
                else -> ProfileContent(onLogout)
            }
        }
    }
}

@Composable
private fun HomeContent(onCreate: () -> Unit) {
    Text("PRIVATE VAULT", color = Purple, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
    Spacer(Modifier.height(8.dp)); Text("Your files,\nyour rules.", color = Color.White, fontSize = 34.sp, lineHeight = 39.sp, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(10.dp)); Text("Share securely with a private link that expires when you choose.", color = Muted, fontSize = 14.sp, lineHeight = 21.sp)
    Spacer(Modifier.height(26.dp))
    GlassCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(54.dp).clip(RoundedCornerShape(18.dp)).background(Brush.linearGradient(listOf(Purple, Violet))), Alignment.Center) { Icon(Icons.Default.Add, contentDescription = null, tint = Night, modifier = Modifier.size(30.dp)) }
            Spacer(Modifier.width(14.dp)); Column(Modifier.weight(1f)) { Text("Create private link", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp); Text("Upload and share securely", color = Muted, fontSize = 12.sp) }
        }
        Spacer(Modifier.height(18.dp)); Button(onClick = onCreate, modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(18.dp)) { Text("Get started") }
    }
    Spacer(Modifier.height(18.dp))
    GlassCard { Text("PRIVATE BY DESIGN", color = Purple, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.8.sp); Spacer(Modifier.height(8.dp)); Text("No public feed. No searchable uploads.", color = Color.White, fontWeight = FontWeight.SemiBold); Spacer(Modifier.height(5.dp)); Text("Files are designed to be shared only through links you create.", color = Muted, fontSize = 12.sp, lineHeight = 18.sp) }
}

@Composable
private fun PendingContent(kicker: String, title: String, detail: String) {
    Text(kicker, color = Purple, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
    Spacer(Modifier.height(8.dp)); Text(title, color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold); Spacer(Modifier.height(18.dp))
    GlassCard { Text("Backend integration pending", color = Color.White, fontWeight = FontWeight.SemiBold); Spacer(Modifier.height(8.dp)); Text(detail, color = Muted, fontSize = 13.sp, lineHeight = 20.sp) }
}

@Composable
private fun ProfileContent(onLogout: () -> Unit) {
    Text("ACCOUNT", color = Purple, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
    Spacer(Modifier.height(8.dp)); Text("Your profile", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold); Spacer(Modifier.height(18.dp))
    GlassCard { Text("LOCKIT account", color = Color.White, fontWeight = FontWeight.SemiBold); Spacer(Modifier.height(8.dp)); Text("Google account session is managed by Supabase Auth.", color = Muted, fontSize = 13.sp); Spacer(Modifier.height(18.dp)); OutlinedButton(onClick = onLogout, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) { Text("Sign out") } }
}
