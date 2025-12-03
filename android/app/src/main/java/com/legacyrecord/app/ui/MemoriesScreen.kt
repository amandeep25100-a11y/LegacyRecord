package com.legacyrecord.app.ui

import android.content.Intent
import android.media.MediaPlayer
import android.net.Uri
import android.view.ViewGroup
import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.google.gson.Gson
import com.legacyrecord.app.viewmodel.LegacyViewModel

data class Memory(
    val id: String,
    val type: String, // "audio", "image", "video"
    val filename: String,
    val timestamp: String,
    val transcription: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null
)

@Composable
fun MemoriesGalleryScreen(
    viewModel: LegacyViewModel,
    onBack: () -> Unit,
    onLaunchAR: () -> Unit = {}
) {
    val context = LocalContext.current
    val memories by viewModel.memories.collectAsState()
    val isLoading by viewModel.isLoadingMemories.collectAsState()
    var selectedMemory by remember { mutableStateOf<Memory?>(null) }
    
    LaunchedEffect(Unit) {
        viewModel.loadMemories()
    }
    
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0A0E27),
                        Color(0xFF1A1F3A),
                        Color(0xFF0A0E27)
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        Icons.Default.ArrowBack,
                        contentDescription = "Back",
                        tint = Color(0xFF00F0FF)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "MEMORIES",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF00F0FF),
                    letterSpacing = 3.sp
                )
                Spacer(modifier = Modifier.weight(1f))
                
                // AR Mode button
                IconButton(onClick = onLaunchAR) {
                    Icon(
                        Icons.Default.ViewInAr,
                        contentDescription = "AR Mode",
                        tint = Color(0xFFFF00FF)
                    )
                }
                
                // VR Mode button
                IconButton(
                    onClick = {
                        try {
                            val intent = context.packageManager.getLaunchIntentForPackage("com.legacyrecord.vr")
                            if (intent != null) {
                                context.startActivity(intent)
                            } else {
                                // VR app not installed
                                android.widget.Toast.makeText(
                                    context,
                                    "Unity VR app not installed. Package: com.legacyrecord.vr",
                                    android.widget.Toast.LENGTH_LONG
                                ).show()
                            }
                        } catch (e: Exception) {
                            android.widget.Toast.makeText(
                                context,
                                "Failed to launch VR: ${e.message}",
                                android.widget.Toast.LENGTH_LONG
                            ).show()
                            e.printStackTrace()
                        }
                    }
                ) {
                    Icon(
                        Icons.Default.Vrpano,
                        contentDescription = "VR Mode",
                        tint = Color(0xFF00F0FF)
                    )
                }
                
                Text(
                    text = "${memories.size}",
                    fontSize = 18.sp,
                    color = Color(0xFFFF00FF),
                    fontWeight = FontWeight.Bold
                )
            }
            
            if (isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = Color(0xFF00F0FF))
                }
            } else if (memories.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "No memories yet",
                        color = Color(0xFF666666),
                        fontSize = 16.sp
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(memories) { memory ->
                        MemoryCard(
                            memory = memory,
                            viewModel = viewModel,
                            onClick = { selectedMemory = it }
                        )
                    }
                }
            }
        }
        
        // Full-screen media viewer
        selectedMemory?.let { memory ->
            MediaViewer(
                memory = memory,
                viewModel = viewModel,
                onDismiss = { selectedMemory = null }
            )
        }
    }
}

@Composable
fun MediaViewer(
    memory: Memory,
    viewModel: LegacyViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
            usePlatformDefaultWidth = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            when (memory.type) {
                "image" -> {
                    AsyncImage(
                        model = "${viewModel.getBaseUrl()}/media/images/${memory.filename}",
                        contentDescription = "Full Image",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit
                    )
                }
                "video" -> {
                    AndroidView(
                        factory = { ctx ->
                            VideoView(ctx).apply {
                                layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                                val mediaController = MediaController(ctx)
                                mediaController.setAnchorView(this)
                                setMediaController(mediaController)
                                setVideoURI(Uri.parse("${viewModel.getBaseUrl()}/media/videos/${memory.filename}"))
                                setOnPreparedListener { it.start() }
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
            
            // Close button
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
            ) {
                Icon(
                    Icons.Default.Close,
                    contentDescription = "Close",
                    tint = Color.White,
                    modifier = Modifier.size(32.dp)
                )
            }
            
            // VR Mode button for this memory
            if (memory.type == "image" || memory.type == "video") {
                FloatingActionButton(
                    onClick = {
                        try {
                            // Create JSON payload for Unity
                            val memoryData = mapOf(
                                "id" to memory.id,
                                "type" to memory.type,
                                "filename" to memory.filename,
                                "timestamp" to memory.timestamp,
                                "transcription" to (memory.transcription ?: ""),
                                "latitude" to (memory.latitude ?: 0.0),
                                "longitude" to (memory.longitude ?: 0.0)
                            )
                            val memoryJson = Gson().toJson(memoryData)
                            
                            val intent = Intent(Intent.ACTION_VIEW).apply {
                                setPackage("com.legacyrecord.vr")
                                putExtra("memory_json", memoryJson)
                                putExtra("server_url", viewModel.getBaseUrl())
                            }
                            context.startActivity(intent)
                        } catch (e: Exception) {
                            android.widget.Toast.makeText(
                                context,
                                "Unity VR app not installed (com.legacyrecord.vr). Install LegacyRecordVR.apk first.",
                                android.widget.Toast.LENGTH_LONG
                            ).show()
                            e.printStackTrace()
                        }
                    },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(24.dp),
                    containerColor = Color(0xFF00F0FF)
                ) {
                    Icon(
                        Icons.Default.Vrpano,
                        contentDescription = "View in VR",
                        tint = Color(0xFF0A0E27)
                    )
                }
            }
            
            // Memory info
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(24.dp)
                    .background(
                        Color.Black.copy(alpha = 0.7f),
                        RoundedCornerShape(8.dp)
                    )
                    .padding(12.dp)
            ) {
                Text(
                    text = memory.type.uppercase(),
                    color = Color(0xFF00F0FF),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                if (memory.transcription?.isNotEmpty() == true) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = memory.transcription,
                        color = Color.White,
                        fontSize = 14.sp
                    )
                }
                if (memory.latitude != null && memory.longitude != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.LocationOn,
                            contentDescription = null,
                            tint = Color(0xFFFF00FF),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${memory.latitude}, ${memory.longitude}",
                            color = Color.White,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }
}
@Composable
fun MemoryCard(
    memory: Memory,
    viewModel: LegacyViewModel,
    onClick: (Memory) -> Unit
) {
    val context = LocalContext.current
    var mediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    
    DisposableEffect(Unit) {
        onDispose {
            mediaPlayer?.release()
        }
    }
    
    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF1A1F3A),
                        Color(0xFF0A0E27)
                    )
                )
            )
            .clickable {
                when (memory.type) {
                    "audio" -> {
                        if (isPlaying) {
                            mediaPlayer?.pause()
                            isPlaying = false
                        } else {
                            try {
                                if (mediaPlayer == null) {
                                    mediaPlayer = MediaPlayer().apply {
                                        setDataSource("${viewModel.getBaseUrl()}/media/audio/${memory.filename}")
                                        prepareAsync()
                                        setOnPreparedListener {
                                            it.start()
                                            isPlaying = true
                                        }
                                        setOnCompletionListener {
                                            isPlaying = false
                                        }
                                    }
                                } else {
                                    mediaPlayer?.start()
                                    isPlaying = true
                                }
                            } catch (e: Exception) {
                                e.printStackTrace()
                            }
                        }
                    }
                    else -> onClick(memory)
                }
            }
    ) {
        when (memory.type) {
            "image" -> {
                AsyncImage(
                    model = "${viewModel.getBaseUrl()}/media/images/${memory.filename}",
                    contentDescription = "Memory Image",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }
            "video" -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.PlayCircle,
                        contentDescription = "Video",
                        tint = Color(0xFF00F0FF),
                        modifier = Modifier.size(64.dp)
                    )
                }
            }
            "audio" -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (isPlaying) Icons.Default.Pause else Icons.Default.PlayCircle,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = Color(0xFFFF00FF),
                        modifier = Modifier.size(64.dp)
                    )
                }
            }
        }
        
        // Type badge
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp)
                .background(
                    Color(0xFF00F0FF).copy(alpha = 0.8f),
                    RoundedCornerShape(8.dp)
                )
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Text(
                text = memory.type.uppercase(),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF0A0E27)
            )
        }
        
        // Location indicator
        if (memory.latitude != null && memory.longitude != null) {
            Icon(
                Icons.Default.LocationOn,
                contentDescription = "Has location",
                tint = Color(0xFFFF00FF),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp)
                    .size(20.dp)
            )
        }
    }
}
