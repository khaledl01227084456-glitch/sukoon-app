package com.sukoon.appfreezer.engine

import android.content.Context
import com.sukoon.appfreezer.data.AppPrefs
import com.sukoon.appfreezer.data.AppRepository
import com.sukoon.appfreezer.data.OperationResult
import com.sukoon.appfreezer.data.ProtectionMode
import com.sukoon.appfreezer.tile.SukoonTileService
import com.sukoon.appfreezer.widget.SukoonWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Coordinates locking / unlocking selected apps across Shizuku (Freeze / Deep Stop)
 * and Accessibility (auto Force Stop) engines — completely VPN-free and root-free.
 */
class ProtectionController(
    private val context: Context,
    private val prefs: AppPrefs = AppPrefs(context),
    private val repository: AppRepository = AppRepository(context, prefs)
) {

    suspend fun lockSelected(modeOverride: ProtectionMode? = null): OperationResult =
        withContext(Dispatchers.IO) {
            val selected = prefs.selectedPackages.toList()
            if (selected.isEmpty()) {
                return@withContext OperationResult(
                    successCount = 0,
                    failedCount = 0,
                    message = "اختار تطبيق واحد على الأقل من تبويب التطبيقات الأول",
                    isError = true
                )
            }

            val mode = modeOverride ?: prefs.protectionMode
            when (mode) {
                ProtectionMode.FREEZE -> {
                    val shizuku = ShizukuEngine.refreshState()
                    if (!shizuku.isReady) {
                        return@withContext OperationResult(
                            successCount = 0,
                            failedCount = selected.size,
                            message = buildShizukuErrorMessage(shizuku.isInstalled, shizuku.isRunning),
                            isError = true
                        )
                    }
                    var ok = 0
                    var fail = 0
                    for (pkg in selected) {
                        if (ShizukuEngine.freezeApp(pkg)) {
                            prefs.markFrozen(pkg, true)
                            ok++
                        } else {
                            fail++
                        }
                    }
                    prefs.isShieldLocked = ok > 0
                    val msg = if (fail == 0) {
                        "تم تجميد $ok تطبيق تماماً (صفر خلفية وصفر إنترنت)"
                    } else {
                        "تم تجميد $ok تطبيق وتعذّر $fail تطبيق"
                    }
                    prefs.lastActionText = msg
                    notifyExternalUi()
                    OperationResult(ok, fail, msg, isError = ok == 0)
                }

                ProtectionMode.DEEP_STOP -> {
                    val shizuku = ShizukuEngine.refreshState()
                    if (!shizuku.isReady) {
                        return@withContext OperationResult(
                            successCount = 0,
                            failedCount = selected.size,
                            message = buildShizukuErrorMessage(shizuku.isInstalled, shizuku.isRunning),
                            isError = true
                        )
                    }
                    var ok = 0
                    var fail = 0
                    for (pkg in selected) {
                        val uid = repository.getUid(pkg)
                        if (ShizukuEngine.deepStopApp(pkg, uid)) {
                            prefs.markRestricted(pkg, true)
                            ok++
                        } else {
                            fail++
                        }
                    }
                    prefs.isShieldLocked = ok > 0
                    val msg = if (fail == 0) {
                        "تم إيقاف وتقييد $ok تطبيق ومنع خلفيتهم وشبكتهم"
                    } else {
                        "تم تقييد $ok تطبيق وتعذّر $fail تطبيق"
                    }
                    prefs.lastActionText = msg
                    notifyExternalUi()
                    OperationResult(ok, fail, msg, isError = ok == 0)
                }

                ProtectionMode.ACCESSIBILITY -> {
                    val started = ForceStopAccessibilityService.enqueueForceStop(selected)
                    if (!started) {
                        return@withContext OperationResult(
                            successCount = 0,
                            failedCount = selected.size,
                            message = "فعّل خدمة «سكون» من إعدادات إمكانية الوصول الأول",
                            isError = true
                        )
                    }
                    prefs.isShieldLocked = true
                    val msg = "بدأ الإيقاف الإجباري التلقائي لـ ${selected.size} تطبيق..."
                    prefs.lastActionText = msg
                    notifyExternalUi()
                    OperationResult(selected.size, 0, msg, isError = false)
                }
            }
        }

    suspend fun unlockAll(): OperationResult = withContext(Dispatchers.IO) {
        val toRestore = (prefs.frozenPackages + prefs.restrictedPackages + prefs.selectedPackages)
        if (toRestore.isEmpty()) {
            prefs.isShieldLocked = false
            notifyExternalUi()
            return@withContext OperationResult(0, 0, "مفيش تطبيقات مقفولة حالياً")
        }

        val shizuku = ShizukuEngine.refreshState()
        val needsShizuku = prefs.frozenPackages.isNotEmpty() || prefs.restrictedPackages.isNotEmpty()

        if (needsShizuku && !shizuku.isReady) {
            return@withContext OperationResult(
                successCount = 0,
                failedCount = toRestore.size,
                message = "شغّل Shizuku واسمح بالصلاحية عشان تفك تجميد التطبيقات فوراً",
                isError = true
            )
        }

        if (!needsShizuku && !shizuku.isReady) {
            prefs.isShieldLocked = false
            val msg = "تم فتح القفل — التطبيقات متاحة دلوقتي"
            prefs.lastActionText = msg
            notifyExternalUi()
            return@withContext OperationResult(toRestore.size, 0, msg)
        }

        var ok = 0
        var fail = 0
        for (pkg in toRestore) {
            val uid = repository.getUid(pkg)
            if (ShizukuEngine.restoreApp(pkg, uid)) {
                prefs.markFrozen(pkg, false)
                prefs.markRestricted(pkg, false)
                ok++
            } else {
                // Still clear if it wasn't actually disabled
                if (!repository.isPackageDisabled(pkg)) {
                    prefs.markFrozen(pkg, false)
                    prefs.markRestricted(pkg, false)
                    ok++
                } else {
                    fail++
                }
            }
        }

        prefs.isShieldLocked = fail > 0 && prefs.frozenPackages.isNotEmpty()
        val msg = if (fail == 0) {
            "تم فتح وإرجاع $ok تطبيق للعمل الطبيعي"
        } else {
            "تم فتح $ok تطبيق وتعذّر فتح $fail تطبيق"
        }
        prefs.lastActionText = msg
        notifyExternalUi()
        OperationResult(ok, fail, msg, isError = ok == 0 && fail > 0)
    }

    suspend fun lockSingleApp(packageName: String): OperationResult = withContext(Dispatchers.IO) {
        val label = repository.getAppLabel(packageName)
        when (prefs.protectionMode) {
            ProtectionMode.FREEZE -> {
                if (!ShizukuEngine.refreshState().isReady) {
                    return@withContext OperationResult(0, 1, "Shizuku غير جاهز لتجميد $label", true)
                }
                val ok = ShizukuEngine.freezeApp(packageName)
                if (ok) {
                    prefs.markFrozen(packageName, true)
                    prefs.isShieldLocked = true
                    val msg = "تم تجميد $label تماماً"
                    prefs.lastActionText = msg
                    notifyExternalUi()
                    OperationResult(1, 0, msg)
                } else {
                    OperationResult(0, 1, "تعذّر تجميد $label", true)
                }
            }

            ProtectionMode.DEEP_STOP -> {
                if (!ShizukuEngine.refreshState().isReady) {
                    return@withContext OperationResult(0, 1, "Shizuku غير جاهز لإيقاف $label", true)
                }
                val ok = ShizukuEngine.deepStopApp(packageName, repository.getUid(packageName))
                if (ok) {
                    prefs.markRestricted(packageName, true)
                    prefs.isShieldLocked = true
                    val msg = "تم إيقاف وتقييد $label"
                    prefs.lastActionText = msg
                    notifyExternalUi()
                    OperationResult(1, 0, msg)
                } else {
                    OperationResult(0, 1, "تعذّر تقييد $label", true)
                }
            }

            ProtectionMode.ACCESSIBILITY -> {
                val started = ForceStopAccessibilityService.enqueueForceStop(listOf(packageName))
                if (started) {
                    OperationResult(1, 0, "جاري إيقاف $label...")
                } else {
                    OperationResult(0, 1, "فعّل إمكانية الوصول الأول", true)
                }
            }
        }
    }

    suspend fun unlockSingleApp(packageName: String, launchAfter: Boolean): OperationResult =
        withContext(Dispatchers.IO) {
            val label = repository.getAppLabel(packageName)
            val isDisabled = repository.isPackageDisabled(packageName)
            val wasRestricted = packageName in prefs.restrictedPackages

            if (isDisabled || wasRestricted) {
                if (!ShizukuEngine.refreshState().isReady) {
                    return@withContext OperationResult(
                        0, 1,
                        "شغّل Shizuku عشان تفتح $label",
                        true
                    )
                }
                val ok = ShizukuEngine.restoreApp(packageName, repository.getUid(packageName))
                if (ok || !repository.isPackageDisabled(packageName)) {
                    prefs.markFrozen(packageName, false)
                    prefs.markRestricted(packageName, false)
                    if (prefs.frozenPackages.isEmpty() && prefs.restrictedPackages.isEmpty()) {
                        prefs.isShieldLocked = false
                    }
                    notifyExternalUi()
                } else {
                    return@withContext OperationResult(0, 1, "تعذّر فتح $label", true)
                }
            }

            if (launchAfter) {
                repository.launchApp(packageName)
            }
            val msg = if (launchAfter) "تم فتح $label" else "تم تفعيل $label"
            prefs.lastActionText = msg
            OperationResult(1, 0, msg)
        }

    suspend fun toggleMasterShield(): OperationResult {
        return if (prefs.isShieldLocked) {
            unlockAll()
        } else {
            lockSelected()
        }
    }

    private fun notifyExternalUi() {
        runCatching { SukoonTileService.requestUpdate(context) }
        runCatching { SukoonWidgetProvider.updateAll(context) }
    }

    private fun buildShizukuErrorMessage(installed: Boolean, running: Boolean): String = when {
        !installed -> "تطبيق Shizuku غير مثبت — ثبّته أو استخدم وضع إمكانية الوصول"
        !running -> "Shizuku غير شغّال حالياً — افتحه وشغّل الخدمة الأول"
        else -> "اضغط «منح صلاحية Shizuku» عشان التطبيق يقدر يجمد التطبيقات"
    }
}
