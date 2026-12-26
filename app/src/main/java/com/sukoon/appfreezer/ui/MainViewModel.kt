package com.sukoon.appfreezer.ui

import android.app.Application
import android.content.Intent
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.sukoon.appfreezer.data.AppEntry
import com.sukoon.appfreezer.data.AppFilter
import com.sukoon.appfreezer.data.AppPrefs
import com.sukoon.appfreezer.data.AppRepository
import com.sukoon.appfreezer.data.ProtectionMode
import com.sukoon.appfreezer.data.ShizukuState
import com.sukoon.appfreezer.engine.ForceStopAccessibilityService
import com.sukoon.appfreezer.engine.ProtectionController
import com.sukoon.appfreezer.engine.ShizukuEngine
import com.sukoon.appfreezer.tile.SukoonTileService
import com.sukoon.appfreezer.widget.SukoonWidgetProvider
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MainUiState(
    val apps: List<AppEntry> = emptyList(),
    val isLoadingApps: Boolean = true,
    val isBusy: Boolean = false,
    val searchQuery: String = "",
    val selectedFilter: AppFilter = AppFilter.ALL,
    val selectedPackagesCount: Int = 0,
    val frozenCount: Int = 0,
    val restrictedCount: Int = 0,
    val isShieldLocked: Boolean = false,
    val mode: ProtectionMode = ProtectionMode.FREEZE,
    val showSystemApps: Boolean = false,
    val confirmBeforeFreeze: Boolean = true,
    val lastActionText: String = "",
    val shizukuState: ShizukuState = ShizukuState(),
    val isAccessibilityEnabled: Boolean = false,
    val showFreezeConfirmDialog: Boolean = false
) {
    val activeLockedCount: Int get() = frozenCount + restrictedCount

    val filteredApps: List<AppEntry>
        get() {
            val q = searchQuery.trim().lowercase()
            return apps.filter { app ->
                val matchesFilter = when (selectedFilter) {
                    AppFilter.ALL -> true
                    AppFilter.SELECTED -> app.isSelected
                    AppFilter.LOCKED -> app.isDisabledBySystemOrFreeze || app.isRestrictedBySukoon
                    AppFilter.USER -> !app.isSystem
                    AppFilter.SYSTEM -> app.isSystem
                }
                val matchesQuery = q.isEmpty() ||
                    app.label.lowercase().contains(q) ||
                    app.packageName.lowercase().contains(q)
                matchesFilter && matchesQuery
            }
        }
}

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val prefs = AppPrefs(appContext)
    private val repository = AppRepository(appContext, prefs)
    private val controller = ProtectionController(appContext, prefs, repository)

    private val _uiState = MutableStateFlow(
        MainUiState(
            isShieldLocked = prefs.isShieldLocked,
            mode = prefs.protectionMode,
            showSystemApps = prefs.showSystemApps,
            confirmBeforeFreeze = prefs.confirmBeforeFreeze,
            lastActionText = prefs.lastActionText,
            selectedPackagesCount = prefs.selectedPackages.size
        )
    )
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    init {
        ForceStopAccessibilityService.onBatchComplete = { stopped, skipped ->
            val msg = "اكتمل الإيقاف الإجباري: $stopped تطبيق (تم تخطي: $skipped)"
            prefs.lastActionText = msg
            _uiState.update { it.copy(lastActionText = msg, isBusy = false) }
            _messages.tryEmit(msg)
        }

        viewModelScope.launch {
            ShizukuEngine.state.collect { shizuku ->
                _uiState.update { it.copy(shizukuState = shizuku) }
            }
        }

        refreshEnvironment()
        loadApps()
    }

    fun refreshEnvironment() {
        val shizuku = ShizukuEngine.refreshState()
        if (shizuku.isReady) {
            ShizukuEngine.bindServiceIfReady()
        }
        val a11yEnabled = ForceStopAccessibilityService.isServiceEnabledInSettings(appContext) ||
            ForceStopAccessibilityService.isConnected.value

        _uiState.update {
            it.copy(
                shizukuState = shizuku,
                isAccessibilityEnabled = a11yEnabled,
                isShieldLocked = prefs.isShieldLocked,
                selectedPackagesCount = prefs.selectedPackages.size,
                lastActionText = prefs.lastActionText,
                mode = prefs.protectionMode
            )
        }
    }

    fun loadApps() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingApps = true) }
            val loaded = repository.loadApps(includeSystem = prefs.showSystemApps)
            val frozenCount = loaded.count { it.isDisabledBySystemOrFreeze }
            val restrictedCount = loaded.count { !it.isDisabledBySystemOrFreeze && it.isRestrictedBySukoon }
            _uiState.update {
                it.copy(
                    apps = loaded,
                    isLoadingApps = false,
                    selectedPackagesCount = prefs.selectedPackages.size,
                    frozenCount = frozenCount,
                    restrictedCount = restrictedCount,
                    isShieldLocked = prefs.isShieldLocked || frozenCount > 0 || restrictedCount > 0
                )
            }
        }
    }

    fun onSearchChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun onFilterChange(filter: AppFilter) {
        _uiState.update { it.copy(selectedFilter = filter) }
    }

    fun toggleAppSelected(packageName: String) {
        val updatedSet = prefs.toggleSelected(packageName)
        _uiState.update { state ->
            state.copy(
                apps = state.apps.map { entry ->
                    if (entry.packageName == packageName) {
                        entry.copy(isSelected = packageName in updatedSet)
                    } else {
                        entry
                    }
                },
                selectedPackagesCount = updatedSet.size
            )
        }
        SukoonTileService.requestUpdate(appContext)
        SukoonWidgetProvider.updateAll(appContext)
    }

    fun clearAllSelected() {
        prefs.selectedPackages = emptySet()
        _uiState.update { state ->
            state.copy(
                apps = state.apps.map { it.copy(isSelected = false) },
                selectedPackagesCount = 0
            )
        }
        _messages.tryEmit("تم مسح التحديد")
        SukoonTileService.requestUpdate(appContext)
        SukoonWidgetProvider.updateAll(appContext)
    }

    fun setMode(mode: ProtectionMode) {
        prefs.protectionMode = mode
        _uiState.update { it.copy(mode = mode) }
    }

    fun setShowSystemApps(show: Boolean) {
        prefs.showSystemApps = show
        _uiState.update { it.copy(showSystemApps = show) }
        loadApps()
    }

    fun setConfirmBeforeFreeze(confirm: Boolean) {
        prefs.confirmBeforeFreeze = confirm
        _uiState.update { it.copy(confirmBeforeFreeze = confirm) }
    }

    fun onMasterButtonClicked() {
        val current = _uiState.value
        if (current.isBusy) return

        if (current.isShieldLocked) {
            unlockAll()
        } else {
            if (current.selectedPackagesCount == 0) {
                _messages.tryEmit("اختار تطبيقات الأول من تبويب «التطبيقات»")
                return
            }
            if (current.mode == ProtectionMode.FREEZE && current.confirmBeforeFreeze) {
                _uiState.update { it.copy(showFreezeConfirmDialog = true) }
            } else {
                lockSelected()
            }
        }
    }

    fun dismissFreezeDialog() {
        _uiState.update { it.copy(showFreezeConfirmDialog = false) }
    }

    fun confirmAndLock() {
        _uiState.update { it.copy(showFreezeConfirmDialog = false) }
        lockSelected()
    }

    fun lockSelected() {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val result = controller.lockSelected()
            _messages.tryEmit(result.message)
            _uiState.update {
                it.copy(
                    isBusy = false,
                    isShieldLocked = prefs.isShieldLocked,
                    lastActionText = prefs.lastActionText
                )
            }
            loadApps()
        }
    }

    fun unlockAll() {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val result = controller.unlockAll()
            _messages.tryEmit(result.message)
            _uiState.update {
                it.copy(
                    isBusy = false,
                    isShieldLocked = prefs.isShieldLocked,
                    lastActionText = prefs.lastActionText
                )
            }
            loadApps()
        }
    }

    fun lockSingleApp(packageName: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val result = controller.lockSingleApp(packageName)
            _messages.tryEmit(result.message)
            _uiState.update {
                it.copy(
                    isBusy = false,
                    isShieldLocked = prefs.isShieldLocked,
                    lastActionText = prefs.lastActionText
                )
            }
            loadApps()
        }
    }

    fun unlockSingleApp(packageName: String, launchAfter: Boolean) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val result = controller.unlockSingleApp(packageName, launchAfter)
            _messages.tryEmit(result.message)
            _uiState.update {
                it.copy(
                    isBusy = false,
                    isShieldLocked = prefs.isShieldLocked,
                    lastActionText = prefs.lastActionText
                )
            }
            loadApps()
        }
    }

    fun requestShizukuPermission() {
        val state = ShizukuEngine.refreshState()
        if (!state.isInstalled) {
            _messages.tryEmit("ثبّت تطبيق Shizuku الأول من Google Play أو GitHub")
            return
        }
        if (!state.isRunning) {
            openShizukuApp()
            _messages.tryEmit("شغّل خدمة Shizuku من جوه تطبيق Shizuku الأول")
            return
        }
        val requested = ShizukuEngine.requestPermission()
        if (!requested) {
            _messages.tryEmit("تعذّر طلب الصلاحية — افتح Shizuku وتأكد إنه شغال")
        }
    }

    fun openShizukuApp() {
        val launch = appContext.packageManager.getLaunchIntentForPackage("moe.shizuku.privileged.api")
        if (launch != null) {
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            appContext.startActivity(launch)
        } else {
            _messages.tryEmit("تطبيق Shizuku غير مثبت على الجهاز")
        }
    }

    fun openAccessibilitySettings() {
        runCatching {
            val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            appContext.startActivity(intent)
        }.onFailure {
            _messages.tryEmit("افتح إعدادات الجهاز > إمكانية الوصول > سكون")
        }
    }

    override fun onCleared() {
        if (ForceStopAccessibilityService.onBatchComplete != null) {
            ForceStopAccessibilityService.onBatchComplete = null
        }
        super.onCleared()
    }
}
