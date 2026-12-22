package com.localtouch.eventdnd

import android.app.AutomaticZenRule
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.service.notification.Condition
import android.service.notification.ZenPolicy

/**
 * The app owns one DND rule and only ever switches that rule. DND you turn on yourself, and
 * your other schedules, are separate, so the end of an event never cancels them.
 */
class DndRule(private val context: Context) {
    private val manager = context.getSystemService(NotificationManager::class.java)
    private val prefs = Prefs.of(context)

    val hasAccess: Boolean get() = manager.isNotificationPolicyAccessGranted

    /** Returns false if the rule has been switched off in the phone's DND settings. */
    fun set(active: Boolean): Boolean {
        val existingId = prefs.getString(Prefs.RULE_ID, null)
        val existing = existingId?.let(manager::getAutomaticZenRule)
        if (existing == null && !active) return true

        val id = if (existing != null) existingId else create()
        val state = if (active) Condition.STATE_TRUE else Condition.STATE_FALSE
        val summary = if (active) "Calendar event in progress" else "No event"
        manager.setAutomaticZenRuleState(
            id, Condition(CONDITION, summary, state, Condition.SOURCE_SCHEDULE)
        )
        return existing?.isEnabled ?: true
    }

    private fun create(): String {
        val rule = AutomaticZenRule.Builder("Calendar events", CONDITION)
            .setConfigurationActivity(ComponentName(context, MainActivity::class.java))
            .setType(AutomaticZenRule.TYPE_SCHEDULE_CALENDAR)
            .setTriggerDescription("During busy calendar events")
            .setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
            // Anything not set here follows the phone's own DND exceptions.
            .setZenPolicy(ZenPolicy.Builder().allowAlarms(true).allowMedia(true).build())
            .build()
        val id = manager.addAutomaticZenRule(rule)
        prefs.edit().putString(Prefs.RULE_ID, id).apply()
        return id
    }

    private companion object {
        val CONDITION: Uri = Uri.parse("condition://com.localtouch.eventdnd/event")
    }
}
