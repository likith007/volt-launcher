package com.volt.launcher

import android.app.Application
import com.volt.launcher.core.diagnostics.CrashLogger
import com.volt.launcher.data.AppContainer

class VoltApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        CrashLogger.install(this)
        container = AppContainer(this)
    }
}
