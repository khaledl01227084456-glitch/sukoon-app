package com.sukoon.appfreezer.data

import android.content.Context
import android.content.SharedPreferences

class AppPrefs(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var selectedPackages: Set<String>
        get() = prefs.getStringSet(KEY_SELECTED, emptySet())?.toSet() ?: emptySet()
        set(value) {
            prefs.edit().putStringSet(KEY_SELECTED, value.toSet()).apply()
        }

    /** Packages actually frozen via `pm disable-user` by Sukoon (for safe emergency unlock). */
    var frozenPackages: Set<String>
        get() = prefs.getStringSet(KEY_FROZEN, emptySet())?.toSet() ?: emptySet()
        set(value) {
            prefs.edit().putStringSet(KEY_FROZEN, value.toSet()).apply()
        }

    /** Packages restricted via Deep Stop (`appops` / `netpolicy` / `standby-bucket`). */
    var restrictedPackages: Set<String>
        get() = prefs.getStringSet(KEY_RESTRICTED, emptySet())?.toSet() ?: emptySet()
        set(value) {
            prefs.edit().putStringSet(KEY_RESTRICTED, value.toSet()).apply()
        }

    var isShieldLocked: Boolean
        get() = prefs.getBoolean(KEY_SHIELD_LOCKED, false)
        set(value) {
            prefs.edit().putBoolean(KEY_SHIELD_LOCKED, value).apply()
        }

    var protectionMode: ProtectionMode
        get() = ProtectionMode.fromId(prefs.getString(KEY_MODE, ProtectionMode.FREEZE.id))
        set(value) {
            prefs.edit().putString(KEY_MODE, value.id).apply()
        }

    var showSystemApps: Boolean
        get() = prefs.getBoolean(KEY_SHOW_SYSTEM, false)
        set(value) {
            prefs.edit().putBoolean(KEY_SHOW_SYSTEM, value).apply()
        }

    var confirmBeforeFreeze: Boolean
        get() = prefs.getBoolean(KEY_CONFIRM_FREEZE, true)
        set(value) {
            prefs.edit().putBoolean(KEY_CONFIRM_FREEZE, value).apply()
        }

    var lastActionText: String
        get() = prefs.getString(KEY_LAST_ACTION, "لسه مفيش عمليات متنفذة") ?: ""
        set(value) {
            prefs.edit().putString(KEY_LAST_ACTION, value).apply()
        }

    fun toggleSelected(packageName: String): Set<String> {
        val updated = selectedPackages.toMutableSet()
        if (!updated.add(packageName)) {
            updated.remove(packageName)
        }
        selectedPackages = updated
        return updated
    }

    fun markFrozen(packageName: String, frozen: Boolean) {
        val updated = frozenPackages.toMutableSet()
        if (frozen) updated.add(packageName) else updated.remove(packageName)
        frozenPackages = updated
    }

    fun markRestricted(packageName: String, restricted: Boolean) {
        val updated = restrictedPackages.toMutableSet()
        if (restricted) updated.add(packageName) else updated.remove(packageName)
        restrictedPackages = updated
    }

    companion object {
        private const val PREFS_NAME = "sukoon_prefs"
        private const val KEY_SELECTED = "selected_packages"
        private const val KEY_FROZEN = "frozen_packages"
        private const val KEY_RESTRICTED = "restricted_packages"
        private const val KEY_SHIELD_LOCKED = "shield_locked"
        private const val KEY_MODE = "protection_mode"
        private const val KEY_SHOW_SYSTEM = "show_system_apps"
        private const val KEY_CONFIRM_FREEZE = "confirm_before_freeze"
        private const val KEY_LAST_ACTION = "last_action_text"
    }
}
