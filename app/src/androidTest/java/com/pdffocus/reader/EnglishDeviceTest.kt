package com.pdffocus.reader

import android.app.Dialog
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
                val canvas = field<PageCanvas>(activity, "canvas")
                val detectedOrder = ReadingLayout.ordered(canvas.zones, canvas.selection)
                assertEquals(PageMode.AUTO, field<PageMode>(activity, "pageMode"))
                assertSampleArticleOrder(detectedOrder)
                // The site shows a reader selecting the articles, not the printed instructions.
                // Deselect the title/masthead and exercise-card blocks through the ordinary tap handler.
                detectedOrder.filterNot(::isSampleArticleBlock).forEach { canvas.onZoneTap!!.invoke(it) }
                assertSampleArticleOrder(ReadingLayout.ordered(canvas.zones, canvas.selection))
                canvas.finishSelectionReveal()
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
                    if (rendered) shot(root, "en-reading-auto-evidence")
                }
                rendered
            }
            // Store captures: menu sheet and move-block mode, in English, on the same page.
            scenario.onActivity { activity ->
                assertTrue("Page view exits reading", find(activity.window.decorView, "Page view")!!.performClick())
            }
            eventually("page view is back") {
                var back = false
                scenario.onActivity { back = !field<Boolean>(it, "reading") }
                back
            }
            scenario.onActivity { activity -> find(activity.window.decorView, "Menu")!!.performClick() }
            eventually("menu sheet opens") {
                var open = false
                scenario.onActivity { open = field<Dialog?>(it, "menuDialog") != null }
                open
            }
            scenario.onActivity { activity ->
                val dialog = field<Dialog>(activity, "menuDialog")
                val view = dialog.window!!.decorView
                layoutDialog(view, activity.window.decorView)
                assertTrue("English menu entries are present", hasText(view, "Open another PDF") && hasText(view, "Replay tutorial"))
                shot(view, "en-menu")
                dialog.dismiss()
            }
            scenario.onActivity { activity ->
                assertEquals(PageMode.AUTO, field<PageMode>(activity, "pageMode"))
                val zones = field<List<Zone>>(activity, "zones")
                val order = field<List<Int>>(activity, "order")
                assertSampleArticleOrder(ReadingLayout.ordered(zones, order))
                val first = zones.first { it.id == order.first() }
                activity.javaClass.getDeclaredMethod("beginMove", Zone::class.java).apply { isAccessible = true }.invoke(activity, first)
            }
            Thread.sleep(600)
            scenario.onActivity { activity ->
                val root = activity.window.decorView
                layoutAtWindowSize(root)
                val canvas = field<PageCanvas>(activity, "canvas")
                assertTrue(canvas.moveMode)
                assertSampleArticleOrder(ReadingLayout.ordered(canvas.zones, canvas.selection))
                shot(root, "en-move")
                assertTrue("Cancel leaves move mode", find(root, "Cancel")!!.performClick())
            }
            // Show a carefully framed sample column, as a reader can do with Add.
            scenario.onActivity { activity ->
                setReadingFrames(activity, listOf(Zone(101, Box(.069f,.251f,.483f,.563f),Kind.TEXT,manual=true)))
                assertTrue(find(activity.window.decorView, "Read (")!!.performClick())
            }
            eventually("the framed newspaper column renders") {
                var rendered = false
                scenario.onActivity { activity -> rendered = captureReading(activity, "en-reading") }
                rendered
            }
            scenario.onActivity { assertTrue(find(it.window.decorView, "Page view")!!.performClick()) }
            // Store captures: the fictional comic page, prepared and read in English.
            scenario.onActivity { it.sliderPage(6) }
            eventually("comic page loads") {
                var ready = false
                scenario.onActivity {
                    ready = field<Boolean>(it, "pageReady") && field<Int>(it, "page") == 6 &&
                        !field<Boolean>(it, "busy") && !field<Boolean>(it, "detecting")
                }
                ready
            }
            scenario.onActivity { find(it.window.decorView, "Comics")!!.performClick() }
            eventually("comics preview opens") {
                var shown = false
                scenario.onActivity { shown = field<Dialog?>(it, "modePreviewDialog") != null }
                shown
            }
            eventually("comics preview proposes panels") {
                var enabled = false
                scenario.onActivity { activity ->
                    val dialog = field<Dialog>(activity, "modePreviewDialog")
                    enabled = find(dialog.window!!.decorView, "Apply")?.isEnabled == true
                }
                enabled
            }
            scenario.onActivity { activity ->
                val dialog = field<Dialog>(activity, "modePreviewDialog")
                find(dialog.window!!.decorView, "Apply")!!.performClick()
            }
            eventually("comic panels applied") {
                var ready = false
                scenario.onActivity {
                    ready = field<Boolean>(it, "pageReady") && field<List<Int>>(it, "order").isNotEmpty() &&
                        field<PageMode>(it, "pageMode") == PageMode.COMIC
                }
                ready
            }
            Thread.sleep(800)
            scenario.onActivity { activity ->
                val root = activity.window.decorView
                // Show the six illustrated panels framed by hand, without including the exercise header or footer.
                val panels = (0..5).map { i ->
                    val x = (42 + (i % 2) * 263) / 595f
                    val y = (158 + (i / 2) * 194) / 842f
                    Zone(101 + i, Box(x, y, x + 248 / 595f, y + 174 / 842f), Kind.IMAGE, manual=true, panel=true)
                }
                activity.javaClass.getDeclaredField("autoProposed").apply { isAccessible = true }.setBoolean(activity, false)
                activity.javaClass.getDeclaredField("orderTouched").apply { isAccessible = true }.setBoolean(activity, true)
                setReadingFrames(activity, panels)
                assertEquals(panels.map { it.id }, field<PageCanvas>(activity, "canvas").selection)
                layoutAtWindowSize(root)
                shot(root, "en-comic-setup")
                val read = find(root, "Read (")!!
                assertTrue("Read is enabled with comic panels", read.isEnabled)
                assertTrue("Read dispatches its click", read.performClick())
                assertTrue("Comic reading mode opens", field<Boolean>(activity, "reading"))
            }
            eventually("English comic panels render in the reading view") {
                var rendered = false
                scenario.onActivity { activity -> rendered = captureReading(activity, "en-comic-reading") }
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

    // Normalized bounds of the exercise body in getting-started.pdf, page 3.
    // Ignore the exercise heading, newspaper masthead and "Try it" card below the articles.
    private fun isSampleArticleBlock(z: Zone): Boolean =
        z.kind == Kind.TEXT && z.box.top in .20f.. .70f && z.box.bottom >= .27f

    private fun assertSampleArticleOrder(reading: List<Zone>) {
        val body = reading.filter(::isSampleArticleBlock)
        val left = body.filter { it.box.right <= .49f }
        val right = body.filter { it.box.left >= .50f }
        assertTrue("The real demo has multiple left-column blocks", left.size >= 2)
        assertTrue("The final paragraph of the left article is detected", left.any { it.box.bottom >= .60f })
        assertTrue("The first right article is detected", right.any { it.box.top < .42f })
        assertTrue("The second right article is detected", right.any { it.box.top >= .42f })
        assertTrue("Finish the left article before starting either right article",
            body.indexOf(left.last()) < body.indexOf(right.first()))
        assertEquals("Read both right articles from top to bottom", right.sortedBy { it.box.top }, right)
    }

    private fun setReadingFrames(activity: MainActivity, zones: List<Zone>) {
        for ((name, value) in listOf("zones" to zones, "order" to zones.map { it.id }, "scrollPosition" to 0)) {
            activity.javaClass.getDeclaredField(name).apply { isAccessible = true }.set(activity, value)
        }
        activity.javaClass.getDeclaredMethod("sync", Boolean::class.javaPrimitiveType!!)
            .apply { isAccessible = true }.invoke(activity, false)
    }

    private fun captureReading(activity: MainActivity, name: String): Boolean {
        val view = field<ContinuousReaderView>(activity, "reader")
        assertEquals(View.VISIBLE, view.visibility)
        val root = activity.window.decorView
        layoutAtWindowSize(root)
        if (view.width <= 0 || view.height <= 0) return false
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        val ready = try {
            view.draw(Canvas(bitmap))
            var ink = 0
            for (y in view.height / 5 until view.height * 4 / 5 step 4)
                for (x in view.width / 8 until view.width * 7 / 8 step 4) {
                    val color = bitmap.getPixel(x,y)
                    if ((color and 255) < 150 && ((color ushr 8) and 255) < 150 && ((color ushr 16) and 255) < 150) ink++
                }
            ink > 160
        } finally { bitmap.recycle() }
        if (ready) shot(root, name)
        return ready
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

    private fun hasText(view: View, label: String): Boolean {
        if (view is TextView && view.text.toString().startsWith(label)) return true
        if (view is ViewGroup) for (i in 0 until view.childCount) if (hasText(view.getChildAt(i), label)) return true
        return false
    }

    private fun find(view: View, label: String): Button? {
        if (view is Button && view.text.toString().startsWith(label)) return view
        if (view is ViewGroup) for (i in 0 until view.childCount) find(view.getChildAt(i), label)?.let { return it }
        return null
    }

    private fun layoutDialog(view: View, host: View) {
        val width = host.width
        val height = host.height
        assertTrue("Window has a measurable area", width > 0 && height > 0)
        view.forceLayout()
        view.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.AT_MOST))
        view.layout(0, 0, width, view.measuredHeight.coerceAtMost(height))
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
