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
            eventually("sample PDF opens") {
                var ready = false
                scenario.onActivity { activity -> ready = field<Boolean>(activity, "pageReady") }
                ready
            }
            scenario.onActivity { activity ->
                assertEquals("PDF Focus - Getting started", field<String>(activity,"documentTitle"))
                assertEquals(9, field<Int>(activity,"count"))
                activity.sliderPage(2)
            }
            eventually("page 3 detects blocks") {
                var ready = false
                scenario.onActivity { activity ->
                    ready = field<Boolean>(activity, "pageReady") && field<List<Int>>(activity,"order").isNotEmpty()
                }
                ready
            }
            // Give the relaid-out controls and the selection-number animation a frame.
            Thread.sleep(800)
            scenario.onActivity { activity ->
                val root = activity.window.decorView
                assertEquals("Page 3 of 9", activity.getString(R.string.page_of, 3, 9))
                assertNotNull(find(root, "Pages 3/9"))
                layoutAtWindowSize(root)
                val read = find(root, "Read (")!!
                assertTrue("Read is enabled with detected blocks", read.isEnabled)
                // CI can defer Android window traversal while the emulator has no focus.
                // Measure the already-attached real view tree at its window size for screenshots.
                assertTrue("Read has a size after layout", read.width > 0 && read.height > 0)
                shot(root, "en-sample")
                assertTrue("Read dispatches its click", read.performClick())
                assertTrue("Reader mode opens from the localized button", field<Boolean>(activity,"reading"))
                assertNotNull("English reading controls are present", find(root, "Page view"))
            }
            // In headless CI, drawing queues tile renders; only capture once they arrive.
            eventually("English PDF text renders in the reading view") {
                var rendered = false
                scenario.onActivity { activity ->
                    val view = field<ContinuousReaderView>(activity,"reader")
                    assertEquals(View.VISIBLE, view.visibility)
                    val root = activity.window.decorView
                    layoutAtWindowSize(root)
                    if (view.width > 0 && view.height > 0) {
                        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
                        view.draw(Canvas(bitmap))
                        try {
                            var darkPixels = 0
                            for (y in 8 until view.height * 3 / 4 step 4) {
                                for (x in view.width / 12 until view.width * 11 / 12 step 4) {
                                    val pixel = bitmap.getPixel(x,y)
                                    if ((pixel and 0xff) < 170 && ((pixel ushr 8) and 0xff) < 170 && ((pixel ushr 16) and 0xff) < 170) darkPixels++
                                }
                            }
                            rendered = darkPixels > 80
                        } finally { bitmap.recycle() }
                    }
                    if (rendered) shot(root, "en-reading")
                }
                rendered
            }
        }
        ActivityScenario.launch<TutorialActivity>(Intent(context, TutorialActivity::class.java)).use { scenario ->
            eventually("English tutorial detects its exercise") {
                var ready = false
                scenario.onActivity { activity -> ready = field<Int>(activity, "step") == 0 }
                ready
            }
            Thread.sleep(350)
            scenario.onActivity { activity ->
                layoutAtWindowSize(activity.window.decorView)
                assertEquals("Choose your blocks", field<TextView>(activity, "hintTitle").text)
                assertTrue("English exercise must detect blocks", field<List<Zone>>(activity, "zones").size >= 2)
                shot(activity.window.decorView, "en-tutorial")
            }
            for (heading in listOf("Remove with two fingers", "Zoom while reading", "Turn the page")) {
                scenario.onActivity { field<TextView>(it,"pass").performClick() }
                eventually("tutorial shows $heading") {
                    var shown = false
                    scenario.onActivity { shown = field<TextView>(it,"hintTitle").text == heading }
                    shown
                }
            }
            scenario.onActivity { assertEquals("Done", field<TextView>(it,"pass").text) }
        }
    }

    private fun eventually(message: String, check: () -> Boolean) {
        val end = System.currentTimeMillis() + 90_000
        while (System.currentTimeMillis() < end) {
            if (check()) return
            Thread.sleep(125)
        }
        fail(message)
    }

    @Suppress("UNCHECKED_CAST")
    private fun <T> field(activity: Any, name: String) = activity.javaClass.getDeclaredField(name)
        .apply { isAccessible = true }.get(activity) as T

    private fun find(view: View, label: String): Button? {
        if (view is Button && view.text.toString().startsWith(label)) return view
        if (view is ViewGroup) for (i in 0 until view.childCount) find(view.getChildAt(i), label)?.let { return it }
        return null
    }

    private fun layoutAtWindowSize(view: View) {
        assertTrue("Window has a measurable area", view.width > 0 && view.height > 0)
        val width = view.width
        val height = view.height
        view.forceLayout()
        view.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY))
        view.layout(0, 0, width, height)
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
