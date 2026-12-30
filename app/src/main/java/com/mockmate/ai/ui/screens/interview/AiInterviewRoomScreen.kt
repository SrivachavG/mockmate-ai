package com.mockmate.ai.ui.screens.interview

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mockmate.ai.core.components.AnimatedAiInterviewerOrb
import com.mockmate.ai.core.components.CameraPreviewSurface
import com.mockmate.ai.core.components.LimePrimaryButton
import com.mockmate.ai.core.theme.DarkBorder
import com.mockmate.ai.core.theme.DarkCard
import com.mockmate.ai.core.theme.DarkCharcoal
import com.mockmate.ai.core.theme.DarkSurface
import com.mockmate.ai.core.theme.LimePrimary
import com.mockmate.ai.core.theme.PastelBlue
import com.mockmate.ai.core.theme.SemanticError
import com.mockmate.ai.core.theme.SurfaceWhite

@Composable
fun AiInterviewRoomScreen(
    viewModel: InterviewRoomViewModel,
    onCompleted: (String) -> Unit,
    onExitWithoutSaving: () -> Unit
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.voiceManager.isSpeaking.collectAsStateWithLifecycle()
    val isListening by viewModel.voiceManager.isListening.collectAsStateWithLifecycle()
    val partialTranscript by viewModel.voiceManager.partialTranscript.collectAsStateWithLifecycle()
    val micLevel by viewModel.voiceManager.micLevel.collectAsStateWithLifecycle()
    val speechError by viewModel.voiceManager.speechError.collectAsStateWithLifecycle()

    var showEndDialog by remember { mutableStateOf(false) }
    var permissionDeniedBanner by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val cam = grants[Manifest.permission.CAMERA] == true
        val mic = grants[Manifest.permission.RECORD_AUDIO] == true
        viewModel.updatePermissions(cam, mic)
        permissionDeniedBanner = !cam || !mic
    }

    // Request Camera & Microphone ONLY when entering the Interview Room
    LaunchedEffect(Unit) {
        val camGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        val micGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (camGranted || micGranted) {
            viewModel.updatePermissions(camGranted, micGranted)
        }
        if (!camGranted || !micGranted) {
            permissionLauncher.launch(
                arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkCharcoal)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            // Top bar: Session title, timer, progress, pause
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = state.session?.title ?: "AI Mock Interview",
                        style = MaterialTheme.typography.titleMedium,
                        color = SurfaceWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val total = state.questions.size.coerceAtLeast(1)
                    Text(
                        text = "Question ${state.currentIndex + 1} of $total",
                        style = MaterialTheme.typography.bodySmall,
                        color = LimePrimary
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(color = DarkCard, shape = RoundedCornerShape(14.dp)) {
                        Text(
                            text = formatTimer(state.elapsedSeconds),
                            style = MaterialTheme.typography.labelLarge,
                            color = SurfaceWhite,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                    Surface(
                        color = DarkCard,
                        shape = CircleShape,
                        modifier = Modifier.clickable(onClick = viewModel::togglePause)
                    ) {
                        Icon(
                            imageVector = if (state.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                            contentDescription = if (state.isPaused) "Resume" else "Pause",
                            tint = LimePrimary,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = {
                    val count = state.questions.size.coerceAtLeast(1)
                    ((state.currentIndex + 1).toFloat() / count.toFloat()).coerceIn(0f, 1f)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(CircleShape),
                color = LimePrimary,
                trackColor = DarkCard
            )

            if (permissionDeniedBanner && (!state.hasCameraPermission || !state.hasMicPermission)) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    color = DarkCard,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Camera/Mic denied — text interview mode active.",
                            style = MaterialTheme.typography.bodySmall,
                            color = PastelBlue,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = {
                            permissionLauncher.launch(
                                arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
                            )
                        }) {
                            Text("Enable", color = LimePrimary, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Main scrollable Interview Stage
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Spacer(modifier = Modifier.height(4.dp))

                // AI Video Stage + User PiP Camera
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(224.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .background(DarkSurface)
                        .border(1.dp, DarkBorder, RoundedCornerShape(26.dp))
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        AnimatedAiInterviewerOrb(
                            isSpeaking = isSpeaking,
                            isListening = isListening,
                            micLevel = micLevel
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = when {
                                isSpeaking -> "MockMate AI is speaking..."
                                isListening -> "Listening to your answer..."
                                else -> "MockMate AI Interviewer"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = SurfaceWhite.copy(alpha = 0.85f)
                        )
                    }

                    // User PiP Camera Preview
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(12.dp)
                            .size(width = 88.dp, height = 118.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(DarkCard)
                            .border(1.5.dp, LimePrimary.copy(alpha = 0.65f), RoundedCornerShape(18.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (state.hasCameraPermission && state.isCameraEnabled) {
                            CameraPreviewSurface(
                                useFrontCamera = state.useFrontCamera,
                                modifier = Modifier.fillMaxSize()
                            )
                            IconButton(
                                onClick = viewModel::flipCamera,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Cameraswitch,
                                    contentDescription = "Flip camera",
                                    tint = SurfaceWhite,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        } else {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Rounded.VideocamOff,
                                    contentDescription = "Camera off",
                                    tint = SurfaceWhite.copy(alpha = 0.6f),
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = "Cam Off",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SurfaceWhite.copy(alpha = 0.6f)
                                )
                            }
                        }
                    }

                    // Last evaluation toast chip
                    state.lastScoreFeedback?.let { note ->
                        Surface(
                            color = LimePrimary,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(12.dp)
                        ) {
                            Text(
                                text = note,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = DarkCharcoal,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                // Current Question Card
                state.currentQuestion?.let { q ->
                    Surface(
                        color = DarkCard,
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(color = LimePrimary.copy(alpha = 0.16f), shape = RoundedCornerShape(10.dp)) {
                                    Text(
                                        text = "${q.topic} • ${q.difficulty.displayName}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = LimePrimary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                Row {
                                    IconButton(onClick = viewModel::replayQuestionVoice, modifier = Modifier.size(32.dp)) {
                                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Replay voice", tint = SurfaceWhite)
                                    }
                                    IconButton(onClick = viewModel::toggleHint, modifier = Modifier.size(32.dp)) {
                                        Icon(Icons.Rounded.Lightbulb, contentDescription = "Hint", tint = LimePrimary)
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = q.questionText,
                                style = MaterialTheme.typography.titleMedium,
                                color = SurfaceWhite
                            )
                            AnimatedVisibility(visible = state.showHint && q.hints.isNotEmpty()) {
                                Column(modifier = Modifier.padding(top = 10.dp)) {
                                    q.hints.forEach { hint ->
                                        Text(
                                            text = "Hint: $hint",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = PastelBlue
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Live Transcript & Text Answer Input
                AnimatedVisibility(visible = partialTranscript.isNotBlank()) {
                    Surface(
                        color = LimePrimary.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Live transcript: $partialTranscript",
                            style = MaterialTheme.typography.bodySmall,
                            color = LimePrimary,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                if (!speechError.isNullOrBlank()) {
                    Text(
                        text = speechError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = PastelBlue
                    )
                }

                OutlinedTextField(
                    value = state.answerDraft,
                    onValueChange = viewModel::updateDraft,
                    label = { Text("Your Answer (speak via mic or type here)") },
                    minLines = 3,
                    maxLines = 6,
                    shape = RoundedCornerShape(20.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = SurfaceWhite,
                        unfocusedTextColor = SurfaceWhite,
                        focusedContainerColor = DarkCard,
                        unfocusedContainerColor = DarkCard,
                        focusedBorderColor = LimePrimary,
                        unfocusedBorderColor = DarkBorder,
                        focusedLabelColor = LimePrimary,
                        unfocusedLabelColor = SurfaceWhite.copy(alpha = 0.6f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        color = DarkCard,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .height(54.dp)
                            .clickable(enabled = !state.isSubmitting) {
                                viewModel.submitCurrentAnswer(skip = true, onFinished = onCompleted)
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.SkipNext, contentDescription = null, tint = SurfaceWhite)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Skip", color = SurfaceWhite, style = MaterialTheme.typography.labelLarge)
                        }
                    }

                    LimePrimaryButton(
                        text = if (state.currentIndex == state.questions.lastIndex) "Finish & Evaluate" else "Submit Answer",
                        onClick = { viewModel.submitCurrentAnswer(skip = false, onFinished = onCompleted) },
                        isLoading = state.isSubmitting,
                        enabled = state.answerDraft.isNotBlank() && !state.isPaused,
                        icon = Icons.AutoMirrored.Rounded.Send,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Bottom Control Dock: Mic, Camera, AI Speaker, End Call
            Surface(
                color = DarkCard,
                shape = RoundedCornerShape(26.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RoomControlButton(
                        icon = if (isListening) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                        label = if (isListening) "Listening" else "Mic",
                        active = isListening,
                        activeColor = LimePrimary,
                        onClick = {
                            if (!state.hasMicPermission) {
                                permissionLauncher.launch(arrayOf(Manifest.permission.RECORD_AUDIO))
                            } else {
                                viewModel.toggleListening()
                            }
                        }
                    )
                    RoomControlButton(
                        icon = if (state.isCameraEnabled && state.hasCameraPermission) Icons.Rounded.Videocam else Icons.Rounded.VideocamOff,
                        label = "Camera",
                        active = state.isCameraEnabled && state.hasCameraPermission,
                        activeColor = PastelBlue,
                        onClick = {
                            if (!state.hasCameraPermission) {
                                permissionLauncher.launch(arrayOf(Manifest.permission.CAMERA))
                            } else {
                                viewModel.toggleCamera()
                            }
                        }
                    )
                    RoomControlButton(
                        icon = if (state.isAiVoiceEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                        label = "AI Voice",
                        active = state.isAiVoiceEnabled,
                        activeColor = LimePrimary,
                        onClick = viewModel::toggleAiVoice
                    )
                    RoomControlButton(
                        icon = Icons.Rounded.CallEnd,
                        label = "End",
                        active = true,
                        activeColor = SemanticError,
                        contentColorOnActive = SurfaceWhite,
                        onClick = { showEndDialog = true }
                    )
                }
            }
        }

        // Pause Overlay
        if (state.isPaused) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(DarkCharcoal.copy(alpha = 0.88f)),
                contentAlignment = Alignment.Center
            ) {
                Surface(color = DarkCard, shape = RoundedCornerShape(26.dp), modifier = Modifier.padding(28.dp)) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Interview Paused", style = MaterialTheme.typography.headlineMedium, color = SurfaceWhite)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            "Timer is paused. Resume whenever you're ready.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SurfaceWhite.copy(alpha = 0.72f)
                        )
                        Spacer(modifier = Modifier.height(18.dp))
                        LimePrimaryButton(
                            text = "Resume Interview",
                            onClick = viewModel::togglePause,
                            icon = Icons.Rounded.PlayArrow,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        if (state.isFinishing) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(DarkCharcoal.copy(alpha = 0.9f)),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = LimePrimary)
                    Spacer(modifier = Modifier.height(14.dp))
                    Text("Generating 6-dimension AI evaluation...", color = SurfaceWhite)
                }
            }
        }
    }

    if (showEndDialog) {
        AlertDialog(
            onDismissRequest = { showEndDialog = false },
            containerColor = DarkCard,
            titleContentColor = SurfaceWhite,
            textContentColor = SurfaceWhite.copy(alpha = 0.8f),
            title = { Text("End Interview Early?") },
            text = { Text("We will grade all answered questions and generate your full evaluation report.") },
            confirmButton = {
                TextButton(onClick = {
                    showEndDialog = false
                    viewModel.finishInterview(onCompleted)
                }) {
                    Text("Evaluate & Finish", color = LimePrimary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showEndDialog = false
                    onExitWithoutSaving()
                }) {
                    Text("Discard", color = SemanticError)
                }
            }
        )
    }
}

@Composable
private fun RoomControlButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    activeColor: Color,
    contentColorOnActive: Color = DarkCharcoal,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(if (active) activeColor else DarkSurface),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) contentColorOnActive else SurfaceWhite,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = SurfaceWhite.copy(alpha = 0.85f))
    }
}

private fun formatTimer(totalSec: Int): String {
    val m = totalSec / 60
    val s = totalSec % 60
    return "%02d:%02d".format(m, s)
}
