package com.echocycle.app

import android.app.Application
import com.echocycle.app.data.EchoRepository

class EchoCycleApp : Application() {
    override fun onCreate() {
        super.onCreate()
        EchoRepository.init(this)
    }
}
