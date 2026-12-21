package com.pyramid.free.ui

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.pyramid.free.game.GameEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class MainViewModelTest {

    private lateinit var viewModel: MainViewModel

    @Before
    fun setUp() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        app.getSharedPreferences("PyramidGame", Context.MODE_PRIVATE)
            .edit().clear().commit()
        viewModel = MainViewModel(app)
        viewModel.load()
    }

    @Test
    fun initialStateIsDefault() {
        val state = viewModel.uiState()
        assertEquals(1, state.gameNumber)
        assertEquals(0, state.player1Score)
        assertEquals(0, state.player2Score)
        assertEquals(GameEngine.DEFAULT_PLAYER1_NAME, state.player1Name)
        assertEquals(GameEngine.DEFAULT_PLAYER2_NAME, state.player2Name)
        assertEquals(0, state.player1Wins)
        assertEquals(0, state.player2Wins)
        assertTrue(state.isGameStart)
        assertFalse(state.isGameRunning)
    }

    @Test
    fun addAndRemoveBallUpdatesState() {
        val finished = viewModel.addBall(1)
        assertFalse(finished)
        val afterAdd = viewModel.uiState()
        assertEquals(1, afterAdd.player1Score)
        assertFalse(afterAdd.isGameStart)

        assertTrue(viewModel.removeBall(1))
        val afterRemove = viewModel.uiState()
        assertEquals(0, afterRemove.player1Score)
        assertTrue(afterRemove.isGameStart)
    }

    @Test
    fun finishingGameUpdatesWinsAndResetsScores() {
        repeat(GameEngine.BALLS_TO_WIN - 1) { viewModel.addBall(1) }
        val finished = viewModel.addBall(1)

        assertTrue(finished)
        val state = viewModel.uiState()
        assertEquals(2, state.gameNumber)
        assertEquals(0, state.player1Score)
        assertEquals(0, state.player2Score)
        assertEquals(1, state.player1Wins)
        assertEquals(0, state.player2Wins)
    }

    @Test
    fun resetClearsStatsAndGame() {
        repeat(GameEngine.BALLS_TO_WIN) { viewModel.addBall(1) }
        viewModel.resetGame()

        val state = viewModel.uiState()
        assertEquals(1, state.gameNumber)
        assertEquals(0, state.player1Score)
        assertEquals(0, state.player2Score)
        assertEquals(0, state.player1Wins)
        assertEquals(0, state.player2Wins)
        assertTrue(state.isGameRunning)
    }

    @Test
    fun changeNamesPersists() {
        viewModel.changeNames("Alice", "Bob")
        val state = viewModel.uiState()
        assertEquals("Alice", state.player1Name)
        assertEquals("Bob", state.player2Name)

        val app = ApplicationProvider.getApplicationContext<Application>()
        val reloaded = MainViewModel(app)
        reloaded.load()
        assertEquals("Alice", reloaded.uiState().player1Name)
        assertEquals("Bob", reloaded.uiState().player2Name)
    }
}
