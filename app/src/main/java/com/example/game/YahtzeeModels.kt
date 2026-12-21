package com.example.game

enum class ScoreCategory(
    val displayName: String,
    val shortHint: String,
    val isUpper: Boolean,
    val faceValue: Int? = null,
) {
    ONES("Ones", "Sum of 1s", true, 1),
    TWOS("Twos", "Sum of 2s", true, 2),
    THREES("Threes", "Sum of 3s", true, 3),
    FOURS("Fours", "Sum of 4s", true, 4),
    FIVES("Fives", "Sum of 5s", true, 5),
    SIXES("Sixes", "Sum of 6s", true, 6),
    THREE_OF_A_KIND("3 of a Kind", "Sum all dice", false),
    FOUR_OF_A_KIND("4 of a Kind", "Sum all dice", false),
    FULL_HOUSE("Full House", "3 + 2 pair (25)", false),
    SMALL_STRAIGHT("Small Straight", "Run of 4 (30)", false),
    LARGE_STRAIGHT("Large Straight", "Run of 5 (40)", false),
    WOODEN_FIVE("Woodcup Five", "5 of a kind (50)", false),
    CHANCE("Chance", "Sum any dice", false);

    companion object {
        val upperCategories: List<ScoreCategory> = entries.filter { it.isUpper }
        val lowerCategories: List<ScoreCategory> = entries.filter { !it.isUpper }

        fun fromKey(key: String?): ScoreCategory? =
            if (key.isNullOrBlank()) null else entries.firstOrNull { it.name == key }
    }
}

data class PlayerScorecard(
    val scores: Map<ScoreCategory, Int> = emptyMap(),
    val fiveBonusCount: Int = 0,
) {
    val upperSubtotal: Int
        get() = ScoreCategory.upperCategories.sumOf { scores[it] ?: 0 }

    val upperBonus: Int
        get() = if (upperSubtotal >= 63) 35 else 0

    val lowerSubtotal: Int
        get() = ScoreCategory.lowerCategories.sumOf { scores[it] ?: 0 }

    val woodenFiveBonusPoints: Int
        get() = fiveBonusCount * 100

    val grandTotal: Int
        get() = upperSubtotal + upperBonus + lowerSubtotal + woodenFiveBonusPoints

    val isComplete: Boolean
        get() = scores.size == ScoreCategory.entries.size
}

enum class GameMode {
    OFFLINE_BOT,
    MULTIPLAYER,
}

sealed interface AppScreen {
    data object Lobby : AppScreen
    data object Friends : AppScreen
    data object MultiplayerLobby : AppScreen
    data class Game(val mode: GameMode, val matchId: String? = null) : AppScreen
}

data class MatchUiState(
    val mode: GameMode = GameMode.OFFLINE_BOT,
    val matchId: String? = null,
    val roomCode: String = "",
    val isWaitingForOpponent: Boolean = false,
    val localName: String = "Player",
    val opponentName: String = "Bot 1",
    val localUid: String = "local_player",
    val opponentUid: String = "bot_1",
    val isLocalHost: Boolean = true,
    val isMyTurn: Boolean = true,
    val roundNumber: Int = 1,
    val rollsLeft: Int = 3,
    val diceValues: List<Int> = listOf(1, 2, 3, 4, 5),
    val heldMask: List<Boolean> = listOf(false, false, false, false, false),
    val hasRolledThisTurn: Boolean = false,
    val isRollingAnimation: Boolean = false,
    val rollCommandId: Long = 0L,
    val rollIsOpponent: Boolean = false,
    val syncCommandId: Long = 0L,
    val syncInstant: Boolean = true,
    val celebrateCommandId: Long = 0L,
    val resetCommandId: Long = 0L,
    val localScorecard: PlayerScorecard = PlayerScorecard(),
    val opponentScorecard: PlayerScorecard = PlayerScorecard(),
    val lastScoredCategory: ScoreCategory? = null,
    val lastScoredPoints: Int? = null,
    val lastScoredByLocal: Boolean? = null,
    val statusBanner: String = "Tap Roll Dice to start Round 1",
    val isGameOver: Boolean = false,
    val isAbandoned: Boolean = false,
    val winnerLabel: String = "",
    val isLocalWinner: Boolean? = null,
    val errorMessage: String? = null,
)
