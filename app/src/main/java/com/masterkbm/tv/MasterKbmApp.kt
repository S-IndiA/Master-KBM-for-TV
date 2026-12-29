package com.masterkbm.tv

import android.app.Application
import com.masterkbm.tv.data.LiveInputBus
import com.masterkbm.tv.data.SettingsRepository

class MasterKbmApp : Application() {
    lateinit var settingsRepository: SettingsRepository
        private set

    lateinit var liveInputBus: LiveInputBus
        private set

    override fun onCreate() {
        super.onCreate()
        settingsRepository = SettingsRepository(this)
        liveInputBus = LiveInputBus()
    }
}
