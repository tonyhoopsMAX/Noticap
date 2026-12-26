package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.DoNotDisturbOn
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.VolunteerActivism
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalSemanticColors
import com.example.util.LocalAppLanguage
import com.example.util.guideStringsFor

/**
 * Compact visual explanation of NotiCap's core rule ("e.g. 2 in status bar, extras saved in Held").
 * Shared by both Onboarding and the full A–Z Guide sheet so beginners understand instantly.
 */
@Composable
fun GuideMiniDiagramCard(modifier: Modifier = Modifier) {
    val semantic = LocalSemanticColors.current
    val g = guideStringsFor(LocalAppLanguage.current)
    Surface(
        shape = wobbleShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = g.diagramTitle,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DiagramBubble(
                    count = g.diagramAllowedCount,
                    label = g.diagramAllowedLabel,
                    container = semantic.allowedContainer,
                    content = semantic.onAllowedContainer,
                    accent = semantic.allowed,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
                DiagramBubble(
                    count = g.diagramHeldCount,
                    label = g.diagramHeldLabel,
                    container = semantic.heldContainer,
                    content = semantic.onHeldContainer,
                    accent = semantic.held,
                    modifier = Modifier.weight(1f),
                )
            }
            Text(
                text = g.diagramFoot,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun DiagramBubble(
    count: String,
    label: String,
    container: Color,
    content: Color,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = wobbleShape(14.dp),
        color = container,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = count,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = accent,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = content,
            )
        }
    }
}

/**
 * Full A–Z Handbook modal sheet accessible from Setup/Onboarding and anytime from Settings.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GuideHandbookSheet(
    onDismiss: () -> Unit,
    onOpenTerms: (() -> Unit)? = null,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val semantic = LocalSemanticColors.current
    val g = guideStringsFor(LocalAppLanguage.current)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(wobbleShape(16.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.MenuBook,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(26.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = g.guideTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = g.guideSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // What is NotiCap?
            Surface(
                shape = wobbleShape(18.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = g.guideWhatTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Text(
                        text = g.guideWhatBody,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }

            GuideMiniDiagramCard()

            // A–Z Sections
            Text(
                text = g.guideTabsHeader,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )

            GuideItemCard(icon = Icons.Outlined.Home, title = g.homeTitle, body = g.homeBody)
            GuideItemCard(icon = Icons.Outlined.DoNotDisturbOn, title = g.focusTitle, body = g.focusBody)
            GuideItemCard(icon = Icons.Outlined.Apps, title = g.appsTitle, body = g.appsBody)
            GuideItemCard(icon = Icons.Outlined.Inbox, title = g.heldTitle, body = g.heldBody)
            GuideItemCard(icon = Icons.Outlined.Insights, title = g.insightsTitle, body = g.insightsBody)
            GuideItemCard(icon = Icons.Outlined.Settings, title = g.settingsTitle, body = g.settingsBody)

            Text(
                text = g.safetyHeader,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )

            GuideItemCard(
                icon = Icons.Outlined.Shield,
                title = g.exceptionsTitle,
                body = g.exceptionsBody,
                containerColor = semantic.allowedContainer,
                iconTint = semantic.allowed,
                textColor = semantic.onAllowedContainer,
            )
            GuideItemCard(
                icon = Icons.Outlined.AutoAwesome,
                title = g.overflowTitle,
                body = g.overflowBody,
            )
            GuideItemCard(
                icon = Icons.Outlined.BatteryChargingFull,
                title = g.redBannerTitle,
                body = g.redBannerBody,
                containerColor = MaterialTheme.colorScheme.errorContainer,
                iconTint = MaterialTheme.colorScheme.error,
                textColor = MaterialTheme.colorScheme.onErrorContainer,
            )

            Surface(
                shape = wobbleShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = g.quickStartTitle,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = g.quickStartBody,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            if (onOpenTerms != null) {
                FilledTonalButton(
                    onClick = onOpenTerms,
                    shape = wobbleShape(16.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("guide_open_terms_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Gavel,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(g.readTermsBtn)
                }
            }

            Button(
                onClick = onDismiss,
                shape = wobbleShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("guide_close_button"),
            ) {
                Text(g.gotItBtn)
            }
        }
    }
}

/**
 * Plain-English, honest Terms & Conditions written for a free solo indie developer app.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IndieTermsSheet(
    onDismiss: () -> Unit,
    showAcceptAction: Boolean = false,
    onAccept: (() -> Unit)? = null,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val g = guideStringsFor(LocalAppLanguage.current)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(wobbleShape(16.dp))
                        .background(MaterialTheme.colorScheme.secondaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Gavel,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Terms & Conditions",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Simple indie-app terms · Free · No corporate fine print",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "Quick version: NotiCap is a free personal project built by one independent developer. I don't sell your data, show ads, or hide features behind a paywall. By using it, you agree to the honest, plain-English points below.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(14.dp),
                )
            }

            GuideItemCard(
                icon = Icons.Outlined.VolunteerActivism,
                title = "1. Free indie project (no company)",
                body = "NotiCap is provided free of charge for personal use. It is made and maintained by a solo indie developer—not a big corporation or paid service team. Any future optional support/tips stay strictly voluntary.",
            )
            GuideItemCard(
                icon = Icons.Outlined.Lock,
                title = "2. Local-first privacy",
                body = "Your notification contents, contacts, app rules, and local JSON backups are processed and stored directly on your device. I do not run a cloud database of your messages or sell personal information.",
            )
            GuideItemCard(
                icon = Icons.Outlined.Public,
                title = "3. Optional internet access",
                body = "Internet permission is used solely to fetch gentle daily life tips/quotes and to support optional future dynamic updates. You can switch it off anytime in Settings and keep using NotiCap offline.",
            )
            GuideItemCard(
                icon = Icons.Outlined.NotificationsActive,
                title = "4. You control rules & critical alerts",
                body = "You choose which apps are capped and which permissions to grant. NotiCap is designed to let calls, alarms, VIPs, and detected OTP codes through—however Android 15+ can hide sensitive OTP content from notification listeners, and some phones play a brief OS chime before overflow alerts move to Held. Please keep critical banking, SMS, health, emergency, and work apps on Unlimited.",
            )
            GuideItemCard(
                icon = Icons.Outlined.WarningAmber,
                title = "5. Provided \"as-is\" (honest disclaimer)",
                body = "As a free indie app, NotiCap is shared \"as-is\" without warranties of perfection or 100% uptime. Phone-maker battery savers or OS updates may occasionally pause background filtering. The developer isn't liable for missed notifications, device quirks, or third-party app changes.",
            )
            GuideItemCard(
                icon = Icons.Outlined.Code,
                title = "6. Fair use & updates",
                body = "Please use NotiCap responsibly on your own device. Features (like upcoming experimental plugins or updates) may change, be paused, or improve over time. If you ever don't agree with these terms, you can clear your data and uninstall anytime—zero strings attached.",
            )

            Text(
                text = "Last updated: December 2026 · Independent Developer Release",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )

            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = {
                    if (showAcceptAction && onAccept != null) onAccept() else onDismiss()
                },
                shape = wobbleShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag(if (showAcceptAction) "terms_accept_button" else "terms_close_button"),
            ) {
                Text(if (showAcceptAction) g.termsAgreeBtn else g.termsCloseBtn)
            }
        }
    }
}

@Composable
private fun GuideItemCard(
    icon: ImageVector,
    title: String,
    body: String,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    iconTint: Color = MaterialTheme.colorScheme.primary,
    textColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    Surface(
        shape = wobbleShape(18.dp),
        color = containerColor,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(19.dp),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = textColor,
                )
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodySmall,
                    color = textColor.copy(alpha = 0.88f),
                )
            }
        }
    }
}
