package com.sameer.deletedmessageviewer.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "captured_messages",
    indices = [
        Index(value = ["dedupHash"], unique = true),
        Index(value = ["timestampMillis"]),
        Index(value = ["packageName"])
    ]
)
data class CapturedMessageEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val senderName: String,
    val messageContent: String,
    val timestampMillis: Long,
    val packageName: String,
    val notificationKey: String,
    val dedupHash: String,
    val captureDateMillis: Long,
    val conversationTitle: String? = null,
    val notificationCategory: String? = null
)
