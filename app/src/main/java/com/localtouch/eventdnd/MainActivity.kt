package com.localtouch.eventdnd

import android.Manifest.permission.READ_CALENDAR
import android.annotation.SuppressLint
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.text.format.DateUtils
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import kotlin.concurrent.thread

class MainActivity : Activity() {
    private lateinit var updateButton: Button
    private lateinit var status: TextView
    private lateinit var calendarButton: Button
    private lateinit var dndButton: Button
    private lateinit var batteryButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val pad = (24 * resources.displayMetrics.density).toInt()
        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
        }

        column.addView(TextView(this).apply {
            setText(R.string.app_name)
            textSize = 28f
        })
        updateButton = Button(this).apply { visibility = View.GONE }
        column.addView(updateButton)
        @SuppressLint("UseSwitchCompatOrMaterialCode")
        val toggle = Switch(this).apply {
            text = "Turn on DND during events"
            textSize = 18f
            setPadding(0, pad, 0, pad)
            isChecked = Prefs.of(context).getBoolean(Prefs.ENABLED, false)
            setOnCheckedChangeListener { _, on ->
                Prefs.of(context).edit().putBoolean(Prefs.ENABLED, on).apply()
                refresh()
            }
        }
        column.addView(toggle)
        status = TextView(this).apply {
            textSize = 16f
            setPadding(0, 0, 0, pad)
        }
        column.addView(status)

        fun button(label: String, onClick: () -> Unit) = Button(this).apply {
            text = label
            setOnClickListener { onClick() }
            column.addView(this)
        }
        calendarButton = button("Allow calendar access") { requestCalendar() }
        dndButton = button("Allow Do Not Disturb access") {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
        }
        batteryButton = button("Allow running in the background") { requestBattery() }

        val version = packageManager.getPackageInfo(packageName, 0).versionName.orEmpty()
        column.addView(TextView(this).apply {
            text = "Version $version"
            setPadding(0, pad, 0, 0)
        })

        setContentView(ScrollView(this).apply {
            fitsSystemWindows = true
            addView(column)
        })

        thread {
            val update = UpdateChecker.check(version) ?: return@thread
            runOnUiThread { showUpdate(update) }
        }
    }

    internal fun showUpdate(update: Update) {
        updateButton.text = "Update to version ${update.version}"
        updateButton.setOnClickListener {
            try {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(update.downloadUrl)))
                Toast.makeText(this, "When the download finishes, open it to install.", Toast.LENGTH_LONG).show()
            } catch (_: ActivityNotFoundException) {
                Toast.makeText(this, "No web browser found.", Toast.LENGTH_LONG).show()
            }
        }
        updateButton.visibility = View.VISIBLE
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    override fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<String>, grantResults: IntArray,
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        // Once refused for good, Android shows no prompt, so open the app's settings instead.
        if (!Syncer.hasCalendarAccess(this) && !shouldShowRequestPermissionRationale(READ_CALENDAR)) {
            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri()))
        }
        refresh()
    }

    private fun refresh() {
        calendarButton.showIf(!Syncer.hasCalendarAccess(this))
        dndButton.showIf(!DndRule(this).hasAccess)
        batteryButton.showIf(
            !getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(packageName)
        )
        status.text = describe(Syncer.sync(this))
    }

    private fun describe(status: Status): String = when (status) {
        Status.Off -> "Off"
        Status.NeedsPermission -> "Grant the access below to get started."
        Status.CalendarUnavailable -> "Couldn't read the calendar. Will try again in 15 minutes."
        Status.RuleDisabled ->
            "The \"Calendar events\" rule is switched off in your phone's Do Not Disturb settings."
        is Status.Running -> {
            val (current, upcoming) = status.plan
            when {
                current != null -> "In an event until ${time(current.end)}: ${name(current)}"
                upcoming != null -> "Next: ${name(upcoming)} at ${time(upcoming.begin)}"
                else -> "No events in the next 24 hours."
            }
        }
    }

    private fun name(event: Event) = event.title.ifBlank { "(no title)" }

    private fun time(at: Long) = DateUtils.formatDateTime(
        this, at, DateUtils.FORMAT_SHOW_TIME or DateUtils.FORMAT_SHOW_WEEKDAY
    )

    private fun requestCalendar() = requestPermissions(arrayOf(READ_CALENDAR), 1)

    @SuppressLint("BatteryLife") // sideloaded personal app; Play Store policy doesn't apply
    private fun requestBattery() =
        startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, packageUri()))

    private fun packageUri() = Uri.fromParts("package", packageName, null)

    private fun View.showIf(show: Boolean) {
        visibility = if (show) View.VISIBLE else View.GONE
    }
}
