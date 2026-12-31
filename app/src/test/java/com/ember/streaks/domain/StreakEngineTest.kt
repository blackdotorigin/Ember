package com.ember.streaks.domain

import com.ember.streaks.domain.model.Habit
import com.ember.streaks.domain.model.HabitAccent
import com.ember.streaks.domain.model.HabitIcon
import com.ember.streaks.domain.model.RewardTier
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StreakEngineTest {

    private val baseDate: LocalDate = LocalDate.of(2026, 6, 1)

    @Test
    fun firstEverCompletionSetsStreakToOneAndUnlocksSpark() {
        val habit = newHabit(id = "water", title = "Drink 4L Water", createdDate = baseDate)

        val result = StreakEngine.completeToday(habit, baseDate)

        assertTrue(result.newlyCompleted)
        assertEquals(RewardTier.SPARK, result.unlockedTier)
        assertEquals(1, result.habit.currentStreak)
        assertEquals(1, result.habit.bestStreak)
        assertEquals(1, result.habit.totalCompletions)
        assertEquals(baseDate.toString(), result.habit.lastCompletedDate)
        assertEquals(listOf(baseDate.toString()), result.habit.completedDates)
        assertNull(result.habit.resetNoticeDate)
    }

    @Test
    fun consecutiveDayCompletionsIncrementStreakAndUnlockMilestones() {
        var habit = newHabit(id = "steps", title = "Walk 10k Steps", createdDate = baseDate)
        val unlockedByDay = mutableMapOf<Int, RewardTier?>()

        for (dayOffset in 0L until 7L) {
            val result = StreakEngine.completeToday(habit, baseDate.plusDays(dayOffset))
            habit = result.habit
            unlockedByDay[habit.currentStreak] = result.unlockedTier
        }

        assertEquals(7, habit.currentStreak)
        assertEquals(7, habit.bestStreak)
        assertEquals(7, habit.totalCompletions)
        assertEquals(RewardTier.SPARK, unlockedByDay[1])
        assertNull(unlockedByDay[2])
        assertEquals(RewardTier.EMBER, unlockedByDay[3])
        assertNull(unlockedByDay[4])
        assertNull(unlockedByDay[6])
        assertEquals(RewardTier.FLAME, unlockedByDay[7])
    }

    @Test
    fun sameDayDuplicateCompletionIsIdempotent() {
        val habit = newHabit(id = "tablets", title = "Take Tablets", createdDate = baseDate)

        val first = StreakEngine.completeToday(habit, baseDate)
        val duplicate = StreakEngine.completeToday(first.habit, baseDate)

        assertFalse(duplicate.newlyCompleted)
        assertNull(duplicate.unlockedTier)
        assertEquals(1, duplicate.habit.currentStreak)
        assertEquals(1, duplicate.habit.totalCompletions)
        assertEquals(listOf(baseDate.toString()), duplicate.habit.completedDates)
    }

    @Test
    fun missingOneFullDayResetsOnlyMissedHabitWhileSiblingsKeepStreaks() {
        var water = newHabit(id = "water", title = "Water", createdDate = baseDate)
        var tablets = newHabit(id = "tablets", title = "Tablets", createdDate = baseDate)
        var steps = newHabit(id = "steps", title = "Steps", createdDate = baseDate)

        // Build 10-day streak for all three habits.
        for (dayOffset in 0L until 10L) {
            val date = baseDate.plusDays(dayOffset)
            water = StreakEngine.completeToday(water, date).habit
            tablets = StreakEngine.completeToday(tablets, date).habit
            steps = StreakEngine.completeToday(steps, date).habit
        }

        // Day 10: water missed, tablets & steps completed.
        val day10 = baseDate.plusDays(10)
        tablets = StreakEngine.completeToday(tablets, day10).habit
        steps = StreakEngine.completeToday(steps, day10).habit

        // Day 11: reconcile all habits independently.
        val day11 = baseDate.plusDays(11)
        val reconciled = StreakEngine.reconcileAll(listOf(water, tablets, steps), day11)

        assertEquals(0, reconciled[0].currentStreak)
        assertEquals(10, reconciled[0].bestStreak)
        assertEquals(day11.toString(), reconciled[0].resetNoticeDate)

        assertEquals(11, reconciled[1].currentStreak)
        assertNull(reconciled[1].resetNoticeDate)

        assertEquals(11, reconciled[2].currentStreak)
        assertNull(reconciled[2].resetNoticeDate)
    }

    @Test
    fun missedHabitRetainsBestStreakAndTotalCompletionsAndSetsResetNotice() {
        var habit = newHabit(id = "read", title = "Read", createdDate = baseDate)
        for (dayOffset in 0L until 5L) {
            habit = StreakEngine.completeToday(habit, baseDate.plusDays(dayOffset)).habit
        }

        // Missed day 5, opened on day 6.
        val day6 = baseDate.plusDays(6)
        val reconciled = StreakEngine.reconcileHabit(habit, day6)

        assertEquals(0, reconciled.currentStreak)
        assertEquals(5, reconciled.bestStreak)
        assertEquals(5, reconciled.totalCompletions)
        assertEquals(day6.toString(), reconciled.resetNoticeDate)
    }

    @Test
    fun brandNewHabitWithZeroStreakDoesNotShowResetNoticeNextDay() {
        val freshHabit = newHabit(id = "fresh", title = "New Habit", createdDate = baseDate)

        val nextDayReconciled = StreakEngine.reconcileHabit(freshHabit, baseDate.plusDays(1))
        val weekLaterReconciled = StreakEngine.reconcileHabit(freshHabit, baseDate.plusDays(7))

        assertEquals(0, nextDayReconciled.currentStreak)
        assertNull(nextDayReconciled.resetNoticeDate)
        assertEquals(0, weekLaterReconciled.currentStreak)
        assertNull(weekLaterReconciled.resetNoticeDate)
    }

    @Test
    fun completingAfterResetStartsAtOneAndClearsResetNotice() {
        var habit = newHabit(id = "water", title = "Water", createdDate = baseDate)
        for (dayOffset in 0L until 4L) {
            habit = StreakEngine.completeToday(habit, baseDate.plusDays(dayOffset)).habit
        }

        val resetDay = baseDate.plusDays(6)
        val resetHabit = StreakEngine.reconcileHabit(habit, resetDay)
        assertNotNull(resetHabit.resetNoticeDate)
        assertEquals(0, resetHabit.currentStreak)

        val restarted = StreakEngine.completeToday(resetHabit, resetDay)

        assertTrue(restarted.newlyCompleted)
        assertEquals(1, restarted.habit.currentStreak)
        assertEquals(4, restarted.habit.bestStreak)
        assertEquals(5, restarted.habit.totalCompletions)
        assertNull(restarted.habit.resetNoticeDate)
        assertEquals(RewardTier.SPARK, restarted.unlockedTier)
    }

    @Test
    fun undoTodayAccuratelyRestoresPreviousStreakAndDecrementsTotals() {
        var habit = newHabit(id = "water", title = "Water", createdDate = baseDate)
        for (dayOffset in 0L until 4L) {
            habit = StreakEngine.completeToday(habit, baseDate.plusDays(dayOffset)).habit
        }

        val day3 = baseDate.plusDays(3)
        val undone = StreakEngine.undoToday(habit, day3)

        assertEquals(3, undone.currentStreak)
        assertEquals(3, undone.bestStreak)
        assertEquals(3, undone.totalCompletions)
        assertEquals(baseDate.plusDays(2).toString(), undone.lastCompletedDate)
        assertFalse(day3.toString() in undone.completedDates)
    }

    @Test
    fun undoOnDayOneStreakRestoresZeroAndClearsLastCompletedDate() {
        val habit = newHabit(id = "focus", title = "Deep Work", createdDate = baseDate)
        val completed = StreakEngine.completeToday(habit, baseDate).habit

        val undone = StreakEngine.undoToday(completed, baseDate)

        assertEquals(0, undone.currentStreak)
        assertEquals(0, undone.bestStreak)
        assertEquals(0, undone.totalCompletions)
        assertNull(undone.lastCompletedDate)
        assertTrue(undone.completedDates.isEmpty())
    }

    @Test
    fun yearBoundaryKeepsStreakAlive() {
        val dec31 = LocalDate.of(2026, 12, 31)
        val jan1 = LocalDate.of(2027, 1, 1)
        val habit = newHabit(id = "year", title = "Stretch", createdDate = dec31)

        val day1 = StreakEngine.completeToday(habit, dec31).habit
        val day2 = StreakEngine.completeToday(day1, jan1)

        assertTrue(day2.newlyCompleted)
        assertEquals(2, day2.habit.currentStreak)
        assertEquals(jan1.toString(), day2.habit.lastCompletedDate)
    }

    @Test
    fun clockRollbackDoesNotCrashOrWipeStreak() {
        var habit = newHabit(id = "sleep", title = "Early Sleep", createdDate = baseDate)
        habit = StreakEngine.completeToday(habit, baseDate).habit
        habit = StreakEngine.completeToday(habit, baseDate.plusDays(1)).habit

        val rolledBackDate = baseDate.minusDays(2)
        val reconciled = StreakEngine.reconcileHabit(habit, rolledBackDate)

        assertEquals(2, reconciled.currentStreak)
        assertEquals(baseDate.plusDays(1).toString(), reconciled.lastCompletedDate)
        assertNull(reconciled.resetNoticeDate)
    }

    @Test
    fun completeTodayAfterClockRollbackToCompletedDateIsIdempotent() {
        var habit = newHabit(id = "rollback", title = "Journal", createdDate = baseDate)
        habit = StreakEngine.completeToday(habit, baseDate).habit
        habit = StreakEngine.completeToday(habit, baseDate.plusDays(1)).habit
        habit = StreakEngine.completeToday(habit, baseDate.plusDays(2)).habit

        val rolledBackToDay1 = baseDate.plusDays(1)
        assertTrue(habit.isCompletedOn(rolledBackToDay1.toString()))

        val result = StreakEngine.completeToday(habit, rolledBackToDay1)

        assertFalse(result.newlyCompleted)
        assertNull(result.unlockedTier)
        assertEquals(3, result.habit.currentStreak)
        assertEquals(3, result.habit.bestStreak)
        assertEquals(3, result.habit.totalCompletions)
        assertEquals(baseDate.plusDays(2).toString(), result.habit.lastCompletedDate)
        assertEquals(3, result.habit.completedDates.size)
    }

    @Test
    fun undoTodayOnLongStreakBeyondHistoryCapPreserves449() {
        val today = baseDate.plusDays(449)
        val retainedHistory = (399L downTo 0L).map { offset ->
            today.minusDays(offset).toString()
        }
        val habit = Habit(
            id = "eternal",
            title = "Meditate",
            createdDate = baseDate.toString(),
            currentStreak = 450,
            bestStreak = 450,
            totalCompletions = 450,
            lastCompletedDate = today.toString(),
            completedDates = retainedHistory,
        )

        val undone = StreakEngine.undoToday(habit, today)

        assertEquals(449, undone.currentStreak)
        assertEquals(449, undone.bestStreak)
        assertEquals(449, undone.totalCompletions)
        assertEquals(today.minusDays(1).toString(), undone.lastCompletedDate)
        assertFalse(today.toString() in undone.completedDates)
    }

    @Test
    fun corruptLastCompletedDateIsHandledSafelyInReconcileHabit() {
        val habit = Habit(
            id = "corrupt",
            title = "Stretch",
            createdDate = baseDate.toString(),
            currentStreak = 5,
            bestStreak = 8,
            totalCompletions = 12,
            lastCompletedDate = "not-a-valid-date",
        )

        val reconciled = StreakEngine.reconcileHabit(habit, baseDate)

        assertEquals(0, reconciled.currentStreak)
        assertNull(reconciled.lastCompletedDate)
        assertEquals(8, reconciled.bestStreak)
        assertEquals(12, reconciled.totalCompletions)
    }

    @Test
    fun buildLastSevenDaysMarksCompletedTodayAndMissedAccurately() {
        val created = LocalDate.of(2026, 6, 4)
        val today = LocalDate.of(2026, 6, 8) // Monday
        val habit = Habit(
            id = "water",
            title = "Water",
            createdDate = created.toString(),
            completedDates = listOf("2026-06-04", "2026-06-06", "2026-06-08"),
            lastCompletedDate = "2026-06-08",
            currentStreak = 1,
            bestStreak = 1,
            totalCompletions = 3,
        )

        val dots = StreakEngine.buildLastSevenDays(habit, today)

        assertEquals(7, dots.size)
        // 2026-06-02 (Tue) - before createdDate: not completed, not missed
        assertEquals("2026-06-02", dots[0].dateIso)
        assertEquals("T", dots[0].label)
        assertFalse(dots[0].completed)
        assertFalse(dots[0].isMissed)
        assertFalse(dots[0].isToday)

        // 2026-06-04 (Thu) - createdDate & completed
        assertEquals("2026-06-04", dots[2].dateIso)
        assertTrue(dots[2].completed)
        assertFalse(dots[2].isMissed)

        // 2026-06-05 (Fri) - after createdDate & not completed -> missed
        assertEquals("2026-06-05", dots[3].dateIso)
        assertFalse(dots[3].completed)
        assertTrue(dots[3].isMissed)

        // 2026-06-07 (Sun) - missed
        assertEquals("2026-06-07", dots[5].dateIso)
        assertEquals("S", dots[5].label)
        assertTrue(dots[5].isMissed)

        // 2026-06-08 (Mon) - today & completed
        assertEquals("2026-06-08", dots[6].dateIso)
        assertEquals("M", dots[6].label)
        assertTrue(dots[6].isToday)
        assertTrue(dots[6].completed)
        assertFalse(dots[6].isMissed)
    }

    @Test
    fun rewardTierBoundariesAndNextAfterWorkAcrossAllTiers() {
        assertEquals(RewardTier.SEED, RewardTier.forStreak(-5))
        assertEquals(RewardTier.SEED, RewardTier.forStreak(0))
        assertEquals(RewardTier.SPARK, RewardTier.forStreak(1))
        assertEquals(RewardTier.SPARK, RewardTier.forStreak(2))
        assertEquals(RewardTier.EMBER, RewardTier.forStreak(3))
        assertEquals(RewardTier.EMBER, RewardTier.forStreak(6))
        assertEquals(RewardTier.FLAME, RewardTier.forStreak(7))
        assertEquals(RewardTier.BLAZE, RewardTier.forStreak(14))
        assertEquals(RewardTier.SOLAR, RewardTier.forStreak(30))
        assertEquals(RewardTier.NOVA, RewardTier.forStreak(60))
        assertEquals(RewardTier.SUPERNOVA, RewardTier.forStreak(100))
        assertEquals(RewardTier.ETERNAL, RewardTier.forStreak(365))
        assertEquals(RewardTier.ETERNAL, RewardTier.forStreak(500))

        assertEquals(RewardTier.SPARK, RewardTier.nextAfter(RewardTier.SEED))
        assertEquals(RewardTier.EMBER, RewardTier.nextAfter(RewardTier.SPARK))
        assertEquals(RewardTier.FLAME, RewardTier.nextAfter(RewardTier.EMBER))
        assertEquals(RewardTier.BLAZE, RewardTier.nextAfter(RewardTier.FLAME))
        assertEquals(RewardTier.SOLAR, RewardTier.nextAfter(RewardTier.BLAZE))
        assertEquals(RewardTier.NOVA, RewardTier.nextAfter(RewardTier.SOLAR))
        assertEquals(RewardTier.SUPERNOVA, RewardTier.nextAfter(RewardTier.NOVA))
        assertEquals(RewardTier.ETERNAL, RewardTier.nextAfter(RewardTier.SUPERNOVA))
        assertNull(RewardTier.nextAfter(RewardTier.ETERNAL))
        assertEquals(8, RewardTier.milestoneTiers.size)
        assertFalse(RewardTier.SEED in RewardTier.milestoneTiers)
    }

    @Test
    fun starterHabitsAndOverallProgressAreWellFormed() {
        val starters = StreakEngine.starterHabits(baseDate)
        assertEquals(3, starters.size)
        assertEquals("Drink 4L of Water", starters[0].title)
        assertEquals("Take Daily Tablets", starters[1].title)
        assertEquals("Walk 10,000 Steps", starters[2].title)
        assertEquals(0 to 3, StreakEngine.computeOverallProgress(starters, baseDate))

        val updated = starters.mapIndexed { idx, habit ->
            if (idx == 0) StreakEngine.completeToday(habit, baseDate).habit else habit
        }
        assertEquals(1 to 3, StreakEngine.computeOverallProgress(updated, baseDate))
    }

    private fun newHabit(
        id: String,
        title: String,
        createdDate: LocalDate,
        icon: HabitIcon = HabitIcon.BOLT,
        accent: HabitAccent = HabitAccent.AZURE,
    ): Habit = Habit(
        id = id,
        title = title,
        icon = icon,
        accent = accent,
        createdDate = createdDate.toString(),
    )
}
