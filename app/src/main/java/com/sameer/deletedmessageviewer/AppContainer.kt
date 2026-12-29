package com.sameer.deletedmessageviewer

import android.content.Context
import com.sameer.deletedmessageviewer.data.local.AppDatabase
import com.sameer.deletedmessageviewer.data.preferences.AppPreferences
import com.sameer.deletedmessageviewer.data.repository.MessageRepository
import com.sameer.deletedmessageviewer.data.repository.RoomMessageRepository

class AppContainer(context: Context) {
    private val database: AppDatabase by lazy { AppDatabase.getInstance(context) }

    val messageRepository: MessageRepository by lazy {
        RoomMessageRepository(database.capturedMessageDao())
    }

    val appPreferences: AppPreferences by lazy {
        AppPreferences(context.applicationContext)
    }
}
