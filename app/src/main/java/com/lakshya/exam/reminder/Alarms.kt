package com.lakshya.exam.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.os.Build

/** On time where Android lets us (no extra permission needed), otherwise within a few minutes. */
fun AlarmManager.wakeAt(at: Long, pi: PendingIntent, wake: Boolean = true) {
    val type = if (wake) AlarmManager.RTC_WAKEUP else AlarmManager.RTC
    val exactOk = Build.VERSION.SDK_INT < 31 || canScheduleExactAlarms()
    runCatching {
        if (exactOk) setExactAndAllowWhileIdle(type, at, pi) else setAndAllowWhileIdle(type, at, pi)
    }.onFailure { setAndAllowWhileIdle(type, at, pi) }
}
