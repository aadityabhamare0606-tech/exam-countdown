package com.lakshya.exam

import android.content.Intent
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith

/** Uses the app like a new student would and screenshots every screen to /data/local/tmp/shots. */
@RunWith(AndroidJUnit4::class)
class WalkthroughTest {
    private val inst = InstrumentationRegistry.getInstrumentation()
    private val device = UiDevice.getInstance(inst)
    private val pkg = inst.targetContext.packageName
    private var n = 0

    private fun snap(name: String) {
        Thread.sleep(1000)
        n++
        device.executeShellCommand("screencap -p /data/local/tmp/shots/%02d_%s.png".format(n, name))
    }

    /** The emulator itself sometimes shows "X isn't responding" — tap Wait and carry on. */
    private fun dismissAnr() { device.findObject(By.text("Wait"))?.click() }

    private fun must(sel: BySelector, what: String): UiObject2 {
        dismissAnr()
        val o = device.wait(Until.findObject(sel), 8_000) ?: run { dismissAnr(); device.wait(Until.findObject(sel), 8_000) }
        assertNotNull("Not found: $what", o)
        return o!!
    }

    /** Find and tap, retrying if the screen redraws under us. */
    private fun tap(sel: BySelector, what: String) {
        repeat(3) {
            try { must(sel, what).click(); return } catch (_: androidx.test.uiautomator.StaleObjectException) { Thread.sleep(500) }
        }
        must(sel, what).click()
    }

    /** Bottom-most match: the tab bar label, not the page title. */
    private fun tab(label: String) {
        device.wait(Until.hasObject(By.text(label)), 8_000)
        repeat(3) {
            try { device.findObjects(By.text(label)).maxBy { it.visibleCenter.y }.click(); return } catch (_: Exception) { Thread.sleep(500) }
        }
    }

    private fun scrollDown() {
        val w = device.displayWidth; val h = device.displayHeight
        device.swipe(w / 2, (h * 0.75).toInt(), w / 2, (h * 0.25).toInt(), 30)
        Thread.sleep(500)
    }

    private fun launch() {
        val i = inst.targetContext.packageManager.getLaunchIntentForPackage(pkg)!!.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_NEW_TASK)
        inst.targetContext.startActivity(i)
        device.wait(Until.hasObject(By.pkg(pkg).depth(0)), 10_000)
    }

    @Test
    fun walkthrough() {
        try { run() } catch (e: Throwable) {
            snap("FAILED")
            throw e
        }
    }

    private fun run() {
        device.executeShellCommand("mkdir -p /data/local/tmp/shots")
        device.wakeUp()
        launch()

        // 0. Intro
        snap("intro")
        tap(By.text("Get started"), "get started")

        // 1. Name
        snap("onboard_name")
        Thread.sleep(3000) // let the accessibility tree catch up after first launch
        dismissAnr()
        val box = device.wait(Until.findObject(By.text("Your name")), 8_000)
        if (box != null) box.click() else device.click(device.displayWidth / 2, (device.displayHeight * 0.62).toInt())
        Thread.sleep(800)
        device.executeShellCommand("input text Aaditya")
        snap("onboard_name_typed")
        tap(By.text("Next"), "next")

        // 2. Exam
        tap(By.textContains("Class 10"), "Class 10 preset")
        snap("onboard_exam")
        tap(By.text("Next"), "next on exam")

        // 3. Goal + reminder, then the one permission prompt
        snap("onboard_goal")
        tap(By.text("4h"), "goal chip")
        val go = device.findObject(By.text("Let's go")) ?: run { scrollDown(); must(By.text("Let's go"), "lets go") }
        go.click()
        device.wait(Until.findObject(By.text("Allow")), 5_000)?.let { snap("permission"); it.click() }

        // Home
        must(By.textContains("Aaditya"), "greeting")
        snap("home_top")
        scrollDown()
        snap("home_bottom")

        // Focus: start, pause, stop
        tab("Focus")
        snap("focus_idle")
        tap(By.textContains("Start"), "start")
        Thread.sleep(2500)
        snap("focus_running")
        device.openNotification()
        snap("focus_notification")
        device.pressBack()
        tap(By.text("Pause"), "pause")
        snap("focus_paused")
        tap(By.text("Stop"), "stop")

        // Plan: add a study block
        tab("Plan")
        snap("plan_empty")
        tap(By.text("Make my plan for me"), "auto plan")
        snap("plan_auto_dialog")
        tap(By.text("Make plan"), "make plan")
        snap("plan_made")
        device.findObjects(By.textContains(":")).firstOrNull { it.text.matches(Regex("\\d\\d:\\d\\d")) }?.click()
        snap("plan_edit_block")
        device.pressBack()
        scrollDown()
        snap("plan_subjects")
        tap(By.textContains("Maths"), "subject chip")
        snap("subject_dialog")
        device.pressBack()

        // Me
        tab("Me")
        snap("me_top")
        scrollDown()
        snap("me_bottom")
        scrollDown()
        snap("me_settings")

        // Other looks
        scrollDown()
        tap(By.text("Dark"), "dark theme")
        snap("me_sunset")
        tab("Home")
        snap("home_sunset")
        tab("Me")
        scrollDown(); scrollDown()
        tap(By.text("Ocean"), "ocean theme")
        tab("Plan")
        snap("plan_ocean")
        tab("Me")
        scrollDown(); scrollDown()
        tap(By.text("Day"), "day theme")

        // Home again (plan block should show) + big font check
        tab("Home")
        snap("home_with_plan")
        device.executeShellCommand("settings put system font_scale 1.3")
        launch()
        snap("home_big_font")
        device.executeShellCommand("settings put system font_scale 1.0")
    }
}
