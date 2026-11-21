package com.ST.Hearth

import android.app.Application

class HearthApplication : Application() {
    lateinit var controller: HearthController
        private set

    override fun onCreate() {
        super.onCreate()
        controller = HearthController(this)
        controller.start()
    }
}
