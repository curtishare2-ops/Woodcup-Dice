package com.example.data

import androidx.annotation.Keep
import com.example.game.PlayerScorecard
import com.example.game.ScoreCategory
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class PlayerProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Player",
    val gamesPlayed: Long = 0L,
    val wins: Long = 0L,
    val highScore: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

enum class MatchStatus(val wireValue: String) {
    WAITING("waiting"),
    ACTIVE("active"),
    FINISHED("finished"),
    ABANDONED("abandoned");

    companion object {
        fun fromWire(raw: String?): MatchStatus =
            entries.firstOrNull { it.wireValue == raw } ?: WAITING
    }
}

@Keep
@IgnoreExtraProperties
data class MatchRoom(
    @DocumentId val id: String = "",
    val hostId: String = "",
    val hostName: String = "Host",
    val guestId: String? = null,
    val guestName: String? = null,
    val memberUids: List<String> = emptyList(),
    val status: String = MatchStatus.WAITING.wireValue,
    val roomCode: String = "",
    val openLobby: Boolean = true,
    val currentTurnUid: String = "",
    val roundNumber: Long = 1L,
    val rollsLeft: Long = 3L,
    val diceValues: List<Long> = listOf(1L, 2L, 3L, 4L, 5L),
    val heldMask: List<Boolean> = listOf(false, false, false, false, false),
    val rollNonce: Long = 0L,
    val hostScores: Map<String, Long> = emptyMap(),
    val guestScores: Map<String, Long> = emptyMap(),
    val hostFiveBonus: Long = 0L,
    val guestFiveBonus: Long = 0L,
    val hostTotal: Long = 0L,
    val guestTotal: Long = 0L,
    val lastScoredCategory: String? = null,
    val lastScoredPoints: Long? = null,
    val lastScoredByUid: String? = null,
    val winnerId: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun statusEnum(): MatchStatus = MatchStatus.fromWire(status)

    fun toHostScorecard(): PlayerScorecard = PlayerScorecard(
        scores = hostScores.mapNotNull { (k, v) -> ScoreCategory.fromKey(k)?.let { it to v.toInt() } }.toMap(),
        fiveBonusCount = hostFiveBonus.toInt(),
    )

    fun toGuestScorecard(): PlayerScorecard = PlayerScorecard(
        scores = guestScores.mapNotNull { (k, v) -> ScoreCategory.fromKey(k)?.let { it to v.toInt() } }.toMap(),
        fiveBonusCount = guestFiveBonus.toInt(),
    )

    fun diceInts(): List<Int> =
        if (diceValues.size == 5) diceValues.map { it.toInt().coerceIn(1, 6) }
        else listOf(1, 2, 3, 4, 5)

    fun heldBools(): List<Boolean> =
        if (heldMask.size == 5) heldMask else listOf(false, false, false, false, false)
}
