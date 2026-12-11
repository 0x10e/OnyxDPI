package com.onyxdpi.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onyxdpi.app.BuildConfig
import com.onyxdpi.app.i18n.LocalStrings
import com.onyxdpi.app.ui.theme.OnyxColors
import com.onyxdpi.app.update.ApkDownloadState
import com.onyxdpi.app.update.GitHubReleaseInfo
import com.onyxdpi.app.update.GitHubUpdateChecker
import com.onyxdpi.app.update.UpdateCheckResult
import com.onyxdpi.app.util.Formatters

@Composable
fun UpdatesScreen(
    checkResult: UpdateCheckResult,
    downloadState: ApkDownloadState,
    onCheckNow: () -> Unit,
    onDownloadAndInstall: (GitHubReleaseInfo) -> Unit,
    onInstallReadyApk: (ApkDownloadState.ReadyToInstall) -> Unit,
) {
    val context = LocalContext.current
    val s = LocalStrings.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OnyxColors.PureBlack)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = s.updatesTitle,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = OnyxColors.TextPrimary
                )
                Text(
                    text = "GitHub Releases · ${GitHubUpdateChecker.REPO_OWNER}/${GitHubUpdateChecker.REPO_NAME}",
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    color = OnyxColors.TextMuted
                )
            }

            Surface(
                shape = CircleShape,
                color = OnyxColors.SurfaceCard,
                border = BorderStroke(1.dp, OnyxColors.BorderHairline)
            ) {
                Text(
                    text = "v${BuildConfig.VERSION_NAME}",
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Medium,
                    color = OnyxColors.TextPrimary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }

        // Main Update Status Card
        when (checkResult) {
            is UpdateCheckResult.Idle, is UpdateCheckResult.Checking -> {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = OnyxColors.SurfaceCard,
                    border = BorderStroke(1.dp, OnyxColors.BorderHairline)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(
                            color = OnyxColors.ActiveEmerald,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = s.checkingUpdates,
                            fontSize = 13.5.sp,
                            color = OnyxColors.TextSecondary
                        )
                    }
                }
            }

            is UpdateCheckResult.UpdateAvailable -> {
                val latest = checkResult.latest
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = OnyxColors.SurfaceCard,
                    border = BorderStroke(1.dp, OnyxColors.ActiveEmerald.copy(alpha = 0.55f))
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(OnyxColors.ActiveEmeraldDim),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SystemUpdate,
                                    contentDescription = null,
                                    tint = OnyxColors.ActiveEmerald,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = String.format(s.newVersionReadyFormat, latest.tagName),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = OnyxColors.ActiveEmerald
                                )
                                val meta = buildString {
                                    if (latest.publishedAt.isNotBlank()) append(latest.publishedAt)
                                    if (latest.apkSizeBytes > 0L) {
                                        if (isNotEmpty()) append(" · ")
                                        append(Formatters.formatBytes(latest.apkSizeBytes))
                                    }
                                }
                                if (meta.isNotBlank()) {
                                    Text(
                                        text = meta,
                                        fontSize = 11.5.sp,
                                        fontFamily = FontFamily.Monospace,
                                        color = OnyxColors.TextMuted
                                    )
                                }
                            }
                        }

                        if (latest.body.isNotBlank()) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = OnyxColors.PureBlack,
                                border = BorderStroke(1.dp, OnyxColors.BorderHairline)
                            ) {
                                Text(
                                    text = latest.body,
                                    fontSize = 12.5.sp,
                                    lineHeight = 18.sp,
                                    color = OnyxColors.TextSecondary,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        when (downloadState) {
                            is ApkDownloadState.WaitingPermission -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(vertical = 6.dp)
                                ) {
                                    CircularProgressIndicator(
                                        color = OnyxColors.ConnectingAmber,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = "Uygulama içi güncelleme iznini aç — dönünce otomatik başlayacak...",
                                        fontSize = 12.sp,
                                        color = OnyxColors.ConnectingAmber
                                    )
                                }
                            }

                            is ApkDownloadState.Downloading -> {
                                val pct = (downloadState.progress * 100).toInt().coerceIn(0, 100)
                                Text(
                                    text = String.format(s.downloadingApkFormat, pct, Formatters.formatBytes(downloadState.downloadedBytes)),
                                    fontSize = 12.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = OnyxColors.ActiveEmerald
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                LinearProgressIndicator(
                                    progress = { downloadState.progress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(CircleShape),
                                    color = OnyxColors.ActiveEmerald,
                                    trackColor = OnyxColors.SurfaceElevated
                                )
                            }

                            is ApkDownloadState.Installing -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                ) {
                                    CircularProgressIndicator(
                                        color = OnyxColors.ActiveEmerald,
                                        strokeWidth = 2.2.dp,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = s.installApkBtn + "...",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = OnyxColors.ActiveEmerald
                                    )
                                }
                            }

                            is ApkDownloadState.ReadyToInstall -> {
                                Button(
                                    onClick = { onInstallReadyApk(downloadState) },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = OnyxColors.ActiveEmerald,
                                        contentColor = OnyxColors.OnAccent
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.InstallMobile,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(s.installApkBtn, fontWeight = FontWeight.SemiBold)
                                }
                            }

                            else -> {
                                if (downloadState is ApkDownloadState.Failed) {
                                    Text(
                                        text = downloadState.message,
                                        fontSize = 12.sp,
                                        color = OnyxColors.ErrorRed,
                                        modifier = Modifier.padding(bottom = 10.dp)
                                    )
                                }
                                Button(
                                    onClick = { onDownloadAndInstall(latest) },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = OnyxColors.ActiveEmerald,
                                        contentColor = OnyxColors.OnAccent
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SystemUpdate,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(s.downloadAndInstallBtn, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }

            is UpdateCheckResult.UpToDate -> {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = OnyxColors.SurfaceCard,
                    border = BorderStroke(1.dp, OnyxColors.ActiveEmerald.copy(alpha = 0.35f))
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = OnyxColors.ActiveEmerald,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = s.upToDateTitle,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = OnyxColors.TextPrimary
                                )
                                Text(
                                    text = String.format(s.installedVersionFormat, BuildConfig.VERSION_NAME),
                                    fontSize = 12.sp,
                                    color = OnyxColors.TextMuted
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = onCheckNow,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = OnyxColors.TextPrimary,
                                contentColor = OnyxColors.PureBlack
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(s.checkAgainBtn, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            is UpdateCheckResult.Error -> {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = OnyxColors.ErrorRedDim,
                    border = BorderStroke(1.dp, OnyxColors.ErrorRed.copy(alpha = 0.45f))
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = OnyxColors.ErrorRed,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = checkResult.message,
                                fontSize = 13.sp,
                                color = OnyxColors.TextPrimary
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = onCheckNow,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = OnyxColors.TextPrimary,
                                    contentColor = OnyxColors.PureBlack
                                )
                            ) {
                                Text(s.retryBtn, fontWeight = FontWeight.SemiBold)
                            }
                            OutlinedButton(
                                onClick = { GitHubUpdateChecker.openReleasesInBrowser(context) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, OnyxColors.BorderStrong)
                            ) {
                                Text(s.openGithubBtn, color = OnyxColors.TextPrimary)
                            }
                        }
                    }
                }
            }
        }

        // Release History from GitHub
        val releases = when (checkResult) {
            is UpdateCheckResult.UpdateAvailable -> checkResult.allReleases
            is UpdateCheckResult.UpToDate -> checkResult.allReleases
            else -> emptyList()
        }

        if (releases.isNotEmpty()) {
            Text(
                text = s.releaseHistoryHeader,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.4.sp,
                color = OnyxColors.TextMuted,
                modifier = Modifier.padding(start = 4.dp)
            )
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = OnyxColors.SurfaceCard,
                border = BorderStroke(1.dp, OnyxColors.BorderHairline)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    releases.forEachIndexed { idx, rel ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = rel.title,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = OnyxColors.TextPrimary
                                )
                                Text(
                                    text = rel.publishedAt,
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = OnyxColors.TextMuted
                                )
                            }
                            if (rel.body.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = rel.body,
                                    fontSize = 12.sp,
                                    lineHeight = 17.sp,
                                    color = OnyxColors.TextSecondary,
                                    maxLines = 4
                                )
                            }
                        }
                        if (idx < releases.lastIndex) {
                            HorizontalDivider(color = OnyxColors.BorderHairline, thickness = 1.dp)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}
