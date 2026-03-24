package com.padelwatch

/**
 * Padel scoring engine.
 *
 * Padel scoring rules:
 * - Points: 0, 15, 30, 40
 * - At 40-40: Deuce (or Golden Point if enabled)
 * - After Deuce: Advantage → Game (or back to Deuce)
 * - Games: first to 6 with 2-game lead
 * - At 6-6: Tiebreak (first to 7, 2-point lead)
 * - Sets: best of 3 (default) or best of 5
 */
data class MatchState(
    val teamAName: String = "Equipo 1",
    val teamBName: String = "Equipo 2",
    val maxSets: Int = 3,           // best of 3 or 5
    val goldenPoint: Boolean = false, // no advantage at deuce

    // Current point score (raw internal values)
    val pointsA: Int = 0,           // 0,1,2,3 = 0,15,30,40
    val pointsB: Int = 0,

    // Current game scores in this set
    val gamesA: Int = 0,
    val gamesB: Int = 0,

    // Set scores (list of Pair(gamesA, gamesB))
    val completedSets: List<Pair<Int, Int>> = emptyList(),
    val setsWonA: Int = 0,
    val setsWonB: Int = 0,

    // Tiebreak state
    val isTiebreak: Boolean = false,
    val tiebreakPointsA: Int = 0,
    val tiebreakPointsB: Int = 0,

    // Deuce state
    val isDeuce: Boolean = false,
    val advantageTeam: Int = 0,     // 0 = none, 1 = teamA, 2 = teamB

    // Match timer
    val startTimeMs: Long = 0L,
    val endTimeMs: Long = 0L,

    // Serving: 1 = teamA, 2 = teamB
    val servingTeam: Int = 1,

    // Total points won (stats)
    val totalPointsWonA: Int = 0,
    val totalPointsWonB: Int = 0,

    // Match finished
    val isFinished: Boolean = false,
    val winner: Int = 0,            // 0 = none, 1 = teamA, 2 = teamB

    // Last event description
    val lastEvent: String = ""
)

object PadelScoreEngine {

    fun startMatch(
        teamAName: String,
        teamBName: String,
        maxSets: Int,
        goldenPoint: Boolean
    ): MatchState {
        return MatchState(
            teamAName = teamAName.ifBlank { "Equipo 1" },
            teamBName = teamBName.ifBlank { "Equipo 2" },
            maxSets = maxSets,
            goldenPoint = goldenPoint,
            startTimeMs = System.currentTimeMillis(),
            servingTeam = 1
        )
    }

    /**
     * Score a point for the given team (1 or 2).
     * Returns a new MatchState reflecting the scored point.
     */
    fun scorePoint(state: MatchState, team: Int): MatchState {
        if (state.isFinished) return state

        var s = state.copy(
            totalPointsWonA = if (team == 1) state.totalPointsWonA + 1 else state.totalPointsWonA,
            totalPointsWonB = if (team == 2) state.totalPointsWonB + 1 else state.totalPointsWonB
        )

        return if (s.isTiebreak) {
            scoreTiebreakPoint(s, team)
        } else {
            scoreRegularPoint(s, team)
        }
    }

    private fun scoreRegularPoint(state: MatchState, team: Int): MatchState {
        var s = state

        // Handle deuce/advantage
        if (s.isDeuce || s.advantageTeam != 0) {
            return handleDeucePoint(s, team)
        }

        // Normal scoring
        val newPointsA = if (team == 1) s.pointsA + 1 else s.pointsA
        val newPointsB = if (team == 2) s.pointsB + 1 else s.pointsB

        // Check for deuce (both at 40 = internal 3)
        if (newPointsA >= 3 && newPointsB >= 3) {
            return if (s.goldenPoint) {
                // Golden point: whoever scores wins the game
                winGame(s.copy(lastEvent = "⚡ Punto de Oro"), team)
            } else {
                s.copy(
                    pointsA = newPointsA,
                    pointsB = newPointsB,
                    isDeuce = true,
                    lastEvent = "Deuce"
                )
            }
        }

        // Check if scoring team wins game (reached 4 = beyond 40)
        if ((team == 1 && newPointsA > 3) || (team == 2 && newPointsB > 3)) {
            return winGame(s.copy(pointsA = newPointsA, pointsB = newPointsB), team)
        }

        return s.copy(
            pointsA = newPointsA,
            pointsB = newPointsB,
            lastEvent = ""
        )
    }

    private fun handleDeucePoint(state: MatchState, team: Int): MatchState {
        var s = state

        if (s.goldenPoint && s.isDeuce) {
            return winGame(s.copy(lastEvent = "⚡ Punto de Oro"), team)
        }

        if (s.advantageTeam == 0) {
            // Currently deuce, give advantage
            return s.copy(
                isDeuce = false,
                advantageTeam = team,
                lastEvent = "Ventaja ${if (team == 1) s.teamAName else s.teamBName}"
            )
        }

        if (s.advantageTeam == team) {
            // Advantage team scores → wins game
            return winGame(s, team)
        } else {
            // Other team scores → back to deuce
            return s.copy(
                isDeuce = true,
                advantageTeam = 0,
                lastEvent = "Deuce"
            )
        }
    }

    private fun scoreTiebreakPoint(state: MatchState, team: Int): MatchState {
        val newTbA = if (team == 1) state.tiebreakPointsA + 1 else state.tiebreakPointsA
        val newTbB = if (team == 2) state.tiebreakPointsB + 1 else state.tiebreakPointsB

        val s = state.copy(
            tiebreakPointsA = newTbA,
            tiebreakPointsB = newTbB
        )

        // Switch serve every 2 points in tiebreak
        val totalTbPoints = newTbA + newTbB
        val newServing = if (totalTbPoints % 2 == 1) {
            if (s.servingTeam == 1) 2 else 1
        } else s.servingTeam

        // Check tiebreak win: at least 7, 2 point lead
        if (newTbA >= 7 && newTbA - newTbB >= 2) {
            return winGame(s.copy(servingTeam = newServing, gamesA = s.gamesA + 1), 1, fromTiebreak = true)
        }
        if (newTbB >= 7 && newTbB - newTbA >= 2) {
            return winGame(s.copy(servingTeam = newServing, gamesB = s.gamesB + 1), 2, fromTiebreak = true)
        }

        return s.copy(servingTeam = newServing)
    }

    private fun winGame(state: MatchState, team: Int, fromTiebreak: Boolean = false): MatchState {
        val newGamesA = if (team == 1 && !fromTiebreak) state.gamesA + 1 else state.gamesA
        val newGamesB = if (team == 2 && !fromTiebreak) state.gamesB + 1 else state.gamesB

        // Switch serve after each game
        val newServing = if (state.servingTeam == 1) 2 else 1

        var s = state.copy(
            pointsA = 0,
            pointsB = 0,
            gamesA = newGamesA,
            gamesB = newGamesB,
            isDeuce = false,
            advantageTeam = 0,
            isTiebreak = false,
            tiebreakPointsA = 0,
            tiebreakPointsB = 0,
            servingTeam = newServing,
            lastEvent = "🎯 Game ${if (team == 1) state.teamAName else state.teamBName}"
        )

        // Check if set is won
        val ga = if (fromTiebreak) state.gamesA else newGamesA
        val gb = if (fromTiebreak) state.gamesB else newGamesB

        if (shouldWinSet(ga, gb, team, fromTiebreak)) {
            return winSet(s, team)
        }

        // Check for tiebreak: 6-6
        if (ga == 6 && gb == 6 && !fromTiebreak) {
            s = s.copy(isTiebreak = true, lastEvent = "🔥 Tiebreak!")
        }

        return s
    }

    private fun shouldWinSet(gamesA: Int, gamesB: Int, team: Int, fromTiebreak: Boolean): Boolean {
        if (fromTiebreak) return true // Tiebreak always decides the set

        val winnerGames = if (team == 1) gamesA else gamesB
        val loserGames = if (team == 1) gamesB else gamesA

        return winnerGames >= 6 && winnerGames - loserGames >= 2
    }

    private fun winSet(state: MatchState, team: Int): MatchState {
        val newSetsA = if (team == 1) state.setsWonA + 1 else state.setsWonA
        val newSetsB = if (team == 2) state.setsWonB + 1 else state.setsWonB
        val setResult = Pair(state.gamesA, state.gamesB)

        val setsToWin = (state.maxSets + 1) / 2 // 2 for best-of-3, 3 for best-of-5

        val isMatchWon = (team == 1 && newSetsA >= setsToWin) || (team == 2 && newSetsB >= setsToWin)

        return state.copy(
            completedSets = state.completedSets + setResult,
            setsWonA = newSetsA,
            setsWonB = newSetsB,
            gamesA = 0,
            gamesB = 0,
            pointsA = 0,
            pointsB = 0,
            isDeuce = false,
            advantageTeam = 0,
            isTiebreak = false,
            tiebreakPointsA = 0,
            tiebreakPointsB = 0,
            isFinished = isMatchWon,
            winner = if (isMatchWon) team else 0,
            endTimeMs = if (isMatchWon) System.currentTimeMillis() else 0L,
            lastEvent = if (isMatchWon) {
                "🏆 ¡${if (team == 1) state.teamAName else state.teamBName} gana el partido!"
            } else {
                "✅ Set para ${if (team == 1) state.teamAName else state.teamBName}"
            }
        )
    }

    // Display helpers
    fun displayPoints(rawPoints: Int): String {
        return when (rawPoints) {
            0 -> "0"
            1 -> "15"
            2 -> "30"
            3 -> "40"
            else -> "40"
        }
    }

    fun getPointDisplayA(state: MatchState): String {
        if (state.isTiebreak) return state.tiebreakPointsA.toString()
        if (state.advantageTeam == 1) return "AD"
        if (state.advantageTeam == 2) return "—"
        if (state.isDeuce) return "40"
        return displayPoints(state.pointsA)
    }

    fun getPointDisplayB(state: MatchState): String {
        if (state.isTiebreak) return state.tiebreakPointsB.toString()
        if (state.advantageTeam == 2) return "AD"
        if (state.advantageTeam == 1) return "—"
        if (state.isDeuce) return "40"
        return displayPoints(state.pointsB)
    }

    fun formatDuration(startMs: Long, endMs: Long): String {
        val elapsed = (if (endMs > 0) endMs else System.currentTimeMillis()) - startMs
        val totalSeconds = elapsed / 1000
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60

        return if (hours > 0) {
            String.format("%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format("%02d:%02d", minutes, seconds)
        }
    }

    fun getSetScoreString(state: MatchState): String {
        val parts = state.completedSets.map { "${it.first}-${it.second}" }.toMutableList()
        if (!state.isFinished) {
            parts.add("${state.gamesA}-${state.gamesB}")
        }
        return parts.joinToString("  ")
    }
}
