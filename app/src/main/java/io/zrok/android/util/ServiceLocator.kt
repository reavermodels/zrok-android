package io.zrok.android.util

import android.content.Context
import io.zrok.android.data.ZrokRepository

/** Minimal service locator so the UI and the foreground service share state. */
object ServiceLocator {

    lateinit var repository: ZrokRepository
        private set

    fun init(context: Context) {
        if (!::repository.isInitialized) {
            repository = ZrokRepository(context.applicationContext)
        }
    }
}
