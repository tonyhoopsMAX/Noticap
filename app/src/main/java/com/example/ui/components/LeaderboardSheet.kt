package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.data.CompetitionPeriod
import com.example.data.LeaderboardEntry
import com.example.data.LeaderboardRepository
import com.example.data.LeaderboardUiState
import com.example.ui.theme.LocalSemanticColors
import com.example.util.launchInteractiveGoogleSignIn
import com.example.util.signOutGoogle
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LeaderboardSheet(
    nickname: String,
    countryCode: String,
    isPublic: Boolean,
    heldToday: Int,
    allowedToday: Int,
    heldWeek: Int,
    allowedWeek: Int,
    focusMinutesToday: Int = 0,
    focusMinutesWeek: Int = 0,
    focusStreakDays: Int = 0,
    streakFreezeAvailable: Boolean = true,
    onlineEnabled: Boolean,
    onNicknameChange: (String) -> Unit,
    onPublicChange: (Boolean) -> Unit,
    onScoreSynced: (rankHint: String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val semantic = LocalSemanticColors.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var isSigningIn by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }
    var selectedPeriod by remember { mutableStateOf(CompetitionPeriod.DAY) }
    var isSyncing by remember { mutableStateOf(false) }
    var syncStatus by remember { mutableStateOf<String?>(null) }
    var boardState by remember { mutableStateOf<LeaderboardUiState>(LeaderboardUiState.Loading) }

    val repository = remember(currentUser?.uid) {
        if (currentUser != null) LeaderboardRepository(context) else null
    }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val periodKey = remember(selectedPeriod) {
        LeaderboardRepository.currentPeriodKey(selectedPeriod)
    }

    // Observe live leaderboard ONLY when signed in with non-blank UID and online features enabled
    LaunchedEffect(repository, currentUser?.uid, selectedPeriod, periodKey, onlineEnabled) {
        val repo = repository
        if (repo == null || currentUser?.uid.isNullOrBlank()) {
            boardState = LeaderboardUiState.Success(emptyList())
            return@LaunchedEffect
        }
        if (!onlineEnabled) {
            boardState = LeaderboardUiState.Error("Enable online features in Settings to view the live leaderboard.")
            return@LaunchedEffect
        }
        boardState = LeaderboardUiState.Loading
        repo.observeTopEntries(selectedPeriod, periodKey)
            .map<List<LeaderboardEntry>, LeaderboardUiState> { LeaderboardUiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                emit(LeaderboardUiState.Error(fsError?.message ?: error.message ?: "Unable to load leaderboard"))
            }
            .collect { state ->
                boardState = state
            }
    }

    val myHeld = if (selectedPeriod == CompetitionPeriod.DAY) heldToday else heldWeek
    val myAllowed = if (selectedPeriod == CompetitionPeriod.DAY) allowedToday else allowedWeek
    val myFocusMinutes = if (selectedPeriod == CompetitionPeriod.DAY) focusMinutesToday else focusMinutesWeek
    val effectiveNickname = nickname.ifBlank {
        currentUser?.displayName?.substringBefore(' ')?.take(20) ?: "CalmUser"
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 22.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(wobbleShape(14.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.EmojiEvents,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Focus Sanctuary Leaderboard",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Focus minutes completed & daily streak — calm, never noisy",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Surface(
                shape = wobbleShape(16.dp),
                color = semantic.allowedContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PrivacyTip,
                        contentDescription = null,
                        tint = semantic.onAllowedContainer,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "Gentler zero-PII board: ranked by completed Focus minutes & daily streak. Missing one day uses your weekly streak freeze automatically.",
                        style = MaterialTheme.typography.bodySmall,
                        color = semantic.onAllowedContainer,
                    )
                }
            }

            if (currentUser == null) {
                Surface(
                    shape = wobbleShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccountCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(44.dp),
                        )
                        Text(
                            text = "Sign in to join the live board",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Your local notification capping works on-device by default. Sign in with Google only if you want to compete on the live daily & weekly leaderboard.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (authError != null) {
                            Text(
                                text = authError.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                        Button(
                            onClick = {
                                isSigningIn = true
                                authError = null
                                launchInteractiveGoogleSignIn(
                                    context = context,
                                    credentialManager = credentialManager,
                                    scope = scope,
                                    onSuccess = {
                                        isSigningIn = false
                                        currentUser = Firebase.auth.currentUser
                                    },
                                    onError = { msg ->
                                        isSigningIn = false
                                        authError = msg
                                    },
                                    onCancelled = {
                                        isSigningIn = false
                                    },
                                )
                            },
                            enabled = !isSigningIn,
                            shape = wobbleShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .testTag("leaderboard_google_signin_button"),
                        ) {
                            if (isSigningIn) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp,
                                )
                            } else {
                                Text("Sign in with Google")
                            }
                        }
                    }
                }
            } else {
                // Period switcher
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CompetitionPeriod.entries.forEach { period ->
                        FilterChip(
                            selected = selectedPeriod == period,
                            onClick = { selectedPeriod = period },
                            label = { Text(period.label) },
                            modifier = Modifier.testTag("leaderboard_period_${period.wireValue.lowercase()}"),
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = periodKey,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.CenterVertically),
                    )
                }

                // Your score submission card
                Surface(
                    shape = wobbleShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Your ${selectedPeriod.label.lowercase()} focus",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = "$myFocusMinutes min focus · ${focusStreakDays}d streak",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = if (streakFreezeAvailable) {
                                        "1 weekly streak freeze ready"
                                    } else {
                                        "Weekly freeze used · refills Monday"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer,
                            ) {
                                Text(
                                    text = countryCode.uppercase().ifBlank { "GLOBAL" },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }

                        OutlinedTextField(
                            value = nickname,
                            onValueChange = { onNicknameChange(it.take(30)) },
                            label = { Text("Leaderboard nickname") },
                            placeholder = { Text(effectiveNickname) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("leaderboard_nickname_input"),
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "Show my score publicly",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Switch(
                                checked = isPublic,
                                onCheckedChange = onPublicChange,
                                modifier = Modifier.testTag("leaderboard_public_switch"),
                            )
                        }

                        Button(
                            onClick = {
                                val repo = repository ?: return@Button
                                if (!onlineEnabled) {
                                    syncStatus = "Enable online features in Settings first."
                                    return@Button
                                }
                                isSyncing = true
                                syncStatus = null
                                scope.launch {
                                    val result = repo.syncScore(
                                        rawDisplayName = effectiveNickname,
                                        rawCountryCode = countryCode,
                                        period = selectedPeriod,
                                        heldCount = myHeld,
                                        allowedCount = myAllowed,
                                        focusMinutes = myFocusMinutes,
                                        streakDays = focusStreakDays,
                                        publicEntry = isPublic,
                                    )
                                    isSyncing = false
                                    result.onSuccess {
                                        syncStatus = "Score synced ($myFocusMinutes min focus · ${focusStreakDays}d streak)!"
                                        onScoreSynced("$myFocusMinutes min focus synced to ${selectedPeriod.label} board")
                                    }.onFailure { err ->
                                        syncStatus = err.localizedMessage ?: "Couldn't sync score"
                                    }
                                }
                            },
                            enabled = !isSyncing,
                            shape = wobbleShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("leaderboard_sync_button"),
                        ) {
                            Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (isSyncing) "Syncing…" else "Sync my ${selectedPeriod.label} score")
                        }

                        if (syncStatus != null) {
                            Text(
                                text = syncStatus.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = if (syncStatus!!.startsWith("Score synced")) semantic.allowed
                                else MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }

                // Live rankings
                Text(
                    text = "Live standings (${selectedPeriod.label})",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                when (val s = boardState) {
                    is LeaderboardUiState.Loading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(28.dp))
                        }
                    }
                    is LeaderboardUiState.Error -> {
                        Surface(
                            shape = wobbleShape(16.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = s.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(14.dp),
                            )
                        }
                    }
                    is LeaderboardUiState.Success -> {
                        if (s.entries.isEmpty()) {
                            Surface(
                                shape = wobbleShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = "No scores posted for $periodKey yet. Tap Sync above to claim #1!",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(16.dp),
                                )
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                s.entries.forEachIndexed { idx, entry ->
                                    val isMe = entry.userId == currentUser?.uid
                                    val rankLabel = when (idx) {
                                        0 -> "1"
                                        1 -> "2"
                                        2 -> "3"
                                        else -> "${idx + 1}"
                                    }
                                    Surface(
                                        shape = wobbleShape(16.dp),
                                        color = if (isMe) MaterialTheme.colorScheme.primaryContainer
                                        else MaterialTheme.colorScheme.surfaceContainerLow,
                                        border = BorderStroke(
                                            1.dp,
                                            if (isMe) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.outlineVariant,
                                        ),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(32.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        when (idx) {
                                                            0 -> semantic.exceptionContainer
                                                            1 -> MaterialTheme.colorScheme.secondaryContainer
                                                            2 -> semantic.heldContainer
                                                            else -> MaterialTheme.colorScheme.surfaceContainerHighest
                                                        },
                                                    ),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Text(
                                                    text = rankLabel,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                )
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = if (isMe) "${entry.displayName} (You)" else entry.displayName,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Text(
                                                    text = "${entry.countryCode} · ${entry.streakDays}d streak",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                            Text(
                                                text = "${entry.focusMinutes}m focus",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Account controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = {
                            val repo = repository ?: return@TextButton
                            scope.launch {
                                repo.deleteMyEntry(selectedPeriod).onSuccess {
                                    syncStatus = "Removed your ${selectedPeriod.label} entry."
                                }
                            }
                        },
                        modifier = Modifier.testTag("leaderboard_delete_entry_button"),
                    ) {
                        Icon(
                            Icons.Outlined.DeleteOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Remove entry", color = MaterialTheme.colorScheme.error)
                    }
                    OutlinedButton(
                        onClick = {
                            signOutGoogle(credentialManager, scope) {
                                currentUser = null
                                boardState = LeaderboardUiState.Success(emptyList())
                            }
                        },
                        shape = wobbleShape(14.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("leaderboard_signout_button"),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Outlined.Logout,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Sign out")
                    }
                }
            }
        }
    }
}
