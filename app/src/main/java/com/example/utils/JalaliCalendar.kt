package com.example.utils

import java.util.Calendar
import java.util.Locale

data class JalaliDate(
    val year: Int,
    val month: Int,
    val day: Int
)

data class GregorianDate(
    val year: Int,
    val month: Int,
    val day: Int
)

/**
 * Pure, dependency-free Gregorian <-> Jalali (Solar Hijri / Shamsi) calendar converter.
 * Based on the standard Kazimierz M. Borkowski / Jalaali algorithm.
 */
object JalaliCalendar {

    val MONTH_NAMES = listOf(
        "فروردین", "اردیبهشت", "خرداد",
        "تیر", "مرداد", "شهریور",
        "مهر", "آبان", "آذر",
        "دی", "بهمن", "اسفند"
    )

    val WEEKDAY_NAMES = listOf(
        "شنبه", "یکشنبه", "دوشنبه", "سه‌شنبه", "چهارشنبه", "پنجشنبه", "جمعه"
    )

    val WEEKDAY_SHORT = listOf(
        "ش", "ی", "د", "س", "چ", "پ", "ج"
    )

    fun gregorianToJalali(gy: Int, gm: Int, gd: Int): JalaliDate {
        val gdm = intArrayOf(0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334)
        val gy2 = if (gm > 2) gy + 1 else gy
        var days = 355666 + (365 * gy) + ((gy2 + 3) / 4) - ((gy2 + 99) / 100) + ((gy2 + 399) / 400) + gd + gdm[gm - 1]
        var jy = -1595 + (33 * (days / 12053))
        days %= 12053
        jy += 4 * (days / 1461)
        days %= 1461
        if (days > 365) {
            jy += (days - 1) / 365
            days = (days - 1) % 365
        }
        val jm: Int
        val jd: Int
        if (days < 186) {
            jm = 1 + (days / 31)
            jd = 1 + (days % 31)
        } else {
            jm = 7 + ((days - 186) / 30)
            jd = 1 + ((days - 186) % 30)
        }
        return JalaliDate(jy, jm, jd)
    }

    fun jalaliToGregorian(jy: Int, jm: Int, jd: Int): GregorianDate {
        val jyAdj = jy + 1595
        var days = -355668 + (365 * jyAdj) + ((jyAdj / 33) * 8) + (((jyAdj % 33) + 3) / 4) + jd +
            if (jm < 7) (jm - 1) * 31 else ((jm - 7) * 30) + 186
        var gy = 400 * (days / 146097)
        days %= 146097
        if (days > 36524) {
            gy += 100 * (--days / 36524)
            days %= 36524
            if (days >= 365) days++
        }
        gy += 4 * (days / 1461)
        days %= 1461
        if (days > 365) {
            gy += (days - 1) / 365
            days = (days - 1) % 365
        }
        var gd = days + 1
        val isLeap = (gy % 4 == 0 && gy % 100 != 0) || (gy % 400 == 0)
        val salA = intArrayOf(0, 31, if (isLeap) 29 else 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31)
        var gm = 1
        while (gm <= 12 && gd > salA[gm]) {
            gd -= salA[gm]
            gm++
        }
        return GregorianDate(gy, gm, gd)
    }

    fun isJalaliLeapYear(jy: Int): Boolean {
        val nextYearStart = jalaliToGregorian(jy + 1, 1, 1)
        val thisYearStart = jalaliToGregorian(jy, 1, 1)
        val c1 = Calendar.getInstance().apply { set(thisYearStart.year, thisYearStart.month - 1, thisYearStart.day, 12, 0, 0) }
        val c2 = Calendar.getInstance().apply { set(nextYearStart.year, nextYearStart.month - 1, nextYearStart.day, 12, 0, 0) }
        val diffDays = ((c2.timeInMillis - c1.timeInMillis) / (24L * 60L * 60L * 1000L)).toInt()
        return diffDays == 366
    }

    fun getJalaliMonthLength(jy: Int, jm: Int): Int = when {
        jm in 1..6 -> 31
        jm in 7..11 -> 30
        else -> if (isJalaliLeapYear(jy)) 30 else 29
    }

    fun getTodayDateKey(): String {
        val cal = Calendar.getInstance()
        return formatDateKey(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH))
    }

    fun formatDateKey(gy: Int, gm: Int, gd: Int): String {
        return String.format(Locale.US, "%04d-%02d-%02d", gy, gm, gd)
    }

    fun parseDateKey(dateKey: String): GregorianDate {
        val parts = dateKey.split("-")
        return if (parts.size == 3) {
            GregorianDate(
                parts[0].toIntOrNull() ?: 2026,
                parts[1].toIntOrNull() ?: 1,
                parts[2].toIntOrNull() ?: 1
            )
        } else {
            val cal = Calendar.getInstance()
            GregorianDate(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH))
        }
    }

    fun dateKeyToJalali(dateKey: String): JalaliDate {
        val g = parseDateKey(dateKey)
        return gregorianToJalali(g.year, g.month, g.day)
    }

    fun jalaliToDateKey(jy: Int, jm: Int, jd: Int): String {
        val g = jalaliToGregorian(jy, jm, jd)
        return formatDateKey(g.year, g.month, g.day)
    }

    fun addDays(dateKey: String, deltaDays: Int): String {
        val g = parseDateKey(dateKey)
        val cal = Calendar.getInstance().apply {
            set(g.year, g.month - 1, g.day, 12, 0, 0)
            add(Calendar.DAY_OF_MONTH, deltaDays)
        }
        return formatDateKey(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH))
    }

    /**
     * Returns Persian weekday index: 0 = Saturday (شنبه) ... 6 = Friday (جمعه)
     */
    fun getPersianWeekdayIndex(dateKey: String): Int {
        val g = parseDateKey(dateKey)
        val cal = Calendar.getInstance().apply {
            set(g.year, g.month - 1, g.day, 12, 0, 0)
        }
        return when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.SATURDAY -> 0
            Calendar.SUNDAY -> 1
            Calendar.MONDAY -> 2
            Calendar.TUESDAY -> 3
            Calendar.WEDNESDAY -> 4
            Calendar.THURSDAY -> 5
            Calendar.FRIDAY -> 6
            else -> 0
        }
    }

    fun formatFullPersianDate(dateKey: String): String {
        val j = dateKeyToJalali(dateKey)
        val weekday = WEEKDAY_NAMES[getPersianWeekdayIndex(dateKey)]
        val monthName = MONTH_NAMES.getOrElse(j.month - 1) { "" }
        return PersianTextUtils.toPersianDigits("$weekday ${j.day} $monthName ${j.year}")
    }

    fun formatShortPersianDate(dateKey: String): String {
        val j = dateKeyToJalali(dateKey)
        val monthName = MONTH_NAMES.getOrElse(j.month - 1) { "" }
        return PersianTextUtils.toPersianDigits("${j.day} $monthName")
    }

    fun formatNumericJalali(dateKey: String): String {
        val j = dateKeyToJalali(dateKey)
        return PersianTextUtils.toPersianDigits(
            String.format(Locale.US, "%04d/%02d/%02d", j.year, j.month, j.day)
        )
    }

    fun formatMonthYear(jy: Int, jm: Int): String {
        val monthName = MONTH_NAMES.getOrElse(jm - 1) { "" }
        return PersianTextUtils.toPersianDigits("$monthName $jy")
    }

    fun getLastNDaysKeys(days: Int, endDateKey: String = getTodayDateKey()): List<String> {
        return (days - 1 downTo 0).map { offset -> addDays(endDateKey, -offset) }
    }

    /**
     * Returns exact whole-day difference (endDateKey - startDateKey), immune to DST transitions.
     */
    fun daysBetween(startDateKey: String, endDateKey: String): Int {
        val s = parseDateKey(startDateKey)
        val e = parseDateKey(endDateKey)
        val utc = java.util.TimeZone.getTimeZone("UTC")
        val c1 = Calendar.getInstance(utc).apply {
            clear()
            set(s.year, s.month - 1, s.day, 12, 0, 0)
        }
        val c2 = Calendar.getInstance(utc).apply {
            clear()
            set(e.year, e.month - 1, e.day, 12, 0, 0)
        }
        return kotlin.math.round((c2.timeInMillis - c1.timeInMillis) / (24.0 * 60.0 * 60.0 * 1000.0)).toInt()
    }
}
