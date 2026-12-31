package com.ember.streaks.ui.state

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.ember.streaks.data.HabitRepository
import com.ember.streaks.domain.StreakEngine
import com.ember.streaks.domain.model.AppSnapshot
import com.ember.streaks.domain.model.DayDot
import com.ember.streaks.domain.model.Habit
import com.ember.streaks.domain.model.HabitAccent
import com.ember.streaks.domain.model.HabitIcon
import com.ember.streaks.domain.model.MilestoneUnlock
import com.ember.streaks.domain.model.RewardTier
import java.time.Clock
import java.time.Duration
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@Immutable
data class StreakUiState(
    val isLoading: Boolean = true,
    val habits: List<Habit> = emptyList(),
    val todayIso: String = "",
    val todayLabel: String = "",
    val completedTodayCount: Int = 0,
    val totalHabitsCount: Int = 0,
    val combinedActiveStreak: Int = 0,
    val unlockedTiers: Set<RewardTier> = emptySet(),
    val highestTier: RewardTier = RewardTier.SEED,
    val pendingCelebration: MilestoneUnlock? = null,
    val showTrophiesSheet: Boolean = false,
    val editorTarget: Habit? = null,
    val showEditorSheet: Boolean = false,
    val burstTriggerId: Long = 0L,
    val burstAccent: HabitAccent = HabitAccent.AZURE,
    val errorMessage: String? = null,
)

class StreakViewModel private constructor(
    private val repository: HabitRepository,
    private val clock: Clock,
    private val useDynamicZone: Boolean,
) : ViewModel() {

    constructor(repository: HabitRepository) : this(
        repository = repository,
        clock = Clock.systemUTC(),
        useDynamicZone = true,
    )

    constructor(
        repository: HabitRepository,
        clock: Clock,
    ) : this(
        repository = repository,
        clock = clock,
        useDynamicZone = false,
    )

    private val _uiState = MutableStateFlow(StreakUiState())
    val uiState: StateFlow<StreakUiState> = _uiState.asStateFlow()

    private val mutationMutex = Mutex()
    private val dateFormatter = DateTimeFormatter.ofPattern("EEEE, MMM d", Locale.getDefault())
    private var unlockedMilestoneNames: Set<String> = emptySet()
    private var rolloverJob: Job? = null

    init {
        loadInitialState()
        startMidnightRolloverTicker()
    }

    private fun loadInitialState() {
        viewModelScope.launch {
            val startTimeNanos = System.nanoTime()
            val today = currentDate()
            var loadError: Exception? = null

            try {
                mutationMutex.withLock {
                    val snapshot = repository.snapshotFlow.first()
                    val isFirstLaunch = snapshot.habits.isEmpty() && snapshot.lastOpenedDate == null
                    val sourceHabits = if (isFirstLaunch) {
                        StreakEngine.starterHabits(today)
                    } else {
                        snapshot.habits.sortedBy { it.sortOrder }
                    }

                    val reconciledHabits = StreakEngine.reconcileAll(sourceHabits, today)
                    unlockedMilestoneNames = snapshot.unlockedMilestones.toSet()

                    val updatedSnapshot = AppSnapshot(
                        habits = reconciledHabits,
                        lastOpenedDate = today.toString(),
                        unlockedMilestones = unlockedMilestoneNames.toList(),
                    )

                    if (isFirstLaunch ||
                        reconciledHabits != snapshot.habits ||
                        snapshot.lastOpenedDate != today.toString()
                    ) {
                        repository.saveSnapshot(updatedSnapshot)
                    }

                    applySnapshotState(
                        habits = reconciledHabits,
                        today = today,
                        isLoading = true,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                loadError = e
            }

            val elapsedMs = (System.nanoTime() - startTimeNanos) / 1_000_000L
            val remainingMs = MIN_SKELETON_MS - elapsedMs
            if (remainingMs > 0L) {
                delay(remainingMs)
            }

            val error = loadError
            if (error != null) {
                _uiState.update { state ->
                    state.copy(
                        isLoading = false,
                        todayIso = today.toString(),
                        todayLabel = today.format(dateFormatter),
                        errorMessage = error.message ?: "Unable to load habits.",
                    )
                }
            } else {
                _uiState.update { state -> state.copy(isLoading = false) }
            }
        }
    }

    private fun startMidnightRolloverTicker() {
        rolloverJob?.cancel()
        rolloverJob = viewModelScope.launch {
            while (isActive) {
                val active = activeClock()
                val now = ZonedDateTime.now(active)
                val nextCheck = now.toLocalDate()
                    .plusDays(1)
                    .atStartOfDay(active.zone)
                    .plusSeconds(1)
                val delayMs = Duration.between(now, nextCheck).toMillis().coerceAtLeast(1_000L)
                delay(delayMs)
                onRefreshDay()
            }
        }
    }

    fun onToggleComplete(habitId: String) {
        mutate {
            val today = currentDate()
            val habit = _uiState.value.habits.firstOrNull { it.id == habitId } ?: return@mutate
            if (habit.isCompletedOn(today.toString())) {
                undoHabitLocked(habitId, today)
            } else {
                completeHabitLocked(habitId, today)
            }
        }
    }

    fun onCompleteHabit(habitId: String) {
        mutate {
            completeHabitLocked(habitId, currentDate())
        }
    }

    fun onUndoHabit(habitId: String) {
        mutate {
            undoHabitLocked(habitId, currentDate())
        }
    }

    private suspend fun completeHabitLocked(habitId: String, today: LocalDate) {
        val currentHabits = _uiState.value.habits
        val index = currentHabits.indexOfFirst { it.id == habitId }
        if (index == -1) return

        val result = StreakEngine.completeToday(currentHabits[index], today)
        if (!result.newlyCompleted) return

        val updatedHabits = currentHabits.toMutableList().apply {
            set(index, result.habit)
        }

        val newTier = result.unlockedTier?.takeIf { it.name !in unlockedMilestoneNames }
        if (newTier != null) {
            unlockedMilestoneNames = unlockedMilestoneNames + newTier.name
        }

        persist(updatedHabits, today)

        val celebration = newTier?.let { tier ->
            MilestoneUnlock(
                habitId = result.habit.id,
                habitTitle = result.habit.title,
                accent = result.habit.accent,
                tier = tier,
                streakCount = result.habit.currentStreak,
            )
        }

        applySnapshotState(
            habits = updatedHabits,
            today = today,
            isLoading = false,
        ) { state ->
            state.copy(
                pendingCelebration = celebration ?: state.pendingCelebration,
                burstTriggerId = state.burstTriggerId + 1L,
                burstAccent = result.habit.accent,
            )
        }
    }

    private suspend fun undoHabitLocked(habitId: String, today: LocalDate) {
        val currentHabits = _uiState.value.habits
        val index = currentHabits.indexOfFirst { it.id == habitId }
        if (index == -1) return

        val original = currentHabits[index]
        val undone = StreakEngine.undoToday(original, today)
        if (undone == original) return

        val updatedHabits = currentHabits.toMutableList().apply {
            set(index, undone)
        }

        val maxBestStreak = updatedHabits.maxOfOrNull { it.bestStreak } ?: 0
        unlockedMilestoneNames = unlockedMilestoneNames.filterTo(mutableSetOf()) { name ->
            val tier = runCatching { RewardTier.valueOf(name) }.getOrNull()
            tier != null && tier != RewardTier.SEED && tier.minDays <= maxBestStreak
        }

        persist(updatedHabits, today)
        applySnapshotState(
            habits = updatedHabits,
            today = today,
            isLoading = false,
        ) { state ->
            val celebration = state.pendingCelebration
            val clearCelebration = celebration != null &&
                celebration.habitId == habitId &&
                celebration.tier.name !in unlockedMilestoneNames
            state.copy(
                pendingCelebration = if (clearCelebration) null else celebration,
            )
        }
    }

    fun onDismissCelebration() {
        _uiState.update { it.copy(pendingCelebration = null) }
    }

    fun onOpenCreateEditor() {
        _uiState.update {
            it.copy(
                editorTarget = null,
                showEditorSheet = true,
            )
        }
    }

    fun onOpenEditEditor(habit: Habit) {
        _uiState.update {
            it.copy(
                editorTarget = habit,
                showEditorSheet = true,
            )
        }
    }

    fun onDismissEditor() {
        _uiState.update {
            it.copy(
                editorTarget = null,
                showEditorSheet = false,
            )
        }
    }

    fun onSaveHabit(
        id: String?,
        title: String,
        subtitle: String,
        icon: HabitIcon,
        accent: HabitAccent,
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Habit name can't be empty.") }
            return
        }

        val cleanSubtitle = subtitle.trim()
        mutate {
            val today = currentDate()
            val currentHabits = _uiState.value.habits

            val updatedHabits = if (id == null) {
                val nextOrder = (currentHabits.maxOfOrNull { it.sortOrder } ?: -1) + 1
                val created = StreakEngine.createHabit(
                    title = cleanTitle,
                    subtitle = cleanSubtitle,
                    icon = icon,
                    accent = accent,
                    today = today,
                    sortOrder = nextOrder,
                )
                currentHabits + created
            } else {
                currentHabits.map { habit ->
                    if (habit.id == id) {
                        habit.copy(
                            title = cleanTitle,
                            subtitle = cleanSubtitle,
                            icon = icon,
                            accent = accent,
                        )
                    } else {
                        habit
                    }
                }
            }

            persist(updatedHabits, today)
            applySnapshotState(
                habits = updatedHabits,
                today = today,
                isLoading = false,
            ) { state ->
                state.copy(
                    editorTarget = null,
                    showEditorSheet = false,
                )
            }
        }
    }

    fun onDeleteHabit(habitId: String) {
        mutate {
            val today = currentDate()
            val updatedHabits = _uiState.value.habits
                .filterNot { it.id == habitId }
                .mapIndexed { index, habit -> habit.copy(sortOrder = index) }

            persist(updatedHabits, today)
            applySnapshotState(
                habits = updatedHabits,
                today = today,
                isLoading = false,
            ) { state ->
                state.copy(
                    editorTarget = if (state.editorTarget?.id == habitId) null else state.editorTarget,
                    showEditorSheet = if (state.editorTarget?.id == habitId) false else state.showEditorSheet,
                    pendingCelebration = if (state.pendingCelebration?.habitId == habitId) null else state.pendingCelebration,
                )
            }
        }
    }

    fun onOpenTrophies() {
        _uiState.update { it.copy(showTrophiesSheet = true) }
    }

    fun onDismissTrophies() {
        _uiState.update { it.copy(showTrophiesSheet = false) }
    }

    fun onRefreshDay() {
        mutate {
            val today = currentDate()
            val currentHabits = _uiState.value.habits
            val reconciled = StreakEngine.reconcileAll(currentHabits, today)
            val dateChanged = _uiState.value.todayIso != today.toString()

            if (reconciled != currentHabits || dateChanged) {
                persist(reconciled, today)
            }

            applySnapshotState(
                habits = reconciled,
                today = today,
                isLoading = false,
            )
        }
    }

    fun onDismissError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun lastSevenDays(habit: Habit): List<DayDot> {
        val stateToday = _uiState.value.todayIso
            .takeIf { it.isNotEmpty() }
            ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            ?: currentDate()
        return StreakEngine.buildLastSevenDays(habit, stateToday)
    }

    private fun mutate(block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                mutationMutex.withLock {
                    block()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(errorMessage = e.message ?: "Unable to save changes.")
                }
            }
        }
    }

    private suspend fun persist(habits: List<Habit>, today: LocalDate) {
        repository.saveSnapshot(
            AppSnapshot(
                habits = habits,
                lastOpenedDate = today.toString(),
                unlockedMilestones = unlockedMilestoneNames.toList(),
            ),
        )
    }

    private fun applySnapshotState(
        habits: List<Habit>,
        today: LocalDate,
        isLoading: Boolean,
        extra: (StreakUiState) -> StreakUiState = { it },
    ) {
        val (completedToday, totalHabits) = StreakEngine.computeOverallProgress(habits, today)
        val unlockedTiers = unlockedMilestoneNames
            .mapNotNull { name -> runCatching { RewardTier.valueOf(name) }.getOrNull() }
            .filter { it != RewardTier.SEED }
            .toSet()

        val highestFromUnlocked = unlockedTiers.maxByOrNull { it.minDays } ?: RewardTier.SEED
        val highestFromBest = RewardTier.forStreak(habits.maxOfOrNull { it.bestStreak } ?: 0)
        val highestTier = if (highestFromBest.minDays > highestFromUnlocked.minDays) {
            highestFromBest
        } else {
            highestFromUnlocked
        }

        _uiState.update { state ->
            extra(
                state.copy(
                    isLoading = isLoading,
                    habits = habits.sortedBy { it.sortOrder },
                    todayIso = today.toString(),
                    todayLabel = today.format(dateFormatter),
                    completedTodayCount = completedToday,
                    totalHabitsCount = totalHabits,
                    combinedActiveStreak = habits.sumOf { it.currentStreak },
                    unlockedTiers = unlockedTiers,
                    highestTier = highestTier,
                ),
            )
        }
    }

    private fun activeClock(): Clock =
        if (useDynamicZone) clock.withZone(ZoneId.systemDefault()) else clock

    private fun currentDate(): LocalDate = LocalDate.now(activeClock())

    override fun onCleared() {
        rolloverJob?.cancel()
        super.onCleared()
    }

    class Factory(
        private val repository: HabitRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(StreakViewModel::class.java)) {
                return StreakViewModel(repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }

    companion object {
        private const val MIN_SKELETON_MS = 420L
    }
}
