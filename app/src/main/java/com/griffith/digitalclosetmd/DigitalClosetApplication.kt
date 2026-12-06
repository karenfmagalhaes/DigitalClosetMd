package com.griffith.digitalclosetmd

import android.app.Application
import com.griffith.digitalclosetmd.database.AppDatabase

class DigitalClosetApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        ClosetRepository.initialize(AppDatabase.getInstance(this))
    }
}
