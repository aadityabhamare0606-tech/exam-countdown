package com.lakshya.exam.timer

import android.Manifest
import android.app.AlarmManager
import com.lakshya.exam.reminder.wakeAt
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.lakshya.exam.App
import com.lakshya.exam.R
import com.lakshya.exam.data.Logic
import com.lakshya.exam.data.Session
import com.lakshya.exam.data.TimerState
import com.lakshya.exam.ui.MainActivity
import java.time.LocalDate

/**
 * Focus timer. The state is just an end time, so it survives the app closing.
 * While running, a quiet notification counts down by itself; at the end, a loud one says "done"
 * and the session is saved. complete() is safe to call twice (screen + alarm).
 */
object FocusTimer {
    private const val CH_RUN = "focus"
    private const val CH_DONE = "focus_done"
    private const val N_RUN = 21
    private const val N_DONE = 22
    const val ACTION_DONE = "com.lakshya.exam.FOCUS_DONE"

    fun createChannels(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java) ?: return
        nm.createNotificationChannel(NotificationChannel(CH_RUN, ctx.getString(R.string.ch_focus), NotificationManager.IMPORTANCE_LOW))
        nm.createNotificationChannel(NotificationChannel(CH_DONE, ctx.getString(R.string.ch_focus_done), NotificationManager.IMPORTANCE_HIGH))
    }

    private fun donePi(ctx: Context) = PendingIntent.getBroadcast(
        ctx, 30, Intent(ctx, FocusReceiver::class.java).setAction(ACTION_DONE),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private fun openPi(ctx: Context) = PendingIntent.getActivity(
        ctx, 31, Intent(ctx, MainActivity::class.java).putExtra(MainActivity.EXTRA_TAB, 1).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    /** [slot] = the timetable block this focus is for (-1 if none), so it gets ticked off. */
    fun start(ctx: Context, subjectId: Int, minutes: Int, slot: Int = -1) {
        val end = System.currentTimeMillis() + minutes * 60_000L
        App.store.setTimer(TimerState(subjectId, minutes, end, 0, false, slot = slot))
        arm(ctx, end)
        showRunning(ctx)
    }

    fun pause(ctx: Context) {
        val t = App.store.timer.value ?: return
        if (t.paused) return
        App.store.setTimer(t.copy(paused = true, remainingMs = t.remaining(System.currentTimeMillis())))
        disarm(ctx)
        showRunning(ctx)
    }

    fun resume(ctx: Context) {
        val t = App.store.timer.value ?: return
        if (!t.paused) return
        val end = System.currentTimeMillis() + t.remainingMs
        App.store.setTimer(t.copy(paused = false, endAt = end))
        arm(ctx, end)
        showRunning(ctx)
    }

    /** Stop early: save the minutes actually studied. */
    fun stop(ctx: Context) {
        val t = App.store.timer.value ?: return
        val doneMin = ((t.plannedMin * 60_000L - t.remaining(System.currentTimeMillis())) / 60_000L).toInt()
        App.store.setTimer(null)
        disarm(ctx)
        NotificationManagerCompat.from(ctx).cancel(N_RUN)
        if (!t.rest && doneMin >= 1) App.store.addSession(Session(LocalDate.now().toEpochDay(), t.subjectId, doneMin))
        // Stopped after at least half the block: count the block as done.
        if (!t.rest && t.slot >= 0 && doneMin * 2 >= t.plannedMin) App.store.setState(LocalDate.now().toEpochDay(), t.slot, com.lakshya.exam.data.Done.DONE)
    }

    /**
     * Time's up.
     * Focus ends -> save it, start a break by itself (10 min, 20 after every 3rd block) with a gentle tip.
     * Break ends -> say what's next in today's plan; one tap starts it.
     */
    @Synchronized
    fun complete(ctx: Context) {
        val t = App.store.timer.value ?: return
        if (t.paused || t.remaining(System.currentTimeMillis()) > 1_500) return
        disarm(ctx)
        val nm = NotificationManagerCompat.from(ctx)
        val today = LocalDate.now().toEpochDay()
        if (!t.rest) {
            App.store.addSession(Session(today, t.subjectId, t.plannedMin))
            if (t.slot >= 0) App.store.setState(today, t.slot, com.lakshya.exam.data.Done.DONE)
            val blocks = App.store.sessions.value.count { it.day == today && it.minutes >= 15 }
            val rest = Logic.breakMinutes(blocks, App.store.breakMin.value)
            val end = System.currentTimeMillis() + rest * 60_000L
            App.store.setTimer(TimerState(t.subjectId, rest, end, 0, false, rest = true))
            arm(ctx, end)
            showRunning(ctx)
            if (!canNotify(ctx)) return
            val tips = ctx.resources.getStringArray(R.array.break_tips)
            loud(ctx, nm, ctx.getString(R.string.break_title, rest), tips[(blocks + today.toInt()) % tips.size], openPi(ctx))
        } else {
            App.store.setTimer(null)
            nm.cancel(N_RUN)
            if (!canNotify(ctx)) return
            val now = java.time.LocalTime.now()
            val next = Logic.nextToday(App.store.slots.value, LocalDate.now().dayOfWeek.value, now.hour * 60 + now.minute, today) { App.store.state(today, it.id) }
            val goalDone = Logic.minutesOn(App.store.sessions.value, today) >= App.store.goal.value
            val subjectId = next?.subjectId ?: t.subjectId
            val minutes = next?.minutes?.coerceIn(15, 120) ?: App.store.focusMin.value
            val name = App.store.subject(subjectId)?.name ?: ctx.getString(R.string.focus)
            val (title, text) = when {
                goalDone -> ctx.getString(R.string.goal_done_title) to ctx.getString(R.string.goal_done_text)
                next != null -> ctx.getString(R.string.next_title, name) to
                    ctx.getString(R.string.next_text, com.lakshya.exam.ui.kindLabel(ctx, next.kind), minutes)
                else -> ctx.getString(R.string.again_title) to ctx.getString(R.string.again_text, minutes, name)
            }
            loud(ctx, nm, title, text, startPi(ctx, subjectId, minutes, next?.id ?: -1))
        }
    }

    /** Tap = open the timer and start this block right away. */
    fun startPi(ctx: Context, subjectId: Int, minutes: Int, slot: Int = -1): PendingIntent = PendingIntent.getActivity(
        ctx, 32,
        Intent(ctx, MainActivity::class.java)
            .putExtra(MainActivity.EXTRA_TAB, 1)
            .putExtra(MainActivity.EXTRA_SUBJECT, subjectId)
            .putExtra(MainActivity.EXTRA_MINUTES, minutes)
            .putExtra(MainActivity.EXTRA_AUTO, true)
            .putExtra(MainActivity.EXTRA_SLOT, slot)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private fun loud(ctx: Context, nm: NotificationManagerCompat, title: String, text: String, tap: PendingIntent) {
        if (!canNotify(ctx)) return
        nm.notify(
            N_DONE,
            NotificationCompat.Builder(ctx, CH_DONE)
                .setSmallIcon(R.drawable.ic_stat)
                .setColor(0xFFF26B1D.toInt())
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                .setContentIntent(tap)
                .setAutoCancel(true)
                .build(),
        )
    }

    private fun arm(ctx: Context, at: Long) {
        ctx.getSystemService(AlarmManager::class.java)?.wakeAt(at, donePi(ctx))
    }

    private fun disarm(ctx: Context) = ctx.getSystemService(AlarmManager::class.java)?.cancel(donePi(ctx))

    private fun canNotify(ctx: Context) = Build.VERSION.SDK_INT < 33 ||
        ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    private fun showRunning(ctx: Context) {
        val t = App.store.timer.value ?: return
        if (!canNotify(ctx)) return
        val subject = if (t.rest) ctx.getString(R.string.break_label) else App.store.subject(t.subjectId)?.name ?: ctx.getString(R.string.focus)
        val b = NotificationCompat.Builder(ctx, CH_RUN)
            .setSmallIcon(R.drawable.ic_stat)
            .setColor(0xFFFF8A3D.toInt())
            .setContentTitle(subject)
            .setOngoing(true)
            .setSilent(true)
            .setContentIntent(openPi(ctx))
        if (t.paused) {
            b.setContentText(ctx.getString(R.string.paused_left, t.remainingMs / 60_000L + 1))
        } else {
            b.setContentText(ctx.getString(if (t.rest) R.string.resting else R.string.focusing))
                .setUsesChronometer(true)
                .setChronometerCountDown(true)
                .setWhen(t.endAt)
                .setShowWhen(true)
        }
        NotificationManagerCompat.from(ctx).notify(N_RUN, b.build())
    }
}

class FocusReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        if (intent.action == FocusTimer.ACTION_DONE) FocusTimer.complete(ctx)
    }
}
