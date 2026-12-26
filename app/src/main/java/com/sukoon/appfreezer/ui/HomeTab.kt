package com.sukoon.appfreezer.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sukoon.appfreezer.data.ProtectionMode
import com.sukoon.appfreezer.ui.theme.SukoonColors

@Composable
fun HomeTab(
    state: MainUiState,
    onMasterClick: () -> Unit,
    onLockAgain: () -> Unit,
    onUnlockAll: () -> Unit,
    onModeSelect: (ProtectionMode) -> Unit,
    onOpenAppsTab: () -> Unit,
    onOpenSettingsTab: () -> Unit,
    onGrantShizuku: () -> Unit,
    onOpenAccessibility: () -> Unit,
    onRefresh: () -> Unit
) {
    val scrollState = rememberScrollState()
    val locked = state.isShieldLocked

    val accentColor by animateColorAsState(
        targetValue = if (locked) SukoonColors.Emerald else SukoonColors.Sky,
        animationSpec = tween(400),
        label = "accent_color"
    )
    val glowColor by animateColorAsState(
        targetValue = if (locked) SukoonColors.Emerald.copy(alpha = 0.22f) else SukoonColors.Sky.copy(alpha = 0.14f),
        animationSpec = tween(400),
        label = "glow_color"
    )

    val pulseTransition = rememberInfiniteTransition(label = "pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (locked) 1.07f else 1.02f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    val engineReady = when (state.mode) {
        ProtectionMode.FREEZE, ProtectionMode.DEEP_STOP -> state.shizukuState.isReady
        ProtectionMode.ACCESSIBILITY -> state.isAccessibilityEnabled
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Header Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "سكون",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = SukoonColors.TextPrimary
                )
                Text(
                    text = "بدون روت · بدون VPN · خصوصية كاملة",
                    style = MaterialTheme.typography.labelMedium,
                    color = SukoonColors.EmeraldBright
                )
            }

            IconButton(
                onClick = onRefresh,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(SukoonColors.SurfaceElevated)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "تحديث",
                    tint = SukoonColors.TextSecondary
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Engine Readiness Banner
        EngineStatusBanner(
            state = state,
            isReady = engineReady,
            onGrantShizuku = onGrantShizuku,
            onOpenAccessibility = onOpenAccessibility,
            onOpenSettings = onOpenSettingsTab
        )

        Spacer(modifier = Modifier.height(26.dp))

        // Hero Master Power Button
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(230.dp)
        ) {
            // Outer pulsing aura
            Box(
                modifier = Modifier
                    .size(220.dp)
                    .scale(pulseScale)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(glowColor, Color.Transparent)
                        )
                    )
            )
            // Ring surface
            Surface(
                shape = CircleShape,
                color = SukoonColors.Surface,
                border = BorderStroke(2.5.dp, accentColor.copy(alpha = if (locked) 0.9f else 0.45f)),
                modifier = Modifier
                    .size(182.dp)
                    .clip(CircleShape)
                    .clickable(enabled = !state.isBusy, onClick = onMasterClick)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = if (locked) {
                                    listOf(SukoonColors.EmeraldContainer, SukoonColors.Surface)
                                } else {
                                    listOf(SukoonColors.SurfaceElevated, SukoonColors.Surface)
                                }
                            )
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    if (state.isBusy) {
                        CircularProgressIndicator(
                            color = accentColor,
                            strokeWidth = 3.dp,
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "جاري التنفيذ...",
                            color = SukoonColors.TextSecondary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                    } else {
                        Icon(
                            imageVector = if (locked) Icons.Rounded.Lock else Icons.Rounded.PowerSettingsNew,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = if (locked) "فتح التطبيقات" else "قفل التطبيقات",
                            color = SukoonColors.TextPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (locked) "مقفول الآن" else "اضغط للتفعيل",
                            color = accentColor,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = if (locked) {
                "التطبيقات المختارة متوقفة وممنوعة من الخلفية والإنترنت"
            } else {
                "اختار التطبيقات واضغط الزرار لقفلها في الخلفية فوراً"
            },
            color = SukoonColors.TextSecondary,
            fontSize = 13.sp,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(20.dp))

        // Summary Stats Cards
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StatCard(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onOpenAppsTab),
                title = "محددة للقفل",
                value = state.selectedPackagesCount.toString(),
                accent = SukoonColors.Sky
            )
            StatCard(
                modifier = Modifier.weight(1f),
                title = "مقفولة الآن",
                value = state.activeLockedCount.toString(),
                accent = if (state.activeLockedCount > 0) SukoonColors.EmeraldBright else SukoonColors.TextMuted
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Mode Switcher Pills
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = SukoonColors.Surface,
            border = BorderStroke(1.dp, SukoonColors.SurfaceBorder)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = null,
                        tint = SukoonColors.EmeraldBright,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "طريقة القفل",
                        color = SukoonColors.TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ProtectionMode.entries.forEach { mode ->
                        val active = state.mode == mode
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onModeSelect(mode) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) SukoonColors.EmeraldContainer else SukoonColors.SurfaceElevated,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (active) SukoonColors.Emerald else SukoonColors.SurfaceBorder
                            )
                        ) {
                            Text(
                                text = mode.shortTitleAr,
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                                textAlign = TextAlign.Center,
                                fontSize = 12.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) SukoonColors.EmeraldBright else SukoonColors.TextSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = state.mode.descriptionAr,
                    color = SukoonColors.TextSecondary,
                    fontSize = 12.sp,
                    lineHeight = 18.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Quick Action Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = onLockAgain,
                enabled = !state.isBusy && state.selectedPackagesCount > 0,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SukoonColors.Emerald,
                    contentColor = SukoonColors.Background,
                    disabledContainerColor = SukoonColors.SurfaceElevated,
                    disabledContentColor = SukoonColors.TextMuted
                )
            ) {
                Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("قفل المحدد", fontWeight = FontWeight.Bold)
            }

            OutlinedButton(
                onClick = onUnlockAll,
                enabled = !state.isBusy,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, SukoonColors.SurfaceBorder),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = SukoonColors.TextPrimary)
            ) {
                Icon(Icons.Rounded.LockOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("فتح الكل", fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedButton(
            onClick = onOpenAppsTab,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, SukoonColors.SurfaceBorder),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = SukoonColors.Sky)
        ) {
            Icon(Icons.Rounded.Apps, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("اختيار التطبيقات (${state.selectedPackagesCount})")
        }

        if (state.lastActionText.isNotBlank()) {
            Spacer(modifier = Modifier.height(14.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = SukoonColors.Surface
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Security,
                        contentDescription = null,
                        tint = SukoonColors.TextMuted,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "آخر عملية: ${state.lastActionText}",
                        color = SukoonColors.TextSecondary,
                        fontSize = 12.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun StatCard(
    modifier: Modifier = Modifier,
    title: String,
    value: String,
    accent: Color
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = SukoonColors.Surface,
        border = BorderStroke(1.dp, SukoonColors.SurfaceBorder)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                color = accent,
                fontSize = 26.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = title,
                color = SukoonColors.TextSecondary,
                fontSize = 12.sp
            )
        }
    }
}

@Composable
private fun EngineStatusBanner(
    state: MainUiState,
    isReady: Boolean,
    onGrantShizuku: () -> Unit,
    onOpenAccessibility: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val bgColor = if (isReady) SukoonColors.EmeraldContainer else SukoonColors.AmberContainer
    val borderColor = if (isReady) SukoonColors.Emerald.copy(alpha = 0.5f) else SukoonColors.Amber.copy(alpha = 0.55f)
    val iconColor = if (isReady) SukoonColors.EmeraldBright else SukoonColors.Amber

    val title: String
    val subtitle: String
    val actionLabel: String?
    val onAction: () -> Unit

    when {
        isReady && state.mode != ProtectionMode.ACCESSIBILITY -> {
            title = "Shizuku متصل وجاهز"
            subtitle = "النظام يقدر يجمد التطبيقات ويمنع الخلفية والنت بدون VPN"
            actionLabel = null
            onAction = {}
        }

        isReady -> {
            title = "إمكانية الوصول مفعّلة"
            subtitle = "جاهز للإيقاف الإجباري التلقائي للتطبيقات المختارة"
            actionLabel = null
            onAction = {}
        }

        state.mode == ProtectionMode.ACCESSIBILITY -> {
            title = "فعّل خدمة إمكانية الوصول"
            subtitle = "عشان التطبيق يضغط إيقاف إجباري تلقائياً بدون Shizuku أو VPN"
            actionLabel = "تفعيل"
            onAction = onOpenAccessibility
        }

        !state.shizukuState.isInstalled -> {
            title = "Shizuku غير مثبت"
            subtitle = "ثبّت Shizuku للتجميد الكامل، أو حوّل لوضع إمكانية الوصول الآن"
            actionLabel = "الدليل"
            onAction = onOpenSettings
        }

        !state.shizukuState.isRunning -> {
            title = "Shizuku مش شغال حالياً"
            subtitle = "افتح Shizuku وشغّل الخدمة عشان يتفعل التجميد الكامل"
            actionLabel = "فتح"
            onAction = onGrantShizuku
        }

        else -> {
            title = "مطلوب إذن Shizuku"
            subtitle = "اضغط «منح» عشان سكون يقدر يوقف ويجمد التطبيقات"
            actionLabel = "منح"
            onAction = onGrantShizuku
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = if (isReady) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = SukoonColors.TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
                Text(
                    text = subtitle,
                    color = SukoonColors.TextSecondary,
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                )
            }
            if (actionLabel != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = iconColor,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onAction)
                ) {
                    Text(
                        text = actionLabel,
                        color = SukoonColors.Background,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}
