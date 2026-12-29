package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.core.content.ContextCompat
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ScreenLockPortrait
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.StayCurrentPortrait
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.MeasurementSystem
import com.example.data.model.Recipe
import com.example.ui.components.ActiveCookTimersBar
import com.example.ui.components.CookTimerFormatter
import com.example.ui.components.CookTimerManager
import com.example.ui.components.CookTtsController
import com.example.ui.components.CookVoiceCommand
import com.example.ui.components.CookVoiceCommandController
import com.example.ui.components.CookVoiceGuideBar
import com.example.ui.components.MeasurementUnitToggle
import com.example.ui.components.StarRatingSelector
import com.example.ui.components.StepTimerComponent
import com.example.ui.components.VoiceErrorReason
import com.example.ui.components.nextCookSpeechRate
import com.example.ui.components.rememberCookTtsController
import com.example.ui.components.rememberCookVoiceCommandController
import com.example.ui.components.triggerCookTimerAlert
import androidx.compose.material.icons.filled.SwapHoriz
import com.example.data.local.AppliedIngredientSwapEntity
import com.example.data.model.DietarySwapEngine
import com.example.data.model.IngredientSwapOption
import com.example.data.model.UserDietaryProfile
import com.example.ui.components.CookModeSwapsSheet
import com.example.ui.components.tvFocusable
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CookModeScreen(
    recipe: Recipe,
    currentStepIndex: Int,
    keepScreenOn: Boolean,
    servingMultiplier: Float,
    measurementSystem: MeasurementSystem = MeasurementSystem.defaultForLocale(),
    ttsAutoRead: Boolean = false,
    ttsSpeechRate: Float = 1.0f,
    voiceCommandsEnabled: Boolean = false,
    voiceContinuousMode: Boolean = true,
    checkedIngredientIndices: Set<Int> = emptySet(),
    pantryNormalizedKeys: Set<String> = emptySet(),
    onToggleIngredientChecked: (Int) -> Unit = {},
    onAddMissingToGrocery: () -> Unit = {},
    onMeasurementSystemChange: (MeasurementSystem) -> Unit = {},
    onTtsAutoReadChange: (Boolean) -> Unit = {},
    onTtsSpeechRateChange: (Float) -> Unit = {},
    onVoiceCommandsEnabledChange: (Boolean) -> Unit = {},
    onVoiceContinuousModeChange: (Boolean) -> Unit = {},
    onStepChange: (Int) -> Unit,
    onNextStep: () -> Unit,
    onPrevStep: () -> Unit,
    onToggleKeepScreenOn: () -> Unit,
    onExitCookMode: () -> Unit,
    onOpenChefAssistant: () -> Unit = {},
    onLogCook: ((rating: Int, notes: String) -> Unit)? = null,
    dietaryProfile: UserDietaryProfile = UserDietaryProfile(),
    appliedSwaps: List<AppliedIngredientSwapEntity> = emptyList(),
    onApplySwap: ((originalIngredientName: String, swap: IngredientSwapOption) -> Unit)? = null,
    onRevertSwap: ((originalIngredientName: String) -> Unit)? = null,
    ttsController: CookTtsController? = null,
    voiceCommandController: CookVoiceCommandController? = null,
    timerManager: CookTimerManager? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activity = context as? Activity

    // Manage screen keep-awake flag
    DisposableEffect(keepScreenOn) {
        if (keepScreenOn) {
            activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    val totalSteps = recipe.steps.size.coerceAtLeast(1)
    val isLastStep = currentStepIndex >= totalSteps - 1

    val activeTtsController = rememberCookTtsController(
        initialRate = ttsSpeechRate,
        customController = ttsController
    )
    val currentStep = recipe.steps.getOrNull(currentStepIndex)
    val defaultCookInstruction = stringResource(R.string.default_cook_instruction)
    val currentStepSpeechText = currentStep?.let { step ->
        stringResource(
            R.string.tts_step_speech_format,
            step.stepNumber,
            totalSteps,
            step.instruction.ifBlank { defaultCookInstruction }
        )
    }.orEmpty()

    LaunchedEffect(ttsSpeechRate) {
        activeTtsController.updateSpeechRate(ttsSpeechRate)
    }

    LaunchedEffect(recipe.id, currentStepIndex, ttsAutoRead) {
        if (ttsAutoRead && currentStepSpeechText.isNotBlank()) {
            activeTtsController.speak(currentStepSpeechText)
        } else {
            activeTtsController.stop()
        }
    }

    val toggleSpeakAction: () -> Unit = {
        if (activeTtsController.isSpeaking) {
            activeTtsController.stop()
        } else if (currentStepSpeechText.isNotBlank()) {
            activeTtsController.speak(currentStepSpeechText)
        }
    }

    var showIngredientsSheet by remember { mutableStateOf(false) }
    var showCompleteDialog by remember { mutableStateOf(false) }
    var voiceFeedbackMessage by remember { mutableStateOf<String?>(null) }
    var audioPermissionDenied by remember { mutableStateOf(false) }

    val timerScope = rememberCoroutineScope()
    val activeTimerManager = timerManager ?: remember(recipe.id) { CookTimerManager(timerScope) }
    val allTimers by activeTimerManager.timers.collectAsState()

    val handleVoiceCommand: (CookVoiceCommand) -> Unit = { command ->
        val stepNumber = currentStep?.stepNumber ?: (currentStepIndex + 1)
        val stepTimerKey = CookTimerFormatter.stepTimerKey(recipe.id, currentStepIndex)
        val detectedSeconds = currentStep?.timerSeconds?.takeIf { it > 0 }
        val defaultStepSeconds = detectedSeconds ?: 300
        val stepLabel = if (detectedSeconds != null) {
            context.getString(
                R.string.step_timer_title_format,
                stepNumber,
                (detectedSeconds / 60).coerceAtLeast(1)
            )
        } else {
            context.getString(R.string.custom_cooking_timer_title)
        }

        when (command) {
            CookVoiceCommand.NextStep -> {
                if (isLastStep) {
                    showCompleteDialog = true
                } else {
                    onNextStep()
                }
                voiceFeedbackMessage = context.getString(R.string.voice_cmd_feedback_next)
            }
            CookVoiceCommand.PreviousStep -> {
                if (currentStepIndex > 0) {
                    onPrevStep()
                }
                voiceFeedbackMessage = context.getString(R.string.voice_cmd_feedback_prev)
            }
            CookVoiceCommand.RepeatStep -> {
                if (currentStepSpeechText.isNotBlank()) {
                    activeTtsController.speak(currentStepSpeechText)
                }
                voiceFeedbackMessage = context.getString(R.string.voice_cmd_feedback_repeat)
            }
            is CookVoiceCommand.JumpToStep -> {
                val targetIndex = (command.stepNumber - 1).coerceIn(0, totalSteps - 1)
                onStepChange(targetIndex)
                voiceFeedbackMessage = context.getString(R.string.voice_cmd_feedback_jump_step, targetIndex + 1)
            }
            CookVoiceCommand.StartTimer -> {
                val existing = allTimers[stepTimerKey]
                if (existing == null || !existing.isRunning) {
                    activeTimerManager.toggleStartPause(
                        key = stepTimerKey,
                        recipeId = recipe.id,
                        stepIndex = currentStepIndex,
                        stepNumber = stepNumber,
                        label = stepLabel,
                        defaultSeconds = defaultStepSeconds
                    )
                }
                voiceFeedbackMessage = context.getString(R.string.voice_cmd_feedback_timer_started)
            }
            CookVoiceCommand.PauseTimer -> {
                val runningTimer = allTimers[stepTimerKey]?.takeIf { it.isRunning }
                    ?: allTimers.values.firstOrNull { it.recipeId == recipe.id && it.isRunning }
                if (runningTimer != null) {
                    activeTimerManager.toggleStartPause(
                        key = runningTimer.key,
                        recipeId = runningTimer.recipeId,
                        stepIndex = runningTimer.stepIndex,
                        stepNumber = runningTimer.stepNumber,
                        label = runningTimer.label,
                        defaultSeconds = runningTimer.totalSeconds
                    )
                }
                voiceFeedbackMessage = context.getString(R.string.voice_cmd_feedback_timer_paused)
            }
            CookVoiceCommand.ResetTimer -> {
                activeTimerManager.reset(
                    key = stepTimerKey,
                    recipeId = recipe.id,
                    stepIndex = currentStepIndex,
                    stepNumber = stepNumber,
                    label = stepLabel,
                    defaultSeconds = defaultStepSeconds
                )
                voiceFeedbackMessage = context.getString(R.string.voice_cmd_feedback_timer_reset)
            }
            is CookVoiceCommand.SetTimer -> {
                activeTimerManager.setDuration(
                    key = stepTimerKey,
                    recipeId = recipe.id,
                    stepIndex = currentStepIndex,
                    stepNumber = stepNumber,
                    label = stepLabel,
                    durationSeconds = command.durationSeconds,
                    autoStart = true
                )
                voiceFeedbackMessage = context.getString(
                    R.string.voice_cmd_feedback_timer_set,
                    CookTimerFormatter.formatDuration(command.durationSeconds)
                )
            }
            is CookVoiceCommand.AdjustTimer -> {
                activeTimerManager.adjustSeconds(
                    key = stepTimerKey,
                    recipeId = recipe.id,
                    stepIndex = currentStepIndex,
                    stepNumber = stepNumber,
                    label = stepLabel,
                    defaultSeconds = defaultStepSeconds,
                    deltaSeconds = command.deltaSeconds
                )
                val sign = if (command.deltaSeconds >= 0) "+" else "-"
                val formattedDelta = "$sign${CookTimerFormatter.formatDuration(abs(command.deltaSeconds))}"
                voiceFeedbackMessage = context.getString(
                    R.string.voice_cmd_feedback_timer_adjusted,
                    formattedDelta
                )
            }
            CookVoiceCommand.ShowIngredients -> {
                showIngredientsSheet = true
                voiceFeedbackMessage = context.getString(R.string.voice_cmd_feedback_ingredients_open)
            }
            CookVoiceCommand.HideIngredients -> {
                showIngredientsSheet = false
                voiceFeedbackMessage = context.getString(R.string.voice_cmd_feedback_ingredients_closed)
            }
            CookVoiceCommand.OpenChefAssistant -> {
                onOpenChefAssistant()
                voiceFeedbackMessage = context.getString(R.string.voice_cmd_feedback_chef_open)
            }
            CookVoiceCommand.CompleteDish -> {
                showCompleteDialog = true
            }
            CookVoiceCommand.StopListening -> {
                onVoiceCommandsEnabledChange(false)
                voiceFeedbackMessage = context.getString(R.string.voice_cmd_feedback_stopped)
            }
        }
    }

    val activeVoiceController = rememberCookVoiceCommandController(
        continuousMode = voiceContinuousMode,
        onCommandRecognized = handleVoiceCommand,
        customController = voiceCommandController
    )

    val hasAudioPermission: () -> Boolean = {
        voiceCommandController != null ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            audioPermissionDenied = false
            onVoiceCommandsEnabledChange(true)
            activeVoiceController.startListening()
        } else {
            audioPermissionDenied = true
            onVoiceCommandsEnabledChange(false)
        }
    }

    val toggleVoiceCommandsAction: () -> Unit = {
        if (voiceCommandsEnabled || activeVoiceController.isListening) {
            activeVoiceController.stopListening()
            onVoiceCommandsEnabledChange(false)
            voiceFeedbackMessage = context.getString(R.string.voice_cmd_feedback_stopped)
        } else if (!activeVoiceController.isAvailable) {
            voiceFeedbackMessage = context.getString(R.string.voice_cmd_status_unavailable)
        } else if (hasAudioPermission()) {
            audioPermissionDenied = false
            voiceFeedbackMessage = null
            onVoiceCommandsEnabledChange(true)
            activeVoiceController.startListening()
        } else {
            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    LaunchedEffect(voiceCommandsEnabled, activeVoiceController.isAvailable) {
        if (voiceCommandsEnabled) {
            if (!activeVoiceController.isAvailable) {
                onVoiceCommandsEnabledChange(false)
            } else if (hasAudioPermission()) {
                audioPermissionDenied = false
                activeVoiceController.startListening()
            } else {
                audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        } else {
            activeVoiceController.stopListening()
        }
    }

    // Avoid recognizer picking up the app's own TTS speech
    LaunchedEffect(activeTtsController.isSpeaking) {
        activeVoiceController.setPausedForTts(activeTtsController.isSpeaking)
    }

    DisposableEffect(activeTimerManager, timerManager) {
        onDispose {
            if (timerManager == null) {
                activeTimerManager.stopAll()
            }
        }
    }

    LaunchedEffect(activeTimerManager, recipe.id, ttsAutoRead) {
        activeTimerManager.finishedEvents.collect { finishedEntry ->
            if (finishedEntry.recipeId == recipe.id) {
                triggerCookTimerAlert(context)
                if (ttsAutoRead && activeTtsController.isAvailable) {
                    val speech = context.getString(R.string.tts_timer_complete_speech, finishedEntry.stepNumber)
                    activeTtsController.speak(speech)
                }
            }
        }
    }

    LaunchedEffect(showCompleteDialog) {
        if (showCompleteDialog) {
            activeTtsController.stop()
            activeVoiceController.stopListening()
        }
    }

    val rawProgress = ((currentStepIndex + 1).toFloat() / totalSteps.toFloat()).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = tween(320),
        label = "cookProgress"
    )

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .onKeyEvent { keyEvent ->
                if (keyEvent.type == KeyEventType.KeyUp) {
                    when (keyEvent.key) {
                        Key.DirectionLeft -> {
                            if (currentStepIndex > 0) {
                                onPrevStep()
                                true
                            } else false
                        }
                        Key.DirectionRight -> {
                            if (isLastStep) {
                                showCompleteDialog = true
                            } else {
                                onNextStep()
                            }
                            true
                        }
                        else -> false
                    }
                } else false
            },
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = recipe.name,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.cook_mode_step_format, currentStepIndex + 1, totalSteps),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onExitCookMode,
                        modifier = Modifier.tvFocusable("btn_exit_cook_mode", shape = CircleShape, onClick = onExitCookMode)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.exit_cook_mode_desc)
                        )
                    }
                },
                actions = {
                    // Quick Read Aloud / Stop Button
                    if (activeTtsController.isAvailable) {
                        IconButton(
                            onClick = toggleSpeakAction,
                            modifier = Modifier.tvFocusable(
                                tag = "btn_cook_tts_quick",
                                shape = CircleShape,
                                onClick = toggleSpeakAction
                            )
                        ) {
                            Icon(
                                imageVector = if (activeTtsController.isSpeaking) {
                                    Icons.Default.StopCircle
                                } else {
                                    Icons.AutoMirrored.Filled.VolumeUp
                                },
                                contentDescription = if (activeTtsController.isSpeaking) {
                                    stringResource(R.string.tts_stop_speaking_desc)
                                } else {
                                    stringResource(R.string.tts_speak_step_desc)
                                },
                                tint = if (activeTtsController.isSpeaking) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.primary
                                }
                            )
                        }
                    }

                    // Chef Assistant (Swaps, Doneness Temps & Step Help)
                    IconButton(
                        onClick = onOpenChefAssistant,
                        modifier = Modifier.tvFocusable("btn_cook_chef_ai", shape = CircleShape, onClick = onOpenChefAssistant)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = stringResource(R.string.chef_ai_open_desc),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }

                    // Quick Ingredients Sheet Toggle
                    val toggleIngredientsAction = { showIngredientsSheet = true }
                    IconButton(
                        onClick = toggleIngredientsAction,
                        modifier = Modifier.tvFocusable("btn_cook_ingredients", shape = CircleShape, onClick = toggleIngredientsAction)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.FormatListBulleted,
                            contentDescription = stringResource(R.string.view_ingredients_desc),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }

                    // Keep Screen Awake Toggle
                    IconButton(
                        onClick = onToggleKeepScreenOn,
                        modifier = Modifier.tvFocusable("btn_toggle_wake_lock", shape = CircleShape, onClick = onToggleKeepScreenOn)
                    ) {
                        Icon(
                            imageVector = if (keepScreenOn) Icons.Default.StayCurrentPortrait else Icons.Default.ScreenLockPortrait,
                            contentDescription = if (keepScreenOn) {
                                stringResource(R.string.screen_stays_on_desc)
                            } else {
                                stringResource(R.string.screen_sleep_desc)
                            },
                            tint = if (keepScreenOn) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                tonalElevation = 4.dp,
                shadowElevation = 8.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                    )
                    .navigationBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Previous Step Button
                    OutlinedButton(
                        onClick = onPrevStep,
                        enabled = currentStepIndex > 0,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(52.dp)
                            .tvFocusable("btn_cook_prev_step", shape = RoundedCornerShape(14.dp), onClick = onPrevStep)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.btn_previous),
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    // Next / Finish Button
                    val nextAction = {
                        if (isLastStep) {
                            showCompleteDialog = true
                        } else {
                            onNextStep()
                        }
                    }
                    Button(
                        onClick = nextAction,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(52.dp)
                            .tvFocusable("btn_cook_next_step", shape = RoundedCornerShape(14.dp), onClick = nextAction)
                    ) {
                        Text(
                            text = if (isLastStep) {
                                stringResource(R.string.btn_complete_dish)
                            } else {
                                stringResource(R.string.btn_next_step)
                            },
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = if (isLastStep) Icons.Default.Celebration else Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Smooth Animated Progress Bar
            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )

            // Interactive Step Indicator Pills (tap to jump to any step)
            if (totalSteps > 1) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(totalSteps) { index ->
                        val isActive = index == currentStepIndex
                        val isPast = index < currentStepIndex
                        val pillWidth by animateDpAsState(
                            targetValue = if (isActive) 28.dp else 10.dp,
                            animationSpec = tween(220),
                            label = "stepPillWidth"
                        )
                        val pillColor by animateColorAsState(
                            targetValue = when {
                                isActive -> MaterialTheme.colorScheme.primary
                                isPast -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                            },
                            animationSpec = tween(220),
                            label = "stepPillColor"
                        )
                        Box(
                            modifier = Modifier
                                .height(36.dp)
                                .clickable { onStepChange(index) }
                                .testTag("step_dot_$index"),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(pillWidth)
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(pillColor)
                            )
                        }
                    }
                }
            }

            // Hands-Free Voice Guide Controls (Read Aloud / Voice Commands / Auto-Read / Speed)
            val resolvedVoiceError = when {
                audioPermissionDenied -> VoiceErrorReason.PERMISSION_DENIED
                else -> activeVoiceController.lastError
            }
            val resolvedVoiceStatus = when {
                !voiceFeedbackMessage.isNullOrBlank() -> voiceFeedbackMessage
                activeVoiceController.lastError == VoiceErrorReason.NO_MATCH &&
                    !activeVoiceController.lastHeardTranscript.isNullOrBlank() -> {
                    stringResource(
                        R.string.voice_cmd_status_unrecognized,
                        activeVoiceController.lastHeardTranscript.orEmpty()
                    )
                }
                activeVoiceController.isListening &&
                    !activeVoiceController.lastHeardTranscript.isNullOrBlank() -> {
                    stringResource(
                        R.string.voice_cmd_status_heard,
                        activeVoiceController.lastHeardTranscript.orEmpty()
                    )
                }
                else -> null
            }

            CookVoiceGuideBar(
                isAvailable = activeTtsController.isAvailable,
                isSpeaking = activeTtsController.isSpeaking,
                autoReadEnabled = ttsAutoRead,
                speechRate = ttsSpeechRate,
                onToggleSpeak = toggleSpeakAction,
                onToggleAutoRead = {
                    onTtsAutoReadChange(!ttsAutoRead)
                },
                onCycleSpeed = {
                    val nextRate = nextCookSpeechRate(ttsSpeechRate)
                    onTtsSpeechRateChange(nextRate)
                    activeTtsController.updateSpeechRate(nextRate)
                    if (activeTtsController.isSpeaking && currentStepSpeechText.isNotBlank()) {
                        activeTtsController.speak(currentStepSpeechText)
                    }
                },
                voiceCommandsAvailable = activeVoiceController.isAvailable,
                voiceCommandsEnabled = voiceCommandsEnabled,
                isVoiceListening = activeVoiceController.isListening,
                voiceContinuousMode = voiceContinuousMode,
                voiceStatusText = resolvedVoiceStatus,
                voiceErrorReason = resolvedVoiceError,
                onToggleVoiceCommands = toggleVoiceCommandsAction,
                onToggleVoiceContinuousMode = onVoiceContinuousModeChange,
                modifier = Modifier.padding(
                    horizontal = 20.dp,
                    vertical = if (totalSteps > 1) 2.dp else 10.dp
                )
            )

            // Multi-step Active & Completed Kitchen Timers Dock
            ActiveCookTimersBar(
                timers = allTimers.values.filter { it.recipeId == recipe.id },
                currentStepIndex = currentStepIndex,
                onJumpToStep = onStepChange,
                onDismissFinished = { key -> activeTimerManager.dismiss(key) }
            )

            // Dietary Swaps Pill (shown when active recipe has allergen flags or applied swaps)
            var showSwapsSheet by remember { mutableStateOf(false) }
            val swapsByKey = remember(appliedSwaps) {
                appliedSwaps.associate { it.ingredientKey to it.replacementName }
            }
            val cookDietaryAnalysis = remember(recipe, dietaryProfile, swapsByKey) {
                DietarySwapEngine.analyzeRecipe(recipe, dietaryProfile, swapsByKey)
            }
            val swapBadgeCount = cookDietaryAnalysis.conflictCount + appliedSwaps.size
            if (swapBadgeCount > 0 && (onApplySwap != null || onRevertSwap != null)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.Start
                ) {
                    OutlinedButton(
                        onClick = { showSwapsSheet = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .tvFocusable(
                                tag = "btn_cook_dietary_swaps",
                                shape = RoundedCornerShape(14.dp),
                                onClick = { showSwapsSheet = true }
                            )
                    ) {
                        Icon(
                            imageVector = Icons.Default.SwapHoriz,
                            contentDescription = stringResource(R.string.cook_dietary_swaps_pill_desc),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.cook_dietary_swaps_pill, swapBadgeCount),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            if (showSwapsSheet) {
                CookModeSwapsSheet(
                    analysis = cookDietaryAnalysis,
                    appliedSwaps = appliedSwaps,
                    onApplySwap = { orig, opt -> onApplySwap?.invoke(orig, opt) },
                    onRevertSwap = { orig -> onRevertSwap?.invoke(orig) },
                    onDismiss = { showSwapsSheet = false }
                )
            }

            // Step Content Area with horizontal swipe gestures and animated slide transitions
            var dragAccumulator by remember(currentStepIndex) { mutableFloatStateOf(0f) }

            AnimatedContent(
                targetState = currentStepIndex,
                transitionSpec = {
                    if (targetState > initialState) {
                        (slideInHorizontally(tween(280)) { it / 2 } + fadeIn(tween(240)))
                            .togetherWith(slideOutHorizontally(tween(240)) { -it / 2 } + fadeOut(tween(180)))
                    } else {
                        (slideInHorizontally(tween(280)) { -it / 2 } + fadeIn(tween(240)))
                            .togetherWith(slideOutHorizontally(tween(240)) { it / 2 } + fadeOut(tween(180)))
                    }
                },
                label = "cookStepTransition",
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .pointerInput(currentStepIndex, totalSteps) {
                        detectHorizontalDragGestures(
                            onDragEnd = {
                                if (dragAccumulator < -90f) {
                                    if (isLastStep) showCompleteDialog = true else onNextStep()
                                } else if (dragAccumulator > 90f && currentStepIndex > 0) {
                                    onPrevStep()
                                }
                                dragAccumulator = 0f
                            },
                            onDragCancel = { dragAccumulator = 0f },
                            onHorizontalDrag = { _, dragAmount ->
                                dragAccumulator += dragAmount
                            }
                        )
                    }
            ) { stepIdx ->
                val step = recipe.steps.getOrNull(stepIdx)
                if (step != null) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 24.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Step Badge (10-ft TV & Countertop readable)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = CircleShape,
                                border = BorderStroke(
                                    1.5.dp,
                                    com.example.ui.theme.PolishGoldAccent.copy(alpha = 0.55f)
                                ),
                                modifier = Modifier.size(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "${step.stepNumber}",
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }

                            Text(
                                text = stringResource(R.string.step_number_of_total, step.stepNumber, totalSteps),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 1.sp
                                ),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        // Large Instruction Text (High contrast, designed for 10-foot viewing on TV or countertop)
                        Text(
                            text = step.instruction.ifBlank { defaultCookInstruction },
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontSize = 22.sp,
                                lineHeight = 34.sp,
                                fontWeight = FontWeight.Normal
                            ),
                            color = MaterialTheme.colorScheme.onBackground
                        )

                        // Built-in Step Timer (persisted across steps via CookTimerManager)
                        val stepTimerKey = CookTimerFormatter.stepTimerKey(recipe.id, stepIdx)
                        val defaultDuration = if (step.timerSeconds != null && step.timerSeconds > 0) {
                            step.timerSeconds
                        } else {
                            300
                        }
                        val stepTimerTitle = if (step.timerSeconds != null && step.timerSeconds > 0) {
                            stringResource(
                                R.string.step_timer_title_format,
                                step.stepNumber,
                                (step.timerSeconds / 60).coerceAtLeast(1)
                            )
                        } else {
                            stringResource(R.string.custom_cooking_timer_title)
                        }
                        val timerEntry = allTimers[stepTimerKey] ?: activeTimerManager.ensureTimer(
                            key = stepTimerKey,
                            recipeId = recipe.id,
                            stepIndex = stepIdx,
                            stepNumber = step.stepNumber,
                            label = stepTimerTitle,
                            defaultSeconds = defaultDuration
                        )
                        StepTimerComponent(
                            timerEntry = timerEntry,
                            onSetDuration = { durationSec, autoStart ->
                                activeTimerManager.setDuration(
                                    key = stepTimerKey,
                                    recipeId = recipe.id,
                                    stepIndex = stepIdx,
                                    stepNumber = step.stepNumber,
                                    label = stepTimerTitle,
                                    durationSeconds = durationSec,
                                    autoStart = autoStart
                                )
                            },
                            onAdjustSeconds = { delta ->
                                activeTimerManager.adjustSeconds(
                                    key = stepTimerKey,
                                    recipeId = recipe.id,
                                    stepIndex = stepIdx,
                                    stepNumber = step.stepNumber,
                                    label = stepTimerTitle,
                                    defaultSeconds = defaultDuration,
                                    deltaSeconds = delta
                                )
                            },
                            onToggleStartPause = {
                                activeTimerManager.toggleStartPause(
                                    key = stepTimerKey,
                                    recipeId = recipe.id,
                                    stepIndex = stepIdx,
                                    stepNumber = step.stepNumber,
                                    label = stepTimerTitle,
                                    defaultSeconds = defaultDuration
                                )
                            },
                            onReset = {
                                activeTimerManager.reset(
                                    key = stepTimerKey,
                                    recipeId = recipe.id,
                                    stepIndex = stepIdx,
                                    stepNumber = step.stepNumber,
                                    label = stepTimerTitle,
                                    defaultSeconds = defaultDuration
                                )
                            },
                            onDismissFinished = {
                                activeTimerManager.dismiss(stepTimerKey)
                            }
                        )
                    }
                }
            }
        }
    }

    // Celebratory Completion Dialog with optional Star Rating & Cooking Log
    if (showCompleteDialog) {
        var completionRating by remember(recipe.id, showCompleteDialog) { mutableIntStateOf(5) }
        var completionNotes by remember(recipe.id, showCompleteDialog) { mutableStateOf("") }

        val exitWithoutLogging = {
            showCompleteDialog = false
            activeTimerManager.clearForRecipe(recipe.id)
            onExitCookMode()
        }

        AlertDialog(
            onDismissRequest = { showCompleteDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            icon = {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = CircleShape,
                    modifier = Modifier.size(56.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Celebration,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
            },
            title = {
                Text(
                    text = stringResource(R.string.cook_complete_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.cook_complete_message, recipe.name),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    if (onLogCook != null) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.cook_complete_rate_prompt),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        StarRatingSelector(
                            rating = completionRating,
                            onRatingChange = { completionRating = it },
                            tagPrefix = "cook_complete_star"
                        )
                        OutlinedTextField(
                            value = completionNotes,
                            onValueChange = { completionNotes = it },
                            placeholder = { Text(stringResource(R.string.log_cook_notes_hint)) },
                            minLines = 2,
                            maxLines = 3,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("input_cook_complete_notes")
                        )
                    }
                }
            },
            confirmButton = {
                if (onLogCook != null) {
                    val logAndFinishAction = {
                        showCompleteDialog = false
                        onLogCook(completionRating, completionNotes.trim())
                        activeTimerManager.clearForRecipe(recipe.id)
                        onExitCookMode()
                    }
                    Button(
                        onClick = logAndFinishAction,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .tvFocusable(
                                tag = "btn_cook_complete_log_and_finish",
                                shape = RoundedCornerShape(12.dp),
                                onClick = logAndFinishAction
                            )
                    ) {
                        Text(
                            text = stringResource(R.string.cook_complete_log_and_finish),
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    Button(
                        onClick = exitWithoutLogging,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .tvFocusable("btn_cook_complete_done", shape = RoundedCornerShape(12.dp), onClick = exitWithoutLogging)
                    ) {
                        Text(
                            text = stringResource(R.string.btn_done),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            },
            dismissButton = if (onLogCook != null) {
                {
                    TextButton(
                        onClick = exitWithoutLogging,
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .tvFocusable("btn_cook_complete_done", shape = RoundedCornerShape(12.dp), onClick = exitWithoutLogging)
                    ) {
                        Text(text = stringResource(R.string.btn_done))
                    }
                }
            } else null
        )
    }

    // Ingredients Quick Reference Sheet
    if (showIngredientsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showIngredientsSheet = false },
            sheetState = rememberModalBottomSheetState(),
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.recipe_ingredients_title),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.cook_ingredients_checked_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MeasurementUnitToggle(
                        selectedSystem = measurementSystem,
                        onSystemChange = onMeasurementSystemChange
                    )

                    val missingCount = remember(recipe.ingredients, checkedIngredientIndices, pantryNormalizedKeys) {
                        recipe.ingredients.indices.count { idx ->
                            idx !in checkedIngredientIndices &&
                                com.example.data.model.GroceryLogic.normalizeIngredientKey(recipe.ingredients[idx].name) !in pantryNormalizedKeys
                        }
                    }
                    if (missingCount > 0) {
                        OutlinedButton(
                            onClick = {
                                onAddMissingToGrocery()
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.tvFocusable(
                                tag = "btn_cook_sheet_add_grocery",
                                shape = RoundedCornerShape(14.dp),
                                onClick = onAddMissingToGrocery
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.ShoppingCart,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.btn_cook_add_missing_grocery, missingCount),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                recipe.ingredients.forEachIndexed { idx, item ->
                    val isChecked = idx in checkedIngredientIndices
                    val isInPantry = remember(item.name, pantryNormalizedKeys) {
                        com.example.data.model.GroceryLogic.normalizeIngredientKey(item.name) in pantryNormalizedKeys
                    }
                    val toggleItem = { onToggleIngredientChecked(idx) }
                    Surface(
                        color = if (isChecked) {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            1.dp,
                            if (isChecked) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                            } else {
                                MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = toggleItem)
                            .tvFocusable("cook_sheet_ingredient_$idx", shape = RoundedCornerShape(14.dp), onClick = toggleItem)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 6.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = isChecked,
                                onCheckedChange = { toggleItem() },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = MaterialTheme.colorScheme.primary,
                                    checkmarkColor = MaterialTheme.colorScheme.onPrimary
                                )
                            )
                            val origKey = remember(item.name) {
                                com.example.data.model.GroceryLogic.normalizeIngredientKey(item.name)
                            }
                            val swappedItem = remember(appliedSwaps, origKey) {
                                appliedSwaps.firstOrNull { it.ingredientKey == origKey }
                            }
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 6.dp)
                            ) {
                                Text(
                                    text = swappedItem?.replacementName ?: item.name,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = FontWeight.Medium,
                                        textDecoration = if (isChecked) TextDecoration.LineThrough else TextDecoration.None
                                    ),
                                    color = if (isChecked) {
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                                if (isInPantry && !isChecked) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.tertiaryContainer,
                                        shape = RoundedCornerShape(6.dp),
                                        modifier = Modifier.padding(top = 2.dp)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.badge_in_pantry),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                            val scaled = remember(item.measure, servingMultiplier, measurementSystem) {
                                item.formatMeasure(servingMultiplier, measurementSystem)
                            }
                            if (scaled.isNotBlank()) {
                                Surface(
                                    color = if (isChecked) {
                                        MaterialTheme.colorScheme.surface
                                    } else {
                                        MaterialTheme.colorScheme.primaryContainer
                                    },
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    AnimatedContent(
                                        targetState = scaled,
                                        transitionSpec = {
                                            fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                                        },
                                        label = "cookIngredientMeasureAnim"
                                    ) { measureText ->
                                        Text(
                                            text = measureText,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isChecked) {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            } else {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            },
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = { showIngredientsSheet = false },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.btn_back_to_cooking),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
