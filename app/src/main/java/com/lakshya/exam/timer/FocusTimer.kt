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

    fun start(ctx: Context, subjectId: Int, minutes: Int) {
        val end = System.currentTimeMillis() + minutes * 60_000L
        App.store.setTimer(TimerState(subjectId, minutes, end, 0, false))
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
        if (doneMin >= 1) App.store.addSession(Session(LocalDate.now().toEpochDay(), t.subjectId, doneMin))
    }

    /** Time's up: save the full session and celebrate. */
    @Synchronized
    fun complete(ctx: Context) {
        val t = App.store.timer.value ?: return
        if (t.paused || t.remaining(System.currentTimeMillis()) > 1_500) return
        App.store.setTimer(null)
        disarm(ctx)
        App.store.addSession(Session(LocalDate.now().toEpochDay(), t.subjectId, t.plannedMin))
        val nm = NotificationManagerCompat.from(ctx)
        nm.cancel(N_RUN)
        if (!canNotify(ctx)) return
        val subject = App.store.subject(t.subjectId)?.name ?: ""
        nm.notify(
            N_DONE,
            NotificationCompat.Builder(ctx, CH_DONE)
                .setSmallIcon(R.drawable.ic_stat)
                .setColor(0xFFFF8A3D.toInt())
                .setContentTitle(ctx.getString(R.string.focus_done_title))
                .setContentText("$subject · ${t.plannedMin} min ✓")
                .setContentIntent(openPi(ctx))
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
        val subject = App.store.subject(t.subjectId)?.name ?: ctx.getString(R.string.focus)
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
            b.setContentText(ctx.getString(R.string.focusing))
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
