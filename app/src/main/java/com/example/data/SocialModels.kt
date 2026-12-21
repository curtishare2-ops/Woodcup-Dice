package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.security.MessageDigest
import kotlin.math.abs

enum class FriendPresence(val wireValue: String, val label: String) {
    ONLINE("online", "Online"),
    IN_GAME("in_game", "In Game"),
    OFFLINE("offline", "Offline");

    companion object {
        fun fromWire(raw: String?): FriendPresence =
            entries.firstOrNull { it.wireValue == raw } ?: OFFLINE
    }
}

enum class FriendshipStatus(val wireValue: String) {
    PENDING("pending"),
    ACCEPTED("accepted");

    companion object {
        fun fromWire(raw: String?): FriendshipStatus =
            entries.firstOrNull { it.wireValue == raw } ?: PENDING
    }
}

enum class GameInviteStatus(val wireValue: String) {
    PENDING("pending"),
    ACCEPTED("accepted"),
    DECLINED("declined"),
    CANCELLED("cancelled");

    companion object {
        fun fromWire(raw: String?): GameInviteStatus =
            entries.firstOrNull { it.wireValue == raw } ?: PENDING
    }
}

/**
 * Generates a short, stable, shareable Friend Code (e.g., "WD-4821") deterministically
 * from a Firebase UID or guest table identifier.
 */
fun deriveFriendCode(seed: String): String {
    val clean = seed.ifBlank { "woodcup_guest" }
    val digest = MessageDigest.getInstance("SHA-256").digest(clean.toByteArray(Charsets.UTF_8))
    val value = ((digest[0].toInt() and 0xFF) shl 24) or
        ((digest[1].toInt() and 0xFF) shl 16) or
        ((digest[2].toInt() and 0xFF) shl 8) or
        (digest[3].toInt() and 0xFF)
    val digits = (abs(value.toLong()) % 9000L + 1000L).toString()
    return "WD-$digits"
}

/**
 * Normalizes a user-typed Friend Code (accepts "4821", "wd4821", "WD-4821") to "WD-XXXX" if valid.
 */
fun normalizeFriendCodeOrNull(raw: String): String? {
    val cleaned = raw.trim().uppercase().replace(" ", "")
    return when {
        cleaned.matches(Regex("^WD-[A-Z0-9]{4}$")) -> cleaned
        cleaned.matches(Regex("^WD[A-Z0-9]{4}$")) -> "WD-${cleaned.drop(2)}"
        cleaned.matches(Regex("^[0-9]{4}$")) -> "WD-$cleaned"
        else -> null
    }
}

/**
 * Canonical sorted doc ID for a bilateral friendship so duplicate requests are impossible.
 */
fun canonicalFriendshipId(uidA: String, uidB: String): String {
    val sorted = listOf(uidA.trim(), uidB.trim()).sorted()
    return "${sorted[0]}_${sorted[1]}"
}

@Keep
@IgnoreExtraProperties
data class FriendProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Player",
    val displayNameLower: String = "player",
    val emailLower: String? = null,
    val friendCode: String = "WD-0000",
    val presence: String = FriendPresence.ONLINE.wireValue,
    val activeMatchId: String? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun presenceEnum(): FriendPresence = FriendPresence.fromWire(presence)
}

@Keep
@IgnoreExtraProperties
data class Friendship(
    @DocumentId val id: String = "",
    val memberUids: List<String> = emptyList(),
    val requesterUid: String = "",
    val recipientUid: String = "",
    val requesterName: String = "",
    val recipientName: String = "",
    val requesterCode: String = "WD-0000",
    val recipientCode: String = "WD-0000",
    val status: String = FriendshipStatus.PENDING.wireValue,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun statusEnum(): FriendshipStatus = FriendshipStatus.fromWire(status)
}

@Keep
@IgnoreExtraProperties
data class GameInvite(
    @DocumentId val id: String = "",
    val memberUids: List<String> = emptyList(),
    val fromUid: String = "",
    val fromName: String = "",
    val toUid: String = "",
    val toName: String = "",
    val matchId: String = "",
    val roomCode: String = "",
    val status: String = GameInviteStatus.PENDING.wireValue,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun statusEnum(): GameInviteStatus = GameInviteStatus.fromWire(status)
}

data class FriendEntry(
    val friendshipId: String,
    val friendUid: String,
    val displayName: String,
    val friendCode: String,
    val status: FriendshipStatus,
    val isIncomingRequest: Boolean,
    val presence: FriendPresence,
)

sealed interface FriendLookupFeedback {
    data class Added(val displayName: String, val friendCode: String) : FriendLookupFeedback
    data class RequestSent(val displayName: String, val friendCode: String) : FriendLookupFeedback
    data class Duplicate(val displayName: String, val friendCode: String) : FriendLookupFeedback
    data class Pending(val displayName: String) : FriendLookupFeedback
    data class Accepted(val displayName: String) : FriendLookupFeedback
    data class NotFound(val query: String) : FriendLookupFeedback
    data class Error(val message: String) : FriendLookupFeedback
}
