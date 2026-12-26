package com.sukoon.appfreezer.data

import android.graphics.drawable.Drawable

enum class ProtectionMode(
    val id: String,
    val titleAr: String,
    val shortTitleAr: String,
    val descriptionAr: String,
    val requiresShizuku: Boolean,
    val requiresAccessibility: Boolean
) {
    FREEZE(
        id = "freeze",
        titleAr = "تجميد كامل (كأنه مش موجود)",
        shortTitleAr = "تجميد كامل",
        descriptionAr = "بيوقف التطبيق نهائياً ويخفيه مؤقتاً: صفر خلفية، صفر إنترنت، وصفر تشغيل تلقائي — بدون روت وبدون VPN.",
        requiresShizuku = true,
        requiresAccessibility = false
    ),
    DEEP_STOP(
        id = "deep_stop",
        titleAr = "إيقاف عميق + منع الخلفية والشبكة",
        shortTitleAr = "إيقاف عميق",
        descriptionAr = "الأيقونة تفضل ظاهرة، مع إيقاف إجباري ومنع العمل في الخلفية وتقييد بيانات الخلفية من النظام مباشرة — بدون VPN.",
        requiresShizuku = true,
        requiresAccessibility = false
    ),
    ACCESSIBILITY(
        id = "accessibility",
        titleAr = "إيقاف إجباري تلقائي (بدون Shizuku)",
        shortTitleAr = "إمكانية الوصول",
        descriptionAr = "يفتح صفحة كل تطبيق محدد ويضغط إيقاف إجباري وموافق تلقائياً — يشتغل فوراً بدون Shizuku وبدون VPN.",
        requiresShizuku = false,
        requiresAccessibility = true
    );

    companion object {
        fun fromId(id: String?): ProtectionMode =
            entries.firstOrNull { it.id == id } ?: FREEZE
    }
}

enum class AppStatus {
    ACTIVE,
    FROZEN,
    RESTRICTED
}

data class AppEntry(
    val packageName: String,
    val label: String,
    val uid: Int,
    val isSystem: Boolean,
    val isSelected: Boolean,
    val isDisabledBySystemOrFreeze: Boolean,
    val isRestrictedBySukoon: Boolean,
    val icon: Drawable? = null
) {
    val status: AppStatus
        get() = when {
            isDisabledBySystemOrFreeze -> AppStatus.FROZEN
            isRestrictedBySukoon -> AppStatus.RESTRICTED
            else -> AppStatus.ACTIVE
        }
}

data class ShizukuState(
    val isInstalled: Boolean = false,
    val isRunning: Boolean = false,
    val hasPermission: Boolean = false,
    val isServiceConnected: Boolean = false
) {
    val isReady: Boolean get() = isRunning && hasPermission
}

data class OperationResult(
    val successCount: Int,
    val failedCount: Int,
    val message: String,
    val isError: Boolean = false
)

enum class AppFilter(val labelAr: String) {
    ALL("الكل"),
    SELECTED("المختارة"),
    LOCKED("المقفولة الآن"),
    USER("تطبيقاتك"),
    SYSTEM("النظام")
}
