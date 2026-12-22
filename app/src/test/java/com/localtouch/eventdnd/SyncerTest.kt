package com.localtouch.eventdnd

import android.Manifest.permission.READ_CALENDAR
import android.app.AlarmManager
import android.app.Application
import android.app.NotificationManager
import android.app.job.JobScheduler
import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.provider.CalendarContract
import android.provider.CalendarContract.Instances
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SyncerTest {
    private val app: Application = RuntimeEnvironment.getApplication()
    private val manager = app.getSystemService(NotificationManager::class.java)
    private val alarms = shadowOf(app.getSystemService(AlarmManager::class.java))
    private val now = 1_800_000_000_000L

    @Before fun setUp() {
        FakeCalendar.rows = emptyList()
        Robolectric.buildContentProvider(FakeCalendar::class.java).create(CalendarContract.AUTHORITY)
        shadowOf(app).grantPermissions(READ_CALENDAR)
        shadowOf(manager).setNotificationPolicyAccessGranted(true)
        Prefs.of(app).edit().putBoolean(Prefs.ENABLED, true).commit()
    }

    private fun running(at: Long) = (Syncer.sync(app, at) as Status.Running).plan
    private fun nextAlarm() = alarms.peekNextScheduledAlarm()?.triggerAtMs

    @Test fun `follows an event from before it starts to after it ends`() {
        FakeCalendar.rows = listOf(listOf("Standup", now + 1000, now + 5000, 0, 0, 1, 1))

        assertNull(running(now).current)
        assertEquals(now + 1000, nextAlarm())
        assertTrue(manager.automaticZenRules.isEmpty())

        assertEquals("Standup", running(now + 1000).current?.title)
        assertEquals(now + 5000, nextAlarm())
        assertEquals(1, manager.automaticZenRules.size)

        assertNull(running(now + 5000).current)
        assertEquals("the rule is reused, not duplicated", 1, manager.automaticZenRules.size)
    }

    @Test fun `reads the ignore flags from the right calendar columns`() {
        FakeCalendar.rows = listOf(
            listOf("all day", now, now + 5000, 1, 0, 1, 1),
            listOf("free", now, now + 5000, 0, Instances.AVAILABILITY_FREE, 1, 1),
            listOf("declined", now, now + 5000, 0, 0, 2, 1),
            listOf("cancelled", now, now + 5000, 0, 0, 1, Instances.STATUS_CANCELED),
        )
        assertNull(running(now).current)
    }

    @Test fun `watches for calendar changes while on and stops when off`() {
        val jobs = app.getSystemService(JobScheduler::class.java)
        Syncer.sync(app, now)
        assertEquals(1, jobs.allPendingJobs.size)
        assertNotNull(nextAlarm())

        Prefs.of(app).edit().putBoolean(Prefs.ENABLED, false).commit()
        assertEquals(Status.Off, Syncer.sync(app, now))
        assertTrue(jobs.allPendingJobs.isEmpty())
        assertNull(nextAlarm())
    }

    @Test fun `asks for permission instead of crashing`() {
        shadowOf(app).denyPermissions(READ_CALENDAR)
        assertEquals(Status.NeedsPermission, Syncer.sync(app, now))
        shadowOf(manager).setNotificationPolicyAccessGranted(false)
        assertEquals(Status.NeedsPermission, Syncer.sync(app, now))
    }

    @Test fun `main screen opens`() {
        Robolectric.buildActivity(MainActivity::class.java).setup()
    }
}

class FakeCalendar : ContentProvider() {
    override fun onCreate() = true
    override fun query(
        uri: Uri, projection: Array<String>?, selection: String?, args: Array<String>?, sort: String?,
    ): Cursor = MatrixCursor(projection!!).apply { rows.forEach { addRow(it) } }

    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, args: Array<String>?) = 0
    override fun update(uri: Uri, v: ContentValues?, s: String?, a: Array<String>?) = 0

    companion object { var rows: List<List<Any>> = emptyList() }
}
