package com.localtouch.eventdnd

data class Event(
    val title: String,
    val begin: Long,
    val end: Long,
    val allDay: Boolean = false,
    val free: Boolean = false,
    val declined: Boolean = false,
    val cancelled: Boolean = false,
) {
    /** Edit this to change which events turn DND on. */
    val silencesPhone: Boolean
        get() = !allDay && !free && !declined && !cancelled && end > begin
}

/** What DND should be right now, and when to look again. */
data class Plan(val current: Event?, val upcoming: Event?, val nextCheck: Long)

object Planner {
    /** Look again at least this often, in case a calendar change was missed. */
    const val MAX_WAIT_MS = 6 * 60 * 60 * 1000L

    fun plan(events: List<Event>, now: Long): Plan {
        val relevant = events.filter { it.silencesPhone && it.end > now }
        // If events overlap, report the one that finishes last.
        val current = relevant.filter { it.begin <= now }.maxByOrNull { it.end }
        val upcoming = relevant.filter { it.begin > now }.minByOrNull { it.begin }
        val nextCheck = listOfNotNull(current?.end, upcoming?.begin, now + MAX_WAIT_MS).min()
        return Plan(current, upcoming, nextCheck)
    }
}
