package com.mobileApp.registrojornada

import android.app.Application
import com.mobileApp.registrojornada.data.local.AppDatabase

class JornadaApp : Application() {

    val database: AppDatabase by lazy {
        AppDatabase.getInstance(this)
    }

    override fun onCreate() {
        super.onCreate()
        instance = this
    }

    companion object {
        lateinit var instance: JornadaApp
            private set
    }
}
