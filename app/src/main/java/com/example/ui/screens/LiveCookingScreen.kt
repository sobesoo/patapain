package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.domain.BakingEngine
import com.example.domain.BakingStep
import com.example.domain.CalculatedRecipe
import com.example.ui.LiveCookingState
import com.example.ui.PainLabTab
import com.example.ui.PainLabViewModel
import com.example.ui.components.AnimatedGestureGuide
import com.example.ui.theme.CrustGold
import com.example.ui.theme.FermentMint
import com.example.ui.theme.HeatCoral
import com.example.ui.theme.HeatCoralContainer
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.voice.HandsFreeVoiceController
import com.example.voice.VoiceCommand

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiveCookingScreen(
    liveState: LiveCookingState,
    configuredRecipe: CalculatedRecipe,
    viewModel: PainLabViewModel,
    onRequestLogBake: (CalculatedRecipe) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val voiceController = remember(context) { HandsFreeVoiceController(context) }
    DisposableEffect(voiceController) {
        onDispose { voiceController.release() }
    }

    var showPanicSheet by remember { mutableStateOf(false) }
    var isListeningVoice by remember { mutableStateOf(false) }
    var voiceFeedback by remember { mutableStateOf<String?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { /* Timer still runs in-app even if denied */ }
    )

    fun announceStepIfEnabled(step: BakingStep) {
        if (liveState.handsFreeVoiceEnabled) {
            voiceController.speak("${step.title}. ${step.description}. Conseil : ${step.tip}")
        }
    }

    val startListeningAction: () -> Unit = {
        isListeningVoice = true
        voiceFeedback = "Écoute en cours… dites « suivant », « temps » ou « répète »"
        voiceController.startListening(
            onCommand = { cmd ->
                when (cmd) {
                    VoiceCommand.NEXT_STEP -> {
                        val next = viewModel.nextStep()
                        if (next != null) announceStepIfEnabled(next)
                        voiceFeedback = "Commande : étape suivante"
                    }
                    VoiceCommand.TIME_LEFT -> {
                        val min = (liveState.remainingSeconds / 60).toInt()
                        val sec = (liveState.remainingSeconds % 60).toInt()
                        val msg = "Il reste $min minutes et $sec secondes."
                        voiceController.speak(msg)
                        voiceFeedback = msg
                    }
                    VoiceCommand.REPEAT -> {
                        val step = liveState.activeRecipe?.steps?.getOrNull(liveState.currentStepIndex)
                        if (step != null) voiceController.speak("${step.title}. ${step.description}")
                        voiceFeedback = "Lecture de l'étape"
                    }
                    VoiceCommand.PAUSE -> {
                        if (liveState.isRunning) viewModel.pauseTimer()
                        voiceFeedback = "Minuteur en pause"
                    }
                    VoiceCommand.RESUME -> {
                        if (!liveState.isRunning) viewModel.toggleTimer { finished ->
                            announceStepIfEnabled(finished)
                        }
                        voiceFeedback = "Minuteur relancé"
                    }
                }
            },
            onError = { err -> voiceFeedback = err },
            onListeningEnded = { isListeningVoice = false }
        )
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted ->
            if (granted) startListeningAction()
            else voiceFeedback = "Permission micro refusée — utilisez les boutons tactiles."
        }
    )

    val recipe = liveState.activeRecipe
    if (recipe == null) {
        // Clean pre-launch state
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier.widthIn(max = 520.dp),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Timer,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(52.dp)
                    )
                    Text(
                        text = "Mode Cuisine en direct",
                        style = MaterialTheme.typography.headlineSmall,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Aucune fournée active pour le moment. Lancez votre recette configurée (« ${configuredRecipe.recipeName} ») pour activer le chronomètre multi-étapes, les alertes et le guidage vocal.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Button(
                        onClick = { viewModel.launchLiveCooking() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("start_live_from_empty_button")
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Démarrer cette fournée")
                    }
                    OutlinedButton(
                        onClick = { viewModel.selectTab(PainLabTab.CONFIGURATOR) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Ajuster dans le Configurateur")
                    }
                }
            }
        }
        return
    }

    val currentStep = recipe.steps.getOrNull(liveState.currentStepIndex) ?: recipe.steps.first()
    val totalStepSeconds = (currentStep.durationMinutes * 60L).coerceAtLeast(1L)
    val progress = (liveState.remainingSeconds.toFloat() / totalStepSeconds.toFloat()).coerceIn(0f, 1f)

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header + Panic button + Hands-free toggle
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = recipe.recipeName,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Étape ${liveState.currentStepIndex + 1} sur ${recipe.steps.size}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    FilledTonalButton(
                        onClick = { showPanicSheet = true },
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = HeatCoralContainer,
                            contentColor = HeatCoral
                        ),
                        modifier = Modifier.testTag("panic_button")
                    ) {
                        Icon(Icons.Filled.Warning, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("J'ai un imprévu")
                    }
                }
            }

            if (liveState.panicStatusMessage != null) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(
                            text = liveState.panicStatusMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            // Giant Timer Card
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = currentStep.title,
                            style = MaterialTheme.typography.headlineSmall,
                            textAlign = TextAlign.Center
                        )
                        if (currentStep.targetTempC != null) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "Température cible : ${currentStep.targetTempC}°C",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        // Circular Progress Ring + Countdown
                        Box(
                            modifier = Modifier.size(196.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                            val ringColor = if (liveState.isRunning) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.tertiary
                            }
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val strokeWidth = 12.dp.toPx()
                                drawArc(
                                    color = trackColor,
                                    startAngle = -90f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                                )
                                drawArc(
                                    color = ringColor,
                                    startAngle = -90f,
                                    sweepAngle = 360f * progress,
                                    useCenter = false,
                                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = formatDurationSeconds(liveState.remainingSeconds),
                                    style = MaterialTheme.typography.displaySmall.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (liveState.isRunning) "En cours • Alarme active" else "Prêt",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (liveState.isRunning) FermentMint else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = currentStep.description,
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = currentStep.tip,
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center,
                            color = CrustGold
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        // Primary Timer + Step Controls
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        val granted = ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.POST_NOTIFICATIONS
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (!granted) {
                                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        }
                                    }
                                    viewModel.toggleTimer { finishedStep ->
                                        voiceController.speak("Étape terminée : ${finishedStep.title}. ${finishedStep.tip}")
                                    }
                                },
                                modifier = Modifier
                                    .weight(1.2f)
                                    .height(50.dp)
                                    .testTag("toggle_timer_button")
                            ) {
                                Icon(
                                    imageVector = if (liveState.isRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = null
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (liveState.isRunning) "Pause" else "Démarrer")
                            }

                            OutlinedButton(
                                onClick = {
                                    val next = viewModel.nextStep()
                                    if (next != null) announceStepIfEnabled(next)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("next_step_button")
                            ) {
                                Icon(Icons.Filled.SkipNext, contentDescription = null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Suivante")
                            }
                        }
                    }
                }
            }

            // Animated Gesture Guide
            item {
                AnimatedGestureGuide(gestureType = currentStep.gestureType)
            }

            // Voice & Hands-Free Bar
            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text("Synthèse vocale auto", style = MaterialTheme.typography.titleSmall)
                            }
                            Switch(
                                checked = liveState.handsFreeVoiceEnabled,
                                onCheckedChange = { viewModel.toggleHandsFreeVoice() }
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(
                                onClick = {
                                    voiceController.speak("${currentStep.title}. ${currentStep.description}. ${currentStep.tip}")
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Lire l'étape")
                            }
                            FilledTonalButton(
                                onClick = {
                                    val micGranted = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (micGranted) {
                                        startListeningAction()
                                    } else {
                                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (isListeningVoice) "Écoute…" else "Mains libres")
                            }
                        }
                        if (voiceFeedback != null) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = voiceFeedback!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }
                    }
                }
            }

            // Full Timeline
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Feuille de route complète", style = MaterialTheme.typography.titleMedium)
                    FilledTonalButton(
                        onClick = { onRequestLogBake(recipe) },
                        modifier = Modifier.testTag("finish_and_log_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Journaliser")
                    }
                }
            }

            itemsIndexed(recipe.steps, key = { idx, step -> "${step.id}_$idx" }) { index, step ->
                val isCurrent = index == liveState.currentStepIndex
                val isDone = step.id in liveState.completedStepIds
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = when {
                        isCurrent -> MaterialTheme.colorScheme.primaryContainer
                        isDone -> MaterialTheme.colorScheme.surfaceContainerLow
                        else -> MaterialTheme.colorScheme.surfaceContainer
                    },
                    border = BorderStroke(
                        width = if (isCurrent) 1.5.dp else 1.dp,
                        color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.jumpToStep(index) }
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (isDone) {
                            Icon(
                                Icons.Filled.CheckCircle,
                                contentDescription = "Terminée",
                                tint = FermentMint,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            Surface(
                                color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "${index + 1}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isCurrent) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = step.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (isCurrent) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${BakingEngine.formatTimeOnly(step.scheduledStartMillis)} • ${step.durationMinutes} min",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isCurrent) {
                                    MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                        if (step.isAlertCritical) {
                            Icon(
                                Icons.Filled.Timer,
                                contentDescription = "Alerte clé",
                                tint = CrustGold,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    // Mode "J'ai un imprévu" (Bouton Panique)
    if (showPanicSheet) {
        ModalBottomSheet(
            onDismissRequest = { showPanicSheet = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Mode « J'ai un imprévu »", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Choisissez votre situation : PATAPAIN adapte immédiatement votre planning.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "« Ma pâte n'a pas assez gonflé »",
                            style = MaterialTheme.typography.titleSmall,
                            color = CrustGold
                        )
                        Text(
                            "Prolonge la levée actuelle et recalcule l'alerte avant le préchauffage.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(20, 35, 50).forEach { mins ->
                                FilledTonalButton(
                                    onClick = {
                                        viewModel.applyPanicExtendProof(mins)
                                        showPanicSheet = false
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("+$mins min")
                                }
                            }
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            viewModel.applyPanicEmergencyFridge()
                            showPanicSheet = false
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            Icons.Filled.AcUnit,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.size(28.dp)
                        )
                        Column {
                            Text(
                                "« Je dois partir et je ne peux pas cuire maintenant »",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Text(
                                "Insère un blocage d'urgence au réfrigérateur (4°C jusqu'à 14h) pour sauver votre pâte.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.88f)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

private fun formatDurationSeconds(totalSec: Long): String {
    val s = totalSec.coerceAtLeast(0L)
    val h = s / 3600L
    val m = (s % 3600L) / 60L
    val rem = s % 60L
    return if (h > 0L) "%02d:%02d:%02d".format(h, m, rem) else "%02d:%02d".format(m, rem)
}
