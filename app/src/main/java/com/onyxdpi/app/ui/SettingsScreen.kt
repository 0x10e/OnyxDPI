package com.onyxdpi.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onyxdpi.app.i18n.LocalStrings
import com.onyxdpi.app.model.AppLanguage
import com.onyxdpi.app.model.AppThemeMode
import com.onyxdpi.app.model.DohProvider
import com.onyxdpi.app.model.OnyxSettings
import com.onyxdpi.app.model.TurkeyIspProfile
import com.onyxdpi.app.ui.theme.OnyxColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: OnyxSettings,
    isTunnelRunning: Boolean,
    onSelectTheme: (AppThemeMode) -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectProfile: (TurkeyIspProfile) -> Unit,
    onSaveCustomArgs: (String) -> Unit,
    onSelectDoh: (DohProvider) -> Unit,
    onToggleBlockQuic: (Boolean) -> Unit,
    onToggleAutoBoot: (Boolean) -> Unit,
    onToggleNotification: (Boolean) -> Unit,
    onToggleAutoCheckUpdates: (Boolean) -> Unit,
) {
    val s = LocalStrings.current
    var customArgsDraft by rememberSaveable(settings.customArgs) { mutableStateOf(settings.customArgs) }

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
                text = s.settingsTitle,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                color = OnyxColors.TextPrimary
            )
            Text(
                text = if (isTunnelRunning) s.settingsLiveSub else s.settingsIdleSub,
                fontSize = 12.sp,
                color = if (isTunnelRunning) OnyxColors.ActiveEmerald else OnyxColors.TextMuted
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Theme Selector (System / Dark OLED / Light)
            SectionHeader(s.sectionTheme)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val themes = listOf(
                    Triple(AppThemeMode.SYSTEM, s.themeSystem, Icons.Rounded.PhoneAndroid),
                    Triple(AppThemeMode.DARK, s.themeDark, Icons.Rounded.DarkMode),
                    Triple(AppThemeMode.LIGHT, s.themeLight, Icons.Rounded.LightMode),
                )
                themes.forEach { (mode, label, icon) ->
                    val selected = settings.themeMode == mode
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .selectable(selected = selected, role = Role.RadioButton) { onSelectTheme(mode) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) OnyxColors.TextPrimary else OnyxColors.SurfaceCard,
                        border = BorderStroke(
                            1.dp,
                            if (selected) OnyxColors.TextPrimary else OnyxColors.BorderHairline
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (selected) OnyxColors.PureBlack else OnyxColors.TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = label,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (selected) OnyxColors.PureBlack else OnyxColors.TextSecondary
                            )
                        }
                    }
                }
            }

            // 10-Language Selector (Auto Phone Locale + 10 Languages)
            SectionHeader(s.sectionLanguage)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = OnyxColors.SurfaceCard,
                border = BorderStroke(1.dp, OnyxColors.BorderHairline)
            ) {
                FlowRow(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppLanguage.entries.forEach { lang ->
                        val selected = settings.language == lang
                        val label = if (lang == AppLanguage.SYSTEM) s.languageSystem else lang.nativeName
                        Surface(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .selectable(selected = selected, role = Role.RadioButton) { onSelectLanguage(lang) },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) OnyxColors.ActiveEmeraldDim else OnyxColors.SurfaceElevated,
                            border = BorderStroke(
                                1.dp,
                                if (selected) OnyxColors.ActiveEmerald.copy(alpha = 0.6f) else OnyxColors.BorderHairline
                            )
                        ) {
                            Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                Text(
                                    text = label,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (selected) OnyxColors.ActiveEmerald else OnyxColors.TextPrimary
                                )
                            }
                        }
                    }
                }
            }

            // Turkey ISP Profiles
            SectionHeader(s.sectionIspProfiles)
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = OnyxColors.SurfaceCard,
                border = BorderStroke(1.dp, OnyxColors.BorderHairline)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    TurkeyIspProfile.entries.forEachIndexed { index, profile ->
                        val selected = settings.profile == profile
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .selectable(selected = selected, role = Role.RadioButton) { onSelectProfile(profile) }
                                .padding(horizontal = 16.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = if (selected) OnyxColors.ActiveEmerald else OnyxColors.TextMuted,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = profile.displayName,
                                    fontSize = 14.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = OnyxColors.TextPrimary
                                )
                                Text(
                                    text = profile.subtitle,
                                    fontSize = 12.sp,
                                    color = OnyxColors.TextMuted
                                )
                            }
                        }
                        if (index < TurkeyIspProfile.entries.lastIndex) {
                            HorizontalDivider(color = OnyxColors.BorderHairline, thickness = 1.dp)
                        }
                    }
                }
            }

            if (settings.profile == TurkeyIspProfile.CUSTOM) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = OnyxColors.SurfaceCard,
                    border = BorderStroke(1.dp, OnyxColors.BorderStrong)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = s.customArgsTitle,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = OnyxColors.TextPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = customArgsDraft,
                            onValueChange = { customArgsDraft = it },
                            modifier = Modifier.fillMaxWidth(),
                            textStyle = TextStyle(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 13.sp,
                                color = OnyxColors.TextPrimary
                            ),
                            placeholder = {
                                Text(
                                    text = "-s1 -At -d2 -At -f-1 -r1+s -An",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 13.sp,
                                    color = OnyxColors.TextMuted
                                )
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = OnyxColors.ActiveEmerald,
                                unfocusedBorderColor = OnyxColors.BorderHairline,
                                focusedContainerColor = OnyxColors.PureBlack,
                                unfocusedContainerColor = OnyxColors.PureBlack
                            ),
                            singleLine = false,
                            maxLines = 3
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = { onSaveCustomArgs(customArgsDraft) },
                            enabled = customArgsDraft != settings.customArgs,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = OnyxColors.ActiveEmerald,
                                contentColor = OnyxColors.OnAccent
                            )
                        ) {
                            Text(s.applyBtn, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            // Encrypted DoH DNS
            SectionHeader(s.sectionDoh)
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = OnyxColors.SurfaceCard,
                border = BorderStroke(1.dp, OnyxColors.BorderHairline)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    DohProvider.entries.forEachIndexed { index, provider ->
                        val selected = settings.dohProvider == provider
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .selectable(selected = selected, role = Role.RadioButton) { onSelectDoh(provider) }
                                .padding(horizontal = 16.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = if (selected) OnyxColors.ActiveEmerald else OnyxColors.TextMuted,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = provider.displayName,
                                    fontSize = 14.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = OnyxColors.TextPrimary
                                )
                                Text(
                                    text = provider.subtitle,
                                    fontSize = 12.sp,
                                    color = OnyxColors.TextMuted
                                )
                            }
                        }
                        if (index < DohProvider.entries.lastIndex) {
                            HorizontalDivider(color = OnyxColors.BorderHairline, thickness = 1.dp)
                        }
                    }
                }
            }

            // Engine & System switches
            SectionHeader(s.sectionEngine)
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = OnyxColors.SurfaceCard,
                border = BorderStroke(1.dp, OnyxColors.BorderHairline)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingsSwitchRow(
                        title = s.quicSwitchTitle,
                        subtitle = s.quicSwitchSub,
                        checked = settings.blockQuic,
                        onCheckedChange = onToggleBlockQuic
                    )
                    HorizontalDivider(color = OnyxColors.BorderHairline, thickness = 1.dp)
                    SettingsSwitchRow(
                        title = s.notifSwitchTitle,
                        subtitle = s.notifSwitchSub,
                        checked = settings.showNotification,
                        onCheckedChange = onToggleNotification
                    )
                    HorizontalDivider(color = OnyxColors.BorderHairline, thickness = 1.dp)
                    SettingsSwitchRow(
                        title = s.bootSwitchTitle,
                        subtitle = s.bootSwitchSub,
                        checked = settings.autoStartOnBoot,
                        onCheckedChange = onToggleAutoBoot
                    )
                    HorizontalDivider(color = OnyxColors.BorderHairline, thickness = 1.dp)
                    SettingsSwitchRow(
                        title = s.autoUpdateTitle,
                        subtitle = s.autoUpdateSub,
                        checked = settings.autoCheckUpdates,
                        onCheckedChange = onToggleAutoCheckUpdates
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = OnyxColors.SurfaceCard,
                border = BorderStroke(1.dp, OnyxColors.BorderHairline)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = s.quickTileTitle,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = OnyxColors.TextPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = s.quickTileBody,
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                        color = OnyxColors.TextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        fontSize = 11.sp,
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 1.4.sp,
        color = OnyxColors.TextMuted,
        modifier = Modifier.padding(start = 4.dp)
    )
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = OnyxColors.TextPrimary
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = OnyxColors.TextMuted
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = OnyxColors.PureBlack,
                checkedTrackColor = OnyxColors.TextPrimary,
                uncheckedThumbColor = OnyxColors.TextSecondary,
                uncheckedTrackColor = OnyxColors.SurfaceElevated,
                uncheckedBorderColor = OnyxColors.BorderStrong
            )
        )
    }
}
