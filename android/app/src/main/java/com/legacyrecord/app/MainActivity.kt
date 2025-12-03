package com.legacyrecord.app

import android.Manifest
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.legacyrecord.app.ar.ARMemoryScreen
import com.legacyrecord.app.ui.FuturisticRecordingUIV2
import com.legacyrecord.app.ui.MemoriesGalleryScreen
import com.legacyrecord.app.viewmodel.LegacyViewModel
import org.json.JSONObject

class MainActivity : ComponentActivity() {
    
    private val viewModel: LegacyViewModel by viewModels()
    private var hasAudioPermission = false
    
    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasAudioPermission = isGranted
        if (isGranted) {
            viewModel.checkServerStatus()
        }
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Request audio recording permission
        permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        
        setContent {
            LegacyRecordTheme {
                MainScreen(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun MainScreen(viewModel: LegacyViewModel) {
    var showMemories by remember { mutableStateOf(false) }
    var showAR by remember { mutableStateOf(false) }
    
    // Check server status on launch
    LaunchedEffect(Unit) {
        viewModel.checkServerStatus()
    }
    
    Box(modifier = Modifier.fillMaxSize()) {
        when {
            showAR -> {
                ARMemoryScreen(
                    viewModel = viewModel,
                    onBack = { showAR = false }
                )
            }
            showMemories -> {
                MemoriesGalleryScreen(
                    viewModel = viewModel,
                    onBack = { showMemories = false },
                    onLaunchAR = { showAR = true }
                )
            }
            else -> {
                FuturisticRecordingUIV2(
                    viewModel = viewModel,
                    onShowMemories = { showMemories = true }
                )
            }
        }
    }
}

@Composable
fun LegacyRecordTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Color(0xFF00F0FF),
            secondary = Color(0xFFFF00FF),
            background = Color(0xFF0A0E27),
            surface = Color(0x33FFFFFF),
            onPrimary = Color(0xFF0A0E27),
            onSecondary = Color(0xFF0A0E27),
            onBackground = Color(0xFFE0E0E0),
            onSurface = Color(0xFFE0E0E0)
        ),
        content = content
    )
}
