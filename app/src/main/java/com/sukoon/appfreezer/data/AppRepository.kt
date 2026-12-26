package com.sukoon.appfreezer.data

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.provider.Settings
import android.provider.Telephony
import android.telecom.TelecomManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AppRepository(
    private val context: Context,
    private val prefs: AppPrefs
) {
    private val pm: PackageManager = context.packageManager

    private fun getCriticalProtectedPackages(): Set<String> {
        val protectedSet = mutableSetOf(
            context.packageName,
            "android",
            "com.android.systemui",
            "com.android.settings",
            "com.android.phone",
            "com.android.server.telecom",
            "com.android.shell",
            "com.android.packageinstaller",
            "com.google.android.packageinstaller",
            "com.android.permissioncontroller",
            "com.google.android.permissioncontroller",
            "com.android.providers.settings",
            "com.android.providers.contacts",
            "com.android.providers.telephony",
            "com.android.providers.media",
            "com.android.keychain",
            "com.android.inputdevices",
            "com.android.bluetooth",
            "com.android.nfc",
            "com.android.wifi.resources",
            "moe.shizuku.privileged.api"
        )

        // Protect default launcher so the user can never lose their home screen
        runCatching {
            val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
            val resolvedHome = pm.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
            resolvedHome?.activityInfo?.packageName?.let { protectedSet.add(it) }
        }

        // Protect active keyboard / input method
        runCatching {
            val defaultIme = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.DEFAULT_INPUT_METHOD
            )
            defaultIme?.substringBefore("/")?.takeIf { it.isNotBlank() }?.let {
                protectedSet.add(it)
            }
        }

        // Protect default SMS & dialer apps
        runCatching {
            Telephony.Sms.getDefaultSmsPackage(context)?.let { protectedSet.add(it) }
        }
        runCatching {
            val telecom = context.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager
            telecom?.defaultDialerPackage?.let { protectedSet.add(it) }
        }

        return protectedSet
    }

    suspend fun loadApps(includeSystem: Boolean): List<AppEntry> = withContext(Dispatchers.IO) {
        val protectedPackages = getCriticalProtectedPackages()
        val selected = prefs.selectedPackages
        val restricted = prefs.restrictedPackages

        val flags = PackageManager.GET_META_DATA or PackageManager.MATCH_DISABLED_COMPONENTS
        val installed = pm.getInstalledApplications(flags)

        installed
            .asSequence()
            .filter { appInfo ->
                val pkg = appInfo.packageName
                if (pkg in protectedPackages) return@filter false
                val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0 &&
                    (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) == 0
                if (isSystem && !includeSystem && pkg !in selected && pkg !in restricted) {
                    return@filter false
                }
                // For system apps, only show ones that actually have a launcher icon or are already selected
                if (isSystem && pkg !in selected && pkg !in restricted) {
                    val hasLaunch = pm.getLaunchIntentForPackage(pkg) != null
                    if (!hasLaunch) return@filter false
                }
                true
            }
            .map { appInfo ->
                val pkg = appInfo.packageName
                val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0 &&
                    (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) == 0
                val enabledState = runCatching { pm.getApplicationEnabledSetting(pkg) }
                    .getOrDefault(PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)
                val isDisabled = !appInfo.enabled ||
                    enabledState == PackageManager.COMPONENT_ENABLED_STATE_DISABLED ||
                    enabledState == PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER ||
                    enabledState == PackageManager.COMPONENT_ENABLED_STATE_DISABLED_UNTIL_USED

                val label = runCatching { pm.getApplicationLabel(appInfo).toString() }
                    .getOrDefault(pkg)
                val icon = runCatching { pm.getApplicationIcon(appInfo) }.getOrNull()

                AppEntry(
                    packageName = pkg,
                    label = label,
                    uid = appInfo.uid,
                    isSystem = isSystem,
                    isSelected = pkg in selected,
                    isDisabledBySystemOrFreeze = isDisabled,
                    isRestrictedBySukoon = pkg in restricted,
                    icon = icon
                )
            }
            .sortedWith(
                compareByDescending<AppEntry> { it.isSelected }
                    .thenByDescending { it.isDisabledBySystemOrFreeze || it.isRestrictedBySukoon }
                    .thenBy { it.label.lowercase() }
            )
            .toList()
    }

    fun getUid(packageName: String): Int? = runCatching {
        pm.getApplicationInfo(
            packageName,
            PackageManager.MATCH_DISABLED_COMPONENTS
        ).uid
    }.getOrNull()

    fun getAppLabel(packageName: String): String = runCatching {
        val info = pm.getApplicationInfo(packageName, PackageManager.MATCH_DISABLED_COMPONENTS)
        pm.getApplicationLabel(info).toString()
    }.getOrDefault(packageName)

    fun isPackageDisabled(packageName: String): Boolean = runCatching {
        val info = pm.getApplicationInfo(packageName, PackageManager.MATCH_DISABLED_COMPONENTS)
        val state = pm.getApplicationEnabledSetting(packageName)
        !info.enabled ||
            state == PackageManager.COMPONENT_ENABLED_STATE_DISABLED ||
            state == PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER ||
            state == PackageManager.COMPONENT_ENABLED_STATE_DISABLED_UNTIL_USED
    }.getOrDefault(false)

    fun launchApp(packageName: String): Boolean {
        val launchIntent = pm.getLaunchIntentForPackage(packageName) ?: return false
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            context.startActivity(launchIntent)
            true
        }.getOrDefault(false)
    }

    fun isShizukuInstalled(): Boolean = runCatching {
        pm.getPackageInfo("moe.shizuku.privileged.api", 0)
        true
    }.getOrDefault(false)
}
