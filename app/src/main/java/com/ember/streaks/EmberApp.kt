package com.ember.streaks

import android.app.Application
import com.ember.streaks.data.DataStoreHabitRepository
import com.ember.streaks.data.HabitRepository

class EmberApp : Application() {
    val repository: HabitRepository by lazy {
        DataStoreHabitRepository(this)
    }
}
