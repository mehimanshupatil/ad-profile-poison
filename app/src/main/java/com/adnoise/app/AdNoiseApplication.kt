package com.adnoise.app

import android.app.Application
import com.adnoise.app.work.NoiseWorkScheduler

class AdNoiseApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        NoiseWorkScheduler.scheduleInitial(this)
    }
}
