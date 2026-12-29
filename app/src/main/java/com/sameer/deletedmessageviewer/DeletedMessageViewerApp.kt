package com.sameer.deletedmessageviewer

import android.app.Application

class DeletedMessageViewerApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
