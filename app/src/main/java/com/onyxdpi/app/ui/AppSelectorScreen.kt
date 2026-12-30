package com.onyxdpi.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onyxdpi.app.i18n.LocalStrings
import com.onyxdpi.app.model.AppFilterMode
import com.onyxdpi.app.model.OnyxSettings
import com.onyxdpi.app.model.WebsiteFilterMode
import com.onyxdpi.app.ui.theme.OnyxColors
import com.onyxdpi.app.util.DomainHelper
import com.onyxdpi.app.util.InstalledAppItem
import com.onyxdpi.app.util.InstalledAppsProvider

@Composable
fun AppSelectorScreen(
    settings: OnyxSettings,
    onChangeFilterMode: (AppFilterMode) -> Unit,
    onTogglePackage: (String) -> Unit,
    onApplyDiscordPreset: (Set<String>) -> Unit,
    onChangeWebsiteFilterMode: (WebsiteFilterMode) -> Unit,
    onAddWebsites: (Collection<String>) -> Unit,
    onRemoveWebsite: (String) -> Unit,
) {
    val context = LocalContext.current
    val s = LocalStrings.current
    var activeSection by rememberSaveable { mutableIntStateOf(0) } // 0 = Apps, 1 = Websites
    var apps by remember { mutableStateOf<List<InstalledAppItem>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var query by rememberSaveable { mutableStateOf("") }

    var websiteInput by rememberSaveable { mutableStateOf("") }
    var websiteInputInvalid by remember { mutableStateOf(false) }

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

    val sortedWebsites = remember(settings.customWebsites) {
        settings.customWebsites.sorted()
    }

    fun submitWebsiteInput() {
        val rawTokens = websiteInput.split(",", ";", " ", "\n").filter { it.isNotBlank() }
        val normalized = rawTokens.mapNotNull { DomainHelper.normalizeDomain(it) }
        if (normalized.isEmpty()) {
            websiteInputInvalid = true
        } else {
            websiteInputInvalid = false
            if (settings.websiteFilterMode == WebsiteFilterMode.ALL_SITES) {
                onChangeWebsiteFilterMode(WebsiteFilterMode.ONLY_LISTED)
            }
            onAddWebsites(normalized)
            websiteInput = ""
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OnyxColors.PureBlack)
            .statusBarsPadding()
            .imePadding()
    ) {
        // Header + Apps / Websites section switcher
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            Text(
                text = if (activeSection == 0) s.appsTitle else s.websitesTitle,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                color = OnyxColors.TextPrimary
            )
            Text(
                text = if (activeSection == 0) {
                    when (settings.appFilterMode) {
                        AppFilterMode.ALL_APPS -> s.appModeAllDesc
                        AppFilterMode.ONLY_SELECTED -> s.appModeOnlyDesc
                        AppFilterMode.EXCLUDE_SELECTED -> s.appModeExcludeDesc
                    }
                } else {
                    when (settings.websiteFilterMode) {
                        WebsiteFilterMode.ALL_SITES -> s.siteModeAllDesc
                        WebsiteFilterMode.ONLY_LISTED -> s.siteModeOnlyDesc
                        WebsiteFilterMode.EXCLUDE_LISTED -> s.siteModeExcludeDesc
                    }
                },
                fontSize = 12.sp,
                color = OnyxColors.TextMuted
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Top Segmented Switcher: Uygulamalar | Web Siteleri
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = OnyxColors.SurfaceCard,
                border = BorderStroke(1.dp, OnyxColors.BorderHairline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val sections = listOf(
                        s.tabApps,
                        if (sortedWebsites.isEmpty()) s.websitesTitle else "${s.websitesTitle} (${sortedWebsites.size})"
                    )
                    sections.forEachIndexed { idx, label ->
                        val selected = activeSection == idx
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .selectable(selected = selected, role = Role.Tab) { activeSection = idx },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) OnyxColors.ActiveEmeraldDim else OnyxColors.SurfaceCard,
                            border = if (selected) {
                                BorderStroke(1.dp, OnyxColors.ActiveEmerald.copy(alpha = 0.45f))
                            } else {
                                null
                            }
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 9.dp, horizontal = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (selected) OnyxColors.ActiveEmerald else OnyxColors.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        if (activeSection == 0) {
            // ================= APPS SECTION =================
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
                            .heightIn(min = 48.dp)
                            .selectable(selected = selected, role = Role.RadioButton) { onChangeFilterMode(mode) },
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
                                    AppFilterMode.ALL_APPS -> s.modeAll
                                    AppFilterMode.ONLY_SELECTED -> s.modeOnly
                                    AppFilterMode.EXCLUDE_SELECTED -> s.modeExclude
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
                                text = s.presetDiscord,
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
                    placeholder = { Text(s.searchAppsHint, color = OnyxColors.TextMuted, fontSize = 14.sp) },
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
                                        checkmarkColor = OnyxColors.OnAccent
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
                                text = s.allAppsActiveTitle,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = OnyxColors.TextPrimary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = s.allAppsActiveBody,
                                fontSize = 13.sp,
                                color = OnyxColors.TextSecondary
                            )
                        }
                    }
                }
            }
        } else {
            // ================= WEBSITES / DOMAINS SECTION =================
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WebsiteFilterMode.entries.forEach { mode ->
                    val selected = settings.websiteFilterMode == mode
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .selectable(selected = selected, role = Role.RadioButton) { onChangeWebsiteFilterMode(mode) },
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
                                    WebsiteFilterMode.ALL_SITES -> s.modeAll
                                    WebsiteFilterMode.ONLY_LISTED -> s.modeOnlyListed
                                    WebsiteFilterMode.EXCLUDE_LISTED -> s.modeExclude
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

            Spacer(modifier = Modifier.height(8.dp))

            // Add website input bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = websiteInput,
                    onValueChange = {
                        websiteInput = it
                        websiteInputInvalid = false
                    },
                    modifier = Modifier.weight(1f),
                    placeholder = {
                        Text(
                            text = s.siteInputHint,
                            color = OnyxColors.TextMuted,
                            fontSize = 13.5.sp
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Language,
                            contentDescription = null,
                            tint = OnyxColors.TextMuted,
                            modifier = Modifier.size(19.dp)
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { submitWebsiteInput() }),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = OnyxColors.ActiveEmerald,
                        unfocusedBorderColor = OnyxColors.BorderHairline,
                        focusedContainerColor = OnyxColors.SurfaceCard,
                        unfocusedContainerColor = OnyxColors.SurfaceCard,
                        focusedTextColor = OnyxColors.TextPrimary,
                        unfocusedTextColor = OnyxColors.TextPrimary
                    )
                )

                Button(
                    onClick = { submitWebsiteInput() },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.height(54.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = OnyxColors.ActiveEmerald,
                        contentColor = OnyxColors.OnAccent
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = s.siteAdd,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            if (websiteInputInvalid) {
                Text(
                    text = s.siteInputError,
                    fontSize = 11.5.sp,
                    color = OnyxColors.ErrorRed,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp)
                )
            }

            // One-tap quick preset chips
            val presets = if (settings.websiteFilterMode == WebsiteFilterMode.EXCLUDE_LISTED) {
                DomainHelper.POPULAR_EXCLUDE_PRESETS
            } else {
                DomainHelper.POPULAR_BYPASS_PRESETS
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                presets.forEach { preset ->
                    Surface(
                        modifier = Modifier.minimumInteractiveComponentSize().clickable {
                            if (settings.websiteFilterMode == WebsiteFilterMode.ALL_SITES) {
                                onChangeWebsiteFilterMode(WebsiteFilterMode.ONLY_LISTED)
                            }
                            onAddWebsites(preset.domains)
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = OnyxColors.ActiveEmeraldDim,
                        border = BorderStroke(1.dp, OnyxColors.ActiveEmerald.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = "+ ${preset.label}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = OnyxColors.ActiveEmerald,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            if (sortedWebsites.isEmpty()) {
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
                                text = if (settings.websiteFilterMode == WebsiteFilterMode.ALL_SITES) {
                                    s.sitesAllTitle
                                } else {
                                    s.sitesEmptyTitle
                                },
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = OnyxColors.TextPrimary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = s.sitesEmptyBody,
                                fontSize = 12.5.sp,
                                color = OnyxColors.TextSecondary
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp, vertical = 2.dp)
                ) {
                    items(sortedWebsites, key = { it }) { domain ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                modifier = Modifier.size(36.dp),
                                shape = RoundedCornerShape(10.dp),
                                color = OnyxColors.SurfaceCard,
                                border = BorderStroke(1.dp, OnyxColors.BorderHairline)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Language,
                                        contentDescription = null,
                                        tint = OnyxColors.ActiveEmerald,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = domain,
                                    fontSize = 14.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Medium,
                                    color = OnyxColors.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (settings.websiteFilterMode == WebsiteFilterMode.EXCLUDE_LISTED) {
                                        s.siteRowExcluded
                                    } else {
                                        s.siteRowActive
                                    },
                                    fontSize = 11.sp,
                                    color = OnyxColors.TextMuted
                                )
                            }
                            IconButton(onClick = { onRemoveWebsite(domain) }) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = s.siteRemove,
                                    tint = OnyxColors.TextMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        HorizontalDivider(color = OnyxColors.BorderHairline, thickness = 0.5.dp)
                    }
                }
            }
        }
    }
}
