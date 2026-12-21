package com.pyramid.free.data

import android.content.Context
import android.content.SharedPreferences
import com.pyramid.free.game.GameEngine
import com.pyramid.free.game.GameState
import com.pyramid.free.game.GameStats
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class StatisticsManagerTest {

    private lateinit var prefs: SharedPreferences

    @Before
    fun setUp() {
        val context: Context = RuntimeEnvironment.getApplication()
        prefs = context.getSharedPreferences("test_stats", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
    }

    private fun stat(
        number: Int,
        p1: Int,
        p2: Int,
        duration: Long,
        winner: Int,
        timestamp: Long = 0L
    ) = GameStats(number, p1, p2, duration, winner, timestamp)

    @Test
    fun emptyStatsHaveZeroValues() {
        val manager = StatisticsManager(prefs)
        assertTrue(manager.getStatsList().isEmpty())
        assertEquals(0, manager.getTotalGamesCount())
        assertEquals(0L, manager.getAverageGameDuration())
        assertEquals(0L, manager.getShortestGameDuration())
        assertEquals(0L, manager.getLongestGameDuration())
        assertNull(manager.getShortestGame())
        assertNull(manager.getLongestGame())
        assertEquals(0, manager.getPlayer1MaxWinStreak())
        assertEquals(0, manager.getPlayer2MaxWinStreak())
    }

    @Test
    fun addGameResultUpdatesAggregates() {
        val manager = StatisticsManager(prefs)
        manager.addGameResult(stat(1, 8, 3, 60_000, 1))
        manager.addGameResult(stat(2, 4, 8, 120_000, 2))
        manager.addGameResult(stat(3, 8, 5, 30_000, 1))

        assertEquals(3, manager.getTotalGamesCount())
        assertEquals(2, manager.getPlayer1WinsCount())
        assertEquals(1, manager.getPlayer2WinsCount())
        assertEquals(70_000L, manager.getAverageGameDuration())
        assertEquals(30_000L, manager.getShortestGameDuration())
        assertEquals(120_000L, manager.getLongestGameDuration())
        assertEquals(3, manager.getShortestGame()?.gameNumber)
        assertEquals(2, manager.getLongestGame()?.gameNumber)
    }

    @Test
    fun getLastGamesReturnsTailInOrder() {
        val manager = StatisticsManager(prefs)
        for (i in 1..25) {
            manager.addGameResult(stat(i, 8, 0, 1_000L * i, 1))
        }

        val last = manager.getLastGames(20)
        assertEquals(20, last.size)
        assertEquals(6, last.first().gameNumber)
        assertEquals(25, last.last().gameNumber)
    }

    @Test
    fun winStreaksAreCalculated() {
        val manager = StatisticsManager(prefs)
        val winners = listOf(1, 1, 2, 1, 1, 1, 2, 2, 2, 2, 1)
        winners.forEachIndexed { index, winner ->
            manager.addGameResult(stat(index + 1, 0, 0, 1_000, winner))
        }

        assertEquals(3, manager.getPlayer1MaxWinStreak())
        assertEquals(4, manager.getPlayer2MaxWinStreak())
    }

    @Test
    fun statsSurviveNewManagerInstance() {
        val first = StatisticsManager(prefs)
        first.addGameResult(stat(1, 8, 2, 45_000, 1, 1_700_000_000_000L))
        first.addGameResult(stat(2, 3, 8, 90_000, 2, 1_700_000_100_000L))

        val second = StatisticsManager(prefs)
        assertEquals(first.getStatsList(), second.getStatsList())
        assertEquals(2, second.getTotalGamesCount())
    }

    @Test
    fun corruptedStatsJsonIsIgnored() {
        prefs.edit().putString("game_stats", "{not a json").commit()
        val manager = StatisticsManager(prefs)
        assertTrue(manager.getStatsList().isEmpty())
    }

    @Test
    fun clearAllStatsRemovesResultsPermanently() {
        val manager = StatisticsManager(prefs)
        manager.addGameResult(stat(1, 8, 0, 1_000, 1))
        manager.clearAllStats()

        assertTrue(manager.getStatsList().isEmpty())
        assertTrue(StatisticsManager(prefs).getStatsList().isEmpty())
    }

    @Test
    fun playerNamesRoundTripAndDefaults() {
        val manager = StatisticsManager(prefs)
        assertEquals(GameEngine.DEFAULT_PLAYER1_NAME to GameEngine.DEFAULT_PLAYER2_NAME, manager.loadPlayerNames())

        manager.savePlayerNames("Иван", "Пётр")
        assertEquals("Иван" to "Пётр", StatisticsManager(prefs).loadPlayerNames())
    }

    @Test
    fun gameStateRoundTrip() {
        val manager = StatisticsManager(prefs)
        val state = GameState(
            gameNumber = 5,
            player1Score = 3,
            player2Score = 7,
            startingPlayer = 2,
            lastStartingPlayer = 1,
            gameStartTime = 1_700_000_000_000L,
            isGameRunning = true
        )
        manager.saveGameState(state)
        assertEquals(state, StatisticsManager(prefs).loadGameState())
    }

    @Test
    fun winsByGameMatchesStatsOrder() {
        val manager = StatisticsManager(prefs)
        manager.addGameResult(stat(1, 8, 0, 1_000, 1))
        manager.addGameResult(stat(2, 0, 8, 1_000, 2))

        assertEquals(listOf(1 to 1, 2 to 2), manager.getWinsByGame())
    }

    @Test
    fun winsByDayGroupsByCalendarDayAndSkipsOldRecords() {
        val manager = StatisticsManager(prefs)
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 20, 10, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val day1Morning = cal.timeInMillis
        cal.add(Calendar.HOUR_OF_DAY, 5)
        val day1Evening = cal.timeInMillis
        cal.add(Calendar.DAY_OF_YEAR, 1)
        val day2 = cal.timeInMillis

        manager.addGameResult(stat(1, 8, 0, 1_000, 1, day1Morning))
        manager.addGameResult(stat(2, 0, 8, 1_000, 2, day1Evening))
        manager.addGameResult(stat(3, 8, 0, 1_000, 1, day2))
        manager.addGameResult(stat(4, 8, 0, 1_000, 1, 0L)) // старые данные без даты

        val byDay = manager.getWinsByDay()
        assertEquals(2, byDay.size)
        assertTrue(byDay[0].dayStartMillis < byDay[1].dayStartMillis)
        assertEquals(1, byDay[0].player1Wins)
        assertEquals(1, byDay[0].player2Wins)
        assertEquals(1, byDay[1].player1Wins)
        assertEquals(0, byDay[1].player2Wins)
        assertTrue(byDay[0].dayLabel.isNotBlank())
    }
}
