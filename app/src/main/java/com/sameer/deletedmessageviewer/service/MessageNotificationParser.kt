package com.sameer.deletedmessageviewer.service

import android.app.Notification
import android.app.Person
import android.os.Build
import android.os.Bundle
import android.os.Parcelable
import android.service.notification.StatusBarNotification
import com.sameer.deletedmessageviewer.data.local.CapturedMessageEntity
import com.sameer.deletedmessageviewer.data.model.SupportedPackages
import java.security.MessageDigest

/**
 * Pure parser for extracting real visible WhatsApp / WhatsApp Business message previews
 * from Android notifications while filtering summaries, ongoing/system alerts, and duplicates.
 */
object MessageNotificationParser {

    private val BLOCKED_CATEGORIES = setOf(
        Notification.CATEGORY_CALL,
        Notification.CATEGORY_PROGRESS,
        Notification.CATEGORY_SERVICE,
        Notification.CATEGORY_SYSTEM,
        Notification.CATEGORY_STATUS,
        Notification.CATEGORY_ALARM,
        Notification.CATEGORY_EVENT,
        Notification.CATEGORY_TRANSPORT,
        Notification.CATEGORY_ERROR
    )

    private val SUMMARY_OR_SYSTEM_REGEXES = listOf(
        Regex("""^\d+\s+new\s+messages?$""", RegexOption.IGNORE_CASE),
        Regex("""^\d+\s+messages?\s+from\s+\d+\s+chats?$""", RegexOption.IGNORE_CASE),
        Regex("""^\d+\s+unread\s+messages?$""", RegexOption.IGNORE_CASE),
        Regex("""^checking\s+for\s+new\s+messages.*$""", RegexOption.IGNORE_CASE),
        Regex("""^you\s+may\s+have\s+new\s+messages.*$""", RegexOption.IGNORE_CASE),
        Regex("""^backup\s+in\s+progress.*$""", RegexOption.IGNORE_CASE),
        Regex("""^backing\s+up\s+messages.*$""", RegexOption.IGNORE_CASE),
        Regex("""^restoring\s+messages.*$""", RegexOption.IGNORE_CASE),
        Regex("""^whatsapp\s+web\s+is\s+currently\s+active.*$""", RegexOption.IGNORE_CASE),
        Regex("""^sending\s+(media|file|video|photo|document|audio).*$""", RegexOption.IGNORE_CASE),
        Regex("""^uploading\s+.*$""", RegexOption.IGNORE_CASE),
        Regex("""^downloading\s+.*$""", RegexOption.IGNORE_CASE),
        Regex("""^finished\s+backup.*$""", RegexOption.IGNORE_CASE),
        Regex("""^missed\s+(voice|video)\s+call.*$""", RegexOption.IGNORE_CASE),
        Regex("""^incoming\s+(voice|video)\s+call.*$""", RegexOption.IGNORE_CASE),
        Regex("""^ongoing\s+(voice|video)\s+call.*$""", RegexOption.IGNORE_CASE),
        Regex("""^ringing.*$""", RegexOption.IGNORE_CASE),
        Regex("""^calling.*$""", RegexOption.IGNORE_CASE),
        Regex("""^tap\s+for\s+more\s+options.*$""", RegexOption.IGNORE_CASE),
        Regex("""^new\s+message$""", RegexOption.IGNORE_CASE)
    )

    private val DELETED_NOTICE_TEXTS = setOf(
        "this message was deleted",
        "this message was deleted.",
        "you deleted this message",
        "you deleted this message.",
        "🚫 this message was deleted"
    )

    fun parse(
        sbn: StatusBarNotification,
        captureDateMillis: Long = System.currentTimeMillis()
    ): List<CapturedMessageEntity> {
        val packageName = sbn.packageName ?: return emptyList()
        val notification = sbn.notification ?: return emptyList()
        return parseRaw(
            packageName = packageName,
            notificationKey = sbn.key.orEmpty(),
            notificationFlags = notification.flags,
            category = notification.category,
            extras = notification.extras,
            notificationWhenMillis = notification.`when`,
            postTimeMillis = sbn.postTime,
            captureDateMillis = captureDateMillis
        )
    }

    fun parseRaw(
        packageName: String,
        notificationKey: String,
        notificationFlags: Int,
        category: String?,
        extras: Bundle?,
        notificationWhenMillis: Long,
        postTimeMillis: Long,
        captureDateMillis: Long = System.currentTimeMillis()
    ): List<CapturedMessageEntity> {
        if (!SupportedPackages.isSupported(packageName)) return emptyList()
        if (extras == null) return emptyList()

        // Ignore summary notifications (e.g., "4 messages from 2 chats")
        if ((notificationFlags and Notification.FLAG_GROUP_SUMMARY) != 0) return emptyList()

        // Ignore ongoing service/call notifications
        if ((notificationFlags and Notification.FLAG_ONGOING_EVENT) != 0) return emptyList()

        // Ignore non-message categories
        if (category != null && category in BLOCKED_CATEGORIES) return emptyList()

        val defaultSender = SupportedPackages.displayNameFor(packageName)
        val rawTitle = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val rawConversationTitle = extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)
            ?.toString()?.trim()?.takeIf { it.isNotBlank() }
        val fallbackTimestamp = when {
            notificationWhenMillis > 0L -> notificationWhenMillis
            postTimeMillis > 0L -> postTimeMillis
            else -> captureDateMillis
        }

        // Ignore system/status titles like "WhatsApp Web" or "Chat backup"
        if (isIgnoredTitle(rawTitle)) return emptyList()

        val extracted = mutableListOf<CapturedMessageEntity>()

        // 1. Prefer Notification.EXTRA_MESSAGES (MessagingStyle — best for WhatsApp & group chats)
        val messageBundles = extractMessageBundles(extras)
        if (messageBundles.isNotEmpty()) {
            for (bundle in messageBundles) {
                val messageText = bundle.getCharSequence("text")?.toString()?.trim().orEmpty()
                if (shouldIgnoreMessageText(messageText)) continue

                val personName = extractSenderFromMessageBundle(bundle)
                val senderName = resolveSenderName(
                    explicitSender = personName,
                    rawTitle = rawTitle,
                    conversationTitle = rawConversationTitle,
                    defaultSender = defaultSender
                )
                val msgTimestamp = bundle.getLong("time", 0L).takeIf { it > 0L } ?: fallbackTimestamp
                val dedupHash = buildDedupHash(
                    packageName = packageName,
                    senderName = senderName,
                    conversationTitle = rawConversationTitle,
                    messageText = messageText,
                    timestampMillis = msgTimestamp
                )
                extracted += CapturedMessageEntity(
                    senderName = senderName,
                    messageContent = messageText,
                    timestampMillis = msgTimestamp,
                    packageName = packageName,
                    notificationKey = notificationKey,
                    dedupHash = dedupHash,
                    captureDateMillis = captureDateMillis,
                    conversationTitle = rawConversationTitle,
                    notificationCategory = category
                )
            }
            if (extracted.isNotEmpty()) return extracted
        }

        // 2. Fallback to EXTRA_TEXT_LINES (InboxStyle grouped notifications)
        val textLines = extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)
            ?.mapNotNull { it?.toString()?.trim()?.takeIf { line -> line.isNotEmpty() } }
            .orEmpty()
        if (textLines.isNotEmpty()) {
            for (line in textLines) {
                if (shouldIgnoreMessageText(line)) continue
                val (parsedSender, parsedText) = splitInboxLine(
                    line = line,
                    fallbackSender = rawTitle.ifBlank { rawConversationTitle ?: defaultSender }
                )
                if (shouldIgnoreMessageText(parsedText)) continue
                val dedupHash = buildDedupHash(
                    packageName = packageName,
                    senderName = parsedSender,
                    conversationTitle = rawConversationTitle,
                    messageText = parsedText,
                    timestampMillis = fallbackTimestamp
                )
                extracted += CapturedMessageEntity(
                    senderName = parsedSender,
                    messageContent = parsedText,
                    timestampMillis = fallbackTimestamp,
                    packageName = packageName,
                    notificationKey = notificationKey,
                    dedupHash = dedupHash,
                    captureDateMillis = captureDateMillis,
                    conversationTitle = rawConversationTitle,
                    notificationCategory = category
                )
            }
            if (extracted.isNotEmpty()) return extracted
        }

        // 3. Fallback to EXTRA_BIG_TEXT or EXTRA_TEXT
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim().orEmpty()
        val normalText = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        val bodyText = if (bigText.length >= normalText.length) bigText else normalText

        if (shouldIgnoreMessageText(bodyText)) return emptyList()

        val senderName = resolveSenderName(
            explicitSender = null,
            rawTitle = rawTitle,
            conversationTitle = rawConversationTitle,
            defaultSender = defaultSender
        )
        val dedupHash = buildDedupHash(
            packageName = packageName,
            senderName = senderName,
            conversationTitle = rawConversationTitle,
            messageText = bodyText,
            timestampMillis = fallbackTimestamp
        )

        return listOf(
            CapturedMessageEntity(
                senderName = senderName,
                messageContent = bodyText,
                timestampMillis = fallbackTimestamp,
                packageName = packageName,
                notificationKey = notificationKey,
                dedupHash = dedupHash,
                captureDateMillis = captureDateMillis,
                conversationTitle = rawConversationTitle,
                notificationCategory = category
            )
        )
    }

    private fun extractMessageBundles(extras: Bundle): List<Bundle> {
        val parcelables: Array<Parcelable>? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            extras.getParcelableArray(Notification.EXTRA_MESSAGES, Parcelable::class.java)
        } else {
            @Suppress("DEPRECATION")
            extras.getParcelableArray(Notification.EXTRA_MESSAGES)
        }
        return parcelables?.mapNotNull { it as? Bundle }.orEmpty()
    }

    private fun extractSenderFromMessageBundle(bundle: Bundle): String? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val person: Person? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                bundle.getParcelable("sender_person", Person::class.java)
            } else {
                @Suppress("DEPRECATION")
                bundle.getParcelable("sender_person")
            }
            val personName = person?.name?.toString()?.trim()
            if (!personName.isNullOrBlank()) return personName
        }
        return bundle.getCharSequence("sender")?.toString()?.trim()?.takeIf { it.isNotBlank() }
    }

    private fun resolveSenderName(
        explicitSender: String?,
        rawTitle: String,
        conversationTitle: String?,
        defaultSender: String
    ): String {
        val candidate = explicitSender?.takeIf { it.isNotBlank() }
            ?: rawTitle.takeIf { it.isNotBlank() }
            ?: conversationTitle?.takeIf { it.isNotBlank() }
            ?: defaultSender
        return candidate.trim().ifBlank { defaultSender }
    }

    private fun splitInboxLine(line: String, fallbackSender: String): Pair<String, String> {
        val colonIndex = line.indexOf(": ")
        return if (colonIndex in 1..60) {
            val sender = line.substring(0, colonIndex).trim()
            val message = line.substring(colonIndex + 2).trim()
            if (sender.isNotBlank() && message.isNotBlank()) {
                sender to message
            } else {
                fallbackSender to line
            }
        } else {
            fallbackSender to line
        }
    }

    internal fun isIgnoredTitle(title: String): Boolean {
        val lower = title.trim().lowercase()
        if (lower.isEmpty()) return false
        return lower == "whatsapp" ||
            lower == "whatsapp business" ||
            lower.contains("whatsapp web") ||
            lower.contains("chat backup") ||
            lower.contains("backup in progress") ||
            lower.contains("checking for new messages")
    }

    internal fun shouldIgnoreMessageText(text: String): Boolean {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return true
        val lower = trimmed.lowercase()
        if (lower in DELETED_NOTICE_TEXTS) return true
        return SUMMARY_OR_SYSTEM_REGEXES.any { it.matches(trimmed) }
    }

    internal fun buildDedupHash(
        packageName: String,
        senderName: String,
        conversationTitle: String?,
        messageText: String,
        timestampMillis: Long
    ): String {
        // Bucket to exact second to eliminate sub-second re-post jitter while preserving
        // distinct repeat messages sent at different times.
        val timestampSecond = timestampMillis / 1000L
        val normalized = buildString {
            append(packageName.trim().lowercase())
            append('|')
            append(senderName.trim().lowercase())
            append('|')
            append(conversationTitle.orEmpty().trim().lowercase())
            append('|')
            append(messageText.trim())
            append('|')
            append(timestampSecond)
        }
        val digest = MessageDigest.getInstance("SHA-256").digest(normalized.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }
}
