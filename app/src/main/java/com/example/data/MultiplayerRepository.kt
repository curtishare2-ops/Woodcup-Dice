package com.example.data

import android.content.Context
import com.example.R
import com.example.game.PlayerScorecard
import com.example.game.ScoreCategory
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.random.Random

class MultiplayerRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to access online multiplayer.")

    private fun sanitizeDisplayName(raw: String?): String =
        raw?.trim()?.take(40)?.ifBlank { "Player" } ?: "Player"

    private fun generateRoomCode(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return buildString(6) {
            repeat(6) { append(alphabet[Random.nextInt(alphabet.length)]) }
        }
    }

    // -------------------------------------------------------------------------
    // Real-time Observation Streams (First-Party .snapshots() Flow)
    // -------------------------------------------------------------------------

    fun observeProfile(userId: String): Flow<PlayerProfile?> =
        db.collection("users").document(userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObject(
                    PlayerProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                )
            }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(fsError ?: error, OperationType.GET, "users/$userId")
                }
                throw error
            }

    fun observeOpenLobbies(): Flow<List<MatchRoom>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("matches")
                .whereEqualTo("status", MatchStatus.WAITING.wireValue)
                .whereEqualTo("openLobby", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        MatchRoom::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, "matches")
                    }
                    throw error
                }
        )
    }

    fun observeMyMatches(userId: String): Flow<List<MatchRoom>> =
        db.collection("matches")
            .whereArrayContains("memberUids", userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    MatchRoom::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                ).filter {
                    it.statusEnum() == MatchStatus.ACTIVE || it.statusEnum() == MatchStatus.WAITING
                }.sortedByDescending { it.updatedAt?.seconds ?: 0L }
            }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(fsError ?: error, OperationType.LIST, "matches")
                }
                throw error
            }

    fun observeMatch(matchId: String): Flow<MatchRoom?> = flow {
        val uid = requireUserId()
        val path = "matches/$matchId"
        emitAll(
            db.collection("matches").document(matchId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(
                        MatchRoom::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    // -------------------------------------------------------------------------
    // Profile Sync & Match Stats
    // -------------------------------------------------------------------------

    suspend fun ensureProfile(displayName: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            docPath = ref.path
            val snap = ref.get().await()
            val cleanName = sanitizeDisplayName(displayName)
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to cleanName,
                    "gamesPlayed" to 0L,
                    "wins" to 0L,
                    "highScore" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                ref.set(payload).await()
            } else {
                val currentName = snap.getString("displayName") ?: ""
                if (currentName != cleanName) {
                    ref.update(
                        mapOf(
                            "displayName" to cleanName,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordMatchOutcome(score: Int, won: Boolean, displayName: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            docPath = ref.path
            val snap = ref.get().await()
            val cleanName = sanitizeDisplayName(displayName)
            val safeScore = score.coerceIn(0, 2500).toLong()
            if (!snap.exists()) {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to cleanName,
                        "gamesPlayed" to 1L,
                        "wins" to if (won) 1L else 0L,
                        "highScore" to safeScore,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                val prevGames = snap.getLong("gamesPlayed") ?: 0L
                val prevWins = snap.getLong("wins") ?: 0L
                val prevHigh = snap.getLong("highScore") ?: 0L
                ref.update(
                    mapOf(
                        "displayName" to cleanName,
                        "gamesPlayed" to (prevGames + 1L),
                        "wins" to (prevWins + if (won) 1L else 0L),
                        "highScore" to maxOf(prevHigh, safeScore),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // -------------------------------------------------------------------------
    // Lobby Creation, Joining & Lifecycle
    // -------------------------------------------------------------------------

    suspend fun createMatch(hostDisplayName: String): Result<MatchRoom> {
        var docPath = "matches"
        return try {
            val uid = requireUserId()
            val cleanName = sanitizeDisplayName(hostDisplayName)
            val docRef = db.collection("matches").document()
            docPath = docRef.path
            val roomCode = generateRoomCode()
            val payload = mapOf(
                "hostId" to uid,
                "hostName" to cleanName,
                "memberUids" to listOf(uid),
                "status" to MatchStatus.WAITING.wireValue,
                "roomCode" to roomCode,
                "openLobby" to true,
                "currentTurnUid" to uid,
                "roundNumber" to 1L,
                "rollsLeft" to 3L,
                "diceValues" to listOf(1L, 2L, 3L, 4L, 5L),
                "heldMask" to listOf(false, false, false, false, false),
                "rollNonce" to 0L,
                "hostScores" to emptyMap<String, Long>(),
                "guestScores" to emptyMap<String, Long>(),
                "hostFiveBonus" to 0L,
                "guestFiveBonus" to 0L,
                "hostTotal" to 0L,
                "guestTotal" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(
                MatchRoom(
                    id = docRef.id,
                    hostId = uid,
                    hostName = cleanName,
                    memberUids = listOf(uid),
                    status = MatchStatus.WAITING.wireValue,
                    roomCode = roomCode,
                    openLobby = true,
                    currentTurnUid = uid,
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun joinMatchById(matchId: String, guestDisplayName: String): Result<MatchRoom> {
        val docPath = "matches/$matchId"
        return try {
            val uid = requireUserId()
            require(matchId.isNotBlank()) { "Match ID must not be blank" }
            val ref = db.collection("matches").document(matchId)
            val snap = ref.get().await()
            val room = snap.toObject(
                MatchRoom::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            ) ?: return Result.failure(IllegalStateException("That match room no longer exists."))

            if (uid in room.memberUids) {
                return Result.success(room)
            }
            if (room.statusEnum() != MatchStatus.WAITING || !room.guestId.isNullOrBlank()) {
                return Result.failure(IllegalStateException("That match already has two players."))
            }

            val cleanName = sanitizeDisplayName(guestDisplayName)
            ref.update(
                mapOf(
                    "guestId" to uid,
                    "guestName" to cleanName,
                    "memberUids" to listOf(room.hostId, uid),
                    "status" to MatchStatus.ACTIVE.wireValue,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(
                room.copy(
                    guestId = uid,
                    guestName = cleanName,
                    memberUids = listOf(room.hostId, uid),
                    status = MatchStatus.ACTIVE.wireValue,
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun joinMatchByCode(rawCode: String, guestDisplayName: String): Result<MatchRoom> {
        val code = rawCode.trim().uppercase()
        if (!code.matches(Regex("^[A-Z0-9]{6}$"))) {
            return Result.failure(IllegalArgumentException("Enter a 6-character room code."))
        }
        return try {
            requireUserId()
            val querySnap = db.collection("matches")
                .whereEqualTo("roomCode", code)
                .whereEqualTo("status", MatchStatus.WAITING.wireValue)
                .whereEqualTo("openLobby", true)
                .limit(1)
                .get()
                .await()
            val doc = querySnap.documents.firstOrNull()
                ?: return Result.failure(IllegalStateException("No open room found for code $code."))
            joinMatchById(doc.id, guestDisplayName)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "matches")
            Result.failure(e)
        }
    }

    // -------------------------------------------------------------------------
    // Live Gameplay Mutations (Matches firestore.rules Actions 2, 3 & 4)
    // -------------------------------------------------------------------------

    suspend fun updateTurnDice(
        matchId: String,
        diceValues: List<Int>,
        heldMask: List<Boolean>,
        rollsLeft: Int,
        rollNonce: Long,
    ): Result<Unit> {
        val path = "matches/$matchId"
        return try {
            requireUserId()
            db.collection("matches").document(matchId).update(
                mapOf(
                    "diceValues" to diceValues.map { it.coerceIn(1, 6).toLong() },
                    "heldMask" to heldMask.take(5),
                    "rollsLeft" to rollsLeft.coerceIn(0, 3).toLong(),
                    "rollNonce" to rollNonce.coerceIn(0L, 100000L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitScore(
        matchId: String,
        isHostScoring: Boolean,
        hostCard: PlayerScorecard,
        guestCard: PlayerScorecard,
        nextTurnUid: String,
        nextRound: Int,
        category: ScoreCategory,
        points: Int,
        isFinished: Boolean,
        winnerUid: String?,
    ): Result<Unit> {
        val path = "matches/$matchId"
        return try {
            val uid = requireUserId()
            val payload = mutableMapOf<String, Any?>(
                "hostScores" to hostCard.scores.mapKeys { it.key.name }.mapValues { it.value.toLong() },
                "guestScores" to guestCard.scores.mapKeys { it.key.name }.mapValues { it.value.toLong() },
                "hostFiveBonus" to hostCard.fiveBonusCount.coerceIn(0, 12).toLong(),
                "guestFiveBonus" to guestCard.fiveBonusCount.coerceIn(0, 12).toLong(),
                "hostTotal" to hostCard.grandTotal.coerceIn(0, 2500).toLong(),
                "guestTotal" to guestCard.grandTotal.coerceIn(0, 2500).toLong(),
                "currentTurnUid" to nextTurnUid,
                "roundNumber" to nextRound.coerceIn(1, 13).toLong(),
                "rollsLeft" to 3L,
                "diceValues" to listOf(1L, 2L, 3L, 4L, 5L),
                "heldMask" to listOf(false, false, false, false, false),
                "lastScoredCategory" to category.name,
                "lastScoredPoints" to points.coerceIn(0, 200).toLong(),
                "lastScoredByUid" to uid,
                "status" to if (isFinished) MatchStatus.FINISHED.wireValue else MatchStatus.ACTIVE.wireValue,
                "winnerId" to winnerUid,
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }

            @Suppress("UNCHECKED_CAST")
            db.collection("matches").document(matchId).update(payload as Map<String, Any>).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun abandonOrDeleteMatch(room: MatchRoom): Result<Unit> {
        val path = "matches/${room.id}"
        return try {
            val uid = requireUserId()
            val ref = db.collection("matches").document(room.id)
            if (room.statusEnum() == MatchStatus.WAITING && room.hostId == uid) {
                ref.delete().await()
            } else if (room.statusEnum() == MatchStatus.ACTIVE || room.statusEnum() == MatchStatus.WAITING) {
                val otherUid = room.memberUids.firstOrNull { it != uid }
                val payload = mutableMapOf<String, Any?>(
                    "status" to MatchStatus.ABANDONED.wireValue,
                    "winnerId" to otherUid,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                @Suppress("UNCHECKED_CAST")
                ref.update(payload as Map<String, Any>).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
