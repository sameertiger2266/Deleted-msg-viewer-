package com.sameer.deletedmessageviewer.service

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class ListenerServiceState(
    val isConnected: Boolean = false,
    val lastCaptureTimestampMillis: Long? = null,
    val lastErrorMessage: String? = null
)

object ServiceStatusMonitor {
    private val _state = MutableStateFlow(ListenerServiceState())
    val state: StateFlow<ListenerServiceState> = _state.asStateFlow()

    fun onConnected() {
        _state.update {
            it.copy(
                isConnected = true,
                lastErrorMessage = null
            )
        }
    }

    fun onDisconnected() {
        _state.update {
            it.copy(isConnected = false)
        }
    }

    fun onMessageCaptured(timestampMillis: Long) {
        _state.update {
            it.copy(
                isConnected = true,
                lastCaptureTimestampMillis = timestampMillis,
                lastErrorMessage = null
            )
        }
    }

    fun onError(message: String) {
        _state.update {
            it.copy(lastErrorMessage = message)
        }
    }
}
