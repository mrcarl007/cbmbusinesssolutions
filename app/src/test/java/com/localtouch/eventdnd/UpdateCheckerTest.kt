package com.localtouch.eventdnd

import android.content.Intent
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.net.InetAddress
import java.net.ServerSocket
import kotlin.concurrent.thread

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class UpdateCheckerTest {
    private val apk = "https://github.com/o/r/releases/download/v1.10/event-dnd.apk"
    private fun release(url: String = apk) =
        """{"tag_name":"v1.10","assets":[{"name":"event-dnd.apk","browser_download_url":"$url"}]}"""

    @Test fun `compares versions as numbers`() {
        assertTrue(UpdateChecker.isNewer("1.10", "1.9"))
        assertTrue(UpdateChecker.isNewer("2.0", "1.9.9"))
        assertFalse(UpdateChecker.isNewer("1.2", "1.2"))
        assertFalse(UpdateChecker.isNewer("1.2.0", "1.2"))
        assertFalse(UpdateChecker.isNewer("1.1", "1.2"))
    }

    @Test fun `offers only newer versions from GitHub`() {
        assertEquals(Update("1.10", apk), UpdateChecker.parse(release(), "1.2"))
        assertNull(UpdateChecker.parse(release(), "1.10"))
        assertNull(UpdateChecker.parse(release("https://example.com/x.apk"), "1.2"))
    }

    @Test fun `fetches a release and stays quiet on errors`() {
        assertEquals("1.10", checkAgainst("200 OK", release())?.version)
        assertNull(checkAgainst("404 Not Found", "{}"))
        assertNull(checkAgainst("200 OK", "<html>"))
        assertNull(UpdateChecker.check("1.2", "http://127.0.0.1:1/")) // nothing listening
    }

    /** Runs a check against a local server that gives one fixed reply. */
    private fun checkAgainst(status: String, body: String): Update? =
        ServerSocket(0, 1, InetAddress.getByName("127.0.0.1")).use { server ->
            thread {
                server.accept().use { socket ->
                    val request = socket.getInputStream().bufferedReader()
                    while (!request.readLine().isNullOrEmpty()) Unit
                    socket.getOutputStream().write(
                        "HTTP/1.1 $status\r\nContent-Length: ${body.length}\r\nConnection: close\r\n\r\n$body"
                            .toByteArray()
                    )
                }
            }
            UpdateChecker.check("1.2", "http://127.0.0.1:${server.localPort}/")
        }

    @Test fun `update button appears and opens the download`() {
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        fun button() = buttons(activity.window.decorView)
            .firstOrNull { it.text.startsWith("Update to") && it.visibility == View.VISIBLE }
        assertNull(button())

        activity.showUpdate(Update("1.10", apk))
        button()!!.performClick()

        val intent = shadowOf(activity).nextStartedActivity
        assertEquals(Intent.ACTION_VIEW, intent.action)
        assertEquals(apk, intent.dataString)
    }

    private fun buttons(view: View): List<Button> = when (view) {
        is Button -> listOf(view)
        is ViewGroup -> (0 until view.childCount).flatMap { buttons(view.getChildAt(it)) }
        else -> emptyList()
    }
}
