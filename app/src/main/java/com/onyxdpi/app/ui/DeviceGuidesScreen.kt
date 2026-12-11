package com.onyxdpi.app.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
    val brand = remember { DeviceGuideHelper.detectBrand() }

    fun copyCommand(text: String) {
        val cm = context.getSystemService(ClipboardManager::class.java)
        cm?.setPrimaryClip(ClipData.newPlainText("ADB Command", text))
        Toast.makeText(context, "Komut panoya kopyalandı", Toast.LENGTH_SHORT).show()
    }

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
                    contentDescription = "Geri",
                    tint = OnyxColors.TextPrimary
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Column {
                Text(
                    text = "Cihaz & VPN İkonu Rehberi",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = OnyxColors.TextPrimary
                )
                Text(
                    text = when (brand) {
                        DeviceBrand.SAMSUNG -> "Algılanan cihaz: Samsung OneUI"
                        DeviceBrand.XIAOMI -> "Algılanan cihaz: Xiaomi / Redmi / POCO"
                        DeviceBrand.OTHER -> "Samsung & Xiaomi uyumlu ayarlar"
                    },
                    fontSize = 12.sp,
                    color = OnyxColors.TextMuted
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
            // Card 1: Battery Optimization / Background Protection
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
                            text = if (isBatteryUnrestricted) {
                                "Pil Koruması Açık (Kısıtlama Yok)"
                            } else {
                                "Arka Plan Koruması (Samsung & Xiaomi)"
                            },
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = OnyxColors.TextPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Samsung OneUI ve Xiaomi HyperOS/MIUI, ekran kapandığında arka plan servislerini kapatabilir. Kesintisiz Discord ve internet için OnyxDPI'yı 'Kısıtlanmamış' yap.",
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
                            text = if (isBatteryUnrestricted) "Pil Ayarını Kontrol Et" else "Pil Optimizasyonunu Kapat",
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { DeviceGuideHelper.openXiaomiAutoStart(context) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, OnyxColors.BorderStrong)
                        ) {
                            Text(
                                text = "Xiaomi AutoStart",
                                fontSize = 12.sp,
                                color = OnyxColors.TextPrimary
                            )
                        }
                        OutlinedButton(
                            onClick = { DeviceGuideHelper.openSamsungBatterySettings(context) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, OnyxColors.BorderStrong)
                        ) {
                            Text(
                                text = "Samsung Pil",
                                fontSize = 12.sp,
                                color = OnyxColors.TextPrimary
                            )
                        }
                    }
                }
            }

            // Card 2: VPN Icon Hiding Guide
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = OnyxColors.SurfaceCard,
                border = BorderStroke(1.dp, OnyxColors.BorderHairline)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.VisibilityOff,
                            contentDescription = null,
                            tint = OnyxColors.TextPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Üst Çubuktaki VPN İkonunu Gizleme",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = OnyxColors.TextPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "OnyxDPI dış bir VPN sunucusuna bağlanmaz; tüm trafik telefon içinde işlenir ve hız kaybı olmaz. Android güvenlik kuralı gereği root'suz yerel tünellerde sistem üst çubuğunda anahtar ikonu gösterir. Root olmadan gizlemek için:",
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        color = OnyxColors.TextSecondary
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // Samsung Good Lock QuickStar block
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = OnyxColors.PureBlack,
                        border = BorderStroke(
                            1.dp,
                            if (brand == DeviceBrand.SAMSUNG) {
                                OnyxColors.ActiveEmerald.copy(alpha = 0.4f)
                            } else {
                                OnyxColors.BorderHairline
                            }
                        )
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = "1. Samsung (En Kolay · Kalıcı)",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = OnyxColors.TextPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Galaxy Store'dan Good Lock → QuickStar modülünü kur → 'Visibility of Indicator Icons' → 'VPN' anahtarını kapat. Üst çubuktaki VPN ikonu tamamen kaybolur.",
                                fontSize = 12.5.sp,
                                lineHeight = 18.sp,
                                color = OnyxColors.TextSecondary
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = { DeviceGuideHelper.openGoodLockOrStore(context) },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, OnyxColors.BorderStrong)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                    contentDescription = null,
                                    tint = OnyxColors.TextPrimary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Good Lock'u Aç / İndir",
                                    fontSize = 12.5.sp,
                                    color = OnyxColors.TextPrimary
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Xiaomi / Universal ADB & Shizuku block
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = OnyxColors.PureBlack,
                        border = BorderStroke(
                            1.dp,
                            if (brand == DeviceBrand.XIAOMI) {
                                OnyxColors.ActiveEmerald.copy(alpha = 0.4f)
                            } else {
                                OnyxColors.BorderHairline
                            }
                        )
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = "2. Xiaomi & Tüm Android'ler (PC ADB / Shizuku)",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = OnyxColors.TextPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "USB Hata Ayıklama açıkken bilgisayardan veya Shizuku + SystemUI Tuner üzerinden tek seferlik şu komutu çalıştır:",
                                fontSize = 12.5.sp,
                                lineHeight = 18.sp,
                                color = OnyxColors.TextSecondary
                            )
                            Spacer(modifier = Modifier.height(8.dp))

                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { copyCommand(DeviceGuideHelper.ADB_HIDE_VPN_ICON_CMD) },
                                shape = RoundedCornerShape(10.dp),
                                color = OnyxColors.SurfaceElevated,
                                border = BorderStroke(1.dp, OnyxColors.BorderStrong)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = DeviceGuideHelper.ADB_HIDE_VPN_ICON_CMD,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 11.5.sp,
                                        color = OnyxColors.ActiveEmerald,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCopy,
                                        contentDescription = "Kopyala",
                                        tint = OnyxColors.TextSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Not: Bazı Xiaomi HyperOS sürümlerinde sistem arayüzü icon_blacklist ayarını yoksayabilir; bu durumda üst çubuktaki simge Android sisteminin standart göstergesi olarak kalır ancak bağlantı hızını etkilemez.",
                                fontSize = 11.5.sp,
                                lineHeight = 17.sp,
                                color = OnyxColors.TextMuted
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
