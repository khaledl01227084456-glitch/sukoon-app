package com.sukoon.appfreezer.engine

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.TextUtils
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Toast
import com.sukoon.appfreezer.MainActivity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.ArrayDeque

/**
 * Optional zero-Shizuku, zero-VPN fallback that opens each selected app's App Info screen
 * and clicks "إيقاف إجباري / Force stop" -> "موافق / OK" automatically when triggered.
 */
class ForceStopAccessibilityService : AccessibilityService() {

    private val handler = Handler(Looper.getMainLooper())
    private var timeoutRunnable: Runnable? = null
    private var clickedForceStop = false
    private var clickedConfirm = false
    private var lastActionTime = 0L

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        _isConnected.value = true
    }

    override fun onUnbind(intent: Intent?): Boolean {
        instance = null
        _isConnected.value = false
        clearQueue()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        instance = null
        _isConnected.value = false
        clearQueue()
        super.onDestroy()
    }

    override fun onInterrupt() {
        cancelTimeout()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (!isProcessing || currentPackage == null) return
        val now = System.currentTimeMillis()
        if (now - lastActionTime < 220L) return

        val root = rootInActiveWindow ?: return

        // Step 2: If confirmation dialog is showing, click confirm first
        if (clickedForceStop && !clickedConfirm) {
            if (tryClickConfirm(root)) {
                clickedConfirm = true
                lastActionTime = now
                stoppedCount++
                handler.postDelayed({ advanceToNext() }, 360L)
                return
            }
        }

        // Step 1: Click Force Stop button on App Info screen
        if (!clickedForceStop) {
            val found = tryClickForceStop(root)
            if (found == ClickResult.CLICKED) {
                clickedForceStop = true
                lastActionTime = now
                scheduleTimeout(3_000L)
                return
            } else if (found == ClickResult.DISABLED_ALREADY) {
                lastActionTime = now
                skippedCount++
                handler.postDelayed({ advanceToNext() }, 200L)
                return
            }
        }
    }

    private enum class ClickResult { NOT_FOUND, DISABLED_ALREADY, CLICKED }

    private fun tryClickForceStop(root: AccessibilityNodeInfo): ClickResult {
        // Common resource IDs across AOSP, Pixel, Samsung, Xiaomi, etc.
        val knownIds = listOf(
            "com.android.settings:id/force_stop_button",
            "com.android.settings:id/button2",
            "com.android.settings:id/action_button"
        )
        for (id in knownIds) {
            val nodes = root.findAccessibilityNodeInfosByViewId(id)
            for (node in nodes) {
                val text = buildNodeLabel(node)
                if (FORCE_STOP_LABELS.any { text.contains(it, ignoreCase = true) }) {
                    if (!node.isEnabled) return ClickResult.DISABLED_ALREADY
                    if (clickNodeOrParent(node)) return ClickResult.CLICKED
                }
            }
        }

        // Search by Arabic & English text labels
        for (label in FORCE_STOP_LABELS) {
            val nodes = root.findAccessibilityNodeInfosByText(label)
            for (node in nodes) {
                val txt = buildNodeLabel(node)
                if (txt.length > 32) continue
                if (!node.isEnabled && (node.isClickable || node.parent?.isEnabled == false)) {
                    return ClickResult.DISABLED_ALREADY
                }
                if (clickNodeOrParent(node)) return ClickResult.CLICKED
            }
        }
        return ClickResult.NOT_FOUND
    }

    private fun tryClickConfirm(root: AccessibilityNodeInfo): Boolean {
        val confirmIds = listOf("android:id/button1", "com.android.settings:id/button1")
        for (id in confirmIds) {
            val nodes = root.findAccessibilityNodeInfosByViewId(id)
            for (node in nodes) {
                if (node.isEnabled && clickNodeOrParent(node)) {
                    return true
                }
            }
        }
        for (label in CONFIRM_LABELS) {
            val nodes = root.findAccessibilityNodeInfosByText(label)
            for (node in nodes) {
                val txt = buildNodeLabel(node)
                if (txt.length > 24) continue
                if (node.isEnabled && clickNodeOrParent(node)) {
                    return true
                }
            }
        }
        return false
    }

    private fun buildNodeLabel(node: AccessibilityNodeInfo): String =
        ((node.text ?: "").toString() + " " + (node.contentDescription ?: "").toString()).trim()

    private fun clickNodeOrParent(node: AccessibilityNodeInfo): Boolean {
        var current: AccessibilityNodeInfo? = node
        var depth = 0
        while (current != null && depth < 4) {
            if (current.isClickable && current.isEnabled) {
                return current.performAction(AccessibilityNodeInfo.ACTION_CLICK)
            }
            current = current.parent
            depth++
        }
        return false
    }

    private fun startQueue(packages: List<String>) {
        queue.clear()
        queue.addAll(packages)
        stoppedCount = 0
        skippedCount = 0
        isProcessing = true
        advanceToNext()
    }

    private fun advanceToNext() {
        cancelTimeout()
        clickedForceStop = false
        clickedConfirm = false
        val nextPkg = queue.pollFirst()
        if (nextPkg == null) {
            finishQueue()
            return
        }
        currentPackage = nextPkg
        val opened = runCatching {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:$nextPkg")
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_NO_HISTORY
                )
            }
            startActivity(intent)
            true
        }.getOrDefault(false)

        if (!opened) {
            advanceToNext()
        } else {
            scheduleTimeout(3_600L)
        }
    }

    private fun scheduleTimeout(delayMs: Long) {
        cancelTimeout()
        val runnable = Runnable {
            if (!isProcessing) return@Runnable
            if (clickedForceStop && !clickedConfirm) {
                // Dialog didn't appear or already stopped
                stoppedCount++
            } else {
                skippedCount++
            }
            advanceToNext()
        }
        timeoutRunnable = runnable
        handler.postDelayed(runnable, delayMs)
    }

    private fun cancelTimeout() {
        timeoutRunnable?.let { handler.removeCallbacks(it) }
        timeoutRunnable = null
    }

    private fun finishQueue() {
        cancelTimeout()
        isProcessing = false
        currentPackage = null
        val doneMsg = "تم إيقاف $stoppedCount تطبيق (متوقف بالفعل/تم تخطيه: $skippedCount)"
        Toast.makeText(applicationContext, doneMsg, Toast.LENGTH_SHORT).show()
        onBatchComplete?.invoke(stoppedCount, skippedCount)
        // Bring user back to Sukoon
        runCatching {
            val backIntent = Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }
            startActivity(backIntent)
        }
    }

    private fun clearQueue() {
        cancelTimeout()
        queue.clear()
        currentPackage = null
        isProcessing = false
    }

    companion object {
        private val FORCE_STOP_LABELS = listOf(
            "إيقاف إجباري",
            "فرض الإيقاف",
            "إنهاء إجباري",
            "Force stop",
            "FORCE STOP",
            "إيقاف"
        )

        private val CONFIRM_LABELS = listOf(
            "موافق",
            "حسناً",
            "حسنا",
            "نعم",
            "OK",
            "إيقاف إجباري",
            "Force stop"
        )

        private val _isConnected = MutableStateFlow(false)
        val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

        @Volatile
        private var instance: ForceStopAccessibilityService? = null

        @Volatile
        var isProcessing: Boolean = false
            private set

        @Volatile
        private var currentPackage: String? = null

        private val queue: ArrayDeque<String> = ArrayDeque()
        private var stoppedCount = 0
        private var skippedCount = 0

        var onBatchComplete: ((stopped: Int, skipped: Int) -> Unit)? = null

        fun isServiceEnabledInSettings(context: Context): Boolean {
            val enabledServices = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            ) ?: return false
            val target = "${context.packageName}/${ForceStopAccessibilityService::class.java.name}"
            val shortTarget = "${context.packageName}/.engine.ForceStopAccessibilityService"
            val splitter = TextUtils.SimpleStringSplitter(':')
            splitter.setString(enabledServices)
            while (splitter.hasNext()) {
                val item = splitter.next()
                if (item.equals(target, ignoreCase = true) ||
                    item.equals(shortTarget, ignoreCase = true)
                ) {
                    return true
                }
            }
            return false
        }

        fun enqueueForceStop(packages: List<String>): Boolean {
            val service = instance ?: return false
            if (packages.isEmpty()) return false
            service.handler.post { service.startQueue(packages) }
            return true
        }
    }
}
