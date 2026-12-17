package com.example.data

import android.Manifest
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
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.concurrent.TimeUnit

val Context.vitaliaPrefs: DataStore<Preferences> by preferencesDataStore(name = "vitalia_prefs")

data class UserPreferencesState(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val waterReminderEnabled: Boolean = true,
    val waterIntervalHours: Int = 2,
    val workoutReminderEnabled: Boolean = true,
    val workoutHour: Int = 18,
    val workoutMinute: Int = 0,
    val cachedWaterRemainingMl: Int = 2500,
    val cachedGoalLabel: String = "Control Glucémico",
    val isGuestMode: Boolean = false,
    val coachPersona: CoachPersonaSettings = CoachPersonaSettings()
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val WATER_ENABLED = booleanPreferencesKey("water_reminder_enabled")
        val WATER_INTERVAL_HOURS = intPreferencesKey("water_interval_hours")
        val WORKOUT_ENABLED = booleanPreferencesKey("workout_reminder_enabled")
        val WORKOUT_HOUR = intPreferencesKey("workout_hour")
        val WORKOUT_MINUTE = intPreferencesKey("workout_minute")
        val WATER_REMAINING_ML = intPreferencesKey("water_remaining_ml")
        val GOAL_LABEL = stringPreferencesKey("goal_label")
        val STEP_BASELINE_DATE = stringPreferencesKey("step_baseline_date")
        val STEP_BASELINE_VAL = intPreferencesKey("step_baseline_val")
        val GUEST_MODE_ENABLED = booleanPreferencesKey("guest_mode_enabled")
        val LAST_WELCOME_UID = stringPreferencesKey("last_welcome_uid")
        val LAST_WELCOME_DATE = stringPreferencesKey("last_welcome_date")
        val LOCAL_GUEST_JSON = stringPreferencesKey("local_guest_json")
        val COACH_STYLE = stringPreferencesKey("coach_style")
        val COACH_INCLUDE_TARGETS = booleanPreferencesKey("coach_include_targets")
        val COACH_CUSTOM_OBJECTIVES = stringPreferencesKey("coach_custom_objectives")
        val COACH_EXTRA_NOTES = stringPreferencesKey("coach_extra_notes")
    }

    val preferencesFlow: Flow<UserPreferencesState> = context.vitaliaPrefs.data.map { prefs ->
        val style = CoachSupportStyle.fromRaw(prefs[Keys.COACH_STYLE])
        UserPreferencesState(
            themeMode = ThemeMode.fromRaw(prefs[Keys.THEME_MODE]),
            waterReminderEnabled = prefs[Keys.WATER_ENABLED] ?: true,
            waterIntervalHours = prefs[Keys.WATER_INTERVAL_HOURS] ?: 2,
            workoutReminderEnabled = prefs[Keys.WORKOUT_ENABLED] ?: true,
            workoutHour = prefs[Keys.WORKOUT_HOUR] ?: 18,
            workoutMinute = prefs[Keys.WORKOUT_MINUTE] ?: 0,
            cachedWaterRemainingMl = prefs[Keys.WATER_REMAINING_ML] ?: 2500,
            cachedGoalLabel = prefs[Keys.GOAL_LABEL] ?: "Control Glucémico",
            isGuestMode = prefs[Keys.GUEST_MODE_ENABLED] ?: false,
            coachPersona = CoachPersonaSettings(
                style = style,
                includeDailyTargets = prefs[Keys.COACH_INCLUDE_TARGETS] ?: true,
                customObjectives = prefs[Keys.COACH_CUSTOM_OBJECTIVES] ?: style.defaultObjectives,
                customExtraNotes = prefs[Keys.COACH_EXTRA_NOTES].orEmpty()
            )
        )
    }

    suspend fun updateCoachPersona(settings: CoachPersonaSettings) {
        context.vitaliaPrefs.edit {
            it[Keys.COACH_STYLE] = settings.style.name
            it[Keys.COACH_INCLUDE_TARGETS] = settings.includeDailyTargets
            it[Keys.COACH_CUSTOM_OBJECTIVES] = settings.customObjectives.trim().take(1200)
            it[Keys.COACH_EXTRA_NOTES] = settings.customExtraNotes.trim().take(500)
        }
    }

    suspend fun setGuestMode(enabled: Boolean) {
        context.vitaliaPrefs.edit { it[Keys.GUEST_MODE_ENABLED] = enabled }
    }

    suspend fun getLastWelcomeMarker(): Pair<String?, String?> {
        val prefs = context.vitaliaPrefs.data.first()
        return prefs[Keys.LAST_WELCOME_UID] to prefs[Keys.LAST_WELCOME_DATE]
    }

    suspend fun markWelcomeBackSeen(uid: String, dateKey: String) {
        context.vitaliaPrefs.edit {
            it[Keys.LAST_WELCOME_UID] = uid
            it[Keys.LAST_WELCOME_DATE] = dateKey
        }
    }

    suspend fun readLocalGuestJson(): String? {
        return context.vitaliaPrefs.data.first()[Keys.LOCAL_GUEST_JSON]
    }

    suspend fun saveLocalGuestJson(json: String) {
        context.vitaliaPrefs.edit { it[Keys.LOCAL_GUEST_JSON] = json }
    }

    suspend fun clearLocalGuestJson() {
        context.vitaliaPrefs.edit { it.remove(Keys.LOCAL_GUEST_JSON) }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.vitaliaPrefs.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun updateWaterReminder(enabled: Boolean, intervalHours: Int) {
        val safeHours = intervalHours.coerceIn(1, 6)
        context.vitaliaPrefs.edit {
            it[Keys.WATER_ENABLED] = enabled
            it[Keys.WATER_INTERVAL_HOURS] = safeHours
        }
        SmartReminderScheduler.scheduleOrCancelWater(context, enabled, safeHours)
    }

    suspend fun updateWorkoutReminder(enabled: Boolean, hour: Int, minute: Int) {
        val safeHour = hour.coerceIn(6, 22)
        val safeMin = minute.coerceIn(0, 59)
        context.vitaliaPrefs.edit {
            it[Keys.WORKOUT_ENABLED] = enabled
            it[Keys.WORKOUT_HOUR] = safeHour
            it[Keys.WORKOUT_MINUTE] = safeMin
        }
        SmartReminderScheduler.scheduleOrCancelWorkout(context, enabled, safeHour, safeMin)
    }

    suspend fun updateSmartReminderContext(waterRemainingMl: Int, goalLabel: String) {
        context.vitaliaPrefs.edit {
            it[Keys.WATER_REMAINING_ML] = waterRemainingMl.coerceAtLeast(0)
            it[Keys.GOAL_LABEL] = goalLabel
        }
    }

    suspend fun computeTodayStepsFromSensor(totalSinceBoot: Int): Int {
        val today = VitaliaRepository.todayDateKey()
        val prefs = context.vitaliaPrefs.data.first()
        val savedDate = prefs[Keys.STEP_BASELINE_DATE]
        var baseline = prefs[Keys.STEP_BASELINE_VAL] ?: totalSinceBoot
        if (savedDate != today || totalSinceBoot < baseline) {
            baseline = totalSinceBoot
            context.vitaliaPrefs.edit {
                it[Keys.STEP_BASELINE_DATE] = today
                it[Keys.STEP_BASELINE_VAL] = baseline
            }
        }
        return (totalSinceBoot - baseline).coerceAtLeast(0)
    }
}

object SmartReminderScheduler {
    const val CHANNEL_HYDRATION = "vitalia_hydration"
    const val CHANNEL_WORKOUT = "vitalia_workout"
    private const val WORK_WATER = "vitalia_water_reminder_work"
    private const val WORK_WORKOUT = "vitalia_workout_reminder_work"

    fun ensureNotificationChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val waterChannel = NotificationChannel(
                CHANNEL_HYDRATION,
                "Recordatorios de hidratación",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Alertas inteligentes según tu ingesta diaria de agua."
            }
            val workoutChannel = NotificationChannel(
                CHANNEL_WORKOUT,
                "Entrenamientos y fisioterapia",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Recordatorios personalizados para tu rutina física o rehabilitación."
            }
            manager.createNotificationChannel(waterChannel)
            manager.createNotificationChannel(workoutChannel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun scheduleOrCancelWater(context: Context, enabled: Boolean, intervalHours: Int) {
        ensureNotificationChannels(context)
        val wm = WorkManager.getInstance(context)
        if (!enabled) {
            wm.cancelUniqueWork(WORK_WATER)
            return
        }
        val req = PeriodicWorkRequestBuilder<ReminderWorker>(
            intervalHours.toLong().coerceAtLeast(1L),
            TimeUnit.HOURS
        )
            .setInitialDelay(intervalHours.toLong().coerceAtLeast(1L), TimeUnit.HOURS)
            .setInputData(Data.Builder().putString(ReminderWorker.KEY_TYPE, ReminderWorker.TYPE_WATER).build())
            .build()
        wm.enqueueUniquePeriodicWork(WORK_WATER, ExistingPeriodicWorkPolicy.UPDATE, req)
    }

    fun scheduleOrCancelWorkout(context: Context, enabled: Boolean, hour: Int, minute: Int) {
        ensureNotificationChannels(context)
        val wm = WorkManager.getInstance(context)
        if (!enabled) {
            wm.cancelUniqueWork(WORK_WORKOUT)
            return
        }
        val now = java.time.LocalDateTime.now()
        var target = now.withHour(hour).withMinute(minute).withSecond(0)
        if (!target.isAfter(now)) {
            target = target.plusDays(1)
        }
        val delayMinutes = java.time.Duration.between(now, target).toMinutes().coerceAtLeast(1L)
        val req = PeriodicWorkRequestBuilder<ReminderWorker>(24L, TimeUnit.HOURS)
            .setInitialDelay(delayMinutes, TimeUnit.MINUTES)
            .setInputData(Data.Builder().putString(ReminderWorker.KEY_TYPE, ReminderWorker.TYPE_WORKOUT).build())
            .build()
        wm.enqueueUniquePeriodicWork(WORK_WORKOUT, ExistingPeriodicWorkPolicy.UPDATE, req)
    }

    fun postNotificationNow(context: Context, type: String, remainingWaterMl: Int, goalLabel: String) {
        ensureNotificationChannels(context)
        if (!hasNotificationPermission(context)) return

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            type.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val (channelId, title, body, notifId) = if (type == ReminderWorker.TYPE_WATER) {
            val msg = if (remainingWaterMl > 0) {
                "Te faltan $remainingWaterMl ml para alcanzar tu meta diaria de hidratación."
            } else {
                "¡Meta de hidratación cumplida! Toma un sorbo suave para mantenerte óptimo."
            }
            Quad(CHANNEL_HYDRATION, "Hora de hidratarte · Vitalia", msg, 1001)
        } else {
            Quad(
                CHANNEL_WORKOUT,
                "Entreno & Fisioterapia · Vitalia",
                "Momento ideal para tu sesión diaria ($goalLabel) o estiramientos de recuperación.",
                1002
            )
        }

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(notifId, notification)
        } catch (_: SecurityException) {
            // Ignored gracefully if permission was revoked
        }
    }

    private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
}

class ReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val type = inputData.getString(KEY_TYPE) ?: TYPE_WATER
        val prefs = PreferencesRepository(applicationContext).preferencesFlow.first()
        SmartReminderScheduler.postNotificationNow(
            context = applicationContext,
            type = type,
            remainingWaterMl = prefs.cachedWaterRemainingMl,
            goalLabel = prefs.cachedGoalLabel
        )
        return Result.success()
    }

    companion object {
        const val KEY_TYPE = "reminder_type"
        const val TYPE_WATER = "water"
        const val TYPE_WORKOUT = "workout"
    }
}
