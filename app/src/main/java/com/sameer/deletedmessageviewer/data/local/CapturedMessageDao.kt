package com.sameer.deletedmessageviewer.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CapturedMessageDao {

    @Query("SELECT * FROM captured_messages ORDER BY timestampMillis DESC, id DESC")
    fun observeAllMessages(): Flow<List<CapturedMessageEntity>>

    @Query("SELECT COUNT(*) FROM captured_messages")
    fun observeMessageCount(): Flow<Int>

    @Query("SELECT * FROM captured_messages ORDER BY timestampMillis DESC, id DESC LIMIT 1")
    fun observeLatestMessage(): Flow<CapturedMessageEntity?>

    @Query("SELECT * FROM captured_messages WHERE id = :id LIMIT 1")
    fun observeMessageById(id: Long): Flow<CapturedMessageEntity?>

    @Query(
        """
        SELECT * FROM captured_messages
        WHERE (:packageFilter IS NULL OR packageName = :packageFilter)
          AND (
              :query = ''
              OR senderName LIKE '%' || :query || '%'
              OR messageContent LIKE '%' || :query || '%'
              OR COALESCE(conversationTitle, '') LIKE '%' || :query || '%'
          )
        ORDER BY timestampMillis DESC, id DESC
        """
    )
    fun observeFilteredMessages(
        query: String,
        packageFilter: String?
    ): Flow<List<CapturedMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(message: CapturedMessageEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(messages: List<CapturedMessageEntity>): List<Long>

    @Query(
        """
        DELETE FROM captured_messages
        WHERE id NOT IN (
            SELECT id FROM captured_messages
            ORDER BY timestampMillis DESC, id DESC
            LIMIT :maxRecords
        )
        """
    )
    suspend fun trimToLatest(maxRecords: Int = 1000)

    @Query("DELETE FROM captured_messages WHERE id = :id")
    suspend fun deleteById(id: Long): Int

    @Query("DELETE FROM captured_messages")
    suspend fun clearAll(): Int

    @Query("SELECT COUNT(*) FROM captured_messages")
    suspend fun countSync(): Int
}
