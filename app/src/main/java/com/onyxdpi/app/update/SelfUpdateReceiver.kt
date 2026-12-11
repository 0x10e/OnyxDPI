package com.onyxdpi.app.update

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import android.widget.Toast
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed class SelfUpdateOutcome {
    data class PendingConfirmation(val confirmIntent: Intent) : SelfUpdateOutcome()
    data object Succeeded : SelfUpdateOutcome()
    data object Cancelled : SelfUpdateOutcome()
    data class Failed(val message: String) : SelfUpdateOutcome()
}

/**
 * Receives rootless PackageInstaller.Session commit callbacks.
 * Emits PendingConfirmation with the system confirmIntent so the foreground MainActivity
 * can launch it directly (bypassing Android 14+ BAL and Xiaomi/Samsung background popup blocks).
 */
class SelfUpdateReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent == null) return
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
        when (status) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                val confirmIntent: Intent? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(Intent.EXTRA_INTENT)
                }
                if (confirmIntent != null) {
                    _outcome.value = SelfUpdateOutcome.PendingConfirmation(confirmIntent)
                    // Only attempt receiver-side launch if app is not currently in foreground
                    if (!isActivityInForeground) {
                        confirmIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        try {
                            context.startActivity(confirmIntent)
                        } catch (_: Exception) {
                        }
                    }
                } else {
                    _outcome.value = SelfUpdateOutcome.Failed("Kurulum onay penceresi alınamadı")
                }
            }

            PackageInstaller.STATUS_SUCCESS -> {
                _outcome.value = SelfUpdateOutcome.Succeeded
                Toast.makeText(context, "OnyxDPI güncellendi", Toast.LENGTH_SHORT).show()
            }

            PackageInstaller.STATUS_FAILURE_ABORTED -> {
                _outcome.value = SelfUpdateOutcome.Cancelled
            }

            else -> {
                val msg = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)
                    ?.takeIf { it.isNotBlank() }
                    ?: "Güncelleme tamamlanamadı (kod: $status)"
                _outcome.value = SelfUpdateOutcome.Failed(msg)
            }
        }
    }

    companion object {
        const val ACTION_INSTALL_COMMIT = "com.onyxdpi.app.action.SELF_UPDATE_COMMIT"

        @Volatile
        var isActivityInForeground: Boolean = false

        private val _outcome = MutableStateFlow<SelfUpdateOutcome?>(null)
        val outcome: StateFlow<SelfUpdateOutcome?> = _outcome.asStateFlow()

        fun clearOutcome() {
            _outcome.value = null
        }
    }
}
