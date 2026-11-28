package com.example.util

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import java.util.concurrent.TimeUnit

/**
 * WorkManager worker that notifies the driver 10 minutes before their parking meter expires,
 * preventing municipal overstay fines in any city worldwide.
 */
class ParkingMeterReminderWorker(
    private val context: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        val areaName = inputData.getString(KEY_AREA_NAME) ?: "Area di Sosta"
        val streetName = inputData.getString(KEY_STREET_NAME) ?: "Posizione salvata"
        val minutesBefore = inputData.getInt(KEY_MINUTES_BEFORE, 10)

        ParkingNotificationService.sendParkingMeterReminderAlert(
            context = context,
            areaName = areaName,
            streetName = streetName,
            minutesRemaining = minutesBefore
        )
        return Result.success()
    }

    companion object {
        private const val TAG = "ParkingMeterWorker"
        const val UNIQUE_METER_WORK_NAME = "parkpulse_meter_expiry_reminder"
        const val KEY_AREA_NAME = "key_area_name"
        const val KEY_STREET_NAME = "key_street_name"
        const val KEY_MINUTES_BEFORE = "key_minutes_before"

        fun scheduleReminder(
            context: Context,
            areaName: String,
            streetName: String,
            expiryEpochMs: Long,
            leadTimeMinutes: Int = 10
        ) {
            try {
                ParkingNotificationService.createAllNotificationChannels(context)
                val now = System.currentTimeMillis()
                val triggerAtMs = expiryEpochMs - (leadTimeMinutes * 60_000L)
                val delayMs = (triggerAtMs - now).coerceAtLeast(15_000L)

                val data = workDataOf(
                    KEY_AREA_NAME to areaName,
                    KEY_STREET_NAME to streetName,
                    KEY_MINUTES_BEFORE to leadTimeMinutes
                )
                val request = OneTimeWorkRequestBuilder<ParkingMeterReminderWorker>()
                    .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
                    .setInputData(data)
                    .build()

                WorkManager.getInstance(context).enqueueUniqueWork(
                    UNIQUE_METER_WORK_NAME,
                    ExistingWorkPolicy.REPLACE,
                    request
                )
                Log.d(TAG, "Scheduled meter reminder for $areaName in ${delayMs / 1000}s")
            } catch (e: Exception) {
                Log.w(TAG, "Failed to schedule meter reminder: ${e.message}")
            }
        }

        fun cancelReminder(context: Context) {
            try {
                WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_METER_WORK_NAME)
            } catch (e: Exception) {
                Log.w(TAG, "Failed to cancel meter reminder: ${e.message}")
            }
        }
    }
}
