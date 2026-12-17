package com.example.data

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.metadata.Device
import androidx.health.connect.client.records.metadata.Metadata
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.time.TimeRangeFilter
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

enum class HealthConnectAvailability {
    AVAILABLE,
    UPDATE_REQUIRED,
    UNAVAILABLE,
    UNSUPPORTED_OS
}

data class HealthSyncSnapshot(
    val availability: HealthConnectAvailability,
    val permissionsGranted: Boolean,
    val todaySteps: Int,
    val todayActiveCalories: Int,
    val weeklyStepsByDate: Map<String, Int>,
    val sourceLabel: String
)

class HealthSyncManager(private val context: Context) {

    private val providerPackage = "com.google.android.apps.healthdata"

    val requiredPermissions: Set<String> = setOf(
        HealthPermission.getReadPermission(StepsRecord::class),
        HealthPermission.getWritePermission(StepsRecord::class),
        HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class),
        HealthPermission.getWritePermission(ExerciseSessionRecord::class)
    )

    fun checkAvailability(): HealthConnectAvailability {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return HealthConnectAvailability.UNSUPPORTED_OS
        }
        return try {
            when (HealthConnectClient.getSdkStatus(context, providerPackage)) {
                HealthConnectClient.SDK_AVAILABLE -> HealthConnectAvailability.AVAILABLE
                HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> HealthConnectAvailability.UPDATE_REQUIRED
                else -> HealthConnectAvailability.UNAVAILABLE
            }
        } catch (e: Exception) {
            Log.w(TAG, "Health Connect SDK status check failed", e)
            HealthConnectAvailability.UNAVAILABLE
        }
    }

    fun buildInstallOrUpdateIntent(): Intent {
        val uriString = "market://details?id=$providerPackage&url=healthconnect%3A%2F%2Fonboarding"
        return Intent(Intent.ACTION_VIEW).apply {
            data = Uri.parse(uriString)
        }
    }

    suspend fun hasAllPermissions(): Boolean {
        if (checkAvailability() != HealthConnectAvailability.AVAILABLE) return false
        return try {
            val client = HealthConnectClient.getOrCreate(context)
            val granted = client.permissionController.getGrantedPermissions()
            granted.containsAll(requiredPermissions)
        } catch (e: Exception) {
            Log.w(TAG, "Failed checking Health Connect permissions", e)
            false
        }
    }

    suspend fun readWeeklySnapshot(): HealthSyncSnapshot {
        val availability = checkAvailability()
        if (availability != HealthConnectAvailability.AVAILABLE) {
            return HealthSyncSnapshot(
                availability = availability,
                permissionsGranted = false,
                todaySteps = 0,
                todayActiveCalories = 0,
                weeklyStepsByDate = emptyMap(),
                sourceLabel = "Sensor local / registro manual"
            )
        }

        return try {
            val client = HealthConnectClient.getOrCreate(context)
            val granted = client.permissionController.getGrantedPermissions()
            if (!granted.containsAll(requiredPermissions)) {
                return HealthSyncSnapshot(
                    availability = availability,
                    permissionsGranted = false,
                    todaySteps = 0,
                    todayActiveCalories = 0,
                    weeklyStepsByDate = emptyMap(),
                    sourceLabel = "Health Connect (Google Fit) sin permisos"
                )
            }

            val zone = ZoneId.systemDefault()
            val weeklyMap = linkedMapOf<String, Int>()
            var todaySteps = 0
            var todayCalories = 0

            val days = VitaliaRepository.lastNDaysKeys(7)
            days.forEachIndexed { index, localDate ->
                val startInstant = localDate.atStartOfDay(zone).toInstant()
                val endInstant = if (index == days.lastIndex) {
                    Instant.now()
                } else {
                    localDate.plusDays(1).atStartOfDay(zone).toInstant()
                }
                if (endInstant.isAfter(startInstant)) {
                    val response = client.aggregate(
                        AggregateRequest(
                            metrics = setOf(
                                StepsRecord.COUNT_TOTAL,
                                ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL
                            ),
                            timeRangeFilter = TimeRangeFilter.between(startInstant, endInstant)
                        )
                    )
                    val steps = (response[StepsRecord.COUNT_TOTAL] ?: 0L).toInt()
                    val activeKcal = (response[ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL]?.inKilocalories ?: 0.0).toInt()
                    val key = localDate.toString()
                    weeklyMap[key] = steps
                    if (index == days.lastIndex) {
                        todaySteps = steps
                        todayCalories = activeKcal
                    }
                }
            }

            HealthSyncSnapshot(
                availability = availability,
                permissionsGranted = true,
                todaySteps = todaySteps,
                todayActiveCalories = todayCalories,
                weeklyStepsByDate = weeklyMap,
                sourceLabel = "Health Connect / Google Fit"
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed reading Health Connect aggregate metrics", e)
            HealthSyncSnapshot(
                availability = availability,
                permissionsGranted = false,
                todaySteps = 0,
                todayActiveCalories = 0,
                weeklyStepsByDate = emptyMap(),
                sourceLabel = "Sensor local / registro manual"
            )
        }
    }

    suspend fun writePhysioWorkoutSession(title: String, durationMinutes: Int): Boolean {
        if (checkAvailability() != HealthConnectAvailability.AVAILABLE) return false
        return try {
            val client = HealthConnectClient.getOrCreate(context)
            val granted = client.permissionController.getGrantedPermissions()
            if (!granted.contains(HealthPermission.getWritePermission(ExerciseSessionRecord::class))) {
                return false
            }
            val endTime = Instant.now()
            val startTime = endTime.minusSeconds(durationMinutes.coerceAtLeast(1) * 60L)
            val offset = ZoneOffset.systemDefault().rules.getOffset(startTime)
            val record = ExerciseSessionRecord(
                startTime = startTime,
                startZoneOffset = offset,
                endTime = endTime,
                endZoneOffset = offset,
                exerciseType = ExerciseSessionRecord.EXERCISE_TYPE_STRETCHING,
                title = title,
                metadata = Metadata.manualEntry(
                    device = Device(type = Device.TYPE_PHONE)
                )
            )
            client.insertRecords(listOf(record))
            true
        } catch (e: Exception) {
            Log.w(TAG, "Could not write physio session to Health Connect", e)
            false
        }
    }

    fun hasActivityRecognitionPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACTIVITY_RECOGNITION
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun observeDeviceStepSensor(): Flow<Int> = callbackFlow {
        if (!hasActivityRecognitionPermission()) {
            close()
            return@callbackFlow
        }
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val stepSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
        if (sensorManager == null || stepSensor == null) {
            close()
            return@callbackFlow
        }

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                val totalSinceBoot = event?.values?.firstOrNull()?.toInt() ?: return
                trySend(totalSinceBoot)
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        sensorManager.registerListener(listener, stepSensor, SensorManager.SENSOR_DELAY_UI)
        awaitClose { sensorManager.unregisterListener(listener) }
    }

    companion object {
        private const val TAG = "HealthSyncManager"
    }
}
