package com.terjaga.alarm

import android.app.Application
import android.content.Context
import com.terjaga.alarm.data.local.AlarmDatabase
import com.terjaga.alarm.data.local.PreferencesRepository
import com.terjaga.alarm.data.network.WorldTimeSyncService
import com.terjaga.alarm.data.repository.AlarmRepository
import com.terjaga.alarm.engine.AlarmScheduler

class AppContainer(context: Context) {
    private val db = AlarmDatabase.getInstance(context)
    val preferences = PreferencesRepository(context)
    val scheduler = AlarmScheduler(context)
    val worldTimeSyncService = WorldTimeSyncService()
    val repository = AlarmRepository(db.alarmDao(), scheduler, preferences)
}

class TerjagaApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
