package com.sukoon.appfreezer.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sukoon.appfreezer.data.AppEntry
import com.sukoon.appfreezer.data.AppFilter
import com.sukoon.appfreezer.data.AppStatus
import com.sukoon.appfreezer.ui.theme.SukoonColors

@Composable
fun AppsTab(
    state: MainUiState,
    onSearchChange: (String) -> Unit,
    onFilterChange: (AppFilter) -> Unit,
    onToggleSelect: (String) -> Unit,
    onClearSelected: () -> Unit,
    onLockSingle: (String) -> Unit,
    onUnlockSingle: (String) -> Unit,
    onTempLaunch: (String) -> Unit,
    onRefresh: () -> Unit
) {
    val filtered = state.filteredApps

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "التطبيقات",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = SukoonColors.TextPrimary
                )
                Text(
                    text = "محدد ${state.selectedPackagesCount} تطبيق · مقفول ${state.activeLockedCount}",
                    color = SukoonColors.TextSecondary,
                    fontSize = 12.sp
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (state.selectedPackagesCount > 0) {
                    IconButton(
                        onClick = onClearSelected,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(SukoonColors.SurfaceElevated)
                    ) {
                        Icon(
                            Icons.Rounded.DeleteSweep,
                            contentDescription = "مسح التحديد",
                            tint = SukoonColors.Amber
                        )
                    }
                }
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(SukoonColors.SurfaceElevated)
                ) {
                    Icon(
                        Icons.Rounded.Refresh,
                        contentDescription = "تحديث",
                        tint = SukoonColors.TextSecondary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Search Bar
        OutlinedTextField(
            value = state.searchQuery,
            onValueChange = onSearchChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = {
                Text("ابحث باسم التطبيق أو الحزمة...", color = SukoonColors.TextMuted, fontSize = 13.sp)
            },
            leadingIcon = {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = SukoonColors.TextMuted)
            },
            trailingIcon = {
                if (state.searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchChange("") }) {
                        Icon(Icons.Rounded.Clear, contentDescription = "مسح", tint = SukoonColors.TextMuted)
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = SukoonColors.Surface,
                unfocusedContainerColor = SukoonColors.Surface,
                focusedBorderColor = SukoonColors.Emerald,
                unfocusedBorderColor = SukoonColors.SurfaceBorder,
                focusedTextColor = SukoonColors.TextPrimary,
                unfocusedTextColor = SukoonColors.TextPrimary,
                cursorColor = SukoonColors.EmeraldBright
            )
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Filter Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AppFilter.entries.forEach { filter ->
                val selected = state.selectedFilter == filter
                FilterChip(
                    selected = selected,
                    onClick = { onFilterChange(filter) },
                    label = {
                        Text(
                            text = filter.labelAr,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = SukoonColors.EmeraldContainer,
                        selectedLabelColor = SukoonColors.EmeraldBright,
                        containerColor = SukoonColors.Surface,
                        labelColor = SukoonColors.TextSecondary
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = SukoonColors.SurfaceBorder,
                        selectedBorderColor = SukoonColors.Emerald
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // List Content
        when {
            state.isLoadingApps -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = SukoonColors.Emerald)
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("جاري تحميل التطبيقات...", color = SukoonColors.TextSecondary)
                    }
                }
            }

            filtered.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = if (state.selectedFilter == AppFilter.SELECTED) {
                            "لسه مختارتش تطبيقات للقفل.\nارجع لفلتر «الكل» وعلّم على التطبيقات اللي عاوزها."
                        } else if (state.selectedFilter == AppFilter.SYSTEM && !state.showSystemApps) {
                            "فعّل «عرض تطبيقات النظام» من الإعدادات عشان تشوفها."
                        } else {
                            "مفيش تطبيقات مطابقة للبحث أو الفلتر ده."
                        },
                        color = SukoonColors.TextMuted,
                        fontSize = 14.sp
                    )
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filtered, key = { it.packageName }) { app ->
                        AppRowCard(
                            app = app,
                            isBusy = state.isBusy,
                            onToggleSelect = { onToggleSelect(app.packageName) },
                            onLockSingle = { onLockSingle(app.packageName) },
                            onUnlockSingle = { onUnlockSingle(app.packageName) },
                            onTempLaunch = { onTempLaunch(app.packageName) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AppRowCard(
    app: AppEntry,
    isBusy: Boolean,
    onToggleSelect: () -> Unit,
    onLockSingle: () -> Unit,
    onUnlockSingle: () -> Unit,
    onTempLaunch: () -> Unit
) {
    val isLocked = app.status != AppStatus.ACTIVE
    val borderColor = when {
        isLocked -> SukoonColors.Emerald.copy(alpha = 0.55f)
        app.isSelected -> SukoonColors.Sky.copy(alpha = 0.45f)
        else -> SukoonColors.SurfaceBorder
    }

    val iconBitmap = remember(app.packageName) {
        app.icon?.toImageBitmapOrNull()
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onToggleSelect),
        shape = RoundedCornerShape(16.dp),
        color = if (isLocked) SukoonColors.EmeraldContainer.copy(alpha = 0.35f) else SukoonColors.Surface,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = app.isSelected,
                onCheckedChange = { onToggleSelect() },
                colors = CheckboxDefaults.colors(
                    checkedColor = SukoonColors.Emerald,
                    checkmarkColor = SukoonColors.Background,
                    uncheckedColor = SukoonColors.TextMuted
                )
            )

            // App Icon
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(SukoonColors.SurfaceElevated),
                contentAlignment = Alignment.Center
            ) {
                if (iconBitmap != null) {
                    Image(
                        bitmap = iconBitmap,
                        contentDescription = app.label,
                        modifier = Modifier.size(38.dp)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Android,
                        contentDescription = null,
                        tint = SukoonColors.TextMuted,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            // App Name & Status Badge
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.label,
                    color = SukoonColors.TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StatusPill(app.status)
                    if (app.isSystem) {
                        Text(
                            text = "نظام",
                            color = SukoonColors.Amber,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // Quick Actions
            if (isLocked) {
                IconButton(
                    onClick = onTempLaunch,
                    enabled = !isBusy,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = "فتح مؤقت",
                        tint = SukoonColors.Sky,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = onUnlockSingle,
                    enabled = !isBusy,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LockOpen,
                        contentDescription = "فك القفل",
                        tint = SukoonColors.EmeraldBright,
                        modifier = Modifier.size(19.dp)
                    )
                }
            } else if (app.isSelected) {
                IconButton(
                    onClick = onLockSingle,
                    enabled = !isBusy,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = "قفل الآن",
                        tint = SukoonColors.TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusPill(status: AppStatus) {
    val (label, color) = when (status) {
        AppStatus.FROZEN -> "مجمّد تماماً" to SukoonColors.EmeraldBright
        AppStatus.RESTRICTED -> "مقيد في الخلفية" to SukoonColors.Amber
        AppStatus.ACTIVE -> "مفتوح" to SukoonColors.TextMuted
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = label,
            color = color,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

private fun Drawable.toImageBitmapOrNull(): ImageBitmap? = runCatching {
    if (this is BitmapDrawable && bitmap != null && !bitmap.isRecycled) {
        return bitmap.asImageBitmap()
    }
    val w = if (intrinsicWidth > 0) intrinsicWidth.coerceAtMost(96) else 96
    val h = if (intrinsicHeight > 0) intrinsicHeight.coerceAtMost(96) else 96
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    setBounds(0, 0, canvas.width, canvas.height)
    draw(canvas)
    bmp.asImageBitmap()
}.getOrNull()
