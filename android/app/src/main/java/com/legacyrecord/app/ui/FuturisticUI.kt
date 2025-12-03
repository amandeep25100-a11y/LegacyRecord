package com.legacyrecord.app.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.sin

/**
 * Futuristic UI Theme - Cyberpunk/Sci-Fi Aesthetic
 * Glassmorphism + Neon Accents + Terminal-style Typography
 */
object FuturisticTheme {
    // Core Colors
    val BackgroundDark = Color(0xFF050505)
    val NeonCyan = Color(0xFF00F0FF)
    val NeonMagenta = Color(0xFFFF0055)
    val GlassWhite = Color(0x33FFFFFF)
    val TextPrimary = Color(0xFFE0E0E0)
    val TextSecondary = Color(0xFF808080)
    
    // Gradients
    val CyberGradient = Brush.verticalGradient(
        colors = listOf(
            Color(0xFF0A0A0A),
            BackgroundDark,
            Color(0xFF0D0D0D)
        )
    )
    
    val NeonGlow = Brush.radialGradient(
        colors = listOf(
            NeonCyan.copy(alpha = 0.6f),
            NeonMagenta.copy(alpha = 0.4f),
            Color.Transparent
        )
    )
}

/**
 * Main Futuristic UI Screen
 */
@Composable
fun FuturisticUI(
    isRecording: Boolean,
    transcription: String,
    onRecordClick: () -> Unit,
    onStopClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(FuturisticTheme.CyberGradient)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Header
            HeaderSection()
            
            Spacer(modifier = Modifier.weight(1f))
            
            // Central Recording Button with Animation
            RecordingVisualization(
                isRecording = isRecording,
                onRecordClick = onRecordClick,
                onStopClick = onStopClick
            )
            
            Spacer(modifier = Modifier.weight(1f))
            
            // Transcription Display
            TranscriptionPanel(transcription = transcription)
            
            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

/**
 * Cyberpunk Header
 */
@Composable
private fun HeaderSection() {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(top = 32.dp)
    ) {
        Text(
            text = "LEGACY RECORD",
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            color = FuturisticTheme.NeonCyan,
            letterSpacing = 4.sp
        )
        
        Spacer(modifier = Modifier.height(8.dp))
        
        Text(
            text = "// NEURAL MEMORY CAPTURE SYSTEM",
            fontSize = 12.sp,
            fontFamily = FontFamily.Monospace,
            color = FuturisticTheme.TextSecondary,
            letterSpacing = 1.sp
        )
    }
}

/**
 * Living Record Button - Pulsing Neon Animation
 * This is the centerpiece - a HAL 9000/Cortana-style animated eye
 */
@Composable
private fun RecordingVisualization(
    isRecording: Boolean,
    onRecordClick: () -> Unit,
    onStopClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(280.dp)
    ) {
        // Animated Rings
        AnimatedNeonRings(isRecording = isRecording)
        
        // Central Control Button
        FloatingActionButton(
            onClick = { if (isRecording) onStopClick() else onRecordClick() },
            modifier = Modifier.size(100.dp),
            containerColor = if (isRecording) 
                FuturisticTheme.NeonMagenta 
            else 
                FuturisticTheme.NeonCyan,
            shape = CircleShape
        ) {
            Icon(
                imageVector = if (isRecording) Icons.Default.Stop else Icons.Default.Mic,
                contentDescription = if (isRecording) "Stop Recording" else "Start Recording",
                modifier = Modifier.size(48.dp),
                tint = Color.Black
            )
        }
        
        // Recording Indicator Text
        if (isRecording) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .offset(y = 80.dp)
            ) {
                PulsingDot()
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "RECORDING...",
                    fontSize = 14.sp,
                    fontFamily = FontFamily.Monospace,
                    color = FuturisticTheme.NeonMagenta,
                    letterSpacing = 2.sp
                )
            }
        }
    }
}

/**
 * Animated Neon Rings - Pulsing Effect
 */
@Composable
private fun AnimatedNeonRings(isRecording: Boolean) {
    val infiniteTransition = rememberInfiniteTransition(label = "rings")
    
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(8000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotation"
    )
    
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.9f,
        targetValue = 1.1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )
    
    Canvas(modifier = Modifier.fillMaxSize()) {
        val center = Offset(size.width / 2, size.height / 2)
        
        // Outer Ring 1 (Cyan)
        drawCircle(
            color = FuturisticTheme.NeonCyan.copy(alpha = if (isRecording) 0.4f else 0.2f),
            radius = 130.dp.toPx() * pulseScale,
            center = center,
            style = Stroke(width = 2.dp.toPx())
        )
        
        // Outer Ring 2 (Magenta)
        drawCircle(
            color = FuturisticTheme.NeonMagenta.copy(alpha = if (isRecording) 0.4f else 0.2f),
            radius = 110.dp.toPx() * (2f - pulseScale),
            center = center,
            style = Stroke(width = 2.dp.toPx())
        )
        
        // Particle Ring Effect
        if (isRecording) {
            val particleCount = 12
            val radius = 120.dp.toPx()
            
            for (i in 0 until particleCount) {
                val angle = Math.toRadians((rotation + i * 30).toDouble())
                val x = center.x + (radius * cos(angle)).toFloat()
                val y = center.y + (radius * sin(angle)).toFloat()
                
                drawCircle(
                    color = if (i % 2 == 0) FuturisticTheme.NeonCyan else FuturisticTheme.NeonMagenta,
                    radius = 3.dp.toPx(),
                    center = Offset(x, y)
                )
            }
        }
    }
}

/**
 * Pulsing Recording Indicator Dot
 */
@Composable
private fun PulsingDot() {
    val infiniteTransition = rememberInfiniteTransition(label = "dot")
    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "alpha"
    )
    
    Box(
        modifier = Modifier
            .size(12.dp)
            .background(
                color = FuturisticTheme.NeonMagenta.copy(alpha = alpha),
                shape = CircleShape
            )
    )
}

/**
 * Glassmorphic Transcription Panel
 */
@Composable
private fun TranscriptionPanel(transcription: String) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(200.dp),
        color = FuturisticTheme.GlassWhite,
        shape = MaterialTheme.shapes.medium
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxSize()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "> TRANSCRIPTION LOG",
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    color = FuturisticTheme.NeonCyan,
                    fontWeight = FontWeight.Bold
                )
                
                Text(
                    text = "[LIVE]",
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    color = FuturisticTheme.NeonMagenta
                )
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            
            HorizontalDivider(
                color = FuturisticTheme.NeonCyan.copy(alpha = 0.3f),
                thickness = 1.dp
            )
            
            Spacer(modifier = Modifier.height(12.dp))
            
            Text(
                text = transcription.ifEmpty { "// Awaiting neural input..." },
                fontSize = 14.sp,
                fontFamily = FontFamily.Monospace,
                color = if (transcription.isEmpty()) 
                    FuturisticTheme.TextSecondary 
                else 
                    FuturisticTheme.TextPrimary,
                lineHeight = 20.sp,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
