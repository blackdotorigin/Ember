package com.ember.streaks.domain.model

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable

@Serializable
@Immutable
enum class HabitAccent(
    val displayName: String,
    val startHex: Long,
    val endHex: Long,
    val glowHex: Long,
) {
    AZURE("Azure", 0xFF38BDF8, 0xFF2563EB, 0xFF60A5FA),
    EMERALD("Emerald", 0xFF34D399, 0xFF059669, 0xFF6EE7B7),
    AMBER("Amber", 0xFFFBBF24, 0xFFEA580C, 0xFFFCD34D),
    ROSE("Rose", 0xFFFB7185, 0xFFE11D48, 0xFFFDA4AF),
    VIOLET("Violet", 0xFFA78BFA, 0xFF7C3AED, 0xFFC4B5FD),
    TITANIUM("Titanium", 0xFFCBD5E1, 0xFF64748B, 0xFFE2E8F0),
}

@Serializable
enum class HabitIcon(val displayName: String) {
    WATER("Water"),
    PILL("Tablets"),
    STEPS("Steps"),
    SUN("Morning"),
    BOOK("Read"),
    MOON("Sleep"),
    HEART("Health"),
    BOLT("Focus"),
}

@Serializable
enum class RewardTier(
    val title: String,
    val minDays: Int,
    val primaryHex: Long,
    val secondaryHex: Long,
    val tagline: String,
) {
    SEED("Seed", 0, 0xFF94A3B8, 0xFF475569, "Ready to ignite"),
    SPARK("Spark", 1, 0xFFFDE68A, 0xFFF59E0B, "First flame lit"),
    EMBER("Ember", 3, 0xFFFDBA74, 0xFFEA580C, "Momentum building"),
    FLAME("Flame", 7, 0xFFFB923C, 0xFFDC2626, "One full week strong"),
    BLAZE("Blaze", 14, 0xFFF472B6, 0xFFDB2777, "Two weeks unstoppable"),
    SOLAR("Solar", 30, 0xFFFBBF24, 0xFF7C3AED, "Thirty days forged"),
    NOVA("Nova", 60, 0xFF38BDF8, 0xFF6366F1, "Ironclad discipline"),
    SUPERNOVA("Supernova", 100, 0xFF34D399, 0xFF0EA5E9, "Centurion streak"),
    ETERNAL("Eternal", 365, 0xFFF8FAFC, 0xFFF59E0B, "A full year legendary");

    companion object {
        val milestoneTiers: List<RewardTier> = entries.filter { it.minDays >= 1 }

        fun forStreak(days: Int): RewardTier {
            val safeDays = days.coerceAtLeast(0)
            return entries.lastOrNull { safeDays >= it.minDays } ?: SEED
        }

        fun nextAfter(tier: RewardTier): RewardTier? = entries.getOrNull(tier.ordinal + 1)
    }
}

@Serializable
@Immutable
data class Habit(
    val id: String,
    val title: String,
    val subtitle: String = "",
    val icon: HabitIcon = HabitIcon.BOLT,
    val accent: HabitAccent = HabitAccent.AZURE,
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val totalCompletions: Int = 0,
    val lastCompletedDate: String? = null,
    val completedDates: List<String> = emptyList(),
    val resetNoticeDate: String? = null,
    val createdDate: String,
    val sortOrder: Int = 0,
) {
    fun isCompletedOn(dateIso: String): Boolean =
        lastCompletedDate == dateIso || dateIso in completedDates

    val tier: RewardTier
        get() = RewardTier.forStreak(currentStreak)

    val bestTier: RewardTier
        get() = RewardTier.forStreak(bestStreak)
}

@Immutable
data class DayDot(
    val label: String,
    val dateIso: String,
    val completed: Boolean,
    val isToday: Boolean,
    val isMissed: Boolean,
)

@Immutable
data class MilestoneUnlock(
    val habitId: String,
    val habitTitle: String,
    val accent: HabitAccent,
    val tier: RewardTier,
    val streakCount: Int,
)

@Serializable
@Immutable
data class AppSnapshot(
    val habits: List<Habit> = emptyList(),
    val lastOpenedDate: String? = null,
    val unlockedMilestones: List<String> = emptyList(),
)
