package com.echocycle.app.system

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.telephony.TelephonyManager
import com.echocycle.app.model.ChannelType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class CallStateReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != TelephonyManager.ACTION_PHONE_STATE_CHANGED) return
        val stateExtra = intent.getStringExtra(TelephonyManager.EXTRA_STATE) ?: return

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val wasRinging = prefs.getBoolean(KEY_WAS_RINGING, false)

        when (stateExtra) {
            TelephonyManager.EXTRA_STATE_RINGING -> {
                prefs.edit().putBoolean(KEY_WAS_RINGING, true).apply()
            }

            TelephonyManager.EXTRA_STATE_OFFHOOK,
            TelephonyManager.EXTRA_STATE_IDLE -> {
                if (wasRinging) {
                    prefs.edit().putBoolean(KEY_WAS_RINGING, false).apply()
                    val pendingResult = goAsync()
                    CoroutineScope(Dispatchers.IO).launch {
                        try {
                            delay(400L)
                            RotationCoordinator.rotateAfterEvent(
                                context = context.applicationContext,
                                channelType = ChannelType.CALL,
                                triggerSource = "Llamada"
                            )
                        } finally {
                            pendingResult.finish()
                        }
                    }
                }
            }
        }
    }

    companion object {
        private const val PREFS_NAME = "echocycle_call_state"
        private const val KEY_WAS_RINGING = "was_ringing"
    }
}
