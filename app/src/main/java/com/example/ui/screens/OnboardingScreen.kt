package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PauseCircleOutline
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.CapPreset
import com.example.data.HyperOsProfile
import com.example.data.KeepAliveChecklist
import com.example.ui.components.ExpressiveWavyProgress
import com.example.ui.components.GuideMiniDiagramCard
import com.example.ui.components.wobbleShape
import com.example.ui.theme.LocalSemanticColors
import com.example.util.AppLanguage
import com.example.util.LocalAppLanguage
import com.example.util.LocalAppStrings
import com.example.util.SupportedCountries
import com.example.util.guideStringsFor

@Composable
fun OnboardingScreen(
    step: Int,
    checklist: KeepAliveChecklist,
    hyperOsProfile: HyperOsProfile,
    selectedLanguage: AppLanguage = AppLanguage.ENGLISH,
    selectedCountryCode: String = "GLOBAL",
    activePreset: CapPreset? = null,
    termsAccepted: Boolean = false,
    onSelectLanguage: (AppLanguage) -> Unit = {},
    onSelectCountry: (String) -> Unit = {},
    onApplyPreset: (CapPreset) -> Unit = {},
    onToggleTermsAccepted: (Boolean) -> Unit = {},
    onOpenGuide: () -> Unit = {},
    onOpenTerms: () -> Unit = {},
    onSetStep: (Int) -> Unit,
    onToggleChecklist: (String) -> Unit,
    onSetHyperOsProfile: (HyperOsProfile) -> Unit,
    onRequestPostNotifPermission: () -> Unit = {},
    onFinish: () -> Unit,
) {
    val totalSteps = 5
    val clampedStep = step.coerceIn(0, totalSteps - 1)
    val strings = LocalAppStrings.current
    val g = guideStringsFor(LocalAppLanguage.current)

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier.fillMaxSize(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = g.stepOfFormat.format(clampedStep + 1, totalSteps),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TextButton(
                    onClick = onFinish,
                    modifier = Modifier.testTag("onboarding_skip_button"),
                ) {
                    Text(strings.skipLabel)
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            ExpressiveWavyProgress(
                progress = (clampedStep + 1).toFloat() / totalSteps.toFloat(),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.height(18.dp))

            AnimatedContent(
                targetState = clampedStep,
                label = "onboarding_step",
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) { activeStep ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                ) {
                    when (activeStep) {
                        0 -> WelcomeStep(
                            selectedLanguage = selectedLanguage,
                            selectedCountryCode = selectedCountryCode,
                            onSelectLanguage = onSelectLanguage,
                            onSelectCountry = onSelectCountry,
                            onOpenGuide = onOpenGuide,
                        )
                        1 -> PresetPickerStep(
                            activePreset = activePreset,
                            onApplyPreset = onApplyPreset,
                            onOpenGuide = onOpenGuide,
                        )
                        2 -> PermissionStep(
                            icon = Icons.Outlined.Security,
                            title = "Allow Notification Access",
                            description = "This single permission lets NotiCap enforce your daily app caps and move extra alerts into your private Held inbox.",
                            statusNote = "On-device by default. NotiCap never uploads notification contents, contacts, or rules anywhere.",
                            tip = "Tap below, pick NotiCap, and turn ON Notification access.",
                            isDone = checklist.notificationAccess,
                            buttonLabel = if (checklist.notificationAccess) "Access enabled" else "Enable Notification Access",
                            onAction = { onToggleChecklist("notificationAccess") },
                        )
                        3 -> KeepAliveStep(
                            checklist = checklist,
                            hyperOsProfile = hyperOsProfile,
                            onSetHyperOsProfile = onSetHyperOsProfile,
                            onToggleChecklist = onToggleChecklist,
                            onRequestPostNotifPermission = onRequestPostNotifPermission,
                        )
                        4 -> Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            Text(
                                text = "Ready to calm your phone",
                                style = MaterialTheme.typography.headlineLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "You can adjust any app's limit, add VIPs, or switch presets anytime in Apps & Settings.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Surface(
                                shape = wobbleShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = "Setup summary",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = "Starter preset: ${activePreset?.label ?: "Balanced defaults (3/day)"}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = "Notification Access: " +
                                            if (checklist.notificationAccess) "Enabled ✓" else "You can turn this on from Home anytime",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            IndieTermsAcceptanceCard(
                                accepted = termsAccepted,
                                onToggleAccepted = onToggleTermsAccepted,
                                onReadFullTerms = onOpenTerms,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (clampedStep > 0) {
                    OutlinedButton(
                        onClick = { onSetStep(clampedStep - 1) },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                        modifier = Modifier
                            .heightIn(min = 52.dp)
                            .weight(0.95f)
                            .testTag("onboarding_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.backLabel, maxLines = 1, softWrap = false)
                    }
                }
                val isLastStep = clampedStep >= totalSteps - 1
                Button(
                    onClick = {
                        if (!isLastStep) onSetStep(clampedStep + 1) else onFinish()
                    },
                    enabled = !isLastStep || termsAccepted,
                    shape = wobbleShape(16.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    modifier = Modifier
                        .heightIn(min = 52.dp)
                        .weight(if (clampedStep > 0) 1.75f else 1f)
                        .testTag("onboarding_next_button"),
                ) {
                    Text(
                        text = if (!isLastStep) strings.continueLabel else strings.finishSetupLabel,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun WelcomeStep(
    selectedLanguage: AppLanguage,
    selectedCountryCode: String,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectCountry: (String) -> Unit,
    onOpenGuide: () -> Unit,
) {
    val semantic = LocalSemanticColors.current
    val g = guideStringsFor(LocalAppLanguage.current)
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_onboarding_calm_1798112868178)
    } else null

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Surface(
            shape = wobbleShape(26.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            AsyncImage(
                model = R.drawable.img_onboarding_calm_1798112868178,
                contentDescription = "Calm focus illustration for NotiCap",
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f),
            )
        }

        Column {
            Text(
                text = "NotiCap",
                style = MaterialTheme.typography.displayMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = g.welcomeHeadline,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = g.welcomeBody,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        GuideMiniDiagramCard()

        Surface(
            shape = wobbleShape(18.dp),
            color = semantic.allowedContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = g.alwaysAllowedTitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = semantic.onAllowedContainer,
                )
                Text(
                    text = g.alwaysAllowedBody,
                    style = MaterialTheme.typography.bodyMedium,
                    color = semantic.onAllowedContainer,
                )
            }
        }

        // Compact inline Language & Region picker (replaces 2 separate friction steps)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = g.langStepTitle,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AppLanguage.entries.forEach { lang ->
                    FilterChip(
                        selected = lang == selectedLanguage,
                        onClick = { onSelectLanguage(lang) },
                        label = { Text(lang.nativeLabel) },
                        modifier = Modifier.testTag("onboarding_lang_${lang.code}"),
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SupportedCountries.take(8).forEach { country ->
                    FilterChip(
                        selected = country.code.equals(selectedCountryCode, ignoreCase = true),
                        onClick = { onSelectCountry(country.code) },
                        label = { Text(country.name) },
                        modifier = Modifier.testTag("onboarding_country_${country.code.lowercase()}"),
                    )
                }
            }
        }

        FilledTonalButton(
            onClick = onOpenGuide,
            shape = wobbleShape(16.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("onboarding_welcome_guide_button"),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.MenuBook,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(g.readFullGuideBtn)
        }
    }
}

@Composable
private fun PresetPickerStep(
    activePreset: CapPreset?,
    onApplyPreset: (CapPreset) -> Unit,
    onOpenGuide: () -> Unit,
) {
    val g = guideStringsFor(LocalAppLanguage.current)
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(wobbleShape(18.dp))
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.Tune,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp),
            )
        }
        Text(
            text = "Pick a starter preset",
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = "Configure sensible caps in 1 tap. Critical banking & authenticator apps stay Unlimited, and you can tweak any app anytime.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        CapPreset.entries.forEach { preset ->
            val selected = activePreset == preset
            Surface(
                shape = wobbleShape(18.dp),
                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onApplyPreset(preset) }
                    .testTag("onboarding_preset_${preset.name.lowercase()}"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = preset.label,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = preset.tagline,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = preset.summary,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (selected) {
                        Spacer(modifier = Modifier.width(10.dp))
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "${preset.label} selected",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            }
        }

        FilledTonalButton(
            onClick = onOpenGuide,
            shape = wobbleShape(16.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("onboarding_tutorial_full_guide_button"),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.MenuBook,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(g.openHandbookBtn)
        }
    }
}

@Composable
private fun IndieTermsAcceptanceCard(
    accepted: Boolean,
    onToggleAccepted: (Boolean) -> Unit,
    onReadFullTerms: () -> Unit,
) {
    val semantic = LocalSemanticColors.current
    val g = guideStringsFor(LocalAppLanguage.current)
    Surface(
        shape = wobbleShape(20.dp),
        color = if (accepted) semantic.allowedContainer else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = if (accepted) 1.5.dp else 1.dp,
            color = if (accepted) semantic.allowed else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("onboarding_terms_card"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Gavel,
                    contentDescription = null,
                    tint = if (accepted) semantic.allowed else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = g.termsCardTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (accepted) semantic.onAllowedContainer else MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = g.termsCardSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (accepted) semantic.onAllowedContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Text(
                text = g.termsCardBody,
                style = MaterialTheme.typography.bodySmall,
                color = if (accepted) semantic.onAllowedContainer else MaterialTheme.colorScheme.onSurfaceVariant,
            )

            OutlinedButton(
                onClick = onReadFullTerms,
                shape = wobbleShape(14.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("onboarding_read_terms_button"),
            ) {
                Text(g.readTermsBtn)
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onToggleAccepted(!accepted) }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(
                    checked = accepted,
                    onCheckedChange = onToggleAccepted,
                    modifier = Modifier.testTag("onboarding_terms_checkbox"),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = g.termsAcceptLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (accepted) semantic.onAllowedContainer else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
            }
            if (!accepted) {
                Text(
                    text = g.termsHint,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun PermissionStep(
    icon: ImageVector,
    title: String,
    description: String,
    statusNote: String,
    tip: String,
    isDone: Boolean,
    buttonLabel: String,
    onAction: () -> Unit,
) {
    val semantic = LocalSemanticColors.current
    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        if (isDone) semantic.allowedContainer
                        else MaterialTheme.colorScheme.primaryContainer,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (isDone) Icons.Rounded.CheckCircle else icon,
                    contentDescription = null,
                    tint = if (isDone) semantic.allowed else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(32.dp),
                )
            }
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (isDone) semantic.allowedContainer else MaterialTheme.colorScheme.primaryContainer,
            ) {
                Text(
                    text = if (isDone) "Enabled" else "Core permission",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isDone) semantic.onAllowedContainer else MaterialTheme.colorScheme.onPrimaryContainer,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }

        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Surface(
            shape = wobbleShape(18.dp),
            color = if (isDone) semantic.allowedContainer else MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(
                width = if (isDone) 1.5.dp else 1.dp,
                color = if (isDone) semantic.allowed else MaterialTheme.colorScheme.outlineVariant,
            ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = if (isDone) "Enabled — NotiCap is ready to protect this device." else tip,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isDone) semantic.onAllowedContainer else MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    text = statusNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isDone) semantic.onAllowedContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Button(
                    onClick = onAction,
                    shape = wobbleShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("onboarding_action_button"),
                ) {
                    if (isDone) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        text = buttonLabel,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
private fun KeepAliveStep(
    checklist: KeepAliveChecklist,
    hyperOsProfile: HyperOsProfile,
    onSetHyperOsProfile: (HyperOsProfile) -> Unit,
    onToggleChecklist: (String) -> Unit,
    onRequestPostNotifPermission: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "Keep NotiCap reliable",
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = "Optional battery & summary settings for ${hyperOsProfile.label}. You can also adjust these later in Settings.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            HyperOsProfile.entries.forEach { profile ->
                FilterChip(
                    selected = hyperOsProfile == profile,
                    onClick = { onSetHyperOsProfile(profile) },
                    label = { Text(profile.label) },
                    modifier = Modifier.testTag("onboarding_profile_${profile.name.lowercase()}"),
                )
            }
        }

        ChecklistActionCard(
            icon = Icons.Outlined.NotificationsActive,
            title = "Allow summary notifications (optional)",
            subtitle = if (checklist.postNotifications) {
                "Enabled — quiet bundled digests & status alerts can display"
            } else {
                "Lets NotiCap show quiet bundled digests if you turn Bundling on."
            },
            checked = checklist.postNotifications,
            isCriticalMissing = false,
            onClick = {
                if (!checklist.postNotifications) onRequestPostNotifPermission()
                else onToggleChecklist("postNotifications")
            },
        )

        ChecklistActionCard(
            icon = Icons.Outlined.BatteryChargingFull,
            title = "Battery: Unrestricted (recommended)",
            subtitle = if (checklist.batteryNoRestrictions) {
                hyperOsProfile.batterySubtitle
            } else {
                "Stops phone-maker battery savers from pausing NotiCap in the background."
            },
            checked = checklist.batteryNoRestrictions,
            isCriticalMissing = false,
            onClick = { onToggleChecklist("battery") },
        )

        if (hyperOsProfile.supportsAutostartSetting) {
            ChecklistActionCard(
                icon = Icons.Outlined.RocketLaunch,
                title = hyperOsProfile.autostartTitle,
                subtitle = hyperOsProfile.autostartSubtitle,
                checked = checklist.autostartEnabled,
                isCriticalMissing = false,
                onClick = { onToggleChecklist("autostart") },
            )
        }
        if (hyperOsProfile.supportsRecentsLock) {
            ChecklistActionCard(
                icon = Icons.Outlined.Lock,
                title = "Lock app in Recents",
                subtitle = "Keeps NotiCap pinned when clearing background apps",
                checked = checklist.lockedInRecents,
                isCriticalMissing = false,
                onClick = { onToggleChecklist("lockRecents") },
            )
        } else {
            ChecklistActionCard(
                icon = Icons.Outlined.PauseCircleOutline,
                title = "Turn off Pause unused activity",
                subtitle = "Standard Android safeguard so permissions stay active",
                checked = checklist.pauseUnusedOff,
                isCriticalMissing = false,
                onClick = { onToggleChecklist("pauseUnused") },
            )
        }

        val note = hyperOsProfile.note
        if (note != null) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
fun ChecklistActionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    isCriticalMissing: Boolean = false,
    onClick: () -> Unit,
) {
    val semantic = LocalSemanticColors.current
    val showError = isCriticalMissing && !checked
    Surface(
        shape = wobbleShape(18.dp),
        color = when {
            checked -> MaterialTheme.colorScheme.surface
            showError -> MaterialTheme.colorScheme.errorContainer
            else -> MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            width = if (showError || checked) 1.5.dp else 1.dp,
            color = when {
                checked -> semantic.allowed
                showError -> MaterialTheme.colorScheme.error
                else -> MaterialTheme.colorScheme.outlineVariant
            },
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        when {
                            checked -> semantic.allowedContainer
                            showError -> MaterialTheme.colorScheme.error
                            else -> MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (showError) Icons.Outlined.ErrorOutline else icon,
                    contentDescription = null,
                    tint = when {
                        checked -> semantic.allowed
                        showError -> MaterialTheme.colorScheme.onError
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (showError) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (showError) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = when {
                    checked -> Icons.Rounded.CheckCircle
                    showError -> Icons.Outlined.ErrorOutline
                    else -> Icons.Rounded.RadioButtonUnchecked
                },
                contentDescription = when {
                    checked -> "Enabled"
                    showError -> "Action required — open settings"
                    else -> "Open settings"
                },
                tint = when {
                    checked -> semantic.allowed
                    showError -> MaterialTheme.colorScheme.error
                    else -> MaterialTheme.colorScheme.outline
                },
                modifier = Modifier.size(24.dp),
            )
        }
    }
}
