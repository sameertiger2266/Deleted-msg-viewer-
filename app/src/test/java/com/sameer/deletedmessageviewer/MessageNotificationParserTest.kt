package com.sameer.deletedmessageviewer

import android.app.Notification
import android.app.Person
import android.os.Bundle
import com.sameer.deletedmessageviewer.data.model.SupportedPackages
import com.sameer.deletedmessageviewer.service.MessageNotificationParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MessageNotificationParserTest {

    @Test
    fun `ignores unsupported app packages`() {
        val extras = Bundle().apply {
            putCharSequence(Notification.EXTRA_TITLE, "Alice")
            putCharSequence(Notification.EXTRA_TEXT, "Secret message")
        }
        val result = MessageNotificationParser.parseRaw(
            packageName = "com.example.otherchat",
            notificationKey = "k1",
            notificationFlags = 0,
            category = Notification.CATEGORY_MESSAGE,
            extras = extras,
            notificationWhenMillis = 1_700_000_000_000L,
            postTimeMillis = 1_700_000_000_000L
        )
        assertTrue(result.isEmpty())
    }

    @Test
    fun `captures standard WhatsApp message notification`() {
        val extras = Bundle().apply {
            putCharSequence(Notification.EXTRA_TITLE, "Aarav")
            putCharSequence(Notification.EXTRA_TEXT, "Meet me at 6 pm")
        }
        val result = MessageNotificationParser.parseRaw(
            packageName = SupportedPackages.WHATSAPP,
            notificationKey = "0|com.whatsapp|1|tag|101",
            notificationFlags = 0,
            category = Notification.CATEGORY_MESSAGE,
            extras = extras,
            notificationWhenMillis = 1_700_000_010_000L,
            postTimeMillis = 1_700_000_010_500L
        )
        assertEquals(1, result.size)
        assertEquals("Aarav", result[0].senderName)
        assertEquals("Meet me at 6 pm", result[0].messageContent)
        assertEquals(SupportedPackages.WHATSAPP, result[0].packageName)
    }

    @Test
    fun `captures WhatsApp Business message and prefers big text`() {
        val extras = Bundle().apply {
            putCharSequence(Notification.EXTRA_TITLE, "Coffee Shop")
            putCharSequence(Notification.EXTRA_TEXT, "Your order is...")
            putCharSequence(Notification.EXTRA_BIG_TEXT, "Your order is ready for pickup at Counter 2.")
        }
        val result = MessageNotificationParser.parseRaw(
            packageName = SupportedPackages.WHATSAPP_BUSINESS,
            notificationKey = "0|com.whatsapp.w4b|2|tag|102",
            notificationFlags = 0,
            category = Notification.CATEGORY_MESSAGE,
            extras = extras,
            notificationWhenMillis = 1_700_000_020_000L,
            postTimeMillis = 1_700_000_020_000L
        )
        assertEquals(1, result.size)
        assertEquals("Coffee Shop", result[0].senderName)
        assertEquals("Your order is ready for pickup at Counter 2.", result[0].messageContent)
        assertEquals(SupportedPackages.WHATSAPP_BUSINESS, result[0].packageName)
    }

    @Test
    fun `extracts multiple grouped messages from EXTRA_MESSAGES`() {
        val msg1 = Bundle().apply {
            putCharSequence("text", "First line")
            putLong("time", 1_700_000_100_000L)
            putParcelable("sender_person", Person.Builder().setName("Maya").build())
        }
        val msg2 = Bundle().apply {
            putCharSequence("text", "Second line")
            putLong("time", 1_700_000_105_000L)
            putParcelable("sender_person", Person.Builder().setName("Rohan").build())
        }
        val extras = Bundle().apply {
            putCharSequence(Notification.EXTRA_TITLE, "Weekend Plan")
            putCharSequence(Notification.EXTRA_CONVERSATION_TITLE, "Weekend Plan")
            putParcelableArray(Notification.EXTRA_MESSAGES, arrayOf(msg1, msg2))
        }
        val result = MessageNotificationParser.parseRaw(
            packageName = SupportedPackages.WHATSAPP,
            notificationKey = "0|com.whatsapp|3|group|103",
            notificationFlags = 0,
            category = Notification.CATEGORY_MESSAGE,
            extras = extras,
            notificationWhenMillis = 1_700_000_105_000L,
            postTimeMillis = 1_700_000_105_000L
        )
        assertEquals(2, result.size)
        assertEquals("Maya", result[0].senderName)
        assertEquals("First line", result[0].messageContent)
        assertEquals("Weekend Plan", result[0].conversationTitle)
        assertEquals("Rohan", result[1].senderName)
        assertEquals("Second line", result[1].messageContent)
    }

    @Test
    fun `extracts inbox style text lines`() {
        val extras = Bundle().apply {
            putCharSequence(Notification.EXTRA_TITLE, "Family")
            putCharSequenceArray(
                Notification.EXTRA_TEXT_LINES,
                arrayOf("Mom: Dinner at 8", "Dad: Bringing dessert")
            )
        }
        val result = MessageNotificationParser.parseRaw(
            packageName = SupportedPackages.WHATSAPP,
            notificationKey = "k_inbox",
            notificationFlags = 0,
            category = Notification.CATEGORY_MESSAGE,
            extras = extras,
            notificationWhenMillis = 1_700_000_200_000L,
            postTimeMillis = 1_700_000_200_000L
        )
        assertEquals(2, result.size)
        assertEquals("Mom", result[0].senderName)
        assertEquals("Dinner at 8", result[0].messageContent)
        assertEquals("Dad", result[1].senderName)
        assertEquals("Bringing dessert", result[1].messageContent)
    }

    @Test
    fun `ignores group summary ongoing call and system messages`() {
        val baseExtras = Bundle().apply {
            putCharSequence(Notification.EXTRA_TITLE, "Alex")
            putCharSequence(Notification.EXTRA_TEXT, "Hello")
        }
        // Summary flag
        assertTrue(
            MessageNotificationParser.parseRaw(
                SupportedPackages.WHATSAPP, "k", Notification.FLAG_GROUP_SUMMARY,
                Notification.CATEGORY_MESSAGE, baseExtras, 1_700_000_000_000L, 1_700_000_000_000L
            ).isEmpty()
        )
        // Ongoing flag
        assertTrue(
            MessageNotificationParser.parseRaw(
                SupportedPackages.WHATSAPP, "k", Notification.FLAG_ONGOING_EVENT,
                Notification.CATEGORY_MESSAGE, baseExtras, 1_700_000_000_000L, 1_700_000_000_000L
            ).isEmpty()
        )
        // Call category
        assertTrue(
            MessageNotificationParser.parseRaw(
                SupportedPackages.WHATSAPP, "k", 0,
                Notification.CATEGORY_CALL, baseExtras, 1_700_000_000_000L, 1_700_000_000_000L
            ).isEmpty()
        )
        // System text
        val systemTexts = listOf(
            "Checking for new messages",
            "3 messages from 2 chats",
            "Backup in progress",
            "This message was deleted",
            "   "
        )
        for (text in systemTexts) {
            val extras = Bundle().apply {
                putCharSequence(Notification.EXTRA_TITLE, "Alex")
                putCharSequence(Notification.EXTRA_TEXT, text)
            }
            assertTrue(
                "Expected ignored text: $text",
                MessageNotificationParser.parseRaw(
                    SupportedPackages.WHATSAPP, "k", 0,
                    Notification.CATEGORY_MESSAGE, extras, 1_700_000_000_000L, 1_700_000_000_000L
                ).isEmpty()
            )
        }
    }

    @Test
    fun `falls back gracefully when sender title is missing`() {
        val extras = Bundle().apply {
            putCharSequence(Notification.EXTRA_TEXT, "Ping")
        }
        val result = MessageNotificationParser.parseRaw(
            packageName = SupportedPackages.WHATSAPP,
            notificationKey = "k_nosender",
            notificationFlags = 0,
            category = null,
            extras = extras,
            notificationWhenMillis = 1_700_000_300_000L,
            postTimeMillis = 1_700_000_300_000L
        )
        assertEquals(1, result.size)
        assertEquals("WhatsApp", result[0].senderName)
        assertEquals("Ping", result[0].messageContent)
    }

    @Test
    fun `dedup hash matches reposts and distinguishes different timestamps`() {
        val h1 = MessageNotificationParser.buildDedupHash(
            SupportedPackages.WHATSAPP, "Sam", null, "Ok", 1_700_000_000_100L
        )
        val h2 = MessageNotificationParser.buildDedupHash(
            SupportedPackages.WHATSAPP, "sam", null, "Ok", 1_700_000_000_900L
        )
        val h3 = MessageNotificationParser.buildDedupHash(
            SupportedPackages.WHATSAPP, "Sam", null, "Ok", 1_700_000_060_000L
        )
        assertEquals(h1, h2)
        assertNotEquals(h1, h3)
    }
}
