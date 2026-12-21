package com.pyramid.free.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GameEngineTest {

    private var elapsed = 10_000L
    private var epoch = 1_700_000_000_000L

    private fun engine() = GameEngine(
        elapsedRealtime = { elapsed },
        currentTimeMillis = { epoch }
    )

    @Test
    fun addBallIncrementsScoreUpToLimit() {
        val engine = engine()
        repeat(GameEngine.BALLS_TO_WIN) { assertTrue(engine.addBall(1)) }
        assertFalse(engine.addBall(1))
        assertEquals(GameEngine.BALLS_TO_WIN, engine.player1Score)
        assertEquals(1, engine.getWinner())
        assertTrue(engine.isGameFinished())
    }

    @Test
    fun removeBallDecrementsScoreDownToZero() {
        val engine = engine()
        engine.addBall(2)
        engine.addBall(2)
        assertTrue(engine.removeBall(2))
        assertEquals(1, engine.player2Score)
        assertTrue(engine.removeBall(2))
        assertFalse(engine.removeBall(2))
        assertEquals(0, engine.player2Score)
    }

    @Test
    fun invalidPlayerNumberIsIgnored() {
        val engine = engine()
        assertFalse(engine.addBall(3))
        assertFalse(engine.removeBall(0))
        assertEquals(0, engine.player1Score)
        assertEquals(0, engine.player2Score)
    }

    @Test
    fun winnerDetection() {
        val engine = engine()
        assertEquals(0, engine.getWinner())
        repeat(GameEngine.BALLS_TO_WIN) { engine.addBall(2) }
        assertEquals(2, engine.getWinner())
        assertTrue(engine.isGameFinished())
    }

    @Test
    fun startNewGameResetsScoresAndAlternatesStartingPlayer() {
        val engine = engine()
        engine.addBall(1)
        engine.startNewGame()

        assertEquals(0, engine.player1Score)
        assertEquals(0, engine.player2Score)
        assertTrue(engine.isGameRunning)
        assertEquals(2, engine.startingPlayer)
        assertEquals(1, engine.lastStartingPlayer)
    }

    @Test
    fun nextGameIncrementsNumberAndStartsNewGame() {
        val engine = engine()
        engine.addBall(2)
        engine.nextGame()

        assertEquals(2, engine.currentGameNumber)
        assertEquals(0, engine.player1Score)
        assertEquals(0, engine.player2Score)
        assertTrue(engine.isGameRunning)
    }

    @Test
    fun durationUsesMonotonicClockNotWallClock() {
        val engine = engine()
        engine.startNewGame()

        elapsed += 65_000
        epoch += 24 * 60 * 60 * 1000L // перевод системных часов на сутки вперёд

        assertEquals(65_000, engine.getGameDuration())
        assertEquals("01:05", engine.getFormattedDuration())
    }

    @Test
    fun durationIsZeroWhenGameIsNotRunning() {
        val engine = engine()
        engine.startNewGame()
        elapsed += 5_000
        engine.isGameRunning = false

        assertEquals(0, engine.getGameDuration())
    }

    @Test
    fun ensureTimerStartedDoesNotResetRunningTimer() {
        val engine = engine()
        engine.startNewGame()
        elapsed += 5_000
        val startedAt = engine.gameStartTime

        engine.ensureTimerStarted()

        assertEquals(startedAt, engine.gameStartTime)
        assertEquals(5_000, engine.getGameDuration())
    }

    @Test
    fun ensureTimerStartedStartsTimerIfMissing() {
        val engine = engine()
        engine.isGameRunning = true
        engine.ensureTimerStarted()

        assertEquals(epoch, engine.gameStartTime)
        elapsed += 3_000
        assertEquals(3_000, engine.getGameDuration())
    }

    @Test
    fun restoreTimerContinuesFromSavedStart() {
        val engine = engine()
        val savedStart = epoch
        epoch += 20_000
        elapsed = 50_000
        engine.isGameRunning = true

        engine.restoreTimer(savedStart)

        assertEquals(savedStart, engine.gameStartTime)
        assertEquals(20_000, engine.getGameDuration())
    }

    @Test
    fun restoreZeroStartLeavesTimerEmpty() {
        val engine = engine()
        engine.isGameRunning = true
        engine.restoreTimer(0)
        elapsed += 10_000

        assertEquals(10_000, engine.getGameDuration())
    }

    @Test
    fun resetGameClearsEverything() {
        val engine = engine()
        engine.nextGame()
        engine.addBall(1)
        engine.addBall(1)

        engine.resetGame()

        assertEquals(1, engine.currentGameNumber)
        assertEquals(0, engine.player1Score)
        assertEquals(0, engine.player2Score)
        assertFalse(engine.isGameRunning)
        assertEquals(0, engine.getGameDuration())
        assertEquals(2, engine.startingPlayer)
        assertEquals(2, engine.lastStartingPlayer)
    }

    @Test
    fun saveAndLoadStateRoundTrip() {
        val engine = engine()
        engine.nextGame()
        engine.addBall(1)
        engine.addBall(2)
        engine.addBall(2)

        val state = engine.saveGameState()

        val restored = engine()
        restored.loadGameState(
            state.gameNumber,
            state.player1Score,
            state.player2Score,
            state.startingPlayer
        )
        restored.lastStartingPlayer = state.lastStartingPlayer

        assertEquals(2, restored.currentGameNumber)
        assertEquals(1, restored.player1Score)
        assertEquals(2, restored.player2Score)
        assertEquals(state.startingPlayer, restored.startingPlayer)
        assertEquals(state.lastStartingPlayer, restored.lastStartingPlayer)
    }

    @Test
    fun defaultNames() {
        val engine = engine()
        assertEquals(GameEngine.DEFAULT_PLAYER1_NAME, engine.player1Name)
        assertEquals(GameEngine.DEFAULT_PLAYER2_NAME, engine.player2Name)
    }
}
