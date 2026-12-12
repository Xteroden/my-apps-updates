package com.example.screenshotcleaner.ui

import android.app.Application
import android.content.IntentSender
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.screenshotcleaner.data.NotifyMode
import com.example.screenshotcleaner.data.Permissions
import com.example.screenshotcleaner.data.RetentionMode
import com.example.screenshotcleaner.data.Screenshot
import com.example.screenshotcleaner.data.ScreenshotRepository
import com.example.screenshotcleaner.data.Settings
import com.example.screenshotcleaner.data.SettingsStore
import com.example.screenshotcleaner.work.Scheduler
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface DeleteEvent {
    data class NeedConfirmation(val sender: IntentSender) : DeleteEvent
    data class Done(val count: Int) : DeleteEvent
    data object Declined : DeleteEvent
}

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val store = SettingsStore(app)
    private val repo = ScreenshotRepository(app)

    val settings: StateFlow<Settings> =
        store.settings.stateIn(viewModelScope, SharingStarted.Eagerly, Settings())

    private val _all = MutableStateFlow<List<Screenshot>>(emptyList())
    val all: StateFlow<List<Screenshot>> = _all.asStateFlow()

    private val _loading = MutableStateFlow(true)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    val candidates: StateFlow<List<Screenshot>> =
        combine(_all, settings) { all, s -> repo.candidates(all, s) }
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _events = Channel<DeleteEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private var pendingCount = 0

    fun refresh() = viewModelScope.launch {
        _loading.value = true
        _all.value = repo.loadAll()
        _loading.value = false
    }

    fun setDays(days: Int) = update(reschedule = false) {
        it.copy(mode = RetentionMode.DAYS, days = days.coerceIn(1, 3650))
    }

    fun setCutoffDate(localStartOfDay: Long) = update(reschedule = false) {
        it.copy(mode = RetentionMode.DATE, cutoffDate = localStartOfDay)
    }

    fun setAutoDelete(enabled: Boolean) = update(reschedule = true) { it.copy(autoDelete = enabled) }

    fun setTime(hour: Int, minute: Int) = update(reschedule = true) { it.copy(hour = hour, minute = minute) }

    fun setNotifyMode(mode: NotifyMode) = update(reschedule = false) { it.copy(notifyMode = mode) }

    fun setLiquidGlass(enabled: Boolean) = update(reschedule = false) { it.copy(liquidGlass = enabled) }

    fun setGlassAnim(enabled: Boolean) = update(reschedule = false) { it.copy(glassAnim = enabled) }

    fun setAppIcon(icon: String) = update(reschedule = false) { it.copy(appIcon = icon) }

    fun toggleExcluded(id: Long) = update(reschedule = false) {
        it.copy(excluded = if (id in it.excluded) it.excluded - id else it.excluded + id)
    }

    fun clearExclusions() = update(reschedule = false) { it.copy(excluded = emptySet()) }

    fun deleteNow() = viewModelScope.launch {
        val items = candidates.value
        if (items.isEmpty()) return@launch
        if (Permissions.canDeleteSilently()) {
            val deleted = repo.deleteDirect(items)
            _events.send(DeleteEvent.Done(deleted))
            refresh()
        } else {
            pendingCount = items.size
            _events.send(DeleteEvent.NeedConfirmation(repo.createDeleteRequest(items)))
        }
    }

    fun onConfirmationResult(approved: Boolean) = viewModelScope.launch {
        _events.send(if (approved) DeleteEvent.Done(pendingCount) else DeleteEvent.Declined)
        pendingCount = 0
        refresh()
    }

    private fun update(reschedule: Boolean, transform: (Settings) -> Settings) = viewModelScope.launch {
        store.update(transform)
        if (reschedule) Scheduler.apply(getApplication(), store.settings.first())
    }
}
