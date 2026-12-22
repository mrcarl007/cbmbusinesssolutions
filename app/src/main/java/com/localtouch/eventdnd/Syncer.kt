package com.localtouch.eventdnd

import android.Manifest.permission.READ_CALENDAR
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager.PERMISSION_GRANTED

sealed interface Status {
    data object Off : Status
    data object NeedsPermission : Status
    data object CalendarUnavailable : Status
    data object RuleDisabled : Status
    data class Running(val plan: Plan) : Status
}

/**
 * Makes DND match the calendar, then sets an alarm for the next time that could change.
 * Safe to call at any time and as often as you like.
 */
object Syncer {
    private const val RETRY_MS = 15 * 60 * 1000L

    fun hasCalendarAccess(context: Context) =
        context.checkSelfPermission(READ_CALENDAR) == PERMISSION_GRANTED

    fun sync(context: Context, now: Long = System.currentTimeMillis()): Status {
        val rule = DndRule(context)
        val enabled = Prefs.of(context).getBoolean(Prefs.ENABLED, false)

        if (!enabled || !rule.hasAccess || !hasCalendarAccess(context)) {
            if (rule.hasAccess) rule.set(false)
            alarms(context).cancel(alarmIntent(context))
            CalendarChangeJob.cancel(context)
            return if (enabled) Status.NeedsPermission else Status.Off
        }

        // Start watching before reading, so a change made in between isn't missed.
        CalendarChangeJob.schedule(context)

        val events = CalendarReader.read(context, now)
        if (events == null) {
            setAlarm(context, now + RETRY_MS)
            return Status.CalendarUnavailable
        }
        val plan = Planner.plan(events, now)
        setAlarm(context, plan.nextCheck)
        return if (rule.set(plan.current != null)) Status.Running(plan) else Status.RuleDisabled
    }

    private fun setAlarm(context: Context, at: Long) =
        alarms(context).setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, alarmIntent(context))

    private fun alarms(context: Context) = context.getSystemService(AlarmManager::class.java)

    private fun alarmIntent(context: Context) = PendingIntent.getBroadcast(
        context, 0, Intent(context, SyncReceiver::class.java),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )
}
