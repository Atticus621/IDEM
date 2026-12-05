package com.example.idem

import android.app.Application
import com.example.idem.di.AppContainer

class IdemApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
