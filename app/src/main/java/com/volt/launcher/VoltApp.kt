package com.volt.launcher

import android.app.Application
import com.volt.launcher.core.diagnostics.CrashLogger

class VoltApp : Application() {
    override fun onCreate() {
        super.onCreate()
        CrashLogger.install(this)
    }
}
