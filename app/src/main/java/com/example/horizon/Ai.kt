package com.example.horizon

import android.app.Activity
import android.content.Intent
import android.net.VpnService
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// --- MODERN M3 REFINED PALETTE ---
val CardPeach = Color(0xFFFFECB3)
val AccentBrown = Color(0xFF8D5B41)
val TextDark = Color(0xCC2D2724)
val TextSub = Color(0xFF756B67)

class Ai : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        WindowCompat.setDecorFitsSystemWindows(window, false)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }

        setContent {
            MaterialTheme {
                HelloWorld()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HelloWorld() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val white = Color(0xFFFFFFFF)
    val scope = rememberCoroutineScope()

    var adguardState by remember { mutableStateOf("Disconnected") }
    var cloudflareState by remember { mutableStateOf("Disconnected") }
    var pendingVpnType by remember { mutableStateOf("") }

    val vpnLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            scope.launch {
                if (pendingVpnType == "Adguard") {
                    adguardState = "Connecting"
                    cloudflareState = "Disconnected"

                    val serviceIntent = Intent(context, MyVpnService::class.java).apply {
                        putExtra("dns1", "94.140.14.14")
                        putExtra("dns2", "94.140.15.15")
                    }
                    context.startService(serviceIntent)

                    delay(2000)
                    adguardState = "Connected"
                } else if (pendingVpnType == "Cloudflare") {
                    cloudflareState = "Connecting"
                    adguardState = "Disconnected"

                    val serviceIntent = Intent(context, MyVpnService::class.java).apply {
                        putExtra("dns1", "1.1.1.1")
                        putExtra("dns2", "1.0.0.1")
                    }
                    context.startService(serviceIntent)

                    delay(2000)
                    cloudflareState = "Connected"
                }
                pendingVpnType = ""
            }
        } else {
            pendingVpnType = ""
        }
    }

    fun startVpnConnection(type: String) {
        val intent = VpnService.prepare(context)
        if (intent != null) {
            pendingVpnType = type
            vpnLauncher.launch(intent)
        } else {
            scope.launch {
                if (type == "Adguard") {
                    adguardState = "Connecting"
                    cloudflareState = "Disconnected"
                    
                    val serviceIntent = Intent(context, MyVpnService::class.java).apply {
                        putExtra("dns1", "94.140.14.14")
                        putExtra("dns2", "94.140.15.15")
                    }
                    context.startService(serviceIntent)
                    
                    delay(2000)
                    adguardState = "Connected"
                } else {
                    cloudflareState = "Connecting"
                    adguardState = "Disconnected"
                    
                    val serviceIntent = Intent(context, MyVpnService::class.java).apply {
                        putExtra("dns1", "1.1.1.1")
                        putExtra("dns2", "1.0.0.1")
                    }
                    context.startService(serviceIntent)
                    
                    delay(2000)
                    cloudflareState = "Connected"
                }
            }
        }
    }

    fun stopVpnConnection() {
        val serviceIntent = Intent(context, MyVpnService::class.java).apply {
            action = MyVpnService.ACTION_DISCONNECT
        }
        context.startService(serviceIntent)
        adguardState = "Disconnected"
        cloudflareState = "Disconnected"
    }

    // Layout
    Box(modifier = Modifier.fillMaxSize()) {

        // --- BACKGROUND IMAGE ---
        Image(
            painter = painterResource(id = R.drawable.b1),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "H O R I Z O N",
                    fontSize = 12.sp,
                    color = white,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Normal,
                    letterSpacing = 10.sp,
                    textAlign = TextAlign.Center
                )
            }

            // --- BOTTOM SHEET UI ---
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
                    .background(Color.White)
                    .padding(horizontal = 24.dp, vertical = 26.dp)
            ) {
                Spacer(modifier = Modifier.height(5.dp))

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    ModernBackupRow(
                        icon = Icons.Default.CloudUpload,
                        title = "Adguard VPN",
                        subtitle = when (adguardState) {
                            "Connected" -> "Connected • Secure"
                            "Connecting" -> "Connecting..."
                            else -> "Enhance your Digital Privacy"
                        },
                        isTop = true,
                        isOn = adguardState != "Disconnected",
                        onClick = {
                            if (adguardState == "Disconnected") {
                                startVpnConnection("Adguard")
                            } else {
                                stopVpnConnection()
                            }
                        }
                    )
                    ModernBackupRow(
                        icon = Icons.Default.CloudDownload,
                        title = "Cloudflare VPN",
                        subtitle = when (cloudflareState) {
                            "Connected" -> "Connected • Secure"
                            "Connecting" -> "Connecting..."
                            else -> "Enhanced Privacy"
                        },
                        isBottom = true,
                        isOn = cloudflareState != "Disconnected",
                        onClick = {
                            if (cloudflareState == "Disconnected") {
                                startVpnConnection("Cloudflare")
                            } else {
                                stopVpnConnection()
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun SectionHeader(title: String) {
    Text(
        text = title.uppercase(),
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.2.sp,
        color = AccentBrown,
        modifier = Modifier.padding(start = 4.dp, bottom = 12.dp)
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ModernBackupRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    isTop: Boolean = false,
    isBottom: Boolean = false,
    isOn: Boolean = false,
    onClick: () -> Unit = {}
) {
    val shape = when {
        isTop && isBottom -> RoundedCornerShape(24.dp)
        isTop -> RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 4.dp, bottomEnd = 4.dp)
        isBottom -> RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 24.dp, bottomEnd = 24.dp)
        else -> RoundedCornerShape(4.dp)
    }

    val googleColors = listOf(
        Color(0xFF7E57C2), Color(0xFFEF5350), Color(0xFFFFEE58),
        Color(0xFF5C6BC0), Color(0xFF66BB6A)
    )

    var colorIndex1 by remember { mutableIntStateOf(0) }
    var colorIndex2 by remember { mutableIntStateOf(1) }

    LaunchedEffect(isOn) {
        if (isOn) {
            while (true) {
                delay(600)
                colorIndex1 = (colorIndex1 + 1) % googleColors.size
                colorIndex2 = (colorIndex2 + 1) % googleColors.size
            }
        }
    }

    val animatedColor1 by animateColorAsState(
        targetValue = googleColors[colorIndex1],
        animationSpec = tween(durationMillis = 600),
        label = "C1"
    )
    val animatedColor2 by animateColorAsState(
        targetValue = googleColors[colorIndex2],
        animationSpec = tween(durationMillis = 600),
        label = "C2"
    )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = CardPeach,
        shape = shape,
        onClick = { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White),
                contentAlignment = Alignment.Center
            ) {
                if (isOn) {
                    LoadingIndicator(
                        modifier = Modifier
                            .size(28.dp)
                            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                            .drawWithContent {
                                drawContent()
                                drawRect(
                                    brush = Brush.linearGradient(
                                        colors = listOf(animatedColor1, animatedColor2)
                                    ),
                                    blendMode = BlendMode.SrcAtop
                                )
                            },
                        color = animatedColor1
                    )
                } else {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = TextDark,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )
                if (subtitle.isNotEmpty()) {
                    Text(
                        text = subtitle,
                        fontSize = 13.sp,
                        color = TextSub,
                        lineHeight = 18.sp
                    )
                }
            }
        }
    }
}
