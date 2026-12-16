package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.PainLabRepository
import com.example.data.json.BakeLogRecord
import com.example.data.json.JsonDatabaseStore
import com.example.data.json.SavedRecipeRecord
import com.example.data.local.BreadConfigSerializer
import com.example.domain.AddInIngredient
import com.example.domain.BakingEngine
import com.example.domain.BakingEquipment
import com.example.domain.BakingStep
import com.example.domain.BakingSurface
import com.example.domain.BreadConfig
import com.example.domain.BreadPreset
import com.example.domain.BreadShape
import com.example.domain.CalculatedRecipe
import com.example.domain.DutchOvenStart
import com.example.domain.FermentationAgent
import com.example.domain.FermentationEnvironment
import com.example.domain.FlourBlendItem
import com.example.domain.FlourCatalogDefaults
import com.example.domain.FlourSpec
import com.example.domain.GestureType
import com.example.domain.LeaveningCount
import com.example.domain.OvenHeatMode
import com.example.domain.WaterTempPreference
import com.example.notifications.BakingAlarmScheduler
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class PainLabTab {
    CONFIGURATOR,
    LIVE_PLANNING,
    JOURNAL,
    ENCYCLOPEDIA
}

data class LiveCookingState(
    val activeRecipe: CalculatedRecipe? = null,
    val sourceConfig: BreadConfig? = null,
    val currentStepIndex: Int = 0,
    val remainingSeconds: Long = 0L,
    val isRunning: Boolean = false,
    val completedStepIds: Set<Int> = emptySet(),
    val handsFreeVoiceEnabled: Boolean = true,
    val panicStatusMessage: String? = null
)

class PainLabViewModel(application: Application) : AndroidViewModel(application) {

    private val jsonStore = JsonDatabaseStore.getInstance(application)
    private val repository = PainLabRepository(jsonStore)

    private val _selectedTab = MutableStateFlow(PainLabTab.CONFIGURATOR)
    val selectedTab: StateFlow<PainLabTab> = _selectedTab.asStateFlow()

    private val _config = MutableStateFlow(BreadConfig())
    val config: StateFlow<BreadConfig> = _config.asStateFlow()

    val calculatedRecipe: StateFlow<CalculatedRecipe> = _config
        .map { cfg -> BakingEngine.calculateRecipe(cfg) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = BakingEngine.calculateRecipe(BreadConfig())
        )

    val flours: StateFlow<List<FlourSpec>> = repository.flours.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = FlourCatalogDefaults.allFlours
    )

    val savedRecipes: StateFlow<List<SavedRecipeRecord>> = repository.savedRecipes.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val bakeLogs: StateFlow<List<BakeLogRecord>> = repository.bakeLogs.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private val _liveState = MutableStateFlow(LiveCookingState())
    val liveState: StateFlow<LiveCookingState> = _liveState.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _jsonPreviewText = MutableStateFlow<String?>(null)
    val jsonPreviewText: StateFlow<String?> = _jsonPreviewText.asStateFlow()

    private var timerJob: Job? = null

    init {
        viewModelScope.launch {
            repository.initializeDatabase()
        }
    }

    fun selectTab(tab: PainLabTab) {
        _selectedTab.value = tab
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(message: String) {
        _snackbarMessage.value = message
    }

    // --- JSON Database Export / Import / Preview ---
    suspend fun getExportableDatabaseJson(): String = repository.exportDatabaseJson()

    fun openJsonPreview() {
        viewModelScope.launch {
            _jsonPreviewText.value = repository.exportDatabaseJson()
        }
    }

    fun closeJsonPreview() {
        _jsonPreviewText.value = null
    }

    fun importDatabaseJson(rawJson: String) {
        viewModelScope.launch {
            repository.importDatabaseJson(rawJson)
                .onSuccess { summary ->
                    _snackbarMessage.value = "Base JSON importée : ${summary.recipesImported} recette(s), ${summary.logsImported} fournée(s)."
                }
                .onFailure {
                    _snackbarMessage.value = "Fichier JSON invalide : vérifiez la structure patapain_database.json."
                }
        }
    }

    // --- Configurator updates ---
    fun selectPreset(preset: BreadPreset) {
        _config.update { current ->
            current.copy(
                preset = preset,
                selectedAddIns = preset.defaultAddIns.toSet(),
                shape = preset.defaultShape,
                count = preset.defaultShape.defaultCount,
                unitWeightG = preset.defaultShape.defaultUnitWeightG,
                flourBlend = preset.defaultFlourBlend.map { FlourBlendItem(it.first, it.second) },
                agent = preset.defaultAgent,
                customHydrationOverride = false
            )
        }
    }

    fun toggleAddIn(addIn: AddInIngredient) {
        _config.update { current ->
            val updated = if (addIn in current.selectedAddIns) {
                current.selectedAddIns - addIn
            } else {
                current.selectedAddIns + addIn
            }
            current.copy(selectedAddIns = updated)
        }
    }

    fun selectShape(shape: BreadShape) {
        _config.update { current ->
            current.copy(
                shape = shape,
                count = shape.defaultCount,
                unitWeightG = shape.defaultUnitWeightG
            )
        }
    }

    fun updateQuantityAndWeight(count: Int, unitWeightG: Int) {
        _config.update { current ->
            current.copy(
                count = count.coerceIn(1, 12),
                unitWeightG = unitWeightG.coerceIn(current.shape.minWeightG, current.shape.maxWeightG)
            )
        }
    }

    fun updateFlourBlend(newBlend: List<FlourBlendItem>) {
        if (newBlend.isEmpty()) return
        _config.update { it.copy(flourBlend = newBlend.take(3)) }
    }

    fun setHydrationOverride(enabled: Boolean, manualPct: Int) {
        _config.update {
            it.copy(
                customHydrationOverride = enabled,
                manualHydrationPct = manualPct.coerceIn(50, 95)
            )
        }
    }

    fun selectAgent(agent: FermentationAgent) {
        _config.update { it.copy(agent = agent) }
    }

    fun updateTemperatures(ambientC: Double, flourC: Double, preference: WaterTempPreference) {
        _config.update {
            it.copy(
                ambientTempC = ambientC.coerceIn(10.0, 36.0),
                flourTempC = flourC.coerceIn(10.0, 34.0),
                waterPreference = preference
            )
        }
    }

    fun updateFermentationScenario(
        leaveningCount: LeaveningCount = _config.value.leaveningCount,
        environment: FermentationEnvironment = _config.value.environment,
        fridgeHours: Int = _config.value.fridgeHours,
        nextDayHour: Int = _config.value.nextDayBakeHour,
        nextDayMinute: Int = _config.value.nextDayBakeMinute
    ) {
        _config.update {
            it.copy(
                leaveningCount = leaveningCount,
                environment = environment,
                fridgeHours = fridgeHours.coerceIn(12, 18),
                nextDayBakeHour = nextDayHour.coerceIn(5, 22),
                nextDayBakeMinute = nextDayMinute.coerceIn(0, 59)
            )
        }
    }

    fun updateBakingEquipment(
        equipment: BakingEquipment = _config.value.equipment,
        heatMode: OvenHeatMode = _config.value.ovenHeatMode,
        surface: BakingSurface = _config.value.bakingSurface,
        useSteam: Boolean = _config.value.useSteamTray,
        dutchOvenStart: DutchOvenStart = _config.value.dutchOvenStart
    ) {
        _config.update {
            it.copy(
                equipment = equipment,
                ovenHeatMode = heatMode,
                bakingSurface = surface,
                useSteamTray = useSteam,
                dutchOvenStart = dutchOvenStart
            )
        }
    }

    fun updateReverseTimeline(enabled: Boolean, targetMillis: Long) {
        _config.update {
            it.copy(
                useReverseTimeline = enabled,
                targetTastingMillis = targetMillis
            )
        }
    }

    fun loadSavedConfig(saved: SavedRecipeRecord) {
        val parsed = BreadConfigSerializer.fromJson(saved.configJson)
        if (parsed != null) {
            _config.value = parsed
            _selectedTab.value = PainLabTab.CONFIGURATOR
            _snackbarMessage.value = "Recette « ${saved.name} » chargée dans le Configurateur."
        }
    }

    fun loadConfigFromLog(log: BakeLogRecord) {
        val parsed = BreadConfigSerializer.fromJson(log.configJson)
        if (parsed != null) {
            _config.value = parsed
            _selectedTab.value = PainLabTab.CONFIGURATOR
            _snackbarMessage.value = "Paramètres de « ${log.recipeName} » rechargés pour ajustement."
        }
    }

    fun saveCurrentRecipe(customName: String? = null) {
        val cfg = _config.value
        val calc = calculatedRecipe.value
        val title = customName?.takeIf { it.isNotBlank() } ?: calc.recipeName
        val summary = "${calc.appliedHydrationPct}% hydr. • ${cfg.agent.label} • ${cfg.equipment.label}"
        viewModelScope.launch {
            repository.saveRecipe(
                SavedRecipeRecord(
                    id = 0L,
                    name = title,
                    summary = summary,
                    totalDoughWeightG = calc.totalDoughWeightG,
                    hydrationPct = calc.appliedHydrationPct,
                    configJson = BreadConfigSerializer.toJson(cfg)
                )
            )
            _snackbarMessage.value = "Recette « $title » enregistrée dans patapain_database.json."
        }
    }

    fun deleteSavedRecipe(id: Long) {
        viewModelScope.launch {
            repository.deleteSavedRecipe(id)
        }
    }

    // --- Live Cooking Mode ---
    fun launchLiveCooking() {
        val cfg = _config.value
        val calc = BakingEngine.calculateRecipe(cfg)
        val firstStep = calc.steps.firstOrNull()
        timerJob?.cancel()
        BakingAlarmScheduler.cancelStepAlarm(getApplication(), 9001)

        _liveState.value = LiveCookingState(
            activeRecipe = calc,
            sourceConfig = cfg,
            currentStepIndex = 0,
            remainingSeconds = (firstStep?.durationMinutes ?: 10) * 60L,
            isRunning = false,
            completedStepIds = emptySet(),
            handsFreeVoiceEnabled = _liveState.value.handsFreeVoiceEnabled,
            panicStatusMessage = null
        )
        _selectedTab.value = PainLabTab.LIVE_PLANNING
    }

    fun toggleHandsFreeVoice() {
        _liveState.update { it.copy(handsFreeVoiceEnabled = !it.handsFreeVoiceEnabled) }
    }

    fun toggleTimer(onStepFinished: (BakingStep) -> Unit) {
        val state = _liveState.value
        val recipe = state.activeRecipe ?: return
        val step = recipe.steps.getOrNull(state.currentStepIndex) ?: return

        if (state.isRunning) {
            pauseTimer()
        } else {
            val secondsToRun = if (state.remainingSeconds <= 0L) step.durationMinutes * 60L else state.remainingSeconds
            _liveState.update { it.copy(isRunning = true, remainingSeconds = secondsToRun) }
            BakingAlarmScheduler.scheduleStepAlarm(
                context = getApplication(),
                requestCode = 9001,
                triggerAtMillis = System.currentTimeMillis() + secondsToRun * 1000L,
                title = "PATAPAIN • ${step.title}",
                body = step.tip
            )
            startTickLoop(onStepFinished)
        }
    }

    fun pauseTimer() {
        timerJob?.cancel()
        BakingAlarmScheduler.cancelStepAlarm(getApplication(), 9001)
        _liveState.update { it.copy(isRunning = false) }
    }

    private fun startTickLoop(onStepFinished: (BakingStep) -> Unit) {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val current = _liveState.value
                if (!current.isRunning) break
                if (current.remainingSeconds > 1L) {
                    _liveState.update { it.copy(remainingSeconds = it.remainingSeconds - 1L) }
                } else {
                    val step = current.activeRecipe?.steps?.getOrNull(current.currentStepIndex)
                    _liveState.update {
                        it.copy(
                            remainingSeconds = 0L,
                            isRunning = false,
                            completedStepIds = if (step != null) it.completedStepIds + step.id else it.completedStepIds
                        )
                    }
                    if (step != null) onStepFinished(step)
                    break
                }
            }
        }
    }

    fun nextStep(): BakingStep? {
        val state = _liveState.value
        val recipe = state.activeRecipe ?: return null
        val currentStep = recipe.steps.getOrNull(state.currentStepIndex)
        val nextIndex = (state.currentStepIndex + 1).coerceAtMost(recipe.steps.lastIndex)
        if (nextIndex == state.currentStepIndex && currentStep != null) {
            _liveState.update { it.copy(completedStepIds = it.completedStepIds + currentStep.id, isRunning = false) }
            timerJob?.cancel()
            BakingAlarmScheduler.cancelStepAlarm(getApplication(), 9001)
            return currentStep
        }
        val nextStep = recipe.steps[nextIndex]
        timerJob?.cancel()
        BakingAlarmScheduler.cancelStepAlarm(getApplication(), 9001)
        _liveState.update {
            it.copy(
                currentStepIndex = nextIndex,
                remainingSeconds = nextStep.durationMinutes * 60L,
                isRunning = false,
                completedStepIds = if (currentStep != null) it.completedStepIds + currentStep.id else it.completedStepIds,
                panicStatusMessage = null
            )
        }
        return nextStep
    }

    fun jumpToStep(index: Int) {
        val recipe = _liveState.value.activeRecipe ?: return
        val step = recipe.steps.getOrNull(index) ?: return
        timerJob?.cancel()
        BakingAlarmScheduler.cancelStepAlarm(getApplication(), 9001)
        _liveState.update {
            it.copy(
                currentStepIndex = index,
                remainingSeconds = step.durationMinutes * 60L,
                isRunning = false
            )
        }
    }

    fun applyPanicExtendProof(extraMinutes: Int = 35) {
        val state = _liveState.value
        val recipe = state.activeRecipe ?: return
        val updatedSteps = recipe.steps.mapIndexed { idx, step ->
            if (idx == state.currentStepIndex) {
                step.copy(
                    durationMinutes = step.durationMinutes + extraMinutes,
                    tip = "Prolongation (+${extraMinutes} min) : attendez que l'empreinte du doigt remonte lentement."
                )
            } else {
                step
            }
        }
        timerJob?.cancel()
        BakingAlarmScheduler.cancelStepAlarm(getApplication(), 9001)
        val addedSec = extraMinutes * 60L
        _liveState.update {
            it.copy(
                activeRecipe = recipe.copy(steps = updatedSteps),
                remainingSeconds = it.remainingSeconds + addedSec,
                isRunning = false,
                panicStatusMessage = "Temps d'apprêt recalculé : +$extraMinutes min ajoutées pour compenser le manque de pousse."
            )
        }
    }

    fun applyPanicEmergencyFridge() {
        val state = _liveState.value
        val recipe = state.activeRecipe ?: return
        val currentIdx = state.currentStepIndex
        val emergencyStep = BakingStep(
            id = 999,
            title = "Blocage d'urgence au réfrigérateur (4°C)",
            description = "Couvrez hermétiquement la pâte (film ou couvercle) pour éviter qu'elle ne croûte et placez-la à 4°C jusqu'à 14h maximum.",
            durationMinutes = 720,
            targetTempC = 4,
            gestureType = GestureType.STRETCH_AND_FOLD,
            isAlertCritical = true,
            scheduledStartMillis = System.currentTimeMillis(),
            scheduledEndMillis = System.currentTimeMillis() + 720 * 60_000L,
            tip = "À votre retour, reprenez directement au préchauffage et enfournez la pâte froide."
        )
        val newList = recipe.steps.toMutableList().apply {
            add(currentIdx, emergencyStep)
        }
        timerJob?.cancel()
        BakingAlarmScheduler.cancelStepAlarm(getApplication(), 9001)
        _liveState.update {
            it.copy(
                activeRecipe = recipe.copy(steps = newList),
                remainingSeconds = emergencyStep.durationMinutes * 60L,
                isRunning = false,
                panicStatusMessage = "Blocage d'urgence activé : étape frigo 4°C insérée avant la suite de votre planning."
            )
        }
    }

    // --- Journal (Carnet de Bord) ---
    fun addBakeLog(
        recipeName: String,
        flourSummary: String,
        hydrationPct: Int,
        ambientTempC: Double,
        rating: Int,
        crumbAndCrustNotes: String,
        nextTimeAdjustment: String,
        photoUri: String?,
        configJson: String? = BreadConfigSerializer.toJson(_config.value)
    ) {
        viewModelScope.launch {
            repository.addBakeLog(
                BakeLogRecord(
                    id = 0L,
                    recipeName = recipeName,
                    flourSummary = flourSummary,
                    hydrationPct = hydrationPct,
                    ambientTempC = ambientTempC,
                    rating = rating.coerceIn(1, 5),
                    crumbAndCrustNotes = crumbAndCrustNotes,
                    nextTimeAdjustment = nextTimeAdjustment,
                    photoUri = photoUri,
                    configJson = configJson
                )
            )
            _snackbarMessage.value = "Fournée enregistrée dans patapain_database.json."
        }
    }

    fun deleteBakeLog(id: Long) {
        viewModelScope.launch {
            repository.deleteBakeLog(id)
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
    }
}
