package com.legacyrecord.app.ar

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.legacyrecord.app.viewmodel.LegacyViewModel
import com.google.ar.core.ArCoreApk
import kotlinx.coroutines.delay

/**
 * AR Memory Viewer Screen
 * Displays memories in augmented reality at their original GPS locations
 */
@Composable
fun ARMemoryScreen(
    viewModel: LegacyViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var hasPermissions by remember { mutableStateOf(false) }
    var arAvailable by remember { mutableStateOf<ArCoreApk.Availability?>(null) }
    var isARActive by remember { mutableStateOf(false) }
    
    // Check ARCore availability
    LaunchedEffect(Unit) {
        arAvailable = ArCoreApk.getInstance().checkAvailability(context)
    }
    
    // Permission launcher
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        hasPermissions = permissions.values.all { it }
    }
    
    // Check permissions
    LaunchedEffect(Unit) {
        val requiredPermissions = arrayOf(
            Manifest.permission.CAMERA,
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
        
        hasPermissions = requiredPermissions.all {
            ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
        }
        
        if (!hasPermissions) {
            permissionLauncher.launch(requiredPermissions)
        }
    }
    
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0A0E27),
                        Color(0xFF1A1F3A)
                    )
                )
            )
    ) {
        when {
            arAvailable == ArCoreApk.Availability.UNSUPPORTED_DEVICE_NOT_CAPABLE -> {
                ARUnavailableScreen(
                    message = "AR not supported on this device",
                    onBack = onBack
                )
            }
            !hasPermissions -> {
                PermissionRequiredScreen(
                    onRequestPermissions = {
                        permissionLauncher.launch(arrayOf(
                            Manifest.permission.CAMERA,
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        ))
                    },
                    onBack = onBack
                )
            }
            else -> {
                ARCameraView(
                    viewModel = viewModel,
                    isActive = isARActive,
                    onActivate = { isARActive = true },
                    onBack = onBack
                )
            }
        }
    }
}

/**
 * AR Camera View (placeholder for ARCore implementation)
 */
@Composable
fun ARCameraView(
    viewModel: LegacyViewModel,
    isActive: Boolean,
    onActivate: () -> Unit,
    onBack: () -> Unit
) {
    val nearbyMemories by viewModel.memories.collectAsState()
    var debugInfo by remember { mutableStateOf("Initializing AR...") }
    
    LaunchedEffect(isActive) {
        if (isActive) {
            // Simulate AR session initialization
            debugInfo = "AR Session Active\nTracking: 6DoF\nMemories Loaded: ${nearbyMemories.size}"
        }
    }
    
    Box(modifier = Modifier.fillMaxSize()) {
        // AR Camera Preview (placeholder - requires ARCore implementation)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0D1117))
        ) {
            // Simulated AR grid overlay
            Text(
                text = "📷 AR CAMERA VIEW",
                color = Color.Cyan.copy(alpha = 0.3f),
                fontSize = 48.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.Center)
            )
        }
        
        // Top Bar with controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .background(
                    Color.Black.copy(alpha = 0.5f),
                    RoundedCornerShape(12.dp)
                )
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.Default.ArrowBack,
                    "Back",
                    tint = Color.Cyan
                )
            }
            
            Text(
                text = "AR Memory Viewer",
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            
            IconButton(onClick = { /* Settings */ }) {
                Icon(
                    Icons.Default.Settings,
                    "Settings",
                    tint = Color.Cyan
                )
            }
        }
        
        // Debug info panel
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(16.dp)
                .background(
                    Color.Black.copy(alpha = 0.7f),
                    RoundedCornerShape(8.dp)
                )
                .padding(12.dp)
        ) {
            Text(
                text = debugInfo,
                color = Color.Green,
                fontSize = 12.sp,
                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
            )
        }
        
        // Memory count indicator
        Row(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(Color.Cyan, Color.Magenta)
                    ),
                    CircleShape
                )
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Default.LocationOn,
                "Memories nearby",
                tint = Color.White,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "${nearbyMemories.size}",
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }
        
        // Activate AR button (if not active)
        if (!isActive) {
            Button(
                onClick = onActivate,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(120.dp),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.Cyan
                )
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        Icons.Default.CameraAlt,
                        "Start AR",
                        tint = Color.Black,
                        modifier = Modifier.size(40.dp)
                    )
                    Text(
                        "START AR",
                        color = Color.Black,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

/**
 * AR Unavailable Screen
 */
@Composable
fun ARUnavailableScreen(
    message: String,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            Icons.Default.ErrorOutline,
            contentDescription = null,
            tint = Color.Red,
            modifier = Modifier.size(80.dp)
        )
        
        Spacer(modifier = Modifier.height(24.dp))
        
        Text(
            text = message,
            color = Color.White,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        Text(
            text = "ARCore is required for AR features.\nPlease use a supported device.",
            color = Color.Gray,
            fontSize = 14.sp,
            modifier = Modifier.padding(horizontal = 32.dp)
        )
        
        Spacer(modifier = Modifier.height(32.dp))
        
        Button(
            onClick = onBack,
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.Cyan
            )
        ) {
            Text("GO BACK", color = Color.Black)
        }
    }
}

/**
 * Permission Required Screen
 */
@Composable
fun PermissionRequiredScreen(
    onRequestPermissions: () -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            Icons.Default.CameraAlt,
            contentDescription = null,
            tint = Color.Cyan,
            modifier = Modifier.size(80.dp)
        )
        
        Spacer(modifier = Modifier.height(24.dp))
        
        Text(
            text = "Permissions Required",
            color = Color.White,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        Text(
            text = "AR features require:\n• Camera access\n• Location access",
            color = Color.Gray,
            fontSize = 16.sp,
            modifier = Modifier.padding(horizontal = 32.dp)
        )
        
        Spacer(modifier = Modifier.height(32.dp))
        
        Button(
            onClick = onRequestPermissions,
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.Cyan
            )
        ) {
            Text("GRANT PERMISSIONS", color = Color.Black)
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        TextButton(onClick = onBack) {
            Text("GO BACK", color = Color.Gray)
        }
    }
}
