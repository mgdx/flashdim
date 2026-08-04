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

package com.cyb3rko.flashdim.modals

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.FragmentActivity
import com.cyb3rko.flashdim.Camera
import com.cyb3rko.flashdim.R
import com.cyb3rko.flashdim.databinding.DialogTimerBinding
import com.cyb3rko.flashdim.service.TimerService
import com.cyb3rko.flashdim.utils.disable
import com.cyb3rko.flashdim.utils.enable
import com.google.android.material.R as MaterialR
import com.google.android.material.dialog.MaterialAlertDialogBuilder

internal object TimerDialog {
    private var nakedBinding: DialogTimerBinding? = null
    private val binding get() = nakedBinding!!
    private var dialog: AlertDialog? = null
    private var isRunning = false
    private var onStartCallback: ((duration: Int, level: Int) -> Unit)? = null
    private var onStopCallback: (() -> Unit)? = null

    fun show(
        context: Context,
        level: Int,
        onStart: (duration: Int, level: Int) -> Unit,
        onStop: () -> Unit
    ) {
        onStartCallback = onStart
        onStopCallback = onStop

        nakedBinding = DialogTimerBinding.inflate((context as FragmentActivity).layoutInflater)

        binding.startButton.setOnClickListener {
            val input = binding.numberInputText.text.toString()
            if (!validateInput(input)) {
                binding.numberInputLayout.error = context.getString(R.string.dialog_timer_error)
                return@setOnClickListener
            }
            binding.numberInputLayout.error = null

            val duration = input.toInt()
            it.disable()
            binding.stopButton.enable()
            isRunning = true

            startTimerService(context, duration, level)
            onStartCallback?.invoke(duration, level)
        }

        binding.stopButton.setOnClickListener {
            stopTimerService(context)
            it.disable()
            binding.startButton.enable()
            isRunning = false
            onStopCallback?.invoke()
        }

        dialog = MaterialAlertDialogBuilder(
            context,
            MaterialR.style.ThemeOverlay_Material3_MaterialAlertDialog_Centered
        )
            .setIcon(android.R.drawable.ic_lock_idle_charging)
            .setTitle(R.string.dialog_timer_title)
            .setView(binding.root)
            .setOnCancelListener {
                if (isRunning) {
                    stopTimerService(context)
                }
                nakedBinding = null
                onStopCallback?.invoke()
            }
            .create()
        dialog?.show()
    }

    fun stop() {
        dialog?.dismiss()
        dialog = null
        nakedBinding = null
        isRunning = false
    }

    fun isRunning(): Boolean = isRunning

    private fun startTimerService(context: Context, duration: Int, level: Int) {
        val intent = Intent(context, TimerService::class.java).apply {
            action = TimerService.ACTION_START
            putExtra(TimerService.EXTRA_DURATION, duration)
            putExtra(TimerService.EXTRA_LEVEL, level)
        }
        // Since Android 12, use startService() + startForeground() within 5 seconds
        context.startService(intent)
    }

    private fun stopTimerService(context: Context) {
        val intent = Intent(context, TimerService::class.java).apply {
            action = TimerService.ACTION_STOP
        }
        context.stopService(intent)
    }

    private fun validateInput(input: String): Boolean {
        if (input.isEmpty()) return false
        val value = input.toIntOrNull() ?: return false
        return value in 1..60
    }
}
