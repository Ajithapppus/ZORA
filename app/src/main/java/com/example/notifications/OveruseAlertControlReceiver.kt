package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.tracking.PendingSessionStore
import com.example.worker.AppOveruseAlertWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Handles direct "Turn Off" actions from the app overuse notification so alerts stay completely
 * disabled until the user explicitly turns them back on inside ORVI.
 */
class OveruseAlertControlReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != SomnaNotificationManager.ACTION_TURN_OFF_OVERUSE_ALERTS) return
        val appCtx = context.applicationContext
        AppOveruseAlertWorker.disableEverywhereSync(appCtx)

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                PendingSessionStore(appCtx).updateOveruseAlertSettings(enabled = false)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
