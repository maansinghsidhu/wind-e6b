package com.northfield.winde6b

import android.app.Application
import com.northfield.winde6b.di.AppContainer

class WindE6BApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
