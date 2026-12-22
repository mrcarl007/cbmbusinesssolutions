package com.localtouch.eventdnd

import android.content.ContentUris
import android.content.Context
import android.provider.CalendarContract.Attendees
import android.provider.CalendarContract.Instances

object CalendarReader {
    private const val LOOK_AHEAD_MS = 24 * 60 * 60 * 1000L

    private val COLUMNS = arrayOf(
        Instances.TITLE,
        Instances.BEGIN,
        Instances.END,
        Instances.ALL_DAY,
        Instances.AVAILABILITY,
        Instances.SELF_ATTENDEE_STATUS,
        Instances.STATUS,
    )

    /** Events from now to 24 hours ahead, or null if the calendar can't be read at the moment. */
    fun read(context: Context, now: Long): List<Event>? {
        val uri = Instances.CONTENT_URI.buildUpon().let {
            ContentUris.appendId(it, now)
            ContentUris.appendId(it, now + LOOK_AHEAD_MS)
            it.build()
        }
        // Only calendars that are switched on in the calendar app.
        val cursor = context.contentResolver
            .query(uri, COLUMNS, "${Instances.VISIBLE} = 1", null, null) ?: return null
        return cursor.use { c ->
            buildList {
                while (c.moveToNext()) {
                    add(
                        Event(
                            title = c.getString(0).orEmpty(),
                            begin = c.getLong(1),
                            end = c.getLong(2),
                            allDay = c.getInt(3) == 1,
                            free = c.getInt(4) == Instances.AVAILABILITY_FREE,
                            declined = c.getInt(5) == Attendees.ATTENDEE_STATUS_DECLINED,
                            cancelled = c.getInt(6) == Instances.STATUS_CANCELED,
                        )
                    )
                }
            }
        }
    }
}
