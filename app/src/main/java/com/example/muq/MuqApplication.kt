package com.example.muq

import android.app.Application
import com.example.muq.di.AppContainer

class MuqApplication : Application() {

    lateinit var appContainer: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        appContainer = AppContainer(this)
    }

    companion object {
        fun container(application: Application): AppContainer =
            (application as MuqApplication).appContainer
    }
}
