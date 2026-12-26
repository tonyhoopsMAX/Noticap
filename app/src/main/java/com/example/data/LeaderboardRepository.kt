package com.example.data

import android.content.Context
import android.util.Log
import androidx.annotation.Keep
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class CompetitionPeriod(val wireValue: String, val label: String) {
    DAY("DAY", "Today"),
    WEEK("WEEK", "This Week"),
}

@Keep
@IgnoreExtraProperties
data class LeaderboardEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val countryCode: String = "GLOBAL",
    val periodType: String = "DAY",
    val periodKey: String = "",
    val heldCount: Long = 0L,
    val allowedCount: Long = 0L,
    val focusMinutes: Long = 0L,
    val streakDays: Long = 0L,
    val publicEntry: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

sealed interface LeaderboardUiState {
    data object Loading : LeaderboardUiState
    data class Success(val entries: List<LeaderboardEntry>) : LeaderboardUiState
    data class Error(val message: String) : LeaderboardUiState
}

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

fun handleFirestoreError(exception: Throwable, operationType: OperationType, path: String?): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val currentUser = runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull()
    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", provider.email)
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("email", currentUser?.email)
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

class LeaderboardRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id),
        ),
    )

    private val auth get() = Firebase.auth

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("Please sign in with Google to use the live leaderboard.")
        }
        return uid
    }

    fun observeTopEntries(period: CompetitionPeriod, periodKey: String): Flow<List<LeaderboardEntry>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = COLLECTION
        emitAll(
            db.collection(COLLECTION)
                .whereEqualTo("publicEntry", true)
                .whereEqualTo("periodKey", periodKey)
                .limit(100)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        LeaderboardEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                        .filter { it.periodType == period.wireValue }
                        .sortedWith(
                            compareByDescending<LeaderboardEntry> { it.focusMinutes }
                                .thenByDescending { it.streakDays }
                                .thenByDescending { it.heldCount }
                                .thenBy { it.displayName.lowercase(Locale.ROOT) },
                        )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                },
        )
    }

    suspend fun syncScore(
        rawDisplayName: String,
        rawCountryCode: String,
        period: CompetitionPeriod,
        heldCount: Int,
        allowedCount: Int,
        focusMinutes: Int,
        streakDays: Int,
        publicEntry: Boolean,
    ): Result<String> {
        val periodKey = currentPeriodKey(period)
        var docPath = COLLECTION
        return try {
            val uid = requireUserId()
            val entryId = "${periodKey}_$uid"
            docPath = "$COLLECTION/$entryId"
            val displayName = rawDisplayName.trim().ifBlank { "Calm User" }.let {
                if (it.length < 2) "${it}1" else it.take(30)
            }
            val countryCode = rawCountryCode.trim().uppercase(Locale.US).ifBlank { "GLOBAL" }.take(10)
                .let { if (it.length < 2) "GLOBAL" else it }
            val safeHeld = heldCount.coerceIn(0, 100_000).toLong()
            val safeAllowed = allowedCount.coerceIn(0, 100_000).toLong()
            val safeFocusMin = focusMinutes.coerceIn(0, 100_000).toLong()
            val safeStreak = streakDays.coerceIn(0, 3_650).toLong()

            val docRef = db.collection(COLLECTION).document(entryId)
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "displayName" to displayName,
                        "countryCode" to countryCode,
                        "heldCount" to safeHeld,
                        "allowedCount" to safeAllowed,
                        "focusMinutes" to safeFocusMin,
                        "streakDays" to safeStreak,
                        "publicEntry" to publicEntry,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to displayName,
                        "countryCode" to countryCode,
                        "periodType" to period.wireValue,
                        "periodKey" to periodKey,
                        "heldCount" to safeHeld,
                        "allowedCount" to safeAllowed,
                        "focusMinutes" to safeFocusMin,
                        "streakDays" to safeStreak,
                        "publicEntry" to publicEntry,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            }
            Result.success(entryId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteMyEntry(period: CompetitionPeriod): Result<Unit> {
        val periodKey = currentPeriodKey(period)
        var docPath = COLLECTION
        return try {
            val uid = requireUserId()
            val entryId = "${periodKey}_$uid"
            docPath = "$COLLECTION/$entryId"
            db.collection(COLLECTION).document(entryId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    companion object {
        const val COLLECTION = "leaderboard_entries"

        fun currentPeriodKey(period: CompetitionPeriod, nowMs: Long = System.currentTimeMillis()): String {
            return when (period) {
                CompetitionPeriod.DAY ->
                    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(nowMs))
                CompetitionPeriod.WEEK -> {
                    val cal = Calendar.getInstance(Locale.US).apply {
                        firstDayOfWeek = Calendar.MONDAY
                        minimalDaysInFirstWeek = 4
                        timeInMillis = nowMs
                    }
                    val year = cal.get(Calendar.YEAR)
                    val week = cal.get(Calendar.WEEK_OF_YEAR).coerceIn(1, 53)
                    "%04d-W%02d".format(Locale.US, year, week)
                }
            }
        }
    }
}
