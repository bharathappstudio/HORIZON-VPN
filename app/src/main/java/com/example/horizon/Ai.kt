package com.example.horizon

import android.app.Activity
import android.content.Intent
import android.net.TrafficStats
import android.net.VpnService
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.ui.graphics.StrokeCap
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
val CardPeach = Color(0xCCFFECB3)
val AccentBrown = Color(0xCCFFCC80)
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

@Composable
fun HelloWorld() {
    val white = Color(0xFFFFFFFF)

    var speedText by remember { mutableStateOf("0 KB/s") }
    var speedProgress by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        var lastRxBytes = TrafficStats.getTotalRxBytes()
        var lastTxBytes = TrafficStats.getTotalTxBytes()
        while (true) {
            delay(1000)
            val currentRxBytes = TrafficStats.getTotalRxBytes()
            val currentTxBytes = TrafficStats.getTotalTxBytes()

            val rxBytes = if (lastRxBytes != TrafficStats.UNSUPPORTED.toLong()) (currentRxBytes - lastRxBytes).coerceAtLeast(0) else 0
            val txBytes = if (lastTxBytes != TrafficStats.UNSUPPORTED.toLong()) (currentTxBytes - lastTxBytes).coerceAtLeast(0) else 0

            val totalBytes = rxBytes + txBytes
            lastRxBytes = currentRxBytes
            lastTxBytes = currentTxBytes

            val totalKbps = totalBytes / 1024f
            val totalMbps = totalKbps / 1024f

            speedText = when {
                totalBytes < 1024 -> "$totalBytes B/s"
                totalKbps < 1024 -> "${totalKbps.toInt()} KB/s"
                else -> String.format(java.util.Locale.US, "%.1f MB/s", totalMbps)
            }
            speedProgress = (totalMbps / 5f).coerceIn(0f, 1f) // 5 MB/s as 100% for better visual flow
        }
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
            // Push sheet to bottom
            Spacer(modifier = Modifier.weight(1f))

            // --- BOTTOM SHEET UI ---
            VpnContent(speedProgress = speedProgress)
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun VpnContent(speedProgress: Float) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()

    var adguardState by remember { mutableStateOf("Disconnected") }
    var pendingVpnType by remember { mutableStateOf("") }

    val googleColors = listOf(
        Color(0xFF8AB4F8), Color(0xFFF28B82), Color(0xFFFDD663),
        Color(0xFF81C995), Color(0xFF669DF6)
    )

    var colorIndex by remember { mutableIntStateOf(0) }

    LaunchedEffect(adguardState) {
        if (adguardState != "Disconnected") {
            while (true) {
                delay(600)
                colorIndex = (colorIndex + 1) % googleColors.size
            }
        }
    }

    val animatedColor by animateColorAsState(
        targetValue = googleColors[colorIndex],
        animationSpec = tween(durationMillis = 600),
        label = "ColorAnimation"
    )

    // Smoothly animate the progress value
    val smoothProgress by animateFloatAsState(
        targetValue = speedProgress,
        animationSpec = ProgressIndicatorDefaults.ProgressAnimationSpec,
        label = "SmoothProgress"
    )

    val vpnLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            scope.launch {
                if (pendingVpnType == "Adguard") {
                    adguardState = "Connecting"

                    val serviceIntent = Intent(context, MyVpnService::class.java).apply {
                        putExtra("dns1", "94.140.14.14")
                        putExtra("dns2", "94.140.15.15")
                    }
                    context.startService(serviceIntent)

                    delay(2000)
                    adguardState = "Connected"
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
                    
                    val serviceIntent = Intent(context, MyVpnService::class.java).apply {
                        putExtra("dns1", "94.140.14.14")
                        putExtra("dns2", "94.140.15.15")
                    }
                    context.startService(serviceIntent)
                    
                    delay(2000)
                    adguardState = "Connected"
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
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
            .background(Color.White)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 26.dp)
        ) {
            if (adguardState != "Disconnected") {
                LinearProgressIndicator(
                    progress = { smoothProgress },
                    modifier = Modifier
                        .width(180.dp) // Control your width here
                        .height(8.dp) // Control your thickness here
                        .clip(RoundedCornerShape(1000.dp))
                        .align(Alignment.CenterHorizontally), // This centers it
                    color = Color(0xCCFFE082), // Light Orange (Amber 600)
                    trackColor = Color(0xFFFFF3E0).copy(alpha = 0.2f),
                    strokeCap = StrokeCap.Round
                )
                Spacer(modifier = Modifier.height(10.dp))
            }
            Spacer(modifier = Modifier.height(5.dp))

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                ModernBackupRow(
                    icon = Icons.Default.CloudUpload,
                    title = "HORIZON VPN",
                    subtitle = when (adguardState) {
                        "Connected" -> "Connected • Secure"
                        "Connecting" -> "Connecting..."
                        else -> "Enhance your Digital Privacy"
                    },
                    isTop = true,
                    isBottom = true,
                    isOn = adguardState != "Disconnected",
                    onClick = {
                        if (adguardState == "Disconnected") {
                            startVpnConnection("Adguard")
                        } else {
                            stopVpnConnection()
                        }
                    }
                )
            }

            Spacer(modifier = Modifier.height(15.dp))

            Text(
                text = "You agree to Bharath-App-studio",
                fontSize = 12.sp,
                color = Color(0xFF6E6E6E),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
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
        Color(0xFF8AB4F8), Color(0xFFF28B82), Color(0xFFFDD663),
        Color(0xFF81C995), Color(0xFF669DF6)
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
                        painter = painterResource(id = R.drawable.horizon),
                        contentDescription = null,
                        tint = Color.Unspecified,
                        modifier = Modifier.size(25.dp)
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
