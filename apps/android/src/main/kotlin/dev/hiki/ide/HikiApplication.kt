package dev.hiki.ide

import android.app.Application
import dev.hiki.ide.data.HikiBridge
import dev.hiki.ide.data.InMemoryHikiBridge

/**
 * Application entry point and process-wide dependency holder.
 *
 * [bridge] is the only dependency the UI receives. It is replaced by the JNI-backed bridge when the
 * native library is packaged with the application.
 */
class HikiApplication : Application() {
    val bridge: HikiBridge by lazy { InMemoryHikiBridge() }
}
