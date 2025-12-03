package com.legacyrecord.app.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.legacyrecord.app.viewmodel.LegacyViewModel
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

/**
 * Enhanced Cyberpunk UI with Multi-Media Support
 * Features: Audio Recording, Image Upload, Video Upload, Memories Gallery
 */

@Composable
fun FuturisticRecordingUIV2(
    viewModel: LegacyViewModel,
    onShowMemories: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()
    
    var selectedMediaType by remember { mutableStateOf("audio") }
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    var selectedVideoUri by remember { mutableStateOf<Uri?>(null) }

    // Image picker
    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        uri?.let {
            selectedImageUri = it
            viewModel.uploadImage(it)
        }
    }

    // Video picker
    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        uri?.let {
            selectedVideoUri = it
            viewModel.uploadVideo(it)
        }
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
        // Animated grid background
        AnimatedGridBackground()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(32.dp))

            // Header with glow effect
            Text(
                text = "LEGACY RECORD",
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF00F0FF),
                letterSpacing = 4.sp,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            Text(
                text = "Neural Memory Archive V2",
                fontSize = 14.sp,
                color = Color(0xFFFF00FF).copy(alpha = 0.8f),
                letterSpacing = 2.sp
            )

            Spacer(modifier = Modifier.height(16.dp))
            
            // Server status indicator
            ServerStatusIndicator(
                status = if (uiState.serverOnline) "online" else "offline"
            )

            Spacer(modifier = Modifier.height(8.dp))
            
            // Memories button
            Button(
                onClick = onShowMemories,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.Transparent
                ),
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xFF00F0FF).copy(alpha = 0.2f),
                                Color(0xFFFF00FF).copy(alpha = 0.2f)
                            )
                        ),
                        shape = RoundedCornerShape(12.dp)
                    )
            ) {
                Icon(
                    Icons.Default.Photo,
                    contentDescription = "Memories",
                    tint = Color(0xFF00F0FF)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    "VIEW MEMORIES (${uiState.totalMemories})",
                    color = Color(0xFF00F0FF),
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    letterSpacing = 1.sp
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
            
            // Media Type Selector
            MediaTypeSelector(
                selectedType = selectedMediaType,
                onTypeSelected = { selectedMediaType = it }
            )

            Spacer(modifier = Modifier.height(24.dp))

            Spacer(modifier = Modifier.weight(1f))

            // Action button based on selected media type
            when (selectedMediaType) {
                "audio" -> {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(200.dp)
                    ) {
                        AnimatedRings(uiState.isRecording)
                        CyberpunkButton(
                            text = if (uiState.isRecording) "STOP" else "REC",
                            isActive = uiState.isRecording,
                            onClick = {
                                if (uiState.isRecording) {
                                    viewModel.stopRecording()
                                } else {
                                    viewModel.startRecording()
                                }
                            },
                            modifier = Modifier.size(120.dp)
                        )
                    }
                }
                "image" -> {
                    CyberpunkIconButton(
                        icon = Icons.Default.AddPhotoAlternate,
                        text = "SELECT IMAGE",
                        onClick = {
                            imagePickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    )
                }
                "video" -> {
                    CyberpunkIconButton(
                        icon = Icons.Default.VideoLibrary,
                        text = "SELECT VIDEO",
                        onClick = {
                            videoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                            )
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // Transcription/Status display
            when (selectedMediaType) {
                "audio" -> {
                    if (uiState.transcription.isNotEmpty()) {
                        TranscriptionPanelV2(uiState.transcription)
                    } else {
                        uiState.uploadProgress?.let { progress ->
                            StatusPanel(progress, Color(0xFF00F0FF))
                        } ?: TranscriptionPanelV2(">> Transcription will appear here...")
                    }
                }
                "image" -> {
                    uiState.uploadProgress?.let { progress ->
                        StatusPanel(progress, Color(0xFF00F0FF))
                    } ?: run {
                        if (uiState.transcription.isNotEmpty()) {
                            StatusPanel(uiState.transcription, Color(0xFF00F0FF))
                        } else if (selectedImageUri != null) {
                            StatusPanel("Image selected: Ready to upload", Color(0xFF00F0FF))
                        } else {
                            StatusPanel("No image selected", Color(0xFF666666))
                        }
                    }
                }
                "video" -> {
                    uiState.uploadProgress?.let { progress ->
                        StatusPanel(progress, Color(0xFFFF00FF))
                    } ?: run {
                        if (uiState.transcription.isNotEmpty()) {
                            StatusPanel(uiState.transcription, Color(0xFFFF00FF))
                        } else if (selectedVideoUri != null) {
                            StatusPanel("Video selected: Ready to upload", Color(0xFFFF00FF))
                        } else {
                            StatusPanel("No video selected", Color(0xFF666666))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
fun MediaTypeSelector(
    selectedType: String,
    onTypeSelected: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        MediaTypeTab(
            icon = Icons.Default.Mic,
            label = "AUDIO",
            isSelected = selectedType == "audio",
            onClick = { onTypeSelected("audio") }
        )
        MediaTypeTab(
            icon = Icons.Default.Image,
            label = "IMAGE",
            isSelected = selectedType == "image",
            onClick = { onTypeSelected("image") }
        )
        MediaTypeTab(
            icon = Icons.Default.VideoLibrary,
            label = "VIDEO",
            isSelected = selectedType == "video",
            onClick = { onTypeSelected("video") }
        )
    }
}

@Composable
fun MediaTypeTab(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .scale(scale)
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (isSelected) 
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF00F0FF).copy(alpha = 0.3f),
                            Color(0xFFFF00FF).copy(alpha = 0.2f)
                        )
                    )
                else 
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF1A1F3A).copy(alpha = 0.5f),
                            Color(0xFF0A0E27).copy(alpha = 0.5f)
                        )
                    )
            )
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                color = if (isSelected) Color(0xFF00F0FF) else Color(0xFF00F0FF).copy(alpha = 0.3f),
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 24.dp, vertical = 12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (isSelected) Color(0xFF00F0FF) else Color(0xFF00F0FF).copy(alpha = 0.5f),
            modifier = Modifier.size(28.dp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = if (isSelected) Color(0xFF00F0FF) else Color(0xFF00F0FF).copy(alpha = 0.5f),
            letterSpacing = 1.sp
        )
    }
}

@Composable
fun CyberpunkButton(
    text: String,
    isActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.9f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)
    )

    Button(
        onClick = onClick,
        modifier = modifier.scale(scale),
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (isActive) Color(0xFFFF0080) else Color(0xFF00F0FF)
        ),
        interactionSource = interactionSource
    ) {
        Text(
            text = text,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = Color.Black
        )
    }
}

@Composable
fun CyberpunkIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .scale(scale)
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF00F0FF).copy(alpha = 0.2f),
                        Color(0xFFFF00FF).copy(alpha = 0.2f)
                    )
                )
            )
            .border(
                width = 2.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF00F0FF),
                        Color(0xFFFF00FF)
                    )
                ),
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(32.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = text,
            tint = Color(0xFF00F0FF),
            modifier = Modifier.size(64.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = text,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF00F0FF),
            letterSpacing = 2.sp
        )
    }
}

@Composable
fun StatusPanel(message: String, color: Color) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(120.dp)
            .padding(16.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF1A1F3A).copy(alpha = 0.6f),
                        Color(0xFF0A0E27).copy(alpha = 0.8f)
                    )
                )
            )
            .border(
                width = 1.dp,
                color = color.copy(alpha = 0.5f),
                shape = RoundedCornerShape(8.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = message,
            fontSize = 14.sp,
            color = color,
            fontWeight = FontWeight.Medium,
            letterSpacing = 1.sp
        )
    }
}

@Composable
fun TranscriptionPanelV2(text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(120.dp)
            .padding(16.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF1A1F3A).copy(alpha = 0.6f),
                        Color(0xFF0A0E27).copy(alpha = 0.8f)
                    )
                )
            )
            .border(
                width = 1.dp,
                color = Color(0xFF00F0FF).copy(alpha = 0.5f),
                shape = RoundedCornerShape(8.dp)
            ),
        contentAlignment = if (text.isEmpty()) Alignment.Center else Alignment.TopStart
    ) {
        Text(
            text = if (text.isEmpty()) ">> Transcription will appear here..." else text,
            color = if (text.isEmpty()) Color(0xFF00F0FF).copy(alpha = 0.4f) else Color(0xFF00F0FF),
            fontSize = 14.sp,
            modifier = Modifier.padding(16.dp),
            letterSpacing = 0.5.sp
        )
    }
}

@Composable
fun ServerStatusIndicator(status: String) {
    val isOnline = status.equals("online", ignoreCase = true)
    val color = if (isOnline) Color(0xFF00FF00) else Color(0xFFFF0000)
    
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF1A1F3A).copy(alpha = 0.5f))
            .border(
                width = 1.dp,
                color = color.copy(alpha = 0.5f),
                shape = RoundedCornerShape(20.dp)
            )
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(color, CircleShape)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = status.uppercase(),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = color,
            letterSpacing = 1.sp
        )
    }
}

@Composable
fun AnimatedRings(isActive: Boolean) {
    val infiniteTransition = rememberInfiniteTransition()
    
    val ring1 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        )
    )
    
    val ring2 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = LinearEasing, delayMillis = 666),
            repeatMode = RepeatMode.Restart
        )
    )
    
    val ring3 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = LinearEasing, delayMillis = 1332),
            repeatMode = RepeatMode.Restart
        )
    )

    Canvas(modifier = Modifier.fillMaxSize()) {
        if (isActive) {
            listOf(ring1, ring2, ring3).forEach { progress ->
                val radius = 60.dp.toPx() + (progress * 100.dp.toPx())
                val alpha = 1f - progress
                
                drawCircle(
                    color = Color(0xFFFF0080).copy(alpha = alpha * 0.5f),
                    radius = radius,
                    center = center,
                    style = Stroke(width = 2.dp.toPx())
                )
            }
        }
    }
}

@Composable
fun AnimatedGridBackground() {
    val infiniteTransition = rememberInfiniteTransition()
    
    val offset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 50f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        )
    )

    Canvas(modifier = Modifier.fillMaxSize()) {
        val gridSpacing = 50f
        
        // Vertical lines
        var x = offset
        while (x < size.width) {
            drawLine(
                color = Color(0xFF00F0FF).copy(alpha = 0.1f),
                start = Offset(x, 0f),
                end = Offset(x, size.height),
                strokeWidth = 1f
            )
            x += gridSpacing
        }
        
        // Horizontal lines
        var y = offset
        while (y < size.height) {
            drawLine(
                color = Color(0xFF00F0FF).copy(alpha = 0.1f),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1f
            )
            y += gridSpacing
        }
    }
}
