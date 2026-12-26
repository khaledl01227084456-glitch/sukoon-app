package com.sukoon.appfreezer.engine

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.IBinder
import com.sukoon.appfreezer.BuildConfig
import com.sukoon.appfreezer.IShellService
import com.sukoon.appfreezer.data.ShizukuState
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import rikka.shizuku.Shizuku

object ShizukuEngine {
    const val REQUEST_CODE_SHIZUKU = 7012

    private val PACKAGE_NAME_REGEX = Regex("^[a-zA-Z0-9._]+$")

    private val _state = MutableStateFlow(ShizukuState())
    val state: StateFlow<ShizukuState> = _state.asStateFlow()

    @Volatile
    private var appContext: Context? = null

    @Volatile
    private var shellService: IShellService? = null

    @Volatile
    private var serviceWaiter: CompletableDeferred<IShellService?>? = null

    @Volatile
    private var initialized = false

    private val userServiceArgs by lazy {
        val ctx = appContext ?: error("ShizukuEngine not initialized")
        Shizuku.UserServiceArgs(ComponentName(ctx, ShellUserService::class.java))
            .daemon(false)
            .processNameSuffix("shell_service")
            .debuggable(BuildConfig.DEBUG)
            .version(BuildConfig.VERSION_CODE)
    }

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            val stub = service?.let { IShellService.Stub.asInterface(it) }
            shellService = stub
            serviceWaiter?.complete(stub)
            serviceWaiter = null
            refreshState()
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            shellService = null
            serviceWaiter?.complete(null)
            serviceWaiter = null
            refreshState()
        }
    }

    private val binderReceivedListener = Shizuku.OnBinderReceivedListener {
        refreshState()
    }

    private val binderDeadListener = Shizuku.OnBinderDeadListener {
        shellService = null
        refreshState()
    }

    private val permissionResultListener =
        Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
            if (requestCode == REQUEST_CODE_SHIZUKU) {
                refreshState()
                if (grantResult == PackageManager.PERMISSION_GRANTED) {
                    bindServiceIfReady()
                }
            }
        }

    fun init(context: Context) {
        if (initialized) return
        appContext = context.applicationContext
        initialized = true
        runCatching {
            Shizuku.addBinderReceivedListenerSticky(binderReceivedListener)
            Shizuku.addBinderDeadListener(binderDeadListener)
            Shizuku.addRequestPermissionResultListener(permissionResultListener)
        }
        refreshState()
    }

    fun refreshState(): ShizukuState {
        val ctx = appContext
        val installed = ctx?.let {
            runCatching {
                it.packageManager.getPackageInfo("moe.shizuku.privileged.api", 0)
                true
            }.getOrDefault(false)
        } ?: false

        val running = runCatching { Shizuku.pingBinder() }.getOrDefault(false)
        val hasPerm = if (running) {
            runCatching {
                if (Shizuku.isPreV11()) false
                else Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
            }.getOrDefault(false)
        } else {
            false
        }

        val connected = shellService?.asBinder()?.isBinderAlive == true
        val newState = ShizukuState(
            isInstalled = installed,
            isRunning = running,
            hasPermission = hasPerm,
            isServiceConnected = connected
        )
        _state.value = newState
        return newState
    }

    fun requestPermission(): Boolean {
        val current = refreshState()
        if (!current.isRunning) return false
        if (current.hasPermission) {
            bindServiceIfReady()
            return true
        }
        return runCatching {
            Shizuku.requestPermission(REQUEST_CODE_SHIZUKU)
            true
        }.getOrDefault(false)
    }

    fun bindServiceIfReady() {
        val current = refreshState()
        if (!current.isReady || current.isServiceConnected) return
        runCatching {
            Shizuku.bindUserService(userServiceArgs, serviceConnection)
        }
    }

    private suspend fun ensureService(): IShellService? = withContext(Dispatchers.Main) {
        val alive = shellService?.takeIf { runCatching { it.asBinder().isBinderAlive }.getOrDefault(false) }
        if (alive != null) return@withContext alive

        val current = refreshState()
        if (!current.isReady) return@withContext null

        val waiter = serviceWaiter ?: CompletableDeferred<IShellService?>().also {
            serviceWaiter = it
            runCatching {
                Shizuku.bindUserService(userServiceArgs, serviceConnection)
            }.onFailure {
                serviceWaiter = null
                return@withContext null
            }
        }

        withTimeoutOrNull(8_000L) { waiter.await() }
    }

    private suspend fun runShell(command: String): Pair<Boolean, String> {
        val service = ensureService() ?: return false to "Shizuku غير متصل"
        return withContext(Dispatchers.IO) {
            runCatching {
                val raw = service.exec(command)
                if (raw.startsWith("OK:")) {
                    true to raw.substringAfter(":", "").substringAfter(":", "")
                } else {
                    false to raw.substringAfter(":", raw)
                }
            }.getOrElse { err ->
                false to (err.message ?: "خطأ في تنفيذ الأمر")
            }
        }
    }

    private fun isValidPackage(packageName: String): Boolean =
        PACKAGE_NAME_REGEX.matches(packageName)

    /**
     * FREEZE: Completely disables the app for user 0 so it cannot run in background,
     * cannot auto-start, receives no broadcasts/push, and uses zero internet (NO VPN!).
     */
    suspend fun freezeApp(packageName: String): Boolean {
        if (!isValidPackage(packageName)) return false
        val (stopOk, _) = runShell("am force-stop $packageName")
        val (disableOk, _) = runShell("pm disable-user --user 0 $packageName")
        return disableOk || (stopOk && isEffectivelyDisabled(packageName))
    }

    /**
     * DEEP_STOP: Keeps launcher icon visible, force-stops the app, restricts background
     * execution, wake locks, standby bucket, and background network via OS netpolicy (NO VPN!).
     */
    suspend fun deepStopApp(packageName: String, uid: Int?): Boolean {
        if (!isValidPackage(packageName)) return false
        val (stopOk, _) = runShell("am force-stop $packageName")
        val (bgOk, _) = runShell("cmd appops set $packageName RUN_IN_BACKGROUND ignore")
        runShell("cmd appops set $packageName RUN_ANY_IN_BACKGROUND ignore")
        runShell("cmd appops set $packageName WAKE_LOCK ignore")
        runShell("am set-standby-bucket $packageName restricted")
        if (uid != null && uid > 0) {
            runShell("cmd netpolicy add restrict-background-blacklist $uid")
        }
        return stopOk || bgOk
    }

    /**
     * Fully restores an app from Freeze and/or Deep Stop restrictions.
     */
    suspend fun restoreApp(packageName: String, uid: Int?): Boolean {
        if (!isValidPackage(packageName)) return false
        val (enableOk, _) = runShell("pm enable --user 0 $packageName")
        runShell("pm unsuspend --user 0 $packageName")
        runShell("cmd appops set $packageName RUN_IN_BACKGROUND allow")
        runShell("cmd appops set $packageName RUN_ANY_IN_BACKGROUND allow")
        runShell("cmd appops set $packageName WAKE_LOCK allow")
        runShell("am set-standby-bucket $packageName active")
        if (uid != null && uid > 0) {
            runShell("cmd netpolicy remove restrict-background-blacklist $uid")
        }
        return enableOk
    }

    suspend fun forceStopOnly(packageName: String): Boolean {
        if (!isValidPackage(packageName)) return false
        val (ok, _) = runShell("am force-stop $packageName")
        return ok
    }

    private fun isEffectivelyDisabled(packageName: String): Boolean {
        val ctx = appContext ?: return false
        return runCatching {
            val state = ctx.packageManager.getApplicationEnabledSetting(packageName)
            state == PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER ||
                state == PackageManager.COMPONENT_ENABLED_STATE_DISABLED
        }.getOrDefault(false)
    }
}
