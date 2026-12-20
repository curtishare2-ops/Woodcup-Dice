package com.example.game

object YahtzeeEngine {

    /**
     * Evaluates whether five dice form a 5-of-a-kind (Wooden Five).
     */
    fun isWoodenFive(dice: List<Int>): Boolean =
        dice.size == 5 && dice.toSet().size == 1

    /**
     * Checks if the player earns a +100 Wooden Five bonus on this score submission.
     * Official rule: you must have already scored 50 in WOODEN_FIVE.
     */
    fun qualifiesForFiveBonus(dice: List<Int>, scorecard: PlayerScorecard): Boolean =
        isWoodenFive(dice) && (scorecard.scores[ScoreCategory.WOODEN_FIVE] == 50)

    /**
     * Calculates the exact score for [category] given [dice] and existing [scorecard],
     * including Joker bonus rules when a second+ Wooden Five is rolled.
     */
    fun calculateScore(
        category: ScoreCategory,
        dice: List<Int>,
        scorecard: PlayerScorecard = PlayerScorecard(),
    ): Int {
        if (dice.size != 5) return 0
        val counts = dice.groupingBy { it }.eachCount()
        val sum = dice.sum()
        val maxCount = counts.values.maxOrNull() ?: 0
        val jokerActive = qualifiesForFiveBonus(dice, scorecard)
        val matchingUpper = ScoreCategory.upperCategories.firstOrNull { it.faceValue == dice[0] }
        val matchingUpperOpen = matchingUpper != null && !scorecard.scores.containsKey(matchingUpper)

        return when (category) {
            ScoreCategory.ONES -> counts.getOrDefault(1, 0) * 1
            ScoreCategory.TWOS -> counts.getOrDefault(2, 0) * 2
            ScoreCategory.THREES -> counts.getOrDefault(3, 0) * 3
            ScoreCategory.FOURS -> counts.getOrDefault(4, 0) * 4
            ScoreCategory.FIVES -> counts.getOrDefault(5, 0) * 5
            ScoreCategory.SIXES -> counts.getOrDefault(6, 0) * 6
            ScoreCategory.THREE_OF_A_KIND -> if (maxCount >= 3) sum else 0
            ScoreCategory.FOUR_OF_A_KIND -> if (maxCount >= 4) sum else 0
            ScoreCategory.FULL_HOUSE -> {
                val sortedCounts = counts.values.sorted()
                if (sortedCounts == listOf(2, 3) || (jokerActive && !matchingUpperOpen)) 25 else 0
            }
            ScoreCategory.SMALL_STRAIGHT -> {
                if (hasConsecutiveRun(dice, 4) || (jokerActive && !matchingUpperOpen)) 30 else 0
            }
            ScoreCategory.LARGE_STRAIGHT -> {
                if (hasConsecutiveRun(dice, 5) || (jokerActive && !matchingUpperOpen)) 40 else 0
            }
            ScoreCategory.WOODEN_FIVE -> if (maxCount == 5) 50 else 0
            ScoreCategory.CHANCE -> sum
        }
    }

    /**
     * Returns live preview scores for all currently empty categories.
     */
    fun computePreviews(dice: List<Int>, scorecard: PlayerScorecard): Map<ScoreCategory, Int> {
        return ScoreCategory.entries
            .filter { !scorecard.scores.containsKey(it) }
            .associateWith { calculateScore(it, dice, scorecard) }
    }

    private fun hasConsecutiveRun(dice: List<Int>, needed: Int): Boolean {
        val unique = dice.toSet().sorted()
        if (unique.size < needed) return false
        var best = 1
        var cur = 1
        for (i in 1 until unique.size) {
            if (unique[i] == unique[i - 1] + 1) {
                cur++
                if (cur > best) best = cur
            } else {
                cur = 1
            }
        }
        return best >= needed
    }

    // =========================================================================
    // BOT 1 HEURISTIC AI (Chases Wooden Five, Full House, Straights & Bonus)
    // =========================================================================

    /**
     * Chooses which dice indices (true = held) Bot 1 keeps between rolls.
     */
    fun chooseBotHolds(
        dice: List<Int>,
        scorecard: PlayerScorecard,
        rollsLeft: Int,
    ): List<Boolean> {
        if (rollsLeft <= 0) return List(5) { true }

        val counts = dice.groupingBy { it }.eachCount()
        val maxEntry = counts.entries.maxWithOrNull(compareBy({ it.value }, { it.key }))
        val maxVal = maxEntry?.key ?: 6
        val maxCount = maxEntry?.value ?: 1

        // 1. Keep completed high hands!
        if (maxCount == 5) return List(5) { true }
        if (hasConsecutiveRun(dice, 5) && !scorecard.scores.containsKey(ScoreCategory.LARGE_STRAIGHT)) {
            return List(5) { true }
        }
        if (counts.values.sorted() == listOf(2, 3) &&
            !scorecard.scores.containsKey(ScoreCategory.FULL_HOUSE) &&
            scorecard.scores.containsKey(ScoreCategory.WOODEN_FIVE) &&
            rollsLeft == 1
        ) {
            return List(5) { true }
        }

        // 2. Keep 4-of-a-kind (always chase Wooden Five or strong Upper / 4K)
        if (maxCount == 4) {
            return dice.map { it == maxVal }
        }

        // 3. Chase straight if open and we have 4 unique sequential values
        val needsSmallStraight = !scorecard.scores.containsKey(ScoreCategory.SMALL_STRAIGHT)
        val needsLargeStraight = !scorecard.scores.containsKey(ScoreCategory.LARGE_STRAIGHT)
        if ((needsSmallStraight || needsLargeStraight) && hasConsecutiveRun(dice, 4)) {
            val runValues = findLongestRunValues(dice)
            val used = mutableSetOf<Int>()
            return dice.map { v ->
                if (v in runValues && v !in used) {
                    used.add(v)
                    true
                } else false
            }
        }

        // 4. Keep Full House pair+triple when both 3-of-a-kind/Full House matter
        if (counts.values.sorted() == listOf(2, 3) && !scorecard.scores.containsKey(ScoreCategory.FULL_HOUSE)) {
            return List(5) { true }
        }

        // 5. Keep 3-of-a-kind (go for 4K / Wooden Five / Full House / Upper bonus)
        if (maxCount == 3) {
            return dice.map { it == maxVal }
        }

        // 6. Keep two pair if Full House is open
        val pairs = counts.filterValues { it == 2 }.keys
        if (pairs.size == 2 && !scorecard.scores.containsKey(ScoreCategory.FULL_HOUSE)) {
            return dice.map { it in pairs }
        }

        // 7. Chase 3-in-a-row straight on first re-roll if no pair of high dice
        if ((needsSmallStraight || needsLargeStraight) && maxCount < 2 && hasConsecutiveRun(dice, 3)) {
            val runValues = findLongestRunValues(dice)
            val used = mutableSetOf<Int>()
            return dice.map { v ->
                if (v in runValues && v !in used) {
                    used.add(v)
                    true
                } else false
            }
        }

        // 8. Keep a pair (prefer higher face if upper bonus open)
        if (maxCount == 2) {
            return dice.map { it == maxVal }
        }

        // 9. Otherwise hold highest die (5 or 6) if upper open
        val topDie = dice.maxOrNull() ?: 6
        return if (topDie >= 5) {
            var heldOne = false
            dice.map { v ->
                if (!heldOne && v == topDie) {
                    heldOne = true
                    true
                } else false
            }
        } else {
            List(5) { false }
        }
    }

    /**
     * Picks the best scoring category for Bot 1 using weighted heuristics so it plays smartly.
     */
    fun chooseBotCategory(dice: List<Int>, scorecard: PlayerScorecard): ScoreCategory {
        val available = ScoreCategory.entries.filter { !scorecard.scores.containsKey(it) }
        if (available.size == 1) return available.first()

        // Always take Wooden Five for 50 if open!
        if (ScoreCategory.WOODEN_FIVE in available && isWoodenFive(dice)) {
            return ScoreCategory.WOODEN_FIVE
        }

        val bonusGap = (63 - scorecard.upperSubtotal).coerceAtLeast(0)
        return available.maxByOrNull { cat ->
            val raw = calculateScore(cat, dice, scorecard).toDouble()
            val bonusBoost = if (cat.isUpper && cat.faceValue != null) {
                val count = dice.count { it == cat.faceValue }
                when {
                    count >= 3 && bonusGap > 0 -> 14.0
                    count == 0 && cat.faceValue == 1 -> -1.0 // Cheap dump slot if needed
                    count == 0 -> -4.0 - cat.faceValue * 1.2
                    else -> 2.5
                }
            } else 0.0

            val sacrificePenalty = if (raw == 0.0) {
                when (cat) {
                    ScoreCategory.ONES -> -2.0
                    ScoreCategory.TWOS -> -4.0
                    ScoreCategory.WOODEN_FIVE -> -6.0
                    ScoreCategory.FOUR_OF_A_KIND -> -9.0
                    ScoreCategory.LARGE_STRAIGHT -> -10.0
                    ScoreCategory.FULL_HOUSE -> -11.0
                    ScoreCategory.SMALL_STRAIGHT -> -12.0
                    ScoreCategory.THREE_OF_A_KIND -> -14.0
                    else -> -15.0
                }
            } else 0.0

            val shapeBonus = when (cat) {
                ScoreCategory.LARGE_STRAIGHT -> if (raw >= 40) 18.0 else 0.0
                ScoreCategory.SMALL_STRAIGHT -> if (raw >= 30) 10.0 else 0.0
                ScoreCategory.FULL_HOUSE -> if (raw >= 25) 9.0 else 0.0
                ScoreCategory.CHANCE -> if (scorecard.scores.size < 8) -12.0 else 0.0
                else -> 0.0
            }

            raw + bonusBoost + sacrificePenalty + shapeBonus
        } ?: available.first()
    }

    private fun findLongestRunValues(dice: List<Int>): Set<Int> {
        val unique = dice.toSet().sorted()
        var bestRun = listOf<Int>()
        var curRun = mutableListOf<Int>()
        for (v in unique) {
            if (curRun.isEmpty() || v == curRun.last() + 1) {
                curRun.add(v)
            } else {
                if (curRun.size > bestRun.size) bestRun = curRun.toList()
                curRun = mutableListOf(v)
            }
        }
        if (curRun.size > bestRun.size) bestRun = curRun.toList()
        return bestRun.toSet()
    }

    fun rollFiveDice(current: List<Int>, held: List<Boolean>): List<Int> {
        return List(5) { idx ->
            if (held.getOrNull(idx) == true) current.getOrNull(idx) ?: 1
            else (1..6).random()
        }
    }
}
