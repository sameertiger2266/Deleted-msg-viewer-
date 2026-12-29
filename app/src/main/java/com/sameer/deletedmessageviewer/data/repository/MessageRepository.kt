package com.sameer.deletedmessageviewer.data.repository

import com.sameer.deletedmessageviewer.data.local.CapturedMessageDao
import com.sameer.deletedmessageviewer.data.local.CapturedMessageEntity
import kotlinx.coroutines.flow.Flow

interface MessageRepository {
    val allMessages: Flow<List<CapturedMessageEntity>>
    val messageCount: Flow<Int>
    val latestMessage: Flow<CapturedMessageEntity?>

    fun observeFilteredMessages(query: String, packageFilter: String?): Flow<List<CapturedMessageEntity>>
    fun observeMessageById(id: Long): Flow<CapturedMessageEntity?>
    suspend fun saveMessages(messages: List<CapturedMessageEntity>): Result<Int>
    suspend fun deleteMessageById(id: Long): Result<Unit>
    suspend fun clearAllHistory(): Result<Unit>

    companion object {
        const val MAX_STORED_MESSAGES = 1000
    }
}

class RoomMessageRepository(
    private val dao: CapturedMessageDao,
    private val maxStoredMessages: Int = MessageRepository.MAX_STORED_MESSAGES
) : MessageRepository {

    override val allMessages: Flow<List<CapturedMessageEntity>> = dao.observeAllMessages()

    override val messageCount: Flow<Int> = dao.observeMessageCount()

    override val latestMessage: Flow<CapturedMessageEntity?> = dao.observeLatestMessage()

    override fun observeFilteredMessages(
        query: String,
        packageFilter: String?
    ): Flow<List<CapturedMessageEntity>> =
        dao.observeFilteredMessages(query = query.trim(), packageFilter = packageFilter)

    override fun observeMessageById(id: Long): Flow<CapturedMessageEntity?> =
        dao.observeMessageById(id)

    override suspend fun saveMessages(messages: List<CapturedMessageEntity>): Result<Int> {
        if (messages.isEmpty()) return Result.success(0)
        return runCatching {
            val rowIds = dao.insertAllIgnore(messages)
            val insertedCount = rowIds.count { it != -1L }
            if (insertedCount > 0) {
                dao.trimToLatest(maxStoredMessages)
            }
            insertedCount
        }
    }

    override suspend fun deleteMessageById(id: Long): Result<Unit> = runCatching {
        dao.deleteById(id)
        Unit
    }

    override suspend fun clearAllHistory(): Result<Unit> = runCatching {
        dao.clearAll()
        Unit
    }
}
