package com.example.ui.screens

import android.content.Context
import android.util.Log
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.PaddingValues
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardVoice
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.example.ui.components.AudioWaveform
import com.example.ui.components.SinhalaPresets
import com.example.ui.viewmodel.StylePreset
import com.example.ui.viewmodel.TtsViewModel
import com.example.ui.viewmodel.VoiceOption
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TtsMainScreen(
    viewModel: TtsViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current

    // Observe ViewModel states
    val textInput by viewModel.textInput.collectAsState()
    val selectedVoice by viewModel.selectedVoice.collectAsState()
    val selectedStyle by viewModel.selectedStyle.collectAsState()
    val isGenerating by viewModel.isGenerating.collectAsState()
    val generationProgress by viewModel.generationProgress.collectAsState()
    val progressMessage by viewModel.progressMessage.collectAsState()
    val estimatedDurationSec by viewModel.estimatedDurationSec.collectAsState()

    val isPlaying by viewModel.isPlaying.collectAsState()
    val playbackProgress by viewModel.playbackProgress.collectAsState()
    val playbackTimeElapsed by viewModel.playbackTimeElapsed.collectAsState()
    val playbackTimeRemaining by viewModel.playbackTimeRemaining.collectAsState()
    val finalAudioFile by viewModel.finalAudioFile.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color(0xFF04040A) // Cosmic dark
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val isTablet = maxWidth > 600.dp
            val scrollState = rememberScrollState()

            // Subtle background decorative glows (Cyberpunk ambiance)
            Box(modifier = Modifier.fillMaxSize()) {
                // Purple glow top left
                Box(
                    modifier = Modifier
                        .size(300.dp)
                        .align(Alignment.TopStart)
                        .offset(x = (-100).dp, y = (-100).dp)
                        .background(
                            Brush.radialGradient(
                                listOf(Color(0x1B8A2BE2), Color.Transparent)
                            )
                        )
                )
                // Cyan glow bottom right
                Box(
                    modifier = Modifier
                        .size(350.dp)
                        .align(Alignment.BottomEnd)
                        .offset(x = 100.dp, y = 100.dp)
                        .background(
                            Brush.radialGradient(
                                listOf(Color(0x1300FFFF), Color.Transparent)
                            )
                        )
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(horizontal = if (isTablet) 32.dp else 16.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // --- HEADER BRANDING ---
                HeaderSection()

                Spacer(modifier = Modifier.height(24.dp))

                // --- SCRIPT PRESETS ---
                PresetsSection(
                    onSelectPreset = { preset ->
                        viewModel.setTextInput(preset.text)
                        
                        // Try to auto-select matching voice / style if they exist
                        val matchedVoice = viewModel.voices.firstOrNull { it.id == preset.styleLabel }
                            ?: viewModel.voices.firstOrNull { it.description.contains(preset.styleLabel, ignoreCase = true) }
                        matchedVoice?.let { viewModel.selectVoice(it) }

                        val matchedStyle = viewModel.styles.firstOrNull { it.name.contains(preset.styleLabel, ignoreCase = true) }
                            ?: viewModel.styles.firstOrNull { it.description.contains(preset.styleLabel, ignoreCase = true) }
                        matchedStyle?.let { viewModel.selectStyle(it) }

                        Toast.makeText(context, "${preset.title} Loaded", Toast.LENGTH_SHORT).show()
                    }
                )

                Spacer(modifier = Modifier.height(20.dp))

                // --- MAIN INPUT CARD ---
                InputScriptCard(
                    textInput = textInput,
                    onTextChanged = { viewModel.setTextInput(it) },
                    estimatedDurationSec = estimatedDurationSec,
                    isGenerating = isGenerating,
                    onClear = { viewModel.setTextInput("") },
                    onCopy = {
                        clipboardManager.setText(AnnotatedString(textInput))
                        Toast.makeText(context, "Copied to Clipboard", Toast.LENGTH_SHORT).show()
                    }
                )

                Spacer(modifier = Modifier.height(20.dp))

                // --- SELECTORS CARD (VOICE & STYLE) ---
                SelectorsCard(
                    voices = viewModel.voices,
                    selectedVoice = selectedVoice,
                    onSelectVoice = { viewModel.selectVoice(it) },
                    styles = viewModel.styles,
                    selectedStyle = selectedStyle,
                    onSelectStyle = { viewModel.selectStyle(it) }
                )

                Spacer(modifier = Modifier.height(24.dp))

                // --- ERROR MESSAGE VIEW ---
                AnimatedVisibility(
                    visible = errorMessage != null,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    errorMessage?.let {
                        ErrorCard(message = it, onDismiss = { viewModel.clearError() })
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }

                // --- GENERATION ACTION CONTROLS ---
                GenerationControlsSection(
                    isGenerating = isGenerating,
                    progress = generationProgress,
                    message = progressMessage,
                    onGenerateFull = { viewModel.generateFullScript() },
                    onGeneratePreview = { viewModel.generatePreview() }
                )

                Spacer(modifier = Modifier.height(24.dp))

                // --- OUTPUT AUDIO PLAYER CARD ---
                AnimatedVisibility(
                    visible = finalAudioFile != null,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    finalAudioFile?.let { audioFile ->
                        OutputPlayerCard(
                            isPlaying = isPlaying,
                            progress = playbackProgress,
                            timeElapsed = playbackTimeElapsed,
                            timeRemaining = playbackTimeRemaining,
                            onPlayPause = { viewModel.togglePlayPause() },
                            onShare = { shareAudioFile(context, audioFile) },
                            onDownload = { saveAudioFileToDownloads(context, audioFile) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(40.dp))
                
                // Footer
                Text(
                    text = "SinhalaVoice AI • Powered by Gemini 2.5 Flash TTS Preview\nSecure Local Chunk Caching Active",
                    color = Color(0xFF4B5563),
                    fontSize = 11.sp,
                    fontFamily = FontFamily.SansSerif,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

// ==================== SUB-COMPOSABLES ====================

@Composable
fun HeaderSection() {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .background(
                        Brush.linearGradient(listOf(Color(0xFF8A2BE2), Color(0xFF00FFFF))),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.KeyboardVoice,
                    contentDescription = "SinhalaVoice Logo",
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = "SinhalaVoice AI",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                style = androidx.compose.ui.text.TextStyle(
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFF00FFFF), Color(0xFF8A2BE2), Color(0xFFFF1493))
                    )
                ),
                fontFamily = FontFamily.SansSerif,
                letterSpacing = 1.sp
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "FUTURISTIC SINHALA TEXT-TO-SPEECH SYNTHESIZER",
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF1E90FF),
            letterSpacing = 2.sp,
            fontFamily = FontFamily.Monospace
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PresetsSection(
    onSelectPreset: (com.example.ui.components.SinhalaPreset) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.Start
    ) {
        Text(
            text = "ඉක්මන් පිටපත් (SELECT SCRIPT PRESET)",
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFF00FFFF),
            fontFamily = FontFamily.SansSerif,
            letterSpacing = 0.5.sp,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SinhalaPresets.list.forEach { preset ->
                Box(
                    modifier = Modifier
                        .background(Color(0x0F8A2BE2), RoundedCornerShape(12.dp))
                        .border(1.dp, Color(0x1F00FFFF), RoundedCornerShape(12.dp))
                        .clickable { onSelectPreset(preset) }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Column {
                        Text(
                            text = preset.title,
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = preset.styleLabel,
                            color = Color(0xFF9CA3AF),
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun InputScriptCard(
    textInput: String,
    onTextChanged: (String) -> Unit,
    estimatedDurationSec: Int,
    isGenerating: Boolean,
    onClear: () -> Unit,
    onCopy: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                8.dp,
                shape = RoundedCornerShape(16.dp),
                ambientColor = Color(0x1F8A2BE2),
                spotColor = Color(0x1F00FFFF)
            )
            .border(
                1.dp,
                Brush.linearGradient(listOf(Color(0x2BFFFFFF), Color(0x06FFFFFF))),
                RoundedCornerShape(16.dp)
            ),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0F0E26)),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.ContentCopy,
                        contentDescription = "Script",
                        tint = Color(0xFF8A2BE2),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "සිංහල පිටපත (Sinhala Script Input)",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Row {
                    IconButton(
                        onClick = onCopy,
                        enabled = textInput.isNotEmpty(),
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = "Copy Text",
                            tint = if (textInput.isNotEmpty()) Color(0xFF9CA3AF) else Color(0x339CA3AF),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    IconButton(
                        onClick = onClear,
                        enabled = textInput.isNotEmpty() && !isGenerating,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Clear,
                            contentDescription = "Clear",
                            tint = if (textInput.isNotEmpty() && !isGenerating) Color(0xFFFF1493) else Color(0x33FF1493),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = textInput,
                onValueChange = onTextChanged,
                placeholder = {
                    Text(
                        text = "මෙහි සිංහලෙන් ටයිප් කරන්න හෝ පිටපත් කරන්න...\n(Type or paste your Sinhala script here... supports up to 10+ minutes of reading content)",
                        color = Color(0xFF4B5563),
                        fontSize = 13.sp
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
                    .testTag("text_input_area"),
                textStyle = androidx.compose.ui.text.TextStyle(
                    color = Color.White,
                    fontSize = 14.sp,
                    lineHeight = 22.sp
                ),
                enabled = !isGenerating,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color(0xFF8A2BE2),
                    unfocusedBorderColor = Color(0x1F9CA3AF),
                    focusedContainerColor = Color(0xFF04040A),
                    unfocusedContainerColor = Color(0xFF04040A),
                    disabledContainerColor = Color(0xFF04040A)
                ),
                shape = RoundedCornerShape(12.dp)
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Text Metadata
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Character and word counts
                val wordCount = textInput.split(Regex("\\s+")).filter { it.isNotEmpty() }.size
                Text(
                    text = "අකුරු (Chars): ${textInput.length}  |  වචන (Words): $wordCount",
                    color = Color(0xFF9CA3AF),
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace
                )

                // Spoken time estimate
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Speed,
                        contentDescription = "Duration estimate",
                        tint = Color(0xFF00FFFF),
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "කාලය (Est. Spoken): ~${estimatedDurationSec}s",
                        color = Color(0xFF00FFFF),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SelectorsCard(
    voices: List<VoiceOption>,
    selectedVoice: VoiceOption,
    onSelectVoice: (VoiceOption) -> Unit,
    styles: List<StylePreset>,
    selectedStyle: StylePreset,
    onSelectStyle: (StylePreset) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                8.dp,
                shape = RoundedCornerShape(16.dp),
                ambientColor = Color(0x1F8A2BE2),
                spotColor = Color(0x1F00FFFF)
            )
            .border(
                1.dp,
                Brush.linearGradient(listOf(Color(0x2BFFFFFF), Color(0x06FFFFFF))),
                RoundedCornerShape(16.dp)
            ),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0F0E26)),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            // --- VOICE OPTIONS ---
            Text(
                text = "1. කටහඬ තෝරන්න (SELECT VOICE MODEL)",
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp
            )
            Spacer(modifier = Modifier.height(10.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                voices.forEach { voice ->
                    val isSelected = voice.id == selectedVoice.id
                    Box(
                        modifier = Modifier
                            .background(
                                if (isSelected) {
                                    Brush.linearGradient(listOf(Color(0xFF8A2BE2), Color(0xFF1E90FF)))
                                } else {
                                    Brush.linearGradient(listOf(Color(0xFF1C1A3A), Color(0xFF1C1A3A)))
                                },
                                RoundedCornerShape(10.dp)
                            )
                            .border(
                                1.dp,
                                if (isSelected) Color(0xFF00FFFF) else Color(0x1F9CA3AF),
                                RoundedCornerShape(10.dp)
                            )
                            .clickable { onSelectVoice(voice) }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .testTag("voice_pill_${voice.id.lowercase()}")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = voice.name,
                                color = if (isSelected) Color.White else Color(0xFFD1D5DB),
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (voice.gender.contains("Female")) "♀" else "♂",
                                color = if (isSelected) Color(0xFF00FFFF) else Color(0xFF9CA3AF),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            // Selected voice description
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0x0CFFFFFF), RoundedCornerShape(8.dp))
                    .padding(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Info,
                        contentDescription = "Voice Info",
                        tint = Color(0xFF1E90FF),
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${selectedVoice.gender}: ${selectedVoice.description}",
                        color = Color(0xFF9CA3AF),
                        fontSize = 11.sp,
                        fontFamily = FontFamily.SansSerif
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // --- STYLE OPTIONS ---
            Text(
                text = "2. කථන විලාසය තෝරන්න (SPEAKING DELIVERY STYLE)",
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp
            )
            Spacer(modifier = Modifier.height(10.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                styles.forEach { style ->
                    val isSelected = style.id == selectedStyle.id
                    Box(
                        modifier = Modifier
                            .background(
                                if (isSelected) {
                                    Brush.linearGradient(listOf(Color(0xFFFF1493), Color(0xFF8A2BE2)))
                                } else {
                                    Brush.linearGradient(listOf(Color(0xFF1C1A3A), Color(0xFF1C1A3A)))
                                },
                                RoundedCornerShape(10.dp)
                            )
                            .border(
                                1.dp,
                                if (isSelected) Color(0xFFFF1493) else Color(0x1F9CA3AF),
                                RoundedCornerShape(10.dp)
                            )
                            .clickable { onSelectStyle(style) }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .testTag("style_pill_${style.id.lowercase()}")
                    ) {
                        Text(
                            text = style.name,
                            color = if (isSelected) Color.White else Color(0xFFD1D5DB),
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            // Selected style description
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0x0CFFFFFF), RoundedCornerShape(8.dp))
                    .padding(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Info,
                        contentDescription = "Style Info",
                        tint = Color(0xFFFF1493),
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = selectedStyle.description,
                        color = Color(0xFF9CA3AF),
                        fontSize = 11.sp,
                        fontFamily = FontFamily.SansSerif
                    )
                }
            }
        }
    }
}

@Composable
fun ErrorCard(
    message: String,
    onDismiss: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Color(0x55FF0000), RoundedCornerShape(12.dp)),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF2D0808)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .background(Color.Red, CircleShape)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = message,
                    color = Color(0xFFFCA5A5),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(24.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Clear,
                    contentDescription = "Dismiss error",
                    tint = Color(0xFFFCA5A5),
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
fun GenerationControlsSection(
    isGenerating: Boolean,
    progress: Float,
    message: String,
    onGenerateFull: () -> Unit,
    onGeneratePreview: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (isGenerating) {
            // Generating indicators
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color(0x1F8A2BE2), RoundedCornerShape(16.dp)),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0F0E26)),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator(
                            color = Color(0xFF00FFFF),
                            strokeWidth = 3.dp,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = message,
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        color = Color(0xFF8A2BE2),
                        trackColor = Color(0x11FFFFFF),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape)
                    )
                }
            }
        } else {
            // Standard generate buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Style preview button
                OutlinedButton(
                    onClick = onGeneratePreview,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("preview_voice_style_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = Color(0xFF00FFFF)
                    ),
                    border = BorderStroke(1.5.dp, Color(0xFF00FFFF))
                ) {
                    Text(
                        text = "සවන් දෙන්න (Style Preview)",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.2.sp
                    )
                }

                // Full script synthesize button
                Button(
                    onClick = onGenerateFull,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .shadow(
                            10.dp,
                            shape = RoundedCornerShape(14.dp),
                            ambientColor = Color(0xFF8A2BE2),
                            spotColor = Color(0xFFFF1493)
                        )
                        .testTag("generate_full_script_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.Transparent,
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(0xFF8A2BE2), Color(0xFFFF1493))
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "සම්පූර්ණ හඬ උත්පාදනය (Generate Script)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.2.sp
                        )
                    }
                }
            }
        }
    }
}

// Border helper
@Composable
fun BorderStroke(width: androidx.compose.ui.unit.Dp, color: Color) = 
    androidx.compose.foundation.BorderStroke(width, color)

@Composable
fun OutputPlayerCard(
    isPlaying: Boolean,
    progress: Float,
    timeElapsed: String,
    timeRemaining: String,
    onPlayPause: () -> Unit,
    onShare: () -> Unit,
    onDownload: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                12.dp,
                shape = RoundedCornerShape(18.dp),
                ambientColor = Color(0x3D8A2BE2),
                spotColor = Color(0x3D00FFFF)
            )
            .border(
                1.dp,
                Brush.linearGradient(listOf(Color(0x3DFFFFFF), Color(0x06FFFFFF))),
                RoundedCornerShape(18.dp)
            ),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF131130)), // Highly stylized container
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "උත්පාදිත කටහඬ (SYNTHESIZED VOICE PLAYER)",
                color = Color(0xFF00FFFF),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                letterSpacing = 1.sp
            )

            Spacer(modifier = Modifier.height(16.dp))

            // --- ANIMATED WAVEFORM ---
            AudioWaveform(
                isPlaying = isPlaying,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            // --- PROGRESS TRACK BAR ---
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = timeElapsed,
                    color = Color(0xFF9CA3AF),
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace
                )

                Slider(
                    value = progress,
                    onValueChange = {},
                    valueRange = 0f..1f,
                    enabled = false, // Pure feedback slider
                    colors = SliderDefaults.colors(
                        thumbColor = Color(0xFFFF1493),
                        activeTrackColor = Color(0xFF8A2BE2),
                        inactiveTrackColor = Color(0x1A9CA3AF)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 10.dp)
                )

                Text(
                    text = "-$timeRemaining",
                    color = Color(0xFF9CA3AF),
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // --- PLAYER ACTION CONTROLS ---
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Share button
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(Color(0x0CFFFFFF), CircleShape)
                        .border(1.dp, Color(0x1F9CA3AF), CircleShape)
                        .clickable { onShare() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = "Share audio",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }

                // Core Play/Pause circular button
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .shadow(
                            6.dp,
                            shape = CircleShape,
                            ambientColor = Color(0xFF8A2BE2),
                            spotColor = Color(0xFFFF1493)
                        )
                        .background(
                            Brush.linearGradient(listOf(Color(0xFF8A2BE2), Color(0xFFFF1493))),
                            CircleShape
                        )
                        .clickable { onPlayPause() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = Color.White,
                        modifier = Modifier.size(32.dp)
                    )
                }

                // Download/Save button
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(Color(0x0CFFFFFF), CircleShape)
                        .border(1.dp, Color(0x1F9CA3AF), CircleShape)
                        .clickable { onDownload() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Download,
                        contentDescription = "Download audio",
                        tint = Color(0xFF00FFFF),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

// --- FILE SYSTEM AND EXPORT UTILS ---

private fun shareAudioFile(context: Context, file: File) {
    try {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "audio/wav"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share SinhalaVoice Audio"))
    } catch (e: Exception) {
        Toast.makeText(context, "Sharing Failed: ${e.message}", Toast.LENGTH_SHORT).show()
    }
}

private fun saveAudioFileToDownloads(context: Context, file: File) {
    try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            // Use standard Environment directory copy
            val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            val destFile = File(downloadsDir, "SinhalaVoice_${System.currentTimeMillis()}.wav")
            file.copyTo(destFile, overwrite = true)
            Toast.makeText(context, "Saved to Downloads: ${destFile.name}", Toast.LENGTH_LONG).show()
        } else {
            // Older API write
            val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            val destFile = File(downloadsDir, "SinhalaVoice_${System.currentTimeMillis()}.wav")
            file.copyTo(destFile, overwrite = true)
            Toast.makeText(context, "Saved to Downloads: ${destFile.name}", Toast.LENGTH_LONG).show()
        }
    } catch (e: Exception) {
        Log.e("TtsMainScreen", "Download export failed", e)
        Toast.makeText(context, "Saved internally. Please use 'Share' to export to Drive/Files!", Toast.LENGTH_LONG).show()
    }
}
