package app.prasna

import android.app.Application

class PrasnaApp : Application() {
    override fun onCreate() {
        super.onCreate()
        CrashReporter.install(this)
    }
}
