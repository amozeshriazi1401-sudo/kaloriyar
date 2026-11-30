package com.example.utils

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import com.example.data.ActivityLevel
import com.example.data.Gender
import com.example.data.MealType
import com.example.data.WeeklyPace
import com.example.viewmodel.AppTab
import java.util.Locale

enum class AppLanguage(val code: String, val nativeLabel: String) {
    FA("fa", "فارسی"),
    EN("en", "English");

    val isEnglish: Boolean get() = this == EN
    val isRtl: Boolean get() = this == FA

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code == code } ?: FA
    }
}

val LocalAppLanguage = compositionLocalOf { AppLanguage.FA }

@Composable
fun tr(fa: String, en: String): String {
    return if (LocalAppLanguage.current.isEnglish) en else fa
}

fun trLang(lang: AppLanguage, fa: String, en: String): String {
    return if (lang.isEnglish) en else fa
}

@Composable
fun fmtInt(value: Int): String {
    return if (LocalAppLanguage.current.isEnglish) value.toString()
    else PersianTextUtils.formatInt(value)
}

@Composable
fun fmtDec(value: Double, decimals: Int = 1): String {
    return if (LocalAppLanguage.current.isEnglish) {
        val raw = String.format(Locale.US, "%.${decimals}f", value)
        if (decimals > 0) raw.trimEnd('0').trimEnd('.') else raw
    } else {
        PersianTextUtils.formatDecimal(value, decimals)
    }
}

@Composable
fun formatLocalizedFullDate(dateKey: String): String {
    return if (LocalAppLanguage.current.isEnglish) {
        val g = JalaliCalendar.parseDateKey(dateKey)
        val months = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
        val m = months.getOrElse(g.month - 1) { "" }
        "$m ${g.day}, ${g.year}"
    } else {
        JalaliCalendar.formatFullPersianDate(dateKey)
    }
}

@Composable
fun formatLocalizedShortDate(dateKey: String): String {
    return if (LocalAppLanguage.current.isEnglish) {
        val g = JalaliCalendar.parseDateKey(dateKey)
        val months = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
        val m = months.getOrElse(g.month - 1) { "" }
        "$m ${g.day}"
    } else {
        JalaliCalendar.formatShortPersianDate(dateKey)
    }
}

fun AppTab.localizedLabel(lang: AppLanguage): String = if (lang.isEnglish) {
    when (this) {
        AppTab.DASHBOARD -> "Today"
        AppTab.FOOD -> "Food"
        AppTab.ACTIVITY -> "Activity"
        AppTab.ANALYTICS -> "Reports"
        AppTab.SETTINGS -> "Settings"
    }
} else label

fun MealType.localizedLabel(lang: AppLanguage): String = if (lang.isEnglish) {
    when (this) {
        MealType.BREAKFAST -> "Breakfast"
        MealType.LUNCH -> "Lunch"
        MealType.DINNER -> "Dinner"
        MealType.SNACK -> "Snack"
    }
} else label

fun Gender.localizedLabel(lang: AppLanguage): String = if (lang.isEnglish) {
    when (this) {
        Gender.FEMALE -> "Female"
        Gender.MALE -> "Male"
    }
} else label

fun WeeklyPace.localizedLabel(lang: AppLanguage): String = if (lang.isEnglish) {
    when (this) {
        WeeklyPace.MAINTAIN -> "Maintain"
        WeeklyPace.SLOW -> "0.25 kg/wk"
        WeeklyPace.MODERATE -> "0.5 kg/wk"
        WeeklyPace.FAST -> "0.75 kg/wk"
    }
} else label

fun ActivityLevel.localizedLabel(lang: AppLanguage): String = if (lang.isEnglish) {
    when (this) {
        ActivityLevel.SEDENTARY -> "Sedentary — Desk job, little or no exercise"
        ActivityLevel.LIGHT -> "Light — Walking or 1–3 light workouts/week"
        ActivityLevel.MODERATE -> "Moderate — 3–5 moderate workouts/week"
        ActivityLevel.ACTIVE -> "Active — 6–7 intense workouts/week"
        ActivityLevel.VERY_ACTIVE -> "Very Active — Daily athlete or heavy labor"
    }
} else "$label — $description"
