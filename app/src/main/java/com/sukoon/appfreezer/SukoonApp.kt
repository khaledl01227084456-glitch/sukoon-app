package com.sukoon.appfreezer

import android.app.Application
import com.sukoon.appfreezer.engine.ShizukuEngine

class SukoonApp : Application() {
    override fun onCreate() {
        super.onCreate()
        instance = this
        ShizukuEngine.init(this)
    }

    companion object {
        lateinit var instance: SukoonApp
            private set
    }
}
