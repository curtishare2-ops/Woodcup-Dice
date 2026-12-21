package com.example.data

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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.random.Random

/**
 * Clean service contract for Woodcup Dice friends, online presence, and private room invites.
 * Backed by [FirestoreSocialRepository] when signed in with Google, or [LocalPreviewSocialRepository]
 * when previewing offline as a guest.
 */
interface SocialRepository {
    val isPreviewMode: Boolean
    val localFriendCode: String

    suspend fun publishPresence(
        displayName: String,
        email: String?,
        presence: FriendPresence,
        activeMatchId: String? = null,
    ): Result<Unit>

    fun observeFriends(userId: String): Flow<List<FriendEntry>>
    fun observeIncomingInvites(userId: String): Flow<List<GameInvite>>

    suspend fun sendFriendRequest(
        query: String,
        myDisplayName: String,
        myEmail: String?,
    ): FriendLookupFeedback

    suspend fun acceptFriendRequest(friendshipId: String): Result<Unit>
    suspend fun removeOrDeclineFriendship(friendshipId: String): Result<Unit>

    suspend fun sendGameInvite(
        friend: FriendEntry,
        matchId: String,
        roomCode: String,
        myDisplayName: String,
    ): Result<GameInvite>

    suspend fun respondToInvite(inviteId: String, accept: Boolean): Result<Unit>
}

/**
 * Real Firebase Firestore implementation used whenever the player is signed in with Google.
 */
class FirestoreSocialRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) : SocialRepository {

    override val isPreviewMode: Boolean = false

    override val localFriendCode: String
        get() = deriveFriendCode(auth.currentUser?.uid ?: "guest")

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to use Friends & Invites.")

    private fun cleanName(raw: String?): String =
        raw?.trim()?.take(40)?.ifBlank { "Player" } ?: "Player"

    override suspend fun publishPresence(
        displayName: String,
        email: String?,
        presence: FriendPresence,
        activeMatchId: String?,
    ): Result<Unit> {
        var docPath = "friendProfiles/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val ref = db.collection("friendProfiles").document(uid)
            docPath = ref.path
            val safeName = cleanName(displayName)
            val safeEmail = email?.trim()?.lowercase()?.take(120)?.takeIf { it.isNotBlank() }
            val code = deriveFriendCode(uid)

            val snap = ref.get().await()
            if (!snap.exists()) {
                val payload = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "displayName" to safeName,
                    "displayNameLower" to safeName.lowercase(),
                    "emailLower" to safeEmail,
                    "friendCode" to code,
                    "presence" to presence.wireValue,
                    "activeMatchId" to activeMatchId,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                @Suppress("UNCHECKED_CAST")
                ref.set(payload as Map<String, Any>).await()
            } else {
                val payload = mutableMapOf<String, Any?>(
                    "displayName" to safeName,
                    "displayNameLower" to safeName.lowercase(),
                    "emailLower" to safeEmail,
                    "presence" to presence.wireValue,
                    "activeMatchId" to activeMatchId,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                @Suppress("UNCHECKED_CAST")
                ref.update(payload as Map<String, Any>).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    override fun observeFriends(userId: String): Flow<List<FriendEntry>> {
        val friendshipsFlow = db.collection("friendships")
            .whereArrayContains("memberUids", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(
                    Friendship::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                )
            }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(fsError ?: error, OperationType.LIST, "friendships")
                }
                throw error
            }

        val directoryFlow = db.collection("friendProfiles")
            .snapshots()
            .map { snap ->
                snap.toObjects(
                    FriendProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                ).associateBy { it.userId }
            }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                emit(emptyMap())
            }

        return combine(friendshipsFlow, directoryFlow) { friendships, directory ->
            friendships.mapNotNull { fs ->
                val isRequester = fs.requesterUid == userId
                val friendUid = if (isRequester) fs.recipientUid else fs.requesterUid
                if (friendUid.isBlank()) return@mapNotNull null
                val liveProfile = directory[friendUid]
                FriendEntry(
                    friendshipId = fs.id,
                    friendUid = friendUid,
                    displayName = liveProfile?.displayName
                        ?: (if (isRequester) fs.recipientName else fs.requesterName),
                    friendCode = liveProfile?.friendCode
                        ?: (if (isRequester) fs.recipientCode else fs.requesterCode),
                    status = fs.statusEnum(),
                    isIncomingRequest = !isRequester && fs.statusEnum() == FriendshipStatus.PENDING,
                    presence = liveProfile?.presenceEnum() ?: FriendPresence.OFFLINE,
                )
            }.sortedWith(
                compareBy<FriendEntry>(
                    { !it.isIncomingRequest },
                    { it.status != FriendshipStatus.ACCEPTED },
                    { it.presence != FriendPresence.ONLINE },
                    { it.displayName.lowercase() },
                )
            )
        }
    }

    override fun observeIncomingInvites(userId: String): Flow<List<GameInvite>> =
        db.collection("gameInvites")
            .whereArrayContains("memberUids", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(
                    GameInvite::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                ).filter {
                    it.toUid == userId && it.statusEnum() == GameInviteStatus.PENDING
                }.sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(fsError ?: error, OperationType.LIST, "gameInvites")
                }
                throw error
            }

    override suspend fun sendFriendRequest(
        query: String,
        myDisplayName: String,
        myEmail: String?,
    ): FriendLookupFeedback {
        val trimmed = query.trim()
        if (trimmed.isBlank()) {
            return FriendLookupFeedback.Error("Enter a Friend Code, email, or username.")
        }
        return try {
            val uid = requireUserId()
            // Ensure caller's discoverable profile exists
            publishPresence(myDisplayName, myEmail, FriendPresence.ONLINE)

            val codeCandidate = normalizeFriendCodeOrNull(trimmed)
            val snap = when {
                codeCandidate != null -> db.collection("friendProfiles")
                    .whereEqualTo("friendCode", codeCandidate)
                    .limit(1)
                    .get()
                    .await()
                trimmed.contains("@") -> db.collection("friendProfiles")
                    .whereEqualTo("emailLower", trimmed.lowercase())
                    .limit(1)
                    .get()
                    .await()
                else -> db.collection("friendProfiles")
                    .whereEqualTo("displayNameLower", trimmed.lowercase())
                    .limit(1)
                    .get()
                    .await()
            }

            val doc = snap.documents.firstOrNull()
                ?: return FriendLookupFeedback.NotFound(trimmed)

            val target = doc.toObject(
                FriendProfile::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            ) ?: return FriendLookupFeedback.NotFound(trimmed)

            if (target.userId == uid) {
                return FriendLookupFeedback.Error("That's your own Friend Code! Share it with a friend.")
            }

            val fsId = canonicalFriendshipId(uid, target.userId)
            val fsRef = db.collection("friendships").document(fsId)
            val existingSnap = fsRef.get().await()
            if (existingSnap.exists()) {
                val existing = existingSnap.toObject(Friendship::class.java)
                return if (existing?.statusEnum() == FriendshipStatus.ACCEPTED) {
                    FriendLookupFeedback.Accepted(target.displayName)
                } else {
                    FriendLookupFeedback.Pending(target.displayName)
                }
            }

            val payload = mapOf(
                "memberUids" to listOf(uid, target.userId).sorted(),
                "requesterUid" to uid,
                "recipientUid" to target.userId,
                "requesterName" to cleanName(myDisplayName),
                "recipientName" to cleanName(target.displayName),
                "requesterCode" to deriveFriendCode(uid),
                "recipientCode" to target.friendCode,
                "status" to FriendshipStatus.PENDING.wireValue,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            fsRef.set(payload).await()
            FriendLookupFeedback.RequestSent(target.displayName, target.friendCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "friendships")
            FriendLookupFeedback.Error(e.message ?: "Could not send friend request.")
        }
    }

    override suspend fun acceptFriendRequest(friendshipId: String): Result<Unit> {
        val path = "friendships/$friendshipId"
        return try {
            requireUserId()
            db.collection("friendships").document(friendshipId).update(
                mapOf(
                    "status" to FriendshipStatus.ACCEPTED.wireValue,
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

    override suspend fun removeOrDeclineFriendship(friendshipId: String): Result<Unit> {
        val path = "friendships/$friendshipId"
        return try {
            requireUserId()
            db.collection("friendships").document(friendshipId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    override suspend fun sendGameInvite(
        friend: FriendEntry,
        matchId: String,
        roomCode: String,
        myDisplayName: String,
    ): Result<GameInvite> {
        var path = "gameInvites"
        return try {
            val uid = requireUserId()
            val ref = db.collection("gameInvites").document()
            path = ref.path
            val safeMyName = cleanName(myDisplayName)
            val safeFriendName = cleanName(friend.displayName)
            val payload = mapOf(
                "memberUids" to listOf(uid, friend.friendUid).sorted(),
                "fromUid" to uid,
                "fromName" to safeMyName,
                "toUid" to friend.friendUid,
                "toName" to safeFriendName,
                "matchId" to matchId,
                "roomCode" to roomCode.uppercase(),
                "status" to GameInviteStatus.PENDING.wireValue,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            ref.set(payload).await()
            Result.success(
                GameInvite(
                    id = ref.id,
                    memberUids = listOf(uid, friend.friendUid).sorted(),
                    fromUid = uid,
                    fromName = safeMyName,
                    toUid = friend.friendUid,
                    toName = safeFriendName,
                    matchId = matchId,
                    roomCode = roomCode.uppercase(),
                    status = GameInviteStatus.PENDING.wireValue,
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    override suspend fun respondToInvite(inviteId: String, accept: Boolean): Result<Unit> {
        val path = "gameInvites/$inviteId"
        return try {
            requireUserId()
            db.collection("gameInvites").document(inviteId).update(
                mapOf(
                    "status" to if (accept) GameInviteStatus.ACCEPTED.wireValue else GameInviteStatus.DECLINED.wireValue,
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
}

/**
 * Offline guest preview implementation so the full Friends, Friend Code, Add Friend feedback,
 * and Incoming Invite UI can be exercised in the preview before signing in with Google.
 */
class LocalPreviewSocialRepository(
    guestName: String,
) : SocialRepository {
    override val isPreviewMode: Boolean = true
    override val localFriendCode: String = deriveFriendCode("preview_${guestName.lowercase()}")

    private val friendsFlow = MutableStateFlow(
        listOf(
            FriendEntry(
                friendshipId = "preview_clara",
                friendUid = "preview_uid_clara",
                displayName = "Clara Vance",
                friendCode = "WD-4821",
                status = FriendshipStatus.ACCEPTED,
                isIncomingRequest = false,
                presence = FriendPresence.ONLINE,
            ),
            FriendEntry(
                friendshipId = "preview_arthur",
                friendUid = "preview_uid_arthur",
                displayName = "Arthur Hale",
                friendCode = "WD-7315",
                status = FriendshipStatus.ACCEPTED,
                isIncomingRequest = false,
                presence = FriendPresence.IN_GAME,
            ),
            FriendEntry(
                friendshipId = "preview_nora",
                friendUid = "preview_uid_nora",
                displayName = "Nora Bell",
                friendCode = "WD-2190",
                status = FriendshipStatus.PENDING,
                isIncomingRequest = true,
                presence = FriendPresence.ONLINE,
            ),
            FriendEntry(
                friendshipId = "preview_milo",
                friendUid = "preview_uid_milo",
                displayName = "Milo Grant",
                friendCode = "WD-6044",
                status = FriendshipStatus.ACCEPTED,
                isIncomingRequest = false,
                presence = FriendPresence.OFFLINE,
            ),
        )
    )

    private val invitesFlow = MutableStateFlow(
        listOf(
            GameInvite(
                id = "preview_invite_1",
                memberUids = listOf("preview_uid_clara", "preview_local"),
                fromUid = "preview_uid_clara",
                fromName = "Clara Vance",
                toUid = "preview_local",
                toName = guestName,
                matchId = "preview_match_1",
                roomCode = "PRV821",
                status = GameInviteStatus.PENDING.wireValue,
            )
        )
    )

    private val lookupPool = mapOf(
        "WD-8842" to ("Elena Brooks" to "WD-8842"),
        "elena" to ("Elena Brooks" to "WD-8842"),
        "elena@example.com" to ("Elena Brooks" to "WD-8842"),
        "WD-5519" to ("Julian Cross" to "WD-5519"),
        "julian" to ("Julian Cross" to "WD-5519"),
    )

    override suspend fun publishPresence(
        displayName: String,
        email: String?,
        presence: FriendPresence,
        activeMatchId: String?,
    ): Result<Unit> = Result.success(Unit)

    override fun observeFriends(userId: String): Flow<List<FriendEntry>> = friendsFlow

    override fun observeIncomingInvites(userId: String): Flow<List<GameInvite>> = invitesFlow

    override suspend fun sendFriendRequest(
        query: String,
        myDisplayName: String,
        myEmail: String?,
    ): FriendLookupFeedback {
        val trimmed = query.trim()
        if (trimmed.isBlank()) {
            return FriendLookupFeedback.Error("Enter a Friend Code (e.g. WD-8842), email, or username.")
        }
        val code = normalizeFriendCodeOrNull(trimmed)
        if (code == localFriendCode) {
            return FriendLookupFeedback.Error("That's your own Friend Code! Share it with a friend.")
        }
        val existing = friendsFlow.value.firstOrNull {
            (code != null && it.friendCode == code) || it.displayName.equals(trimmed, ignoreCase = true)
        }
        if (existing != null) {
            return if (existing.status == FriendshipStatus.ACCEPTED) {
                FriendLookupFeedback.Accepted(existing.displayName)
            } else {
                FriendLookupFeedback.Pending(existing.displayName)
            }
        }
        val match = lookupPool[code] ?: lookupPool[trimmed.lowercase()]
            ?: return FriendLookupFeedback.NotFound(trimmed)

        val newEntry = FriendEntry(
            friendshipId = "preview_${Random.nextInt(10000, 99999)}",
            friendUid = "preview_uid_${match.second}",
            displayName = match.first,
            friendCode = match.second,
            status = FriendshipStatus.PENDING,
            isIncomingRequest = false,
            presence = FriendPresence.ONLINE,
        )
        friendsFlow.value = listOf(newEntry) + friendsFlow.value
        return FriendLookupFeedback.RequestSent(match.first, match.second)
    }

    override suspend fun acceptFriendRequest(friendshipId: String): Result<Unit> {
        friendsFlow.value = friendsFlow.value.map {
            if (it.friendshipId == friendshipId) {
                it.copy(status = FriendshipStatus.ACCEPTED, isIncomingRequest = false)
            } else it
        }
        return Result.success(Unit)
    }

    override suspend fun removeOrDeclineFriendship(friendshipId: String): Result<Unit> {
        friendsFlow.value = friendsFlow.value.filterNot { it.friendshipId == friendshipId }
        return Result.success(Unit)
    }

    override suspend fun sendGameInvite(
        friend: FriendEntry,
        matchId: String,
        roomCode: String,
        myDisplayName: String,
    ): Result<GameInvite> = Result.success(
        GameInvite(
            id = "preview_sent_${Random.nextInt(1000, 9999)}",
            memberUids = listOf("preview_local", friend.friendUid),
            fromUid = "preview_local",
            fromName = myDisplayName,
            toUid = friend.friendUid,
            toName = friend.displayName,
            matchId = matchId,
            roomCode = roomCode,
            status = GameInviteStatus.PENDING.wireValue,
        )
    )

    override suspend fun respondToInvite(inviteId: String, accept: Boolean): Result<Unit> {
        invitesFlow.value = invitesFlow.value.filterNot { it.id == inviteId }
        return Result.success(Unit)
    }

    companion object {
        val emptyInvitesFlow: Flow<List<GameInvite>> = flowOf(emptyList())
    }
}
