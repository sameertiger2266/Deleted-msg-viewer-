package com.sameer.deletedmessageviewer.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sameer.deletedmessageviewer.AppContainer
import com.sameer.deletedmessageviewer.data.local.CapturedMessageEntity
import com.sameer.deletedmessageviewer.data.model.SupportedPackages
import com.sameer.deletedmessageviewer.data.model.ThemeMode
import com.sameer.deletedmessageviewer.data.model.UserPreferences
import com.sameer.deletedmessageviewer.service.ListenerServiceState
import com.sameer.deletedmessageviewer.service.ServiceStatusMonitor
import com.sameer.deletedmessageviewer.util.NotificationAccessHelper
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class PackageFilter(val packageNameValue: String?) {
    ALL(null),
    WHATSAPP(SupportedPackages.WHATSAPP),
    WHATSAPP_BUSINESS(SupportedPackages.WHATSAPP_BUSINESS)
}

data class SystemStatusUiState(
    val isNotificationAccessEnabled: Boolean = false,
    val isWhatsappInstalled: Boolean = false,
    val isWhatsappBusinessInstalled: Boolean = false,
    val appVersion: String = "1.0",
    val serviceState: ListenerServiceState = ListenerServiceState()
)

data class HistoryFilterState(
    val query: String = "",
    val packageFilter: PackageFilter = PackageFilter.ALL
)

class MainViewModel(
    application: Application,
    private val container: AppContainer
) : AndroidViewModel(application) {

    private val _systemStatus = MutableStateFlow(
        SystemStatusUiState(
            isNotificationAccessEnabled = NotificationAccessHelper.isNotificationAccessEnabled(application),
            isWhatsappInstalled = NotificationAccessHelper.isPackageInstalled(application, SupportedPackages.WHATSAPP),
            isWhatsappBusinessInstalled = NotificationAccessHelper.isPackageInstalled(application, SupportedPackages.WHATSAPP_BUSINESS),
            appVersion = NotificationAccessHelper.getAppVersionName(application),
            serviceState = ServiceStatusMonitor.state.value
        )
    )

    val systemStatus: StateFlow<SystemStatusUiState> = combine(
        _systemStatus,
        ServiceStatusMonitor.state
    ) { local, liveService ->
        local.copy(serviceState = liveService)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = _systemStatus.value
    )

    val preferences: StateFlow<UserPreferences> = container.appPreferences.preferencesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UserPreferences()
        )

    private val _historyFilter = MutableStateFlow(HistoryFilterState())
    val historyFilter: StateFlow<HistoryFilterState> = _historyFilter.asStateFlow()

    private val _uiMessage = MutableStateFlow<String?>(null)
    val uiMessage: StateFlow<String?> = _uiMessage.asStateFlow()

    val totalMessageCount: StateFlow<Int> = container.messageRepository.messageCount
        .catch {
            _uiMessage.value = "Unable to read message count from local database."
            emit(0)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = 0
        )

    val latestMessage: StateFlow<CapturedMessageEntity?> = container.messageRepository.latestMessage
        .catch {
            _uiMessage.value = "Unable to read latest notification from local database."
            emit(null)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null
        )

    @OptIn(ExperimentalCoroutinesApi::class)
    val filteredMessages: StateFlow<List<CapturedMessageEntity>> = _historyFilter
        .flatMapLatest { filter ->
            container.messageRepository.observeFilteredMessages(
                query = filter.query,
                packageFilter = filter.packageFilter.packageNameValue
            )
        }
        .catch {
            _uiMessage.value = "Unable to load saved messages from local database."
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    fun observeMessageById(id: Long): StateFlow<CapturedMessageEntity?> =
        container.messageRepository.observeMessageById(id)
            .catch {
                _uiMessage.value = "Unable to load message details."
                emit(null)
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = null
            )

    fun refreshSystemStatus() {
        val context = getApplication<Application>()
        _systemStatus.update {
            it.copy(
                isNotificationAccessEnabled = NotificationAccessHelper.isNotificationAccessEnabled(context),
                isWhatsappInstalled = NotificationAccessHelper.isPackageInstalled(context, SupportedPackages.WHATSAPP),
                isWhatsappBusinessInstalled = NotificationAccessHelper.isPackageInstalled(context, SupportedPackages.WHATSAPP_BUSINESS),
                appVersion = NotificationAccessHelper.getAppVersionName(context)
            )
        }
    }

    fun updateSearchQuery(query: String) {
        _historyFilter.update { it.copy(query = query) }
    }

    fun updatePackageFilter(filter: PackageFilter) {
        _historyFilter.update { it.copy(packageFilter = filter) }
    }

    fun deleteMessage(id: Long) {
        viewModelScope.launch {
            container.messageRepository.deleteMessageById(id)
                .onSuccess { _uiMessage.value = "Saved message deleted." }
                .onFailure { _uiMessage.value = "Could not delete message. Please try again." }
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            container.messageRepository.clearAllHistory()
                .onSuccess { _uiMessage.value = "All saved notification history cleared." }
                .onFailure { _uiMessage.value = "Could not clear history. Please try again." }
        }
    }

    fun setMonitoringEnabled(enabled: Boolean) {
        viewModelScope.launch {
            container.appPreferences.setMonitoringEnabled(enabled)
        }
    }

    fun setWhatsappEnabled(enabled: Boolean) {
        viewModelScope.launch {
            container.appPreferences.setWhatsappEnabled(enabled)
        }
    }

    fun setWhatsappBusinessEnabled(enabled: Boolean) {
        viewModelScope.launch {
            container.appPreferences.setWhatsappBusinessEnabled(enabled)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            container.appPreferences.setThemeMode(mode)
        }
    }

    fun consumeUiMessage() {
        _uiMessage.value = null
    }

    class Factory(
        private val application: Application,
        private val container: AppContainer
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(MainViewModel::class.java)) {
                "Unknown ViewModel class: ${modelClass.name}"
            }
            return MainViewModel(application, container) as T
        }
    }
}
