package com.pyramid.free.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import com.pyramid.free.data.StatisticsManager
import com.pyramid.free.game.GameEngine
import com.pyramid.free.game.GameStats

/**
 * ViewModel главного экрана: владеет игровым движком и статистикой,
 * сохраняет/восстанавливает состояние и предоставляет снимок UI.
 */
class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences("PyramidGame", Context.MODE_PRIVATE)

    val gameEngine = GameEngine()
    val statistics = StatisticsManager(prefs)

    fun load() {
        statistics.loadGameState()?.let { state ->
            gameEngine.loadGameState(
                state.gameNumber,
                state.player1Score,
                state.player2Score,
                state.startingPlayer
            )
            gameEngine.lastStartingPlayer = state.lastStartingPlayer
            gameEngine.isGameRunning = state.isGameRunning
            if (state.isGameRunning) {
                gameEngine.restoreTimer(state.gameStartTime)
            }
        }
        val (p1, p2) = statistics.loadPlayerNames()
        gameEngine.player1Name = p1
        gameEngine.player2Name = p2
    }

    fun uiState(): MainUiState = MainUiState(
        gameNumber = gameEngine.currentGameNumber,
        player1Score = gameEngine.player1Score,
        player2Score = gameEngine.player2Score,
        player1Name = gameEngine.player1Name,
        player2Name = gameEngine.player2Name,
        player1Wins = statistics.getPlayer1WinsCount(),
        player2Wins = statistics.getPlayer2WinsCount(),
        startingPlayer = gameEngine.startingPlayer,
        isGameRunning = gameEngine.isGameRunning
    )

    /** Добавляет шар. Возвращает true, если партия завершилась и была записана. */
    fun addBall(player: Int): Boolean {
        if (!gameEngine.addBall(player)) return false
        val winner = gameEngine.getWinner()
        if (winner != 0) {
            finishGame(winner)
            return true
        }
        save()
        return false
    }

    /** Убирает шар. Возвращает true, если состояние изменилось. */
    fun removeBall(player: Int): Boolean {
        if (!gameEngine.removeBall(player)) return false
        save()
        return true
    }

    fun resetGame() {
        gameEngine.resetGame()
        statistics.clearAllStats()
        gameEngine.isGameRunning = true
        save()
    }

    fun changeNames(player1Name: String, player2Name: String) {
        gameEngine.player1Name = player1Name
        gameEngine.player2Name = player2Name
        statistics.savePlayerNames(player1Name, player2Name)
    }

    fun ensureTimerStarted() {
        gameEngine.ensureTimerStarted()
    }

    fun getGameDuration(): Long = gameEngine.getGameDuration()

    fun isGameRunning(): Boolean = gameEngine.isGameRunning

    fun hasStats(): Boolean = statistics.getStatsList().isNotEmpty()

    fun hasChartData(): Boolean =
        statistics.getWinsByGame().isNotEmpty() || statistics.getWinsByDay().isNotEmpty()

    private fun finishGame(winner: Int) {
        val gameStats = GameStats(
            gameEngine.currentGameNumber,
            gameEngine.player1Score,
            gameEngine.player2Score,
            gameEngine.getGameDuration(),
            winner,
            System.currentTimeMillis()
        )
        statistics.addGameResult(gameStats)
        gameEngine.nextGame()
        save()
    }

    private fun save() {
        statistics.saveGameState(gameEngine.saveGameState())
    }
}
