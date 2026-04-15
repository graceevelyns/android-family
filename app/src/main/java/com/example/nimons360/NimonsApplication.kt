package com.example.nimons360

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class NimonsApplication : Application() {
    override fun onCreate() {
        super.onCreate()
    }
}
