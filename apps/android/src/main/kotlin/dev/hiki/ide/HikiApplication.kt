package dev.hiki.ide

import android.app.Application

/** Application entry point and process-wide dependency holder. */
class HikiApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
