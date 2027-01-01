package com.nova.aiassistant

import android.app.Application
import com.nova.aiassistant.data.NovaDatabase
import com.nova.aiassistant.data.NovaPreferences

class NovaApp : Application() {
    lateinit var preferences: NovaPreferences
        private set
    lateinit var database: NovaDatabase
        private set

    override fun onCreate() {
        super.onCreate()
        preferences = NovaPreferences(this)
        database = NovaDatabase(this)
    }
}
