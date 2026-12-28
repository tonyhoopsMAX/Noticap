package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeveloperMode
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.EntitlementSnapshot
import com.example.data.PlanTier
import com.example.data.RewardedAdReward
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.theme.TelemetryMonoFamily
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlansAndDevSheet(
    entitlement: EntitlementSnapshot,
    onDismiss: () -> Unit,
    onSelectPlan: (PlanTier) -> Unit,
    onRequestRewardedAd: (RewardedAdReward) -> Unit,
    onSimulateDailyLimit: () -> Unit,
    onResetDailyAndAds: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val semantic = LocalSemanticColors.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "NotiCap Next Plans",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Active: ${entitlement.activeLabel} · Local preview switcher",
                        style = MaterialTheme.typography.bodySmall,
                        color = semantic.proAmber,
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close plans")
                }
            }

            // 3 Paid Packages + Free baseline
            PlanTier.entries.forEach { tier ->
                val isSelected = entitlement.tier == tier
                val isFeatured = tier == PlanTier.ANNUAL_PRO
                val accent = when {
                    tier == PlanTier.ANNUAL_PRO -> semantic.proAmber
                    tier == PlanTier.MONTHLY_PRO -> MaterialTheme.colorScheme.primary
                    tier == PlanTier.DAILY_PASS -> semantic.proAmber
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (isSelected) accent.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(
                        width = if (isSelected || isFeatured) 1.5.dp else 1.dp,
                        color = if (isSelected) accent else if (isFeatured) accent.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onSelectPlan(tier) }
                        .testTag("plan_card_${tier.name.lowercase()}"),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(
                                    imageVector = if (isSelected) Icons.Outlined.Check else Icons.Outlined.WorkspacePremium,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = tier.displayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                tier.savingsBadge?.let { badge ->
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = accent.copy(alpha = 0.2f),
                                    ) {
                                        Text(
                                            text = if (tier == PlanTier.MONTHLY_PRO && entitlement.isDevMonthlyApplied) {
                                                "DEV ACTIVE"
                                            } else {
                                                badge
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = accent,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = tier.priceLabel,
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = TelemetryMonoFamily),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = tier.billingCycle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Text(
                            text = tier.tagline,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        val highlights = when (tier) {
                            PlanTier.FREE -> listOf("10 capped apps", "5h/day capping + midnight reset", "3 rewarded ads/day")
                            PlanTier.DAILY_PASS -> listOf("Unlimited apps for 24h", "Nonstop 24h capping", "Per-app Net, RAM & Battery metrics")
                            PlanTier.MONTHLY_PRO -> listOf("Unlimited apps & nonstop capping", "7-day analytics + backup/restore", "CSV/JSON export + smart digests")
                            PlanTier.ANNUAL_PRO -> listOf("Everything in Monthly Pro", "Custom 1s/3s/5s polling speeds", "All 5 profiles + 90-day logs")
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            highlights.forEach { bullet ->
                                Text(
                                    text = "• $bullet",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Rewarded Ad Center (up to 3x / day)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Rewarded Ad Skip Center",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "${entitlement.adsRemainingToday}/3 left today",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (entitlement.adsRemainingToday > 0) semantic.proAmber else MaterialTheme.colorScheme.error,
                    )
                }
                Text(
                    text = "Watch 1 short preview ad (max 3/day) to skip daily limits or unlock quick Pro perks.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                RewardedAdReward.entries.forEach { reward ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(enabled = entitlement.canWatchRewardedAd) { onRequestRewardedAd(reward) },
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PlayCircleOutline,
                                contentDescription = null,
                                tint = if (entitlement.canWatchRewardedAd) semantic.proAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(reward.title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                Text(reward.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Dev Preview Controls
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.DeveloperMode,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Dev Preview QA Tools",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onSimulateDailyLimit,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        ) {
                            Icon(Icons.Outlined.Timer, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Hit 5h limit")
                        }
                        OutlinedButton(
                            onClick = onResetDailyAndAds,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        ) {
                            Icon(Icons.Outlined.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Reset day")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RewardedAdPreviewSheet(
    reward: RewardedAdReward,
    adsRemainingAfterThis: Int,
    onDismiss: () -> Unit,
    onComplete: () -> Unit,
) {
    val semantic = LocalSemanticColors.current
    var secondsLeft by remember(reward) { mutableIntStateOf(3) }

    LaunchedEffect(reward) {
        while (secondsLeft > 0) {
            delay(1000L)
            secondsLeft--
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = semantic.proAmberContainer,
                border = BorderStroke(1.dp, semantic.proAmber.copy(alpha = 0.5f)),
            ) {
                Text(
                    text = "LOCAL PREVIEW AD · NO LIVE SDK",
                    style = MaterialTheme.typography.labelSmall,
                    color = semantic.onProAmberContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }

            Box(modifier = Modifier.size(88.dp), contentAlignment = Alignment.Center) {
                val track = MaterialTheme.colorScheme.outlineVariant
                val arcColor = semantic.proAmber
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = 8.dp.toPx()
                    val inset = stroke / 2f
                    drawArc(
                        color = track,
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = Size(size.width - stroke, size.height - stroke),
                        style = Stroke(width = stroke, cap = StrokeCap.Round),
                    )
                    drawArc(
                        color = arcColor,
                        startAngle = -90f,
                        sweepAngle = ((3 - secondsLeft) / 3f) * 360f,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = Size(size.width - stroke, size.height - stroke),
                        style = Stroke(width = stroke, cap = StrokeCap.Round),
                    )
                }
                Text(
                    text = if (secondsLeft > 0) "${secondsLeft}s" else "OK",
                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = TelemetryMonoFamily),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = reward.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = reward.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "$adsRemainingAfterThis of 3 daily ads left after claiming",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = onComplete,
                    enabled = secondsLeft == 0,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = semantic.proAmber,
                        contentColor = MaterialTheme.colorScheme.onSecondary,
                    ),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("claim_ad_reward_button"),
                ) {
                    Text(if (secondsLeft > 0) "Wait ${secondsLeft}s" else "Claim reward")
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
fun SlotLimitDialog(
    appName: String,
    currentLimit: Int,
    adsRemaining: Int,
    onDismiss: () -> Unit,
    onWatchAdForSlots: () -> Unit,
    onOpenPlans: () -> Unit,
) {
    val semantic = LocalSemanticColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        title = {
            Text("Free slot limit reached", style = MaterialTheme.typography.titleLarge)
        },
        text = {
            Text(
                "You're already capping $currentLimit apps on Free. To cap $appName, watch a quick ad for +5 extra slots today ($adsRemaining/3 left) or upgrade to unlimited apps.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        confirmButton = {
            Button(
                onClick = onOpenPlans,
                colors = ButtonDefaults.buttonColors(
                    containerColor = semantic.proAmber,
                    contentColor = MaterialTheme.colorScheme.onSecondary,
                ),
            ) {
                Text("View Plans")
            }
        },
        dismissButton = {
            if (adsRemaining > 0) {
                TextButton(onClick = onWatchAdForSlots) {
                    Text("Watch Ad (+5)")
                }
            } else {
                TextButton(onClick = onDismiss) {
                    Text("Close")
                }
            }
        },
    )
}
