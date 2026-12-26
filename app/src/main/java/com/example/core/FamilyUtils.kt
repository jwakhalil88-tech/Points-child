package com.example.core

import com.example.data.DiscountCampaign
import com.example.data.RewardItem
import java.security.SecureRandom
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.ceil

data class LevelTier(
    val index: Int,
    val title: String,
    val badgeSymbol: String,
    val minPoints: Int,
    val maxPoints: Int?, // null for Queen (> 25000)
    val encouragement: String
)

data class LevelProgress(
    val current: LevelTier,
    val next: LevelTier?,
    val progressFraction: Float,
    val pointsToNext: Int
)

data class AgeInfo(
    val years: Int,
    val months: Int,
    val days: Int,
    val daysUntilNextBirthday: Int,
    val isBirthdayToday: Boolean,
    val birthDisplayArabic: String
)

data class DiscountedPrice(
    val originalPoints: Int,
    val finalPoints: Int,
    val discountPercent: Int,
    val discountTitle: String?
)

object FamilyUtils {
    const val CHILD_JAWA = "jawa"
    const val CHILD_EMMA = "emma"
    const val JAWA_BIRTH_ISO = "2015-08-14"
    const val EMMA_BIRTH_ISO = "2017-07-10"

    val LEVEL_TIERS = listOf(
        LevelTier(0, "مبتدئ", "🌱", 0, 1000, "بداية رائعة! استمري بجمع النجوم."),
        LevelTier(1, "متوسط", "⭐", 1001, 5000, "تقدم ممتاز يا بطلة!"),
        LevelTier(2, "جيد", "💖", 5001, 15000, "أداء رائع ومميز جداً!"),
        LevelTier(3, "متقدم أميرة", "👸", 15001, 20000, "يا سلام! أصبحتِ أميرة متألقة!"),
        LevelTier(4, "خبير", "💎", 20001, 25000, "مذهلة! أنتِ قريبة من عرش الملكة!"),
        LevelTier(5, "ملكة", "👑", 25001, null, "أعلى مستوى! أنتِ ملكة العائلة!")
    )

    fun calculateLevel(points: Int): LevelProgress {
        val safePoints = points.coerceAtLeast(0)
        val tier = when {
            safePoints <= 1000 -> LEVEL_TIERS[0]
            safePoints <= 5000 -> LEVEL_TIERS[1]
            safePoints <= 15000 -> LEVEL_TIERS[2]
            safePoints <= 20000 -> LEVEL_TIERS[3]
            safePoints <= 25000 -> LEVEL_TIERS[4]
            else -> LEVEL_TIERS[5]
        }
        val next = LEVEL_TIERS.getOrNull(tier.index + 1)
        return if (next == null || tier.maxPoints == null) {
            LevelProgress(tier, null, 1f, 0)
        } else {
            val rangeStart = if (tier.index == 0) 0 else tier.minPoints - 1
            val rangeSpan = (tier.maxPoints - rangeStart).coerceAtLeast(1)
            val progress = ((safePoints - rangeStart).toFloat() / rangeSpan.toFloat()).coerceIn(0f, 1f)
            val remaining = (next.minPoints - safePoints).coerceAtLeast(0)
            LevelProgress(tier, next, progress, remaining)
        }
    }

    /**
     * Exact age & next-birthday calculation safe on API 24+ (uses Calendar, no java.time desugaring needed).
     */
    fun calculateAgeAndBirthday(birthDateIso: String): AgeInfo {
        val parts = birthDateIso.split("-")
        if (parts.size != 3) {
            return AgeInfo(0, 0, 0, 0, false, birthDateIso)
        }
        val birthYear = parts[0].toIntOrNull() ?: return AgeInfo(0, 0, 0, 0, false, birthDateIso)
        val birthMonth = (parts[1].toIntOrNull() ?: 1) - 1 // Calendar months are 0-based
        val birthDay = parts[2].toIntOrNull() ?: 1

        val today = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val birth = Calendar.getInstance().apply {
            set(birthYear, birthMonth, birthDay, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }

        var years = today.get(Calendar.YEAR) - birth.get(Calendar.YEAR)
        var months = today.get(Calendar.MONTH) - birth.get(Calendar.MONTH)
        var days = today.get(Calendar.DAY_OF_MONTH) - birth.get(Calendar.DAY_OF_MONTH)

        if (days < 0) {
            months -= 1
            val prevMonth = (today.clone() as Calendar).apply { add(Calendar.MONTH, -1) }
            days += prevMonth.getActualMaximum(Calendar.DAY_OF_MONTH)
        }
        if (months < 0) {
            years -= 1
            months += 12
        }
        if (years < 0) {
            years = 0; months = 0; days = 0
        }

        val isBirthdayToday = today.get(Calendar.MONTH) == birthMonth &&
            today.get(Calendar.DAY_OF_MONTH) == birthDay

        val nextBirthday = Calendar.getInstance().apply {
            set(today.get(Calendar.YEAR), birthMonth, birthDay, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
            if (before(today)) {
                add(Calendar.YEAR, 1)
            }
        }
        val diffMillis = (nextBirthday.timeInMillis - today.timeInMillis).coerceAtLeast(0L)
        val daysUntil = TimeUnit.MILLISECONDS.toDays(diffMillis).toInt()
        val display = "$birthDay/${birthMonth + 1}/$birthYear"

        return AgeInfo(years, months, days, daysUntil, isBirthdayToday, display)
    }

    fun todayDateKey(cal: Calendar = Calendar.getInstance()): String {
        return String.format(
            Locale.US,
            "%04d-%02d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun currentWeekKey(cal: Calendar = Calendar.getInstance()): String {
        val copy = (cal.clone() as Calendar).apply {
            firstDayOfWeek = Calendar.SATURDAY
            minimalDaysInFirstWeek = 1
        }
        return String.format(
            Locale.US,
            "%04d-W%02d",
            copy.get(Calendar.YEAR),
            copy.get(Calendar.WEEK_OF_YEAR)
        )
    }

    fun currentMonthKey(cal: Calendar = Calendar.getInstance()): String {
        return String.format(
            Locale.US,
            "%04d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1
        )
    }

    fun computeBestDiscount(
        childId: String,
        reward: RewardItem,
        discounts: List<DiscountCampaign>,
        todayKey: String = todayDateKey()
    ): DiscountedPrice {
        val eligible = discounts.filter { d ->
            d.active &&
                todayKey >= d.startDateKey &&
                todayKey <= d.endDateKey &&
                (d.targetChild == "all" || d.targetChild == childId) &&
                (reward.targetChild == "all" || reward.targetChild == childId)
        }
        val best = eligible.maxByOrNull { it.percent }
        if (best == null || best.percent <= 0L) {
            return DiscountedPrice(reward.pricePoints.toInt(), reward.pricePoints.toInt(), 0, null)
        }
        val pct = best.percent.toInt().coerceIn(1, 90)
        val multiplier = (100 - pct) / 100.0
        val finalPts = ceil(reward.pricePoints * multiplier).toInt().coerceAtLeast(1)
        return DiscountedPrice(reward.pricePoints.toInt(), finalPts, pct, best.title)
    }

    fun generateInviteCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val random = SecureRandom()
        return buildString(8) {
            append("JE")
            repeat(6) { append(chars[random.nextInt(chars.length)]) }
        }
    }

    fun childDisplayName(childId: String): String = when (childId) {
        CHILD_JAWA -> "جوى"
        CHILD_EMMA -> "إيما"
        else -> childId
    }

    fun targetLabel(target: String): String = when (target) {
        CHILD_JAWA -> "جوى فقط"
        CHILD_EMMA -> "إيما فقط"
        else -> "جوى وإيما"
    }

    fun upcomingBirthdayDateRange(childId: String): Pair<String, String> {
        val iso = if (childId == CHILD_JAWA) JAWA_BIRTH_ISO else EMMA_BIRTH_ISO
        val parts = iso.split("-")
        val month = (parts.getOrNull(1)?.toIntOrNull() ?: 1) - 1
        val day = parts.getOrNull(2)?.toIntOrNull() ?: 1
        val today = Calendar.getInstance()
        val cal = Calendar.getInstance().apply {
            set(today.get(Calendar.YEAR), month, day)
            if (before(today)) add(Calendar.YEAR, 1)
        }
        val start = todayDateKey(cal)
        return start to start
    }
}
