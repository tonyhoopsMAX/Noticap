package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AcUnit
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Park
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AmbientEffect
import com.example.data.BellHatCosmetic

fun iconForHat(hat: BellHatCosmetic): ImageVector = when (hat) {
    BellHatCosmetic.SANTA_CAP -> Icons.Outlined.CardGiftcard
    BellHatCosmetic.GOLDEN_STAR -> Icons.Rounded.Star
    BellHatCosmetic.PINE_WREATH -> Icons.Outlined.Park
    BellHatCosmetic.FROST_CROWN -> Icons.Outlined.AcUnit
    BellHatCosmetic.SPARKLE_HALO -> Icons.Outlined.AutoAwesome
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArcadeCosmeticsSheet(
    calmCoins: Int,
    unlockedCosmetics: Set<String>,
    equippedHat: BellHatCosmetic,
    equippedEffect: AmbientEffect,
    onDismiss: () -> Unit,
    onEarnCoins: (Int) -> Unit,
    onUnlockOrEquipHat: (BellHatCosmetic) -> Unit,
    onUnlockOrEquipEffect: (AmbientEffect) -> Unit,
    onPlayCoinSound: () -> Unit,
    onPlayWinSound: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var tab by remember { mutableIntStateOf(0) } // 0 = Orbit, 1 = Blink, 2 = Hue, 3 = Shop
    val tabs = listOf("Orbit", "Blink", "Hue", "Shop")

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "Calm Arcade",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Mindful micro-games & bell badges",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    shape = RoundedCornerShape(999.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Rounded.Star,
                            contentDescription = "Calm Coins balance",
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "$calmCoins",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                        )
                    }
                }
            }

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                tabs.forEachIndexed { idx, label ->
                    SegmentedButton(
                        selected = tab == idx,
                        onClick = { tab = idx },
                        shape = SegmentedButtonDefaults.itemShape(idx, tabs.size),
                        modifier = Modifier.testTag("arcade_tab_$idx"),
                    ) {
                        Text(
                            text = label,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }

            when (tab) {
                0 -> OrbitGateGame(
                    onScoreComplete = { earned ->
                        onEarnCoins(earned)
                        onPlayWinSound()
                    },
                    onSyncHit = onPlayCoinSound,
                )

                1 -> BlinkPathGame(
                    onWaveWin = { earned ->
                        onEarnCoins(earned)
                        onPlayWinSound()
                    },
                    onStepTap = onPlayCoinSound,
                )

                2 -> HueFlowGame(
                    onWin = { earned ->
                        onEarnCoins(earned)
                        onPlayWinSound()
                    },
                    onGoodSwap = onPlayCoinSound,
                )

                else -> CosmeticsShopSection(
                    calmCoins = calmCoins,
                    unlocked = unlockedCosmetics,
                    equippedHat = equippedHat,
                    equippedEffect = equippedEffect,
                    onSelectHat = onUnlockOrEquipHat,
                    onSelectEffect = onUnlockOrEquipEffect,
                )
            }
        }
    }
}

@Composable
private fun CosmeticsShopSection(
    calmCoins: Int,
    unlocked: Set<String>,
    equippedHat: BellHatCosmetic,
    equippedEffect: AmbientEffect,
    onSelectHat: (BellHatCosmetic) -> Unit,
    onSelectEffect: (AmbientEffect) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "Bell Companion Badge (shown on Home)",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            BellHatCosmetic.entries.forEach { hat ->
                val isUnlocked = hat.name in unlocked || hat.cost == 0
                val isEquipped = equippedHat == hat
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (isEquipped) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onSelectHat(hat) },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = iconForHat(hat),
                            contentDescription = null,
                            tint = if (isEquipped) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = hat.label,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (isEquipped) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            modifier = Modifier.weight(1f),
                        )
                        when {
                            isEquipped -> Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Equipped",
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            isUnlocked -> Text(
                                text = "Equip",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            else -> Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.Lock,
                                    contentDescription = "Locked",
                                    modifier = Modifier.size(14.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "${hat.cost}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (calmCoins >= hat.cost) {
                                        MaterialTheme.colorScheme.tertiary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = "Screen overlays are disabled so nothing ever covers your notifications or buttons.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(14.dp),
            )
        }
    }
}
