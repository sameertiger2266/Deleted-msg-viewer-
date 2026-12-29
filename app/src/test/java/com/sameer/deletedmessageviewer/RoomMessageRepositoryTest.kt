package com.sameer.deletedmessageviewer

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.sameer.deletedmessageviewer.data.local.AppDatabase
import com.sameer.deletedmessageviewer.data.local.CapturedMessageEntity
import com.sameer.deletedmessageviewer.data.model.SupportedPackages
import com.sameer.deletedmessageviewer.data.repository.RoomMessageRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RoomMessageRepositoryTest {

    private lateinit var database: AppDatabase
    private lateinit var repository: RoomMessageRepository

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = RoomMessageRepository(database.capturedMessageDao(), maxStoredMessages = 5)
    }

    @After
    fun teardown() {
        database.close()
    }

    @Test
    fun `prevents duplicate entries using unique dedupHash`() = runTest {
        val msg = sampleMessage(sender = "Neha", text = "Hello!", hash = "hash_1", time = 1_000L)
        val firstInsert = repository.saveMessages(listOf(msg)).getOrThrow()
        val duplicateInsert = repository.saveMessages(listOf(msg.copy(id = 0L))).getOrThrow()

        assertEquals(1, firstInsert)
        assertEquals(0, duplicateInsert)
        assertEquals(1, repository.messageCount.first())
    }

    @Test
    fun `sorts newest first and filters by query and package`() = runTest {
        repository.saveMessages(
            listOf(
                sampleMessage("Alice", "Morning check-in", "h1", 1_000L, SupportedPackages.WHATSAPP),
                sampleMessage("Bob", "Invoice sent", "h2", 3_000L, SupportedPackages.WHATSAPP_BUSINESS),
                sampleMessage("Charlie", "See you at morning standup", "h3", 2_000L, SupportedPackages.WHATSAPP)
            )
        )

        val all = repository.allMessages.first()
        assertEquals(listOf("Bob", "Charlie", "Alice"), all.map { it.senderName })

        val searchMorning = repository.observeFilteredMessages("morning", null).first()
        assertEquals(2, searchMorning.size)

        val onlyBusiness = repository.observeFilteredMessages("", SupportedPackages.WHATSAPP_BUSINESS).first()
        assertEquals(1, onlyBusiness.size)
        assertEquals("Bob", onlyBusiness[0].senderName)
    }

    @Test
    fun `trims storage to retention cap keeping newest records`() = runTest {
        val items = (1..8).map { i ->
            sampleMessage("Sender $i", "Message $i", "hash_$i", i * 1_000L)
        }
        repository.saveMessages(items)

        val stored = repository.allMessages.first()
        assertEquals(5, stored.size)
        assertEquals("Sender 8", stored.first().senderName)
        assertEquals("Sender 4", stored.last().senderName)
    }

    @Test
    fun `deletes single message and clears all history`() = runTest {
        repository.saveMessages(
            listOf(
                sampleMessage("A", "One", "ha", 1_000L),
                sampleMessage("B", "Two", "hb", 2_000L)
            )
        )
        val initial = repository.allMessages.first()
        val idToDelete = initial.first().id

        repository.deleteMessageById(idToDelete)
        assertEquals(1, repository.messageCount.first())

        repository.clearAllHistory()
        assertTrue(repository.allMessages.first().isEmpty())
    }

    private fun sampleMessage(
        sender: String,
        text: String,
        hash: String,
        time: Long,
        pkg: String = SupportedPackages.WHATSAPP
    ) = CapturedMessageEntity(
        senderName = sender,
        messageContent = text,
        timestampMillis = time,
        packageName = pkg,
        notificationKey = "key_$hash",
        dedupHash = hash,
        captureDateMillis = time + 50L
    )
}
