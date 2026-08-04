/*
 * Copyright (c) 2022-2025 Cyb3rKo
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.cyb3rko.flashdim.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.cyb3rko.flashdim.Camera
import com.cyb3rko.flashdim.R
import java.util.Timer
import java.util.TimerTask

class TimerService : Service() {

    private var timer: Timer? = null
    private var timerTask: TimerTask? = null
    private var remainingMillis: Long = 0
    private var lightLevel: Int = -1

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val duration = intent.getIntExtra(EXTRA_DURATION, 10)
                lightLevel = intent.getIntExtra(EXTRA_LEVEL, -1)
                startTimer(duration)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    startForeground(NOTIFICATION_ID, createNotification(duration))
                } else {
                    startForeground(NOTIFICATION_ID, createNotification(duration))
                }
            }
            ACTION_STOP -> {
                stopTimer()
                stopForeground(true)
                stopSelf()
            }
            ACTION_UPDATE -> {
                remainingMillis = intent.getLongExtra(EXTRA_REMAINING, 0)
                updateNotification()
            }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        stopTimer()
        turnOffLight()
    }

    private fun startTimer(durationMinutes: Int) {
        stopTimer()
        remainingMillis = durationMinutes * 60 * 1000L

        turnOnLight()

        timer = Timer(true)
        timerTask = object : TimerTask() {
            override fun run() {
                remainingMillis -= 1000
                if (remainingMillis <= 0) {
                    stopTimer()
                    turnOffLight()
                    stopForeground(true)
                    stopSelf()
                } else {
                    updateNotification()
                }
            }
        }
        timer?.scheduleAtFixedRate(timerTask, 1000, 1000)
    }

    private fun stopTimer() {
        timerTask?.cancel()
        timer?.cancel()
        timerTask = null
        timer = null
    }

    private fun turnOnLight() {
        try {
            Camera.sendLightLevel(this, lightLevel, true)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun turnOffLight() {
        try {
            Camera.sendLightLevel(this, -1, false)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.dialog_timer_notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            )
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    private fun createNotification(durationMinutes: Int): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(getString(R.string.dialog_timer_notification_title))
            .setContentText(getString(R.string.dialog_timer_notification_text, durationMinutes))
            .setSmallIcon(android.R.drawable.ic_lock_idle_charging)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .build()
    }

    private fun updateNotification() {
        val minutesRemaining = (remainingMillis / 1000 / 60).toInt()
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(getString(R.string.dialog_timer_notification_title))
            .setContentText(getString(R.string.dialog_timer_notification_text, minutesRemaining))
            .setSmallIcon(android.R.drawable.ic_lock_idle_charging)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .build()
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(NOTIFICATION_ID, notification)
    }

    companion object {
        const val ACTION_START = "com.cyb3rko.flashdim.TimerService.START"
        const val ACTION_STOP = "com.cyb3rko.flashdim.TimerService.STOP"
        const val ACTION_UPDATE = "com.cyb3rko.flashdim.TimerService.UPDATE"
        const val EXTRA_DURATION = "duration"
        const val EXTRA_LEVEL = "level"
        const val EXTRA_REMAINING = "remaining"
        const val CHANNEL_ID = "flashdim_timer_channel"
        const val NOTIFICATION_ID = 1001
    }
}
