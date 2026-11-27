package com.terjaga.alarm.engine

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.terjaga.alarm.TerjagaApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val app = context.applicationContext as TerjagaApp
        CoroutineScope(Dispatchers.IO).launch {
            try {
                app.container.repository.rescheduleAll()
            } finally {
                pendingResult.finish()
            }
        }
    }
}
