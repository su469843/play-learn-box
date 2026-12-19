package xyz.doaluan

import android.app.Application
import xyz.doaluan.di.AppContainer

class ToolboxApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
