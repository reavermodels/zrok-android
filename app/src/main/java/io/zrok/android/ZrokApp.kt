package io.zrok.android

import android.app.Application
import io.zrok.android.util.ServiceLocator

/** Application entry point: initializes the shared zrok repository. */
class ZrokApp : Application() {
    override fun onCreate() {
        super.onCreate()
        ServiceLocator.init(this)
    }
}
