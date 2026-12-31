package com.ember.streaks.domain

import com.ember.streaks.domain.model.DayDot
import com.ember.streaks.domain.model.Habit
import com.ember.streaks.domain.model.HabitAccent
import com.ember.streaks.domain.model.HabitIcon
import com.ember.streaks.domain.model.RewardTier
import java.time.DayOfWeek
import java.time.LocalDate
import java.util.UUID

data class CompletionResult(
    val habit: Habit,
    val newlyCompleted: Boolean,
    val unlockedTier: RewardTier?,
)

object StreakEngine {
    private const val MAX_HISTORY_DAYS = 400

    fun reconcileHabit(habit: Habit, today: LocalDate): Habit {
        val lastIso = habit.lastCompletedDate
        if (lastIso == null) {
            return if (habit.currentStreak != 0) habit.copy(currentStreak = 0) else habit
        }

        val lastDate = parseDate(lastIso)
            ?: return habit.copy(currentStreak = 0, lastCompletedDate = null)

        return when {
            lastDate == today -> {
                if (habit.resetNoticeDate != null) habit.copy(resetNoticeDate = null) else habit
            }

            lastDate == today.minusDays(1) -> habit

            // Guard against device clock moving backwards without wiping valid progress.
            lastDate.isAfter(today) -> habit

            else -> {
                val noticeDate = if (habit.currentStreak > 0) today.toString() else habit.resetNoticeDate
                if (habit.currentStreak == 0 && habit.resetNoticeDate == noticeDate) {
                    habit
                } else {
                    habit.copy(
                        currentStreak = 0,
                        resetNoticeDate = noticeDate,
                    )
                }
            }
        }
    }

    fun reconcileAll(habits: List<Habit>, today: LocalDate): List<Habit> =
        habits.map { reconcileHabit(it, today) }

    fun completeToday(habit: Habit, today: LocalDate): CompletionResult {
        val reconciled = reconcileHabit(habit, today)
        val todayIso = today.toString()

        if (reconciled.isCompletedOn(todayIso) || todayIso in reconciled.completedDates) {
            return CompletionResult(
                habit = reconciled,
                newlyCompleted = false,
                unlockedTier = null,
            )
        }

        val updatedDates = (reconciled.completedDates + todayIso)
            .distinct()
            .sorted()
            .takeLast(MAX_HISTORY_DAYS)

        val newTotalCompletions = reconciled.totalCompletions + 1
        val lastDate = reconciled.lastCompletedDate?.let(::parseDate)

        if (lastDate != null && lastDate.isAfter(today)) {
            val updatedSet = updatedDates.toSet()
            var runEndingAtLast = 0
            var cursor: LocalDate = lastDate
            while (cursor.toString() in updatedSet) {
                runEndingAtLast++
                cursor = cursor.minusDays(1)
            }
            val newStreak = maxOf(reconciled.currentStreak, runEndingAtLast)
            val newBestStreak = maxOf(reconciled.bestStreak, newStreak)
            val updatedHabit = reconciled.copy(
                currentStreak = newStreak,
                bestStreak = newBestStreak,
                totalCompletions = newTotalCompletions,
                lastCompletedDate = reconciled.lastCompletedDate,
                completedDates = updatedDates,
                resetNoticeDate = null,
            )

            return CompletionResult(
                habit = updatedHabit,
                newlyCompleted = true,
                unlockedTier = null,
            )
        }

        val yesterdayIso = today.minusDays(1).toString()
        val newStreak = if (reconciled.lastCompletedDate == yesterdayIso) {
            reconciled.currentStreak + 1
        } else {
            1
        }

        val newBestStreak = maxOf(reconciled.bestStreak, newStreak)
        val candidateTier = RewardTier.forStreak(newStreak)
        val unlockedTier = candidateTier.takeIf { it.minDays == newStreak && it != RewardTier.SEED }

        val updatedHabit = reconciled.copy(
            currentStreak = newStreak,
            bestStreak = newBestStreak,
            totalCompletions = newTotalCompletions,
            lastCompletedDate = todayIso,
            completedDates = updatedDates,
            resetNoticeDate = null,
        )

        return CompletionResult(
            habit = updatedHabit,
            newlyCompleted = true,
            unlockedTier = unlockedTier,
        )
    }

    fun undoToday(habit: Habit, today: LocalDate): Habit {
        val todayIso = today.toString()
        if (!habit.isCompletedOn(todayIso)) return habit

        val updatedDates = habit.completedDates
            .filterNot { it == todayIso }
            .distinct()
            .sorted()
        val completedSet = updatedDates.toSet()

        var recomputedStreak = 0
        var cursor = today.minusDays(1)
        while (cursor.toString() in completedSet) {
            recomputedStreak++
            cursor = cursor.minusDays(1)
        }

        val newStreak = if (
            today.minusDays(1).toString() in completedSet &&
            habit.currentStreak > 1 &&
            habit.completedDates.size >= MAX_HISTORY_DAYS
        ) {
            maxOf(recomputedStreak, habit.currentStreak - 1)
        } else {
            recomputedStreak
        }

        val newLastCompletedDate = updatedDates.lastOrNull()
        val newTotalCompletions = (habit.totalCompletions - 1).coerceAtLeast(0)
        val newBestStreak = if (habit.bestStreak == habit.currentStreak) {
            maxOf(newStreak, computeMaxConsecutiveRun(updatedDates))
        } else {
            maxOf(habit.bestStreak, newStreak)
        }

        return habit.copy(
            currentStreak = newStreak,
            bestStreak = newBestStreak,
            totalCompletions = newTotalCompletions,
            lastCompletedDate = newLastCompletedDate,
            completedDates = updatedDates,
        )
    }

    fun buildLastSevenDays(habit: Habit, today: LocalDate): List<DayDot> {
        val completedSet = habit.completedDates.toSet()
        val createdDate = parseDate(habit.createdDate)

        return (6L downTo 0L).map { offset ->
            val date = today.minusDays(offset)
            val dateIso = date.toString()
            val completed = dateIso in completedSet
            val isToday = date == today
            val isMissed = !completed &&
                date.isBefore(today) &&
                createdDate != null &&
                !date.isBefore(createdDate)

            DayDot(
                label = date.dayOfWeek.singleLetter(),
                dateIso = dateIso,
                completed = completed,
                isToday = isToday,
                isMissed = isMissed,
            )
        }
    }

    fun createHabit(
        title: String,
        subtitle: String,
        icon: HabitIcon,
        accent: HabitAccent,
        today: LocalDate,
        sortOrder: Int,
    ): Habit = Habit(
        id = UUID.randomUUID().toString(),
        title = title.trim(),
        subtitle = subtitle.trim(),
        icon = icon,
        accent = accent,
        createdDate = today.toString(),
        sortOrder = sortOrder,
    )

    fun starterHabits(today: LocalDate): List<Habit> = listOf(
        createHabit(
            title = "Drink 4L of Water",
            subtitle = "4 liters every day",
            icon = HabitIcon.WATER,
            accent = HabitAccent.AZURE,
            today = today,
            sortOrder = 0,
        ),
        createHabit(
            title = "Take Daily Tablets",
            subtitle = "Morning vitamins",
            icon = HabitIcon.PILL,
            accent = HabitAccent.EMERALD,
            today = today,
            sortOrder = 1,
        ),
        createHabit(
            title = "Walk 10,000 Steps",
            subtitle = "Daily movement",
            icon = HabitIcon.STEPS,
            accent = HabitAccent.AMBER,
            today = today,
            sortOrder = 2,
        ),
    )

    fun computeOverallProgress(habits: List<Habit>, today: LocalDate): Pair<Int, Int> {
        val todayIso = today.toString()
        val completed = habits.count { it.isCompletedOn(todayIso) }
        return completed to habits.size
    }

    private fun computeMaxConsecutiveRun(dateIsos: List<String>): Int {
        val parsedDates = dateIsos
            .mapNotNull(::parseDate)
            .distinct()
            .sorted()

        if (parsedDates.isEmpty()) return 0

        var maxRun = 1
        var currentRun = 1
        for (i in 1 until parsedDates.size) {
            if (parsedDates[i] == parsedDates[i - 1].plusDays(1)) {
                currentRun++
                if (currentRun > maxRun) {
                    maxRun = currentRun
                }
            } else {
                currentRun = 1
            }
        }
        return maxRun
    }

    private fun parseDate(iso: String): LocalDate? =
        runCatching { LocalDate.parse(iso) }.getOrNull()

    private fun DayOfWeek.singleLetter(): String = when (this) {
        DayOfWeek.MONDAY -> "M"
        DayOfWeek.TUESDAY -> "T"
        DayOfWeek.WEDNESDAY -> "W"
        DayOfWeek.THURSDAY -> "T"
        DayOfWeek.FRIDAY -> "F"
        DayOfWeek.SATURDAY -> "S"
        DayOfWeek.SUNDAY -> "S"
    }
}
