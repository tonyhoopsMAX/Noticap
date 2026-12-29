package com.example.ai

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import com.example.data.widget.CustomWidgetSpec
import com.example.data.widget.WidgetColorTheme
import com.example.data.widget.WidgetMetricFocus
import com.example.data.widget.WidgetShape
import org.json.JSONObject

private const val TAG = "LoxyAIDiagnosticEngine"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

enum class LadyFixActionId(val label: String, val isSafeAutoFix: Boolean) {
    ENABLE_MASTER("Turn filtering back ON", true),
    STOP_FOCUS("Clear active Focus timer", true),
    REBIND_LISTENER("Restart notification listener", true),
    RUN_LIVE_PROBE("Run live listener probe", true),
    RESYNC_APPS("Resync installed apps", true),
    OPEN_NOTIF_ACCESS("Open Notification Access settings", false),
    OPEN_BATTERY_SETTINGS("Open Battery Optimization settings", false),
    REQUEST_POST_NOTIF("Grant Post Notifications permission", false),
    OPEN_SHIZUKU_PAIRING("Open Shizuku pairing", false),
    OPEN_PLANS("Review plan / daily cap", false),
}

data class LadyRecommendedAction(
    val actionId: LadyFixActionId,
    val title: String,
    val reason: String,
    val applied: Boolean = false,
)

data class LadyDiagnosticPlan(
    val statusLevel: String, // "healthy" | "warning" | "critical"
    val headline: String,
    val summary: String,
    val actions: List<LadyRecommendedAction>,
)

data class LadyChatMessage(
    val id: Long,
    val isFromUser: Boolean,
    val text: String,
    val actions: List<LadyRecommendedAction> = emptyList(),
    val isError: Boolean = false,
)

data class LadyDiagnosticsSnapshot(
    val masterEnabled: Boolean,
    val listenerPermissionGranted: Boolean,
    val serviceRunning: Boolean,
    val postNotifPermissionGranted: Boolean,
    val batteryUnrestricted: Boolean,
    val focusSecondsRemaining: Int,
    val oemProfileLabel: String,
    val androidVersion: String,
    val sdkInt: Int,
    val planLabel: String,
    val dailyLimitExhausted: Boolean,
    val cappedAppsCount: Int,
    val totalHeldToday: Int,
    val totalAllowedToday: Int,
    val lastProbeLatencyMs: Long?,
    val shizukuInstalled: Boolean,
    val wirelessDebugEnabled: Boolean?,
    val rootBinaryDetected: Boolean,
    val appVersion: String,
) {
    fun toPromptContext(): String = buildString {
        appendLine("Current NotiCap Next live diagnostics (no notification contents included):")
        appendLine("- App version: $appVersion ($androidVersion, API $sdkInt)")
        appendLine("- OEM profile: $oemProfileLabel")
        appendLine("- Plan: $planLabel (free 5h daily limit exhausted: $dailyLimitExhausted)")
        appendLine("- Master filtering enabled: $masterEnabled")
        appendLine("- Notification Listener permission granted: $listenerPermissionGranted")
        appendLine("- Notification Listener service bound/running: $serviceRunning")
        appendLine("- Post Notifications permission granted: $postNotifPermissionGranted")
        appendLine("- Battery optimization unrestricted: $batteryUnrestricted")
        appendLine("- Focus timer seconds remaining: $focusSecondsRemaining")
        appendLine("- Capped apps: $cappedAppsCount | Held today: $totalHeldToday | Allowed today: $totalAllowedToday")
        appendLine("- Last listener probe latency ms: ${lastProbeLatencyMs ?: "not tested yet"}")
        appendLine("- Shizuku installed: $shizukuInstalled | Wireless debugging enabled: ${wirelessDebugEnabled ?: "unknown"} | Root su binary detected: $rootBinaryDetected")
    }
}

class LadyDiagnosticEngine {

    private val systemPrompt = content {
        text(
            """
            You are Loxy AI, the friendly, sharp, concise built-in AI troubleshooting and auto-fix assistant inside NotiCap Next (an Android notification capping app).
            Rules:
            - Keep answers clear, practical, and easy to scan (2-5 short sentences or crisp bullets).
            - Use ONLY the live diagnostic facts provided — never claim notification message text was read or uploaded.
            - Prioritize real fixes: if Notification Access is off, direct the user to enable it; if master filtering is paused or the listener is idle/unbound, suggest restarting/re-enabling it; if battery is restricted on Xiaomi/Samsung/OnePlus/Vivo, explain keep-alive settings clearly.
            - Mention Shizuku (wireless debugging or root) only as an optional power-user bridge when relevant.
            - Never invent fake system bugs or pretend a fix ran if Android requires manual user toggle.
            """.trimIndent(),
        )
    }

    private val diagnosticSchema = Schema.obj(
        properties = mapOf(
            "statusLevel" to Schema.enumeration(
                values = listOf("healthy", "warning", "critical"),
                description = "Overall health severity based on diagnostics",
            ),
            "headline" to Schema.string(description = "Short 3-8 word status headline"),
            "summary" to Schema.string(description = "Clear 2-3 sentence diagnosis explaining what works and what needs fixing"),
            "actions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "actionId" to Schema.enumeration(
                            values = LadyFixActionId.entries.map { it.name },
                            description = "Executable NotiCap Next action identifier",
                        ),
                        "title" to Schema.string(description = "Short action button title"),
                        "reason" to Schema.string(description = "One concise sentence explaining why this fix helps"),
                    ),
                ),
                description = "Ordered list of 0 to 5 most relevant fixes or checks",
            ),
        ),
    )

    private fun createChatModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = systemPrompt,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
        )

    private fun createDiagnosticModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = systemPrompt,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = diagnosticSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
        )

    private val widgetSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Short punchy widget title, 1-3 words (max 28 chars)"),
            "subtitle" to Schema.string(description = "Short helpful subtitle, 2-4 words (max 36 chars)"),
            "shape" to Schema.enumeration(
                values = WidgetShape.entries.map { it.name },
                description = "Widget silhouette shape matching the user's request",
            ),
            "metricFocus" to Schema.enumeration(
                values = WidgetMetricFocus.entries.map { it.name },
                description = "Primary live metric displayed on the widget",
            ),
            "colorTheme" to Schema.enumeration(
                values = WidgetColorTheme.entries.map { it.name },
                description = "Bright Pixel color palette matching the mood requested",
            ),
            "showStatusBadge" to Schema.boolean(description = "Whether to display the live status badge chip"),
        ),
    )

    private fun createWidgetModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = content {
                text(
                    "You are Loxy AI designing custom bright Material 3 Expressive Android home screen widgets for NotiCap Next. " +
                        "Pick a crisp title, subtitle, shape, metric focus, color theme, and status badge toggle that best match the user's request.",
                )
            },
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = widgetSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
        )

    private val primaryChatModel by lazy {
        createChatModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }
    private val fallbackChatModel by lazy {
        createChatModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }
    private val primaryDiagModel by lazy {
        createDiagnosticModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }
    private val fallbackDiagModel by lazy {
        createDiagnosticModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }
    private val primaryWidgetModel by lazy {
        createWidgetModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }
    private val fallbackWidgetModel by lazy {
        createWidgetModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun runStructuredDiagnosis(snapshot: LadyDiagnosticsSnapshot): LadyDiagnosticPlan {
        val prompt = """
            Analyze these live NotiCap Next diagnostics and return the structured JSON auto-fix plan.
            Only include actions that are genuinely needed right now (or RUN_LIVE_PROBE if everything looks healthy).

            ${snapshot.toPromptContext()}
        """.trimIndent()

        val rawJson = runWithFallback(primaryDiagModel, fallbackDiagModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (rawJson.isBlank()) {
            error("Loxy AI returned an empty diagnosis.")
        }

        val json = JSONObject(rawJson)
        val statusLevel = json.optString("statusLevel", "warning")
        val headline = json.optString("headline", "Diagnostic complete")
        val summary = json.optString("summary", "Reviewed your live NotiCap Next status.")
        val actionsArray = json.optJSONArray("actions")
        val actions = buildList {
            if (actionsArray != null) {
                for (i in 0 until actionsArray.length()) {
                    val item = actionsArray.optJSONObject(i) ?: continue
                    val idStr = item.optString("actionId")
                    val id = LadyFixActionId.entries.firstOrNull { it.name == idStr } ?: continue
                    add(
                        LadyRecommendedAction(
                            actionId = id,
                            title = item.optString("title").ifBlank { id.label },
                            reason = item.optString("reason"),
                        ),
                    )
                }
            }
        }
        return LadyDiagnosticPlan(
            statusLevel = statusLevel,
            headline = headline,
            summary = summary,
            actions = actions,
        )
    }

    suspend fun streamChatReply(
        history: List<LadyChatMessage>,
        userQuestion: String,
        snapshot: LadyDiagnosticsSnapshot,
        onPartialText: (String) -> Unit,
    ): String {
        val modelHistory = mutableListOf<Content>()
        history.filter { !it.isError && it.text.isNotBlank() }.takeLast(8).forEach { msg ->
            modelHistory.add(
                content(if (msg.isFromUser) "user" else "model") {
                    text(msg.text)
                },
            )
        }

        val contextualMessage = """
            ${snapshot.toPromptContext()}

            User question: $userQuestion
        """.trimIndent()

        return runWithFallback(primaryChatModel, fallbackChatModel) { model ->
            val chat = model.startChat(history = modelHistory)
            val accumulated = StringBuilder()
            chat.sendMessageStream(contextualMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onPartialText(accumulated.toString())
                }
            }
            accumulated.toString().ifBlank { error("Loxy AI returned an empty reply.") }
        }
    }

    /**
     * Builds a diagnostic plan entirely on-device: no network call, no Firebase, no
     * App Check.
     *
     * This is the fallback used whenever Loxy AI cannot reach Firebase AI Logic - App
     * Check rejection, Firebase not yet initialised, a timeout, or an HTTP 429/5xx
     * response. Because it is pure and local it always produces a usable answer, so the
     * user is never left with an error instead of a diagnosis.
     */
    fun buildLocalPlan(snapshot: LadyDiagnosticsSnapshot): LadyDiagnosticPlan {
        val actions = buildList {
            if (!snapshot.masterEnabled) {
                add(
                    LadyRecommendedAction(
                        actionId = LadyFixActionId.ENABLE_MASTER,
                        title = "Turn filtering back ON",
                        reason = "Master filtering is paused, so no notifications are being capped.",
                    ),
                )
            }
            if (snapshot.focusSecondsRemaining > 0) {
                add(
                    LadyRecommendedAction(
                        actionId = LadyFixActionId.STOP_FOCUS,
                        title = "Clear active Focus timer",
                        reason = "A Focus timer is still running (${snapshot.focusSecondsRemaining}s left).",
                    ),
                )
            }
            if (!snapshot.listenerPermissionGranted) {
                add(
                    LadyRecommendedAction(
                        actionId = LadyFixActionId.OPEN_NOTIF_ACCESS,
                        title = "Grant Notification Access",
                        reason = "Without it NotiCap cannot see or cap incoming notifications.",
                    ),
                )
            } else if (!snapshot.serviceRunning) {
                add(
                    LadyRecommendedAction(
                        actionId = LadyFixActionId.REBIND_LISTENER,
                        title = "Restart notification listener",
                        reason = "Notification Access is granted but the listener is not bound.",
                    ),
                )
            }
            if (!snapshot.postNotifPermissionGranted) {
                add(
                    LadyRecommendedAction(
                        actionId = LadyFixActionId.REQUEST_POST_NOTIF,
                        title = "Grant Post Notifications permission",
                        reason = "Held digests cannot be shown without it.",
                    ),
                )
            }
            if (!snapshot.batteryUnrestricted) {
                add(
                    LadyRecommendedAction(
                        actionId = LadyFixActionId.OPEN_BATTERY_SETTINGS,
                        title = "Remove battery restrictions",
                        reason = "Your OEM may kill the listener in the background.",
                    ),
                )
            }
            if (snapshot.dailyLimitExhausted) {
                add(
                    LadyRecommendedAction(
                        actionId = LadyFixActionId.OPEN_PLANS,
                        title = "Review plan / daily cap",
                        reason = "The free daily capping limit is exhausted.",
                    ),
                )
            }
        }

        val statusLevel = when {
            !snapshot.listenerPermissionGranted || !snapshot.serviceRunning -> "critical"
            actions.isNotEmpty() -> "warning"
            else -> "healthy"
        }

        val headline = when (statusLevel) {
            "critical" -> "On-device check: NotiCap needs attention"
            "warning" -> "On-device check: a few things to fix"
            else -> "On-device check: everything looks healthy"
        }

        val summary = buildString {
            append("Loxy AI is offline (Firebase unreachable), so this ran entirely on your device. ")
            append(if (actions.isEmpty()) "No problems found. " else "${actions.size} item(s) need attention. ")
            append("Today: ${snapshot.totalAllowedToday} allowed, ${snapshot.totalHeldToday} held, ")
            append("${snapshot.cappedAppsCount} app(s) capped. ")
            append("Android ${snapshot.sdkInt} on ${snapshot.oemProfileLabel}.")
        }

        return LadyDiagnosticPlan(
            statusLevel = statusLevel,
            headline = headline,
            summary = summary,
            actions = actions,
        )
    }

    suspend fun generateCustomWidgetSpec(
        userPrompt: String,
        snapshot: LadyDiagnosticsSnapshot,
    ): CustomWidgetSpec {
        val prompt = """
            Design a bright Pixel-style NotiCap Next home screen widget for this user request:
            "$userPrompt"

            Live context (for relevant metric/title choice only; do not include sensitive data):
            - Capped apps: ${snapshot.cappedAppsCount}
            - Held today: ${snapshot.totalHeldToday}
            - Allowed today: ${snapshot.totalAllowedToday}
            - Focus seconds remaining: ${snapshot.focusSecondsRemaining}
            - Master filtering enabled: ${snapshot.masterEnabled}

            Return only the structured JSON matching the schema.
        """.trimIndent()

        val rawJson = runWithFallback(primaryWidgetModel, fallbackWidgetModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (rawJson.isBlank()) {
            error("Loxy AI returned an empty widget design.")
        }

        return CustomWidgetSpec.fromJson(rawJson)
    }
}
