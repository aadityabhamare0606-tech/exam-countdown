package com.lakshya.exam

import android.app.Application
import com.lakshya.exam.data.Store
import com.lakshya.exam.reminder.Reminder
import com.lakshya.exam.widget.CountdownWidget

class App : Application() {
    companion object {
        lateinit var store: Store
            private set
    }

    override fun onCreate() {
        super.onCreate()
        store = Store(this)
        com.lakshya.exam.ui.C.theme = store.theme.value
        Reminder.createChannel(this)
        com.lakshya.exam.timer.FocusTimer.createChannels(this)
        // Any change: refresh the widget and the daily reminder.
        store.onChange = {
            CountdownWidget.updateAll(this)
            Reminder.schedule(this)
        }
        Reminder.schedule(this)
    }
}
