package com.example.utils

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.WeightEntryEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Calendar

data class BiweeklyWeighInSchedule(
    val enabled: Boolean = true,
    /** Persian weekday index: 0 = Saturday (شنبه) .. 6 = Friday (جمعه) */
    val weekdayIndex: Int = 0,
    val hour: Int = 9,
    val minute: Int = 0,
    val nextDueDateKey: String = "",
    val hasNotificationPermission: Boolean = true,
    val isDueNow: Boolean = false,
    val daysUntilNext: Int = 14
) {
    val persianWeekdayName: String
        get() = JalaliCalendar.WEEKDAY_NAMES.getOrElse(weekdayIndex.coerceIn(0, 6)) { "شنبه" }

    val englishWeekdayName: String
        get() = BiweeklyWeightScheduler.WEEKDAY_NAMES_EN.getOrElse(weekdayIndex.coerceIn(0, 6)) { "Saturday" }
}

/**
 * Pure, deterministic biweekly weigh-in date calculator (every 14 days anchored to the user's chosen weekday).
 */
object BiweeklyWeightScheduler {

    val WEEKDAY_NAMES_EN = listOf(
        "Saturday", "Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday"
    )

    val WEEKDAY_SHORT_EN = listOf(
        "Sa", "Su", "Mo", "Tu", "We", "Th", "Fr"
    )

    /**
     * Finds the exact occurrence of [weekdayIndex] (0=Sat..6=Fri) closest to [referenceDateKey] + 14 days
     * (within +11..+17 days). This keeps the biweekly rhythm locked to the user's chosen weekday
     * even if they weigh in 1-2 days late or early.
     */
    fun computeNextBiweeklyDueDate(weekdayIndex: Int, referenceDateKey: String): String {
        val targetWeekday = weekdayIndex.coerceIn(0, 6)
        for (offset in 11..17) {
            val candidate = JalaliCalendar.addDays(referenceDateKey, offset)
            if (JalaliCalendar.getPersianWeekdayIndex(candidate) == targetWeekday) {
                return candidate
            }
        }
        return JalaliCalendar.addDays(referenceDateKey, 14)
    }

    /**
     * Finds the next occurrence of [weekdayIndex] starting at [todayKey] + [minDaysAhead].
     */
    fun computeNextOccurrenceFromToday(
        weekdayIndex: Int,
        todayKey: String,
        minDaysAhead: Int = 1
    ): String {
        val targetWeekday = weekdayIndex.coerceIn(0, 6)
        for (offset in minDaysAhead..(minDaysAhead + 6)) {
            val candidate = JalaliCalendar.addDays(todayKey, offset)
            if (JalaliCalendar.getPersianWeekdayIndex(candidate) == targetWeekday) {
                return candidate
            }
        }
        return JalaliCalendar.addDays(todayKey, minDaysAhead)
    }

    /**
     * Returns true when biweekly weigh-in enforcement is enabled, the due date has arrived (or passed),
     * and the user has NOT yet recorded a weight entry on or after [nextDueDateKey].
     */
    fun isMandatoryCheckInDue(
        enabled: Boolean,
        nextDueDateKey: String,
        weightEntries: List<WeightEntryEntity>,
        todayKey: String = JalaliCalendar.getTodayDateKey()
    ): Boolean {
        if (!enabled || nextDueDateKey.isBlank()) return false
        if (todayKey < nextDueDateKey) return false
        return weightEntries.none { it.dateKey >= nextDueDateKey }
    }

    fun daysUntilNextWeighIn(
        nextDueDateKey: String,
        todayKey: String = JalaliCalendar.getTodayDateKey()
    ): Int {
        if (nextDueDateKey.isBlank()) return 0
        return JalaliCalendar.daysBetween(todayKey, nextDueDateKey).coerceAtLeast(0)
    }
}

/**
 * Persists the user's biweekly weigh-in schedule, schedules Play-Policy-compliant Android notifications
 * via AlarmManager.setAndAllowWhileIdle, and emits reactive state updates for Compose UI.
 */
class BiweeklyWeightReminderManager(private val context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _schedule = MutableStateFlow(readSchedule(emptyList()))
    val schedule: StateFlow<BiweeklyWeighInSchedule> = _schedule.asStateFlow()

    init {
        ensureNotificationChannel()
    }

    fun needsNotificationRuntimePermission(): Boolean {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    }

    fun isNotificationPermissionGranted(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(appContext).areNotificationsEnabled()
        }
    }

    fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val existing = nm.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "یادآور ثبت وزن دوهفتگی",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "یادآوری هر دو هفته یک‌بار برای ثبت وزن در کالری‌یار"
                    enableVibration(true)
                }
                nm.createNotificationChannel(channel)
            }
        }
    }

    fun initializeScheduleIfNeeded(
        weightEntries: List<WeightEntryEntity>,
        defaultWeekdayIndex: Int? = null
    ) {
        val todayKey = JalaliCalendar.getTodayDateKey()
        val savedDue = prefs.getString(KEY_NEXT_DUE_DATE, "").orEmpty()
        if (savedDue.isBlank()) {
            val weekday = defaultWeekdayIndex?.coerceIn(0, 6)
                ?: prefs.getInt(KEY_WEEKDAY, JalaliCalendar.getPersianWeekdayIndex(todayKey))
            val reference = weightEntries.maxByOrNull { it.dateKey }?.dateKey ?: todayKey
            val computedDue = BiweeklyWeightScheduler.computeNextBiweeklyDueDate(weekday, reference)
            val safeDue = if (computedDue <= todayKey) {
                BiweeklyWeightScheduler.computeNextOccurrenceFromToday(weekday, todayKey, minDaysAhead = 1)
            } else {
                computedDue
            }
            prefs.edit()
                .putBoolean(KEY_ENABLED, prefs.getBoolean(KEY_ENABLED, true))
                .putInt(KEY_WEEKDAY, weekday)
                .putString(KEY_NEXT_DUE_DATE, safeDue)
                .apply()
            if (prefs.getBoolean(KEY_ENABLED, true)) {
                scheduleAlarmForDate(safeDue, getHour(), getMinute())
            }
        } else if (prefs.getBoolean(KEY_ENABLED, true)) {
            scheduleAlarmForDate(savedDue, getHour(), getMinute())
        }
        refreshState(weightEntries)
    }

    fun configureOnOnboarding(weekdayIndex: Int, todayKey: String = JalaliCalendar.getTodayDateKey()) {
        val safeWeekday = weekdayIndex.coerceIn(0, 6)
        val nextDue = BiweeklyWeightScheduler.computeNextBiweeklyDueDate(safeWeekday, todayKey)
        prefs.edit()
            .putBoolean(KEY_ENABLED, true)
            .putInt(KEY_WEEKDAY, safeWeekday)
            .putInt(KEY_HOUR, DEFAULT_HOUR)
            .putInt(KEY_MINUTE, DEFAULT_MINUTE)
            .putString(KEY_NEXT_DUE_DATE, nextDue)
            .apply()
        scheduleAlarmForDate(nextDue, DEFAULT_HOUR, DEFAULT_MINUTE)
        refreshState(emptyList())
    }

    fun setWeekday(weekdayIndex: Int, weightEntries: List<WeightEntryEntity>) {
        val safeWeekday = weekdayIndex.coerceIn(0, 6)
        val todayKey = JalaliCalendar.getTodayDateKey()
        val lastWeightDate = weightEntries.maxByOrNull { it.dateKey }?.dateKey

        val newDue = if (lastWeightDate != null) {
            val biweeklyFromLast = BiweeklyWeightScheduler.computeNextBiweeklyDueDate(safeWeekday, lastWeightDate)
            if (biweeklyFromLast > todayKey) {
                biweeklyFromLast
            } else if (JalaliCalendar.daysBetween(lastWeightDate, todayKey) >= 14 &&
                JalaliCalendar.getPersianWeekdayIndex(todayKey) == safeWeekday
            ) {
                todayKey
            } else {
                BiweeklyWeightScheduler.computeNextOccurrenceFromToday(safeWeekday, todayKey, minDaysAhead = 1)
            }
        } else {
            BiweeklyWeightScheduler.computeNextBiweeklyDueDate(safeWeekday, todayKey)
        }

        prefs.edit()
            .putInt(KEY_WEEKDAY, safeWeekday)
            .putString(KEY_NEXT_DUE_DATE, newDue)
            .apply()

        if (prefs.getBoolean(KEY_ENABLED, true)) {
            scheduleAlarmForDate(newDue, getHour(), getMinute())
        }
        refreshState(weightEntries)
    }

    fun setEnabled(enabled: Boolean, weightEntries: List<WeightEntryEntity>) {
        prefs.edit().putBoolean(KEY_ENABLED, enabled).apply()
        if (enabled) {
            ensureScheduleHasValidDueDate(weightEntries)
            val due = prefs.getString(KEY_NEXT_DUE_DATE, "").orEmpty()
            if (due.isNotBlank()) {
                scheduleAlarmForDate(due, getHour(), getMinute())
            }
        } else {
            cancelAlarm()
        }
        refreshState(weightEntries)
    }

    /**
     * Called whenever the user saves a weight entry. If the logged date satisfies or advances
     * the current weigh-in cycle, advances nextDueDateKey by ~14 days to the chosen weekday
     * and reschedules the Android notification alarm.
     */
    fun onWeightLogged(loggedDateKey: String, updatedWeightEntries: List<WeightEntryEntity>) {
        val todayKey = JalaliCalendar.getTodayDateKey()
        val currentDue = prefs.getString(KEY_NEXT_DUE_DATE, "").orEmpty()
        val weekday = prefs.getInt(KEY_WEEKDAY, 0).coerceIn(0, 6)
        val enabled = prefs.getBoolean(KEY_ENABLED, true)

        val shouldAdvance = currentDue.isBlank() ||
            loggedDateKey >= currentDue ||
            loggedDateKey >= todayKey

        if (shouldAdvance) {
            val anchor = if (loggedDateKey > todayKey) loggedDateKey else todayKey
            val nextDue = BiweeklyWeightScheduler.computeNextBiweeklyDueDate(weekday, anchor)
            prefs.edit().putString(KEY_NEXT_DUE_DATE, nextDue).apply()
            if (enabled) {
                scheduleAlarmForDate(nextDue, getHour(), getMinute())
            }
        }
        refreshState(updatedWeightEntries)
    }

    fun refreshState(weightEntries: List<WeightEntryEntity>) {
        _schedule.value = readSchedule(weightEntries)
    }

    fun clearAll() {
        cancelAlarm()
        prefs.edit()
            .remove(KEY_ENABLED)
            .remove(KEY_WEEKDAY)
            .remove(KEY_HOUR)
            .remove(KEY_MINUTE)
            .remove(KEY_NEXT_DUE_DATE)
            .apply()
        _schedule.value = readSchedule(emptyList())
    }

    fun restoreFromBackup(
        enabled: Boolean,
        weekdayIndex: Int,
        nextDueDateKey: String,
        weightEntries: List<WeightEntryEntity>
    ) {
        val safeWeekday = weekdayIndex.coerceIn(0, 6)
        val resolvedDue = nextDueDateKey.ifBlank {
            val todayKey = JalaliCalendar.getTodayDateKey()
            val ref = weightEntries.maxByOrNull { it.dateKey }?.dateKey ?: todayKey
            BiweeklyWeightScheduler.computeNextBiweeklyDueDate(safeWeekday, ref)
        }
        prefs.edit()
            .putBoolean(KEY_ENABLED, enabled)
            .putInt(KEY_WEEKDAY, safeWeekday)
            .putString(KEY_NEXT_DUE_DATE, resolvedDue)
            .apply()
        if (enabled && resolvedDue.isNotBlank()) {
            scheduleAlarmForDate(resolvedDue, getHour(), getMinute())
        } else {
            cancelAlarm()
        }
        refreshState(weightEntries)
    }

    fun rescheduleFromPrefs() {
        if (!prefs.getBoolean(KEY_ENABLED, true)) return
        val due = prefs.getString(KEY_NEXT_DUE_DATE, "").orEmpty()
        if (due.isNotBlank()) {
            scheduleAlarmForDate(due, getHour(), getMinute())
        }
    }

    fun scheduleFollowUpTomorrow() {
        if (!prefs.getBoolean(KEY_ENABLED, true)) return
        val tomorrowKey = JalaliCalendar.addDays(JalaliCalendar.getTodayDateKey(), 1)
        scheduleAlarmForDate(tomorrowKey, getHour(), getMinute())
    }

    fun scheduleAlarmForDate(dateKey: String, hour: Int, minute: Int) {
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val g = JalaliCalendar.parseDateKey(dateKey)
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, g.year)
            set(Calendar.MONTH, g.month - 1)
            set(Calendar.DAY_OF_MONTH, g.day)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val now = System.currentTimeMillis()
        if (cal.timeInMillis <= now + 30_000L) {
            // If scheduled date/time already passed today, schedule next morning reminder at hour:minute
            cal.timeInMillis = now
            cal.set(Calendar.HOUR_OF_DAY, hour)
            cal.set(Calendar.MINUTE, minute)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            if (cal.timeInMillis <= now + 30_000L) {
                cal.add(Calendar.DAY_OF_MONTH, 1)
            }
        }

        val pendingIntent = buildReminderPendingIntent()
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    cal.timeInMillis,
                    pendingIntent
                )
            } else {
                alarmManager.set(
                    AlarmManager.RTC_WAKEUP,
                    cal.timeInMillis,
                    pendingIntent
                )
            }
        } catch (_: SecurityException) {
            // Fallback gracefully if manufacturer power policy restricts wakeup alarm
        }
    }

    fun cancelAlarm() {
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        alarmManager.cancel(buildReminderPendingIntent())
    }

    fun showReminderNotificationNow(isTest: Boolean = false): Boolean {
        ensureNotificationChannel()
        if (!isNotificationPermissionGranted()) return false

        val lang = AppLanguage.fromCode(prefs.getString("app_language", AppLanguage.FA.code))
        val weekdayIdx = prefs.getInt(KEY_WEEKDAY, 0).coerceIn(0, 6)
        val weekdayFa = JalaliCalendar.WEEKDAY_NAMES.getOrElse(weekdayIdx) { "شنبه" }
        val weekdayEn = BiweeklyWeightScheduler.WEEKDAY_NAMES_EN.getOrElse(weekdayIdx) { "Saturday" }

        val title = if (isTest) {
            trLang(lang, "تست یادآور ثبت وزن کالری‌یار ⚖️", "KaloriYar Weight Reminder Test ⚖️")
        } else {
            trLang(lang, "زمان ثبت وزن دوهفتگی رسید! ⚖️", "Biweekly Weigh-In Due Today! ⚖️")
        }
        val body = if (isTest) {
            trLang(
                lang,
                "عالی! اعلان‌ها فعال هستند. هر دو هفته روز $weekdayFa ساعت ۰۹:۰۰ برای ثبت وزن یادآوری دریافت می‌کنید.",
                "Notifications are working! You'll be reminded every 2 weeks on $weekdayEn at 09:00."
            )
        } else {
            trLang(
                lang,
                "امروز روز وزن‌کشی ($weekdayFa) است. برای به‌روزرسانی نمودار پیشرفت و گزارش هوش مصنوعی، وزن جدیدتان را ثبت کنید.",
                "It's your biweekly weigh-in day ($weekdayEn). Open KaloriYar to log your weight and update your trend chart."
            )
        }

        val openIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_WEIGH_IN, true)
        }
        val contentPendingIntent = PendingIntent.getActivity(
            appContext,
            NOTIFICATION_ID,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .build()

        return try {
            NotificationManagerCompat.from(appContext).notify(NOTIFICATION_ID, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    private fun ensureScheduleHasValidDueDate(weightEntries: List<WeightEntryEntity>) {
        val currentDue = prefs.getString(KEY_NEXT_DUE_DATE, "").orEmpty()
        if (currentDue.isBlank()) {
            val todayKey = JalaliCalendar.getTodayDateKey()
            val weekday = prefs.getInt(KEY_WEEKDAY, 0).coerceIn(0, 6)
            val reference = weightEntries.maxByOrNull { it.dateKey }?.dateKey ?: todayKey
            val computed = BiweeklyWeightScheduler.computeNextBiweeklyDueDate(weekday, reference)
            val safeDue = if (computed < todayKey) {
                BiweeklyWeightScheduler.computeNextOccurrenceFromToday(weekday, todayKey, minDaysAhead = 1)
            } else computed
            prefs.edit().putString(KEY_NEXT_DUE_DATE, safeDue).apply()
        }
    }

    private fun readSchedule(weightEntries: List<WeightEntryEntity>): BiweeklyWeighInSchedule {
        val todayKey = JalaliCalendar.getTodayDateKey()
        val enabled = prefs.getBoolean(KEY_ENABLED, true)
        val weekday = prefs.getInt(KEY_WEEKDAY, 0).coerceIn(0, 6)
        val hour = getHour()
        val minute = getMinute()
        val nextDue = prefs.getString(KEY_NEXT_DUE_DATE, "").orEmpty()
        val isDue = BiweeklyWeightScheduler.isMandatoryCheckInDue(
            enabled = enabled,
            nextDueDateKey = nextDue,
            weightEntries = weightEntries,
            todayKey = todayKey
        )
        val daysUntil = BiweeklyWeightScheduler.daysUntilNextWeighIn(nextDue, todayKey)
        return BiweeklyWeighInSchedule(
            enabled = enabled,
            weekdayIndex = weekday,
            hour = hour,
            minute = minute,
            nextDueDateKey = nextDue,
            hasNotificationPermission = isNotificationPermissionGranted(),
            isDueNow = isDue,
            daysUntilNext = daysUntil
        )
    }

    private fun getHour(): Int = prefs.getInt(KEY_HOUR, DEFAULT_HOUR).coerceIn(0, 23)
    private fun getMinute(): Int = prefs.getInt(KEY_MINUTE, DEFAULT_MINUTE).coerceIn(0, 59)

    private fun buildReminderPendingIntent(): PendingIntent {
        val intent = Intent(appContext, WeightReminderReceiver::class.java).apply {
            action = ACTION_BIWEEKLY_WEIGHT_REMINDER
        }
        return PendingIntent.getBroadcast(
            appContext,
            ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        private const val PREFS_NAME = "kaloriyar_prefs"
        private const val KEY_ENABLED = "biweekly_weighin_enabled"
        private const val KEY_WEEKDAY = "biweekly_weighin_weekday"
        private const val KEY_HOUR = "biweekly_weighin_hour"
        private const val KEY_MINUTE = "biweekly_weighin_minute"
        private const val KEY_NEXT_DUE_DATE = "biweekly_weighin_next_due_date"

        private const val DEFAULT_HOUR = 9
        private const val DEFAULT_MINUTE = 0

        const val CHANNEL_ID = "biweekly_weight_reminder"
        const val NOTIFICATION_ID = 4201
        const val ALARM_REQUEST_CODE = 4202
        const val ACTION_BIWEEKLY_WEIGHT_REMINDER = "com.example.ACTION_BIWEEKLY_WEIGHT_REMINDER"
        const val EXTRA_OPEN_WEIGH_IN = "extra_open_biweekly_weigh_in"
    }
}
