package com.localtouch.eventdnd

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Runs when an event starts or ends, and after a restart, app update or clock change. */
class SyncReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Syncer.sync(context)
    }
}
