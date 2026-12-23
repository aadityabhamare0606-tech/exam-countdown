package com.lakshya.exam.reminder

import android.Manifest
import android.app.AlarmManager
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
import com.lakshya.exam.ui.MainActivity
import com.lakshya.exam.widget.CountdownWidget
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Two daily jobs: a reminder at the user's chosen time ("47 days left · Studied today?")
 * and a refresh just after midnight so the widget's number goes down by one.
 * Inexact alarms are enough here, so no special alarm permission is needed.
 */
object Reminder {
    private const val CHANNEL = "daily"
    const val ACTION_REMIND = "com.lakshya.exam.REMIND"
    const val ACTION_MIDNIGHT = "com.lakshya.exam.MIDNIGHT"
    const val ACTION_STUDIED = "com.lakshya.exam.STUDIED"
    const val ACTION_SLOT = "com.lakshya.exam.SLOT"
    private const val NOTIF = 7

    fun createChannel(ctx: Context) {
        ctx.getSystemService(NotificationManager::class.java)?.createNotificationChannel(
            NotificationChannel(CHANNEL, ctx.getString(R.string.channel_daily), NotificationManager.IMPORTANCE_DEFAULT),
        )
    }

    private fun pi(ctx: Context, action: String, code: Int) = PendingIntent.getBroadcast(
        ctx, code, Intent(ctx, ReminderReceiver::class.java).setAction(action),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private fun nextAt(minOfDay: Int): Long {
        val now = LocalDateTime.now()
        var t = now.toLocalDate().atTime(minOfDay / 60, minOfDay % 60)
        if (!t.isAfter(now)) t = t.plusDays(1)
        return t.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }

    fun schedule(ctx: Context) {
        val am = ctx.getSystemService(AlarmManager::class.java) ?: return
        val min = App.store.reminder.value
        val remind = pi(ctx, ACTION_REMIND, 1)
        if (min >= 0 && App.store.current() != null) {
            am.wakeAt(nextAt(min), remind)
        } else {
            am.cancel(remind)
        }
        am.wakeAt(nextAt(1), pi(ctx, ACTION_MIDNIGHT, 2), wake = false)
        val slotPi = pi(ctx, ACTION_SLOT, 5)
        val next = Logic.nextSlot(App.store.slots.value, LocalDateTime.now()) { s, day -> App.store.state(day, s.id) != com.lakshya.exam.data.Done.NONE }
        if (next != null) {
            am.wakeAt(next.second.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(), slotPi)
        } else {
            am.cancel(slotPi)
        }
    }

    /** "Physics · 18:00–19:00" with a Start button, when a timetable block begins. */
    fun showSlot(ctx: Context) {
        val now = LocalDateTime.now()
        val dow = now.dayOfWeek.value
        val minute = now.hour * 60 + now.minute
        val day = java.time.LocalDate.now().toEpochDay()
        val slot = Logic.slotsOn(App.store.slots.value, dow, day)
            .firstOrNull { minute in (it.start - 2)..(it.start + 10) && App.store.state(day, it.id) == com.lakshya.exam.data.Done.NONE } ?: return
        if (App.store.timer.value?.let { !it.rest } == true) return // already focusing
        val subject = App.store.subject(slot.subjectId)?.name ?: return
        val open = PendingIntent.getActivity(
            ctx, 40,
            Intent(ctx, MainActivity::class.java)
                .putExtra(MainActivity.EXTRA_TAB, 1)
                .putExtra(MainActivity.EXTRA_SUBJECT, slot.subjectId)
                .putExtra(MainActivity.EXTRA_MINUTES, slot.minutes)
                .putExtra(MainActivity.EXTRA_AUTO, true)
                .putExtra(MainActivity.EXTRA_SLOT, slot.id)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val kind = ctx.getString(when (slot.kind) { com.lakshya.exam.data.Kind.QUESTIONS -> R.string.kind_questions; com.lakshya.exam.data.Kind.REVISION -> R.string.kind_revision; else -> R.string.kind_theory })
        notify(ctx, "$subject · $kind · ${Logic.clock(slot.start)}–${Logic.clock(slot.end)}", ctx.getString(R.string.slot_text), withStudied = false, id = 50, tap = open)
    }

    fun show(ctx: Context) {
        val exam = App.store.current() ?: return
        val today = LocalDate.now().toEpochDay()
        val left = Logic.daysLeft(exam.date, today)
        if (left < 0) return
        if (left == 1L) { notify(ctx, ctx.getString(R.string.eve_title, exam.name), ctx.getString(R.string.eve_text), withStudied = false); return }
        if (today in App.store.studied.value) return // already done today: don't nag
        notify(ctx, ctx.getString(R.string.notif_title, left, exam.name), ctx.getString(R.string.notif_text), withStudied = true)
    }

    /** 100, 50, 30... days left: a small celebration, once, at midnight. */
    fun milestones(ctx: Context) {
        val today = LocalDate.now().toEpochDay()
        App.store.exams.value.forEach { e ->
            val left = Logic.daysLeft(e.date, today)
            if (left in MILESTONES) notify(ctx, ctx.getString(R.string.notif_title, left, e.name), ctx.getString(R.string.milestone_text), withStudied = false, id = 100 + e.id)
        }
    }

    private val MILESTONES = setOf(100L, 50L, 30L, 15L, 7L, 3L)

    private fun notify(ctx: Context, title: String, text: String, withStudied: Boolean, id: Int = NOTIF, tap: PendingIntent? = null) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val open = PendingIntent.getActivity(
            ctx, 3, Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val b = NotificationCompat.Builder(ctx, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat)
            .setColor(0xFFFF8A3D.toInt())
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(tap ?: open)
            .setAutoCancel(true)
        if (withStudied) b.addAction(0, ctx.getString(R.string.studied_short), pi(ctx, ACTION_STUDIED, 4))
        NotificationManagerCompat.from(ctx).notify(id, b.build())
    }

    fun cancelNotification(ctx: Context) = NotificationManagerCompat.from(ctx).cancel(NOTIF)
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        when (intent.action) {
            Reminder.ACTION_REMIND -> Reminder.show(ctx)
            Reminder.ACTION_SLOT -> Reminder.showSlot(ctx)
            Reminder.ACTION_STUDIED -> {
                App.store.setStudied(LocalDate.now().toEpochDay(), true)
                Reminder.cancelNotification(ctx)
            }
            Reminder.ACTION_MIDNIGHT -> {
                CountdownWidget.updateAll(ctx)
                Reminder.milestones(ctx)
            }
        }
        Reminder.schedule(ctx) // book the next day
    }
}

/** Alarms are cleared on reboot and clock changes; put them back. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        Reminder.schedule(ctx)
        CountdownWidget.updateAll(ctx)
    }
}
