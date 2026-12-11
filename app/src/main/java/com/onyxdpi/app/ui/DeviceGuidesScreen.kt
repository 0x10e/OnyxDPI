package com.onyxdpi.app.ui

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onyxdpi.app.i18n.LocalStrings
import com.onyxdpi.app.ui.theme.OnyxColors
import com.onyxdpi.app.util.DeviceBrand
import com.onyxdpi.app.util.DeviceGuideHelper

@Composable
fun DeviceGuidesScreen(
    isBatteryUnrestricted: Boolean,
    onBack: () -> Unit,
    onRefreshBatteryState: () -> Unit,
) {
    val context = LocalContext.current
    val s = LocalStrings.current
    val detectedBrand = remember { DeviceGuideHelper.detectBrand() }
    var selectedBrand by remember { mutableStateOf(detectedBrand) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OnyxColors.PureBlack)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = null,
                    tint = OnyxColors.TextPrimary
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Column {
                Text(
                    text = s.guideScreenTitle,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = OnyxColors.TextPrimary
                )
                val detectedText = when (detectedBrand) {
                    DeviceBrand.SAMSUNG -> String.format(s.detectedBrandFormat, s.brandSamsung)
                    DeviceBrand.XIAOMI -> String.format(s.detectedBrandFormat, s.brandXiaomi)
                    DeviceBrand.OTHER -> s.selectBrandPrompt
                }
                Text(
                    text = detectedText,
                    fontSize = 12.sp,
                    color = if (detectedBrand == DeviceBrand.OTHER) OnyxColors.ConnectingAmber else OnyxColors.TextMuted
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // If brand was NOT automatically detected, prominently offer the 2-brand quick selector
            if (detectedBrand == DeviceBrand.OTHER) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = OnyxColors.SurfaceCard,
                    border = BorderStroke(1.dp, OnyxColors.ConnectingAmber.copy(alpha = 0.45f))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = s.selectBrandPrompt,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = OnyxColors.TextPrimary
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                DeviceBrand.SAMSUNG to s.brandSamsung,
                                DeviceBrand.XIAOMI to s.brandXiaomi
                            ).forEach { (brand, label) ->
                                val active = selectedBrand == brand
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { selectedBrand = brand },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (active) OnyxColors.ActiveEmerald else OnyxColors.SurfaceElevated,
                                    border = BorderStroke(
                                        1.dp,
                                        if (active) OnyxColors.ActiveEmerald else OnyxColors.BorderStrong
                                    )
                                ) {
                                    Box(
                                        modifier = Modifier.padding(vertical = 11.dp, horizontal = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = label,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (active) OnyxColors.OnAccent else OnyxColors.TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Brand was automatically detected; keep compact switcher in case user wants to inspect another ROM
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val options = listOf(
                        DeviceBrand.SAMSUNG to s.brandSamsung,
                        DeviceBrand.XIAOMI to s.brandXiaomi,
                        DeviceBrand.OTHER to s.brandOther
                    )
                    options.forEach { (brand, label) ->
                        val active = selectedBrand == brand
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { selectedBrand = brand },
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) OnyxColors.TextPrimary else OnyxColors.SurfaceCard,
                            border = BorderStroke(
                                1.dp,
                                if (active) OnyxColors.TextPrimary else OnyxColors.BorderHairline
                            )
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (active) OnyxColors.PureBlack else OnyxColors.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Battery Optimization / Background Guard Card tailored to selected/detected brand
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = OnyxColors.SurfaceCard,
                border = BorderStroke(
                    1.dp,
                    if (isBatteryUnrestricted) {
                        OnyxColors.ActiveEmerald.copy(alpha = 0.35f)
                    } else {
                        OnyxColors.ConnectingAmber.copy(alpha = 0.45f)
                    }
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (isBatteryUnrestricted) {
                                Icons.Rounded.CheckCircle
                            } else {
                                Icons.Rounded.BatteryChargingFull
                            },
                            contentDescription = null,
                            tint = if (isBatteryUnrestricted) OnyxColors.ActiveEmerald else OnyxColors.ConnectingAmber,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isBatteryUnrestricted) s.batteryOkTitle else s.batteryWarnTitle,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = OnyxColors.TextPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = s.batteryBody,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        color = OnyxColors.TextSecondary
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    Button(
                        onClick = {
                            DeviceGuideHelper.openIgnoreBatteryOptimizations(context)
                            onRefreshBatteryState()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = OnyxColors.TextPrimary,
                            contentColor = OnyxColors.PureBlack
                        )
                    ) {
                        Text(
                            text = if (isBatteryUnrestricted) s.batteryBtnOk else s.batteryBtnFix,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = OnyxColors.PureBlack,
                        border = BorderStroke(1.dp, OnyxColors.BorderHairline)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = when (selectedBrand) {
                                    DeviceBrand.SAMSUNG -> s.samsungStepsTitle
                                    DeviceBrand.XIAOMI -> s.xiaomiStepsTitle
                                    DeviceBrand.OTHER -> s.otherStepsTitle
                                },
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = OnyxColors.TextPrimary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = when (selectedBrand) {
                                    DeviceBrand.SAMSUNG -> s.samsungStepsBody
                                    DeviceBrand.XIAOMI -> s.xiaomiStepsBody
                                    DeviceBrand.OTHER -> s.otherStepsBody
                                },
                                fontSize = 12.5.sp,
                                lineHeight = 18.sp,
                                color = OnyxColors.TextSecondary
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = {
                                    when (selectedBrand) {
                                        DeviceBrand.SAMSUNG -> DeviceGuideHelper.openSamsungBatterySettings(context)
                                        DeviceBrand.XIAOMI -> DeviceGuideHelper.openXiaomiAutoStart(context)
                                        DeviceBrand.OTHER -> DeviceGuideHelper.openAppDetailsSettings(context)
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, OnyxColors.BorderStrong)
                            ) {
                                Text(
                                    text = when (selectedBrand) {
                                        DeviceBrand.SAMSUNG -> s.brandSamsung
                                        DeviceBrand.XIAOMI -> "Xiaomi AutoStart"
                                        DeviceBrand.OTHER -> s.brandOther
                                    },
                                    fontSize = 12.5.sp,
                                    color = OnyxColors.TextPrimary
                                )
                            }
                        }
                    }
                }
            }

            // Google Play Protect Open-Source Transparency Card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = OnyxColors.SurfaceCard,
                border = BorderStroke(1.dp, OnyxColors.BorderHairline)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = null,
                            tint = OnyxColors.ActiveEmerald,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = s.playProtectTitle,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = OnyxColors.TextPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = s.playProtectBody,
                        fontSize = 12.5.sp,
                        lineHeight = 19.sp,
                        color = OnyxColors.TextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
