package com.example.utils

import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

object PersianTextUtils {

    private val persianDigits = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')
    private val arabicDigits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')

    /**
     * Converts Persian (۰-۹) and Arabic (٠-٩) digits and decimal marks to ASCII English digits.
     */
    fun toEnglishDigits(input: String): String {
        if (input.isEmpty()) return input
        val sb = StringBuilder(input.length)
        for (ch in input) {
            val pIdx = persianDigits.indexOf(ch)
            if (pIdx >= 0) {
                sb.append(('0'.code + pIdx).toChar())
                continue
            }
            val aIdx = arabicDigits.indexOf(ch)
            if (aIdx >= 0) {
                sb.append(('0'.code + aIdx).toChar())
                continue
            }
            when (ch) {
                '٫', ',', '،', '/' -> sb.append('.')
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    /**
     * Converts ASCII digits to Persian digits for authentic Persian UI display.
     */
    fun toPersianDigits(input: String): String {
        if (input.isEmpty()) return input
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (ch in '0'..'9') {
                sb.append(persianDigits[ch - '0'])
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    /**
     * Filters numeric text input while seamlessly accepting Persian/Arabic numerals.
     */
    fun sanitizeNumericInput(input: String, allowDecimal: Boolean = true): String {
        val eng = toEnglishDigits(input)
        val sb = StringBuilder()
        var hasDot = false
        for (ch in eng) {
            if (ch in '0'..'9') {
                sb.append(ch)
            } else if (allowDecimal && ch == '.' && !hasDot) {
                hasDot = true
                sb.append('.')
            }
        }
        return sb.toString()
    }

    fun parseDoubleOrNull(input: String): Double? {
        return toEnglishDigits(input).trim().toDoubleOrNull()
    }

    fun parseIntOrNull(input: String): Int? {
        return toEnglishDigits(input).trim().toIntOrNull()
    }

    fun formatInt(value: Int): String = toPersianDigits(value.toString())

    fun formatDecimal(value: Double, decimals: Int = 1): String {
        val rounded = if (decimals == 0) {
            value.roundToInt().toString()
        } else {
            val formatted = String.format(Locale.US, "%.${decimals}f", value)
            if (formatted.endsWith(".0")) formatted.dropLast(2) else formatted
        }
        return toPersianDigits(rounded)
    }

    fun formatSignedWeightDelta(deltaKg: Double): String {
        val absVal = formatDecimal(abs(deltaKg), 1)
        return when {
            deltaKg < -0.05 -> "$absVal کیلو کاهش"
            deltaKg > 0.05 -> "$absVal کیلو افزایش"
            else -> "بدون تغییر"
        }
    }

    /**
     * Normalizes Persian/Arabic characters (ی/ي، ک/ك، أ/إ/آ/ا، ة/ه), removes diacritics and ZWNJ
     * for forgiving instant Persian search.
     */
    fun normalizePersian(input: String): String {
        if (input.isEmpty()) return ""
        val sb = StringBuilder(input.length)
        for (ch in input.lowercase(Locale.ROOT)) {
            when (ch) {
                'ي', 'ى', 'ئ' -> sb.append('ی')
                'ك' -> sb.append('ک')
                'أ', 'إ', 'آ' -> sb.append('ا')
                'ة', 'ۀ' -> sb.append('ه')
                'ؤ' -> sb.append('و')
                // Strip ZWNJ, Arabic tatweel, and diacritics (harakat)
                '\u200C', '\u200D', '\u0640',
                in '\u064B'..'\u065F', '\u0670' -> { /* skip */ }
                else -> sb.append(ch)
            }
        }
        return toEnglishDigits(sb.toString()).replace(Regex("\\s+"), " ").trim()
    }
}
