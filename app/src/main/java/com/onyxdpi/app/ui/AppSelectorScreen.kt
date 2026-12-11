package com.onyxdpi.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onyxdpi.app.model.AppFilterMode
import com.onyxdpi.app.model.OnyxSettings
import com.onyxdpi.app.ui.theme.OnyxColors
import com.onyxdpi.app.util.InstalledAppItem
import com.onyxdpi.app.util.InstalledAppsProvider

@Composable
fun AppSelectorScreen(
    settings: OnyxSettings,
    onChangeFilterMode: (AppFilterMode) -> Unit,
    onTogglePackage: (String) -> Unit,
    onApplyDiscordPreset: (Set<String>) -> Unit,
) {
    val context = LocalContext.current
    var apps by remember { mutableStateOf<List<InstalledAppItem>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var query by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        apps = InstalledAppsProvider.loadInstalledApps(context)
        loading = false
    }

    val filteredApps = remember(apps, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) apps
        else apps.filter {
            it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OnyxColors.PureBlack)
            .statusBarsPadding()
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            Text(
                text = "Uygulama Seçici",
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                color = OnyxColors.TextPrimary
            )
            Text(
                text = settings.appFilterMode.description,
                fontSize = 12.sp,
                color = OnyxColors.TextMuted
            )
        }

        // Mode selector segmented tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AppFilterMode.entries.forEach { mode ->
                val selected = settings.appFilterMode == mode
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onChangeFilterMode(mode) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) OnyxColors.TextPrimary else OnyxColors.SurfaceCard,
                    border = BorderStroke(
                        1.dp,
                        if (selected) OnyxColors.TextPrimary else OnyxColors.BorderHairline
                    )
                ) {
                    Box(
                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = when (mode) {
                                AppFilterMode.ALL_APPS -> "Tümü"
                                AppFilterMode.ONLY_SELECTED -> "Sadece Seçili"
                                AppFilterMode.EXCLUDE_SELECTED -> "Hariç Tut"
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (selected) OnyxColors.PureBlack else OnyxColors.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        if (settings.appFilterMode != AppFilterMode.ALL_APPS) {
            if (settings.appFilterMode == AppFilterMode.ONLY_SELECTED) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp)
                        .clickable {
                            val matching = apps
                                .map { it.packageName }
                                .filter { it in InstalledAppsProvider.DISCORD_AND_BROWSER_PACKAGES }
                                .toSet()
                            if (matching.isNotEmpty()) {
                                onApplyDiscordPreset(matching)
                            }
                        },
                    shape = RoundedCornerShape(12.dp),
                    color = OnyxColors.ActiveEmeraldDim,
                    border = BorderStroke(1.dp, OnyxColors.ActiveEmerald.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = OnyxColors.ActiveEmerald,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Discord ve Tarayıcıları Otomatik Seç",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = OnyxColors.ActiveEmerald,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                placeholder = { Text("Uygulama ara...", color = OnyxColors.TextMuted, fontSize = 14.sp) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = OnyxColors.TextMuted
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = OnyxColors.BorderStrong,
                    unfocusedBorderColor = OnyxColors.BorderHairline,
                    focusedContainerColor = OnyxColors.SurfaceCard,
                    unfocusedContainerColor = OnyxColors.SurfaceCard,
                    focusedTextColor = OnyxColors.TextPrimary,
                    unfocusedTextColor = OnyxColors.TextPrimary
                )
            )

            if (loading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = OnyxColors.TextPrimary,
                        strokeWidth = 2.dp
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp, vertical = 4.dp)
                ) {
                    items(filteredApps, key = { it.packageName }) { app ->
                        val checked = app.packageName in settings.selectedPackages
                        val appIcon by produceState<ImageBitmap?>(initialValue = null, app.packageName) {
                            value = InstalledAppsProvider.loadAppIcon(context, app.packageName)
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onTogglePackage(app.packageName) }
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (appIcon != null) {
                                Image(
                                    bitmap = appIcon!!,
                                    contentDescription = app.label,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                            } else {
                                Surface(
                                    modifier = Modifier.size(40.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    color = OnyxColors.SurfaceCard,
                                    border = BorderStroke(1.dp, OnyxColors.BorderHairline)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = app.label.take(1).uppercase(),
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (checked) OnyxColors.ActiveEmerald else OnyxColors.TextSecondary
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = app.label,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = OnyxColors.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = app.packageName,
                                    fontSize = 11.5.sp,
                                    color = OnyxColors.TextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { onTogglePackage(app.packageName) },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = OnyxColors.ActiveEmerald,
                                    uncheckedColor = OnyxColors.BorderStrong,
                                    checkmarkColor = OnyxColors.PureBlack
                                )
                            )
                        }
                        HorizontalDivider(color = OnyxColors.BorderHairline, thickness = 0.5.dp)
                    }
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = OnyxColors.SurfaceCard,
                    border = BorderStroke(1.dp, OnyxColors.BorderHairline)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Tüm Uygulamalar Aktif",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = OnyxColors.TextPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Discord, tarayıcılar ve cihazdaki diğer tüm uygulamalar yerel DPI aşımından otomatik geçer. Sadece belirli uygulamaları seçmek veya banka/oyun uygulamalarını hariç tutmak için üstten mod değiştir.",
                            fontSize = 13.sp,
                            color = OnyxColors.TextSecondary
                        )
                    }
                }
            }
        }
    }
}
