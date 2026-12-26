package com.sukoon.appfreezer.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sukoon.appfreezer.data.ProtectionMode
import com.sukoon.appfreezer.ui.theme.SukoonColors

@Composable
fun SettingsTab(
    state: MainUiState,
    onModeSelect: (ProtectionMode) -> Unit,
    onShowSystemToggle: (Boolean) -> Unit,
    onConfirmFreezeToggle: (Boolean) -> Unit,
    onGrantShizuku: () -> Unit,
    onOpenShizuku: () -> Unit,
    onOpenAccessibility: () -> Unit,
    onEmergencyUnlock: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "الإعدادات والدليل",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.ExtraBold,
            color = SukoonColors.TextPrimary
        )

        // Zero VPN guarantee badge
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = SukoonColors.EmeraldContainer,
            border = BorderStroke(1.dp, SukoonColors.Emerald.copy(alpha = 0.5f))
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Security,
                    contentDescription = null,
                    tint = SukoonColors.EmeraldBright,
                    modifier = Modifier.size(24.dp)
                )
                Column {
                    Text(
                        text = "أمان كامل — بدون VPN وبدون إنترنت",
                        color = SukoonColors.EmeraldBright,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                    Text(
                        text = "تطبيق «سكون» مفيهوش صلاحية إنترنت ولا VPN أصلاً، يعني تقدر تستخدم أي VPN خاص بيك براحتك.",
                        color = SukoonColors.TextSecondary,
                        fontSize = 11.sp,
                        lineHeight = 16.sp
                    )
                }
            }
        }

        // Protection Mode Card
        SectionCard(title = "وضع القفل الافتراضي") {
            ProtectionMode.entries.forEach { mode ->
                val selected = state.mode == mode
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onModeSelect(mode) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) SukoonColors.EmeraldContainer.copy(alpha = 0.55f) else SukoonColors.SurfaceElevated,
                    border = BorderStroke(
                        1.dp,
                        if (selected) SukoonColors.Emerald else SukoonColors.SurfaceBorder
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        RadioButton(
                            selected = selected,
                            onClick = { onModeSelect(mode) },
                            colors = RadioButtonDefaults.colors(
                                selectedColor = SukoonColors.EmeraldBright,
                                unselectedColor = SukoonColors.TextMuted
                            )
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = mode.titleAr,
                                color = SukoonColors.TextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = mode.descriptionAr,
                                color = SukoonColors.TextSecondary,
                                fontSize = 11.sp,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
            }
        }

        // Shizuku Setup Card
        SectionCard(title = "إعداد Shizuku (موصى به للتجميد الكامل)") {
            val statusText = when {
                state.shizukuState.isReady -> "متصل ومصرّح به"
                state.shizukuState.isRunning -> "شغال لكن محتاج منح إذن"
                state.shizukuState.isInstalled -> "مثبت لكن مش شغال حالياً"
                else -> "غير مثبت"
            }
            val statusColor = when {
                state.shizukuState.isReady -> SukoonColors.EmeraldBright
                state.shizukuState.isRunning -> SukoonColors.Amber
                else -> SukoonColors.TextMuted
            }

            StatusLine(label = "حالة Shizuku:", value = statusText, valueColor = statusColor)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "1. ثبّت Shizuku وشغّله عبر «تصحيح أخطاء Wi-Fi» (مرة واحدة، بدون كمبيوتر وبدون روت).\n" +
                    "2. اضغط «منح صلاحية Shizuku» بالأسفل.\n" +
                    "3. بعدها «سكون» هيجمد أي تطبيق تختاره كأنه مش موجود ويمنع خلفيته والنت تماماً!",
                color = SukoonColors.TextSecondary,
                fontSize = 12.sp,
                lineHeight = 19.sp
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onGrantShizuku,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SukoonColors.Emerald,
                        contentColor = SukoonColors.Background
                    )
                ) {
                    Text(
                        text = if (state.shizukuState.isReady) "جاهز ✓" else "منح صلاحية Shizuku",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
                OutlinedButton(
                    onClick = onOpenShizuku,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, SukoonColors.SurfaceBorder),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = SukoonColors.TextPrimary)
                ) {
                    Text("فتح التطبيق", fontSize = 12.sp)
                }
            }
        }

        // Accessibility Card
        SectionCard(title = "إعداد إمكانية الوصول (بديل سريع بدون Shizuku)") {
            StatusLine(
                label = "الحالة:",
                value = if (state.isAccessibilityEnabled) "مفعّلة" else "غير مفعّلة",
                valueColor = if (state.isAccessibilityEnabled) SukoonColors.EmeraldBright else SukoonColors.TextMuted
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "لو مش عاوز تستخدم Shizuku حالياً، فعّل خدمة «سكون» من إمكانية الوصول، وهيضغط إيقاف إجباري تلقائياً على التطبيقات المختارة.",
                color = SukoonColors.TextSecondary,
                fontSize = 12.sp,
                lineHeight = 18.sp
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = onOpenAccessibility,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, SukoonColors.SurfaceBorder),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = SukoonColors.Sky)
            ) {
                Icon(Icons.Rounded.AccessibilityNew, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("فتح إعدادات إمكانية الوصول", fontWeight = FontWeight.Bold)
            }
        }

        // Preferences Card
        SectionCard(title = "خيارات إضافية") {
            SwitchRow(
                title = "تأكيد قبل التجميد الكامل",
                subtitle = "يظهر لك رسالة تأكيد سريعة قبل إخفاء التطبيقات مؤقتاً",
                checked = state.confirmBeforeFreeze,
                onCheckedChange = onConfirmFreezeToggle
            )
            Spacer(modifier = Modifier.height(8.dp))
            SwitchRow(
                title = "عرض تطبيقات النظام",
                subtitle = "التطبيقات الحساسة (زي اللانشر والكيبورد والمكالمات) محمية تلقائياً",
                checked = state.showSystemApps,
                onCheckedChange = onShowSystemToggle
            )
        }

        // Tile & Widget Tip
        SectionCard(title = "زر سريع من الشاشة والإشعارات") {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Widgets,
                    contentDescription = null,
                    tint = SukoonColors.Sky,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "• زر شريط الإشعارات: اسحب شريط الإشعارات واضغط تعديل لإضافة زر «سكون».\n" +
                        "• ويدجت الشاشة الرئيسية: اضغط مطوّلاً على الشاشة الرئيسية > أدوات مصغّرة > «سكون - قفل التطبيقات».",
                    color = SukoonColors.TextSecondary,
                    fontSize = 12.sp,
                    lineHeight = 19.sp
                )
            }
        }

        // Emergency Unlock
        Button(
            onClick = onEmergencyUnlock,
            enabled = !state.isBusy,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = SukoonColors.DangerContainer,
                contentColor = Color(0xFFFCA5A5)
            )
        ) {
            Icon(Icons.Rounded.LockOpen, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("فك تجميد الطوارئ (فتح كل التطبيقات)", fontWeight = FontWeight.Bold)
        }

        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Rounded.Info,
                contentDescription = null,
                tint = SukoonColors.TextMuted,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "سكون v1.0.0 · مفتوح وآمن على جهازك فقط",
                color = SukoonColors.TextMuted,
                fontSize = 11.sp
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
    }
}

@Composable
private fun SectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = SukoonColors.Surface,
        border = BorderStroke(1.dp, SukoonColors.SurfaceBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = title,
                color = SukoonColors.TextPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            )
            Spacer(modifier = Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun StatusLine(label: String, value: String, valueColor: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = null,
            tint = valueColor,
            modifier = Modifier.size(16.dp)
        )
        Text(text = label, color = SukoonColors.TextSecondary, fontSize = 12.sp)
        Text(text = value, color = valueColor, fontWeight = FontWeight.Bold, fontSize = 12.sp)
    }
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = SukoonColors.TextPrimary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp
            )
            Text(
                text = subtitle,
                color = SukoonColors.TextSecondary,
                fontSize = 11.sp,
                lineHeight = 16.sp
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = SukoonColors.Background,
                checkedTrackColor = SukoonColors.Emerald,
                uncheckedThumbColor = SukoonColors.TextSecondary,
                uncheckedTrackColor = SukoonColors.SurfaceElevated
            )
        )
    }
}
