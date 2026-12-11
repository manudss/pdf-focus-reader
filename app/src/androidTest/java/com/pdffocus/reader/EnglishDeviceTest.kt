package com.pdffocus.reader

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class EnglishDeviceTest {
    @Test fun opensAndReadsTheLocalizedSampleAndExercises() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val intent = Intent(context, MainActivity::class.java)
        // Avoid the automatic re-opening of the tutorial while inspecting the main screen.
        context.getSharedPreferences("MainActivity", 0).edit().putBoolean("tutorialSeen", true).commit()
        File(context.filesDir, "current.pdf").delete()
        SessionStore(context).clear()
        ActivityScenario.launch<MainActivity>(intent).use { scenario ->
            scenario.onActivity { activity ->
                assertEquals("en", activity.resources.configuration.locales[0].language)
                val root = activity.window.decorView
                assertNotNull(find(root, "Open a PDF"))
                assertEquals("Change PDF", field<Button>(activity, "changePdfButton").contentDescription)
                shot(root, "en-welcome")
                find(root, "Try a sample PDF")!!.performClick()
            }
            eventually {
                var ready = false
                scenario.onActivity { activity -> ready = field<Boolean>(activity, "pageReady") }
                ready
            }
            scenario.onActivity { activity ->
                assertEquals("PDF Focus - Getting started", field<String>(activity,"documentTitle"))
                assertEquals(9, field<Int>(activity,"count"))
                activity.sliderPage(2)
            }
            eventually {
                var ready = false
                scenario.onActivity { activity ->
                    ready = field<Boolean>(activity, "pageReady") && field<List<Int>>(activity,"order").isNotEmpty()
                }
                ready
            }
            scenario.onActivity { activity ->
                val root = activity.window.decorView
                assertEquals("Page 3 of 9", activity.getString(R.string.page_of, 3, 9))
                assertNotNull(find(root, "Pages 3/9"))
                shot(root, "en-sample")
                find(root, "Read (")!!.performClick()
            }
            eventually {
                var open = false
                scenario.onActivity { activity ->
                    val reader = field<ContinuousReaderView>(activity, "reader")
                    open = reader.isShown && field<Boolean>(activity,"reading")
                }
                open
            }
            scenario.onActivity { activity -> shot(activity.window.decorView, "en-reading") }
        }
        ActivityScenario.launch<TutorialActivity>(Intent(context, TutorialActivity::class.java)).use { scenario ->
            eventually {
                var ready = false
                scenario.onActivity { activity -> ready = field<Int>(activity, "step") == 0 }
                ready
            }
            scenario.onActivity { activity ->
                assertEquals("Choose your blocks", field<TextView>(activity, "hintTitle").text)
                assertTrue("English exercise must detect blocks", field<List<Zone>>(activity, "zones").size >= 2)
                shot(activity.window.decorView, "en-tutorial")
            }
            for (heading in listOf("Remove with two fingers", "Zoom while reading", "Turn the page")) {
                scenario.onActivity { field<TextView>(it,"pass").performClick() }
                eventually {
                    var shown = false
                    scenario.onActivity { shown = field<TextView>(it,"hintTitle").text == heading }
                    shown
                }
            }
            scenario.onActivity { assertEquals("Done", field<TextView>(it,"pass").text) }
        }
    }

    private fun eventually(check: () -> Boolean) {
        val end = System.currentTimeMillis() + 90_000
        while (System.currentTimeMillis() < end) {
            if (check()) return
            Thread.sleep(125)
        }
        fail("The expected reader state did not appear")
    }

    @Suppress("UNCHECKED_CAST")
    private fun <T> field(activity: Any, name: String) = activity.javaClass.getDeclaredField(name)
        .apply { isAccessible = true }.get(activity) as T

    private fun find(view: View, label: String): Button? {
        if (view is Button && view.text.toString().startsWith(label)) return view
        if (view is ViewGroup) for (i in 0 until view.childCount) find(view.getChildAt(i), label)?.let { return it }
        return null
    }

    private fun shot(view: View, name: String) {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        val dir = File(context.getExternalFilesDir(null), "screenshots").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
    }
}
