package com.sameer.deletedmessageviewer.service

import android.content.ComponentName
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import com.sameer.deletedmessageviewer.DeletedMessageViewerApp
import com.sameer.deletedmessageviewer.data.model.SupportedPackages
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class MessageNotificationListenerService : NotificationListenerService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onListenerConnected() {
        super.onListenerConnected()
        ServiceStatusMonitor.onConnected()
        Log.i(TAG, "Notification listener connected")
        scanActiveNotifications()
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        ServiceStatusMonitor.onDisconnected()
        Log.w(TAG, "Notification listener disconnected; requesting rebind")
        runCatching {
            requestRebind(ComponentName(this, MessageNotificationListenerService::class.java))
        }.onFailure { error ->
            ServiceStatusMonitor.onError(error.message ?: "Unable to rebind listener service")
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        val packageName = sbn.packageName ?: return
        if (!SupportedPackages.isSupported(packageName)) return

        serviceScope.launch {
            processNotification(sbn)
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        // Intentionally do NOT mark any saved message as deleted.
        // Android removes notifications when a user reads, swipes, or dismisses them,
        // so removal does not reliably indicate a WhatsApp "Delete for Everyone" event.
    }

    private fun scanActiveNotifications() {
        serviceScope.launch {
            runCatching {
                val active = activeNotifications ?: return@runCatching
                for (sbn in active) {
                    if (SupportedPackages.isSupported(sbn.packageName)) {
                        processNotification(sbn)
                    }
                }
            }.onFailure { error ->
                Log.w(TAG, "Could not scan active notifications", error)
            }
        }
    }

    private suspend fun processNotification(sbn: StatusBarNotification) {
        runCatching {
            val app = application as? DeletedMessageViewerApp ?: return
            val prefs = app.container.appPreferences.preferencesFlow.first()
            if (!prefs.isPackageEnabled(sbn.packageName)) return

            val parsedMessages = MessageNotificationParser.parse(sbn)
            if (parsedMessages.isEmpty()) return

            val saveResult = app.container.messageRepository.saveMessages(parsedMessages)
            saveResult.onSuccess { insertedCount ->
                if (insertedCount > 0) {
                    ServiceStatusMonitor.onMessageCaptured(System.currentTimeMillis())
                }
            }.onFailure { error ->
                Log.e(TAG, "Database error while saving notification", error)
                ServiceStatusMonitor.onError("Could not save notification locally.")
            }
        }.onFailure { error ->
            Log.e(TAG, "Unexpected error processing notification", error)
            ServiceStatusMonitor.onError("Skipped an unsupported notification format.")
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val TAG = "DMVListenerService"
    }
}
