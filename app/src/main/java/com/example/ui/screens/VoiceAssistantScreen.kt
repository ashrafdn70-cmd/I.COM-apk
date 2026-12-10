package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.local.AppLanguage
import com.example.data.local.UserPreferencesState
import com.example.ui.theme.IcomElectricBlue
import com.example.ui.theme.LocalIcomPalette
import com.example.voice.VoiceUiState

@Composable
fun VoiceAssistantScreen(
    voiceState: VoiceUiState,
    isMuted: Boolean,
    prefs: UserPreferencesState,
    onBackToText: () -> Unit,
    onStartListening: (continuous: Boolean) -> Unit,
    onStopAll: () -> Unit,
    onToggleMute: () -> Unit,
    onChangeLanguage: (AppLanguage) -> Unit
) {
    BackHandler {
        onStopAll()
        onBackToText()
    }
    val palette = LocalIcomPalette.current
    val context = LocalContext.current
    var continuousMode by remember { mutableStateOf(true) }
    var permissionDeniedNotice by remember { mutableStateOf(false) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionDeniedNotice = false
            onStartListening(continuousMode)
        } else {
            permissionDeniedNotice = true
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "voiceOrb")
    val orbScale by pulseTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.1f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orbPulse"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.secondaryBackground)
            .safeDrawingPadding()
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = {
                onStopAll()
                onBackToText()
            }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = palette.textPrimary)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("I.COM Voice", color = palette.textPrimary, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text("${prefs.voicePersona.labelAr} • ${prefs.language.displayName}", color = palette.accent, fontSize = 12.sp)
            }
            IconButton(onClick = onToggleMute) {
                Icon(
                    imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = "Mute toggle",
                    tint = if (isMuted) Color(0xFFEF4444) else palette.textPrimary
                )
            }
        }

        // Language quick selector
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AppLanguage.entries.forEach { lang ->
                FilterChip(
                    selected = prefs.language == lang,
                    onClick = { onChangeLanguage(lang) },
                    label = { Text(lang.displayName, fontSize = 12.sp) }
                )
            }
        }

        // Cosmic Orb & Live Status
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            val active = voiceState is VoiceUiState.Listening ||
                voiceState is VoiceUiState.Processing ||
                voiceState is VoiceUiState.Speaking

            Box(
                modifier = Modifier
                    .size(180.dp)
                    .scale(if (active) orbScale else 1f)
                    .background(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                palette.accent.copy(alpha = if (active) 0.72f else 0.35f),
                                IcomElectricBlue.copy(alpha = if (active) 0.35f else 0.12f),
                                Color.Transparent
                            )
                        ),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = palette.surface,
                    shape = CircleShape,
                    border = BorderStroke(2.dp, palette.accent),
                    modifier = Modifier.size(110.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Mic,
                            contentDescription = "Voice Assistant",
                            tint = palette.accent,
                            modifier = Modifier.size(44.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            val statusTitle = when (voiceState) {
                is VoiceUiState.Idle -> "اضغط على الميكروفون للتحدث مع I.COM"
                is VoiceUiState.Listening -> "أستمع إليك..."
                is VoiceUiState.Processing -> "جاري التفكير والرد..."
                is VoiceUiState.Speaking -> "I.COM يتحدث..."
                is VoiceUiState.Error -> voiceState.message
            }
            Text(
                text = statusTitle,
                color = if (voiceState is VoiceUiState.Error) Color(0xFFFCA5A5) else palette.textPrimary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp,
                textAlign = TextAlign.Center
            )

            val subtitleText = when (voiceState) {
                is VoiceUiState.Listening -> voiceState.partialText
                is VoiceUiState.Speaking -> voiceState.text.take(180)
                else -> ""
            }
            if (subtitleText.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    color = palette.surface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, palette.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = subtitleText,
                        color = palette.textMuted,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            if (permissionDeniedNotice) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    "Microphone permission is needed to use Voice Assistant.",
                    color = Color(0xFFFCA5A5),
                    fontSize = 12.sp
                )
            }
        }

        // Bottom Controls
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text("Continuous dialogue", color = palette.textMuted, fontSize = 13.sp)
                Spacer(modifier = Modifier.width(8.dp))
                Switch(checked = continuousMode, onCheckedChange = { continuousMode = it })
            }
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = {
                        if (voiceState is VoiceUiState.Listening || voiceState is VoiceUiState.Speaking) {
                            onStopAll()
                        } else {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) onStartListening(continuousMode)
                            else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f).height(54.dp).testTag("voice_mic_button")
                ) {
                    Icon(
                        imageVector = if (voiceState is VoiceUiState.Listening || voiceState is VoiceUiState.Speaking)
                            Icons.Default.Stop else Icons.Default.Mic,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        if (voiceState is VoiceUiState.Listening || voiceState is VoiceUiState.Speaking) "Stop" else "Speak",
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = {
                        onStopAll()
                        onBackToText()
                    },
                    border = BorderStroke(1.dp, palette.border),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.height(54.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, tint = palette.textPrimary)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Text", color = palette.textPrimary)
                }
            }
        }
    }
}
