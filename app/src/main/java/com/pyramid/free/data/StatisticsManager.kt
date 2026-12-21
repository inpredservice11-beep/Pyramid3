package com.pyramid.free.data

import android.content.SharedPreferences
import com.pyramid.free.game.GameEngine
import com.pyramid.free.game.GameState
import com.pyramid.free.game.GameStats
import java.util.Calendar
import java.util.Locale

/**
 * Менеджер статистики - управляет хранением и загрузкой результатов партий.
 * Предоставляет методы для работы со статистикой игры, сохранения в SharedPreferences
 * и получения различных статистических данных.
 */
class StatisticsManager(private val sharedPreferences: SharedPreferences) {

    private val statsList = mutableListOf<GameStats>() // Список всех результатов партий

    init {
        loadStatsFromPreferences() // Загружаем статистику при инициализации
    }

    /**
     * Получает копию списка всей статистики.
     * @return неизменяемый список всех результатов партий
     */
    fun getStatsList(): List<GameStats> = statsList.toList()

    /**
     * Добавляет результат партии в статистику.
     * Автоматически сохраняет изменения в SharedPreferences.
     * @param gameStats результат партии для сохранения
     */
    fun addGameResult(gameStats: GameStats) {
        statsList.add(gameStats)
        saveStatsToPreferences()
    }

    /**
     * Получает количество побед первого игрока.
     * @return количество партий, выигранных первым игроком
     */
    fun getPlayer1WinsCount(): Int {
        return statsList.count { it.winner == 1 }
    }

    /**
     * Получает количество побед второго игрока.
     * @return количество партий, выигранных вторым игроком
     */
    fun getPlayer2WinsCount(): Int {
        return statsList.count { it.winner == 2 }
    }

    /**
     * Получает общее количество сыгранных партий.
     * @return общее количество завершенных партий
     */
    fun getTotalGamesCount(): Int = statsList.size

    /**
     * Получает среднюю длительность партии.
     * @return среднее время партии в миллисекундах, или 0 если нет данных
     */
    fun getAverageGameDuration(): Long {
        if (statsList.isEmpty()) return 0
        return statsList.sumOf { it.duration } / statsList.size
    }

    /**
     * Получает длительность самой быстрой партии.
     * @return длительность в миллисекундах, или 0 если нет данных
     */
    fun getShortestGameDuration(): Long {
        if (statsList.isEmpty()) return 0
        return statsList.minOf { it.duration }
    }

    /**
     * Получает длительность самой долгой партии.
     * @return длительность в миллисекундах, или 0 если нет данных
     */
    fun getLongestGameDuration(): Long {
        if (statsList.isEmpty()) return 0
        return statsList.maxOf { it.duration }
    }

    /**
     * Получает партию с минимальной длительностью (самая быстрая).
     * @return GameStats или null если нет данных
     */
    fun getShortestGame(): GameStats? = statsList.minByOrNull { it.duration }

    /**
     * Получает партию с максимальной длительностью (самая долгая).
     * @return GameStats или null если нет данных
     */
    fun getLongestGame(): GameStats? = statsList.maxByOrNull { it.duration }

    /**
     * Максимальная серия побед подряд первого игрока.
     */
    fun getPlayer1MaxWinStreak(): Int {
        var max = 0
        var current = 0
        for (stat in statsList) {
            if (stat.winner == 1) {
                current++
                if (current > max) max = current
            } else {
                current = 0
            }
        }
        return max
    }

    /**
     * Максимальная серия побед подряд второго игрока.
     */
    fun getPlayer2MaxWinStreak(): Int {
        var max = 0
        var current = 0
        for (stat in statsList) {
            if (stat.winner == 2) {
                current++
                if (current > max) max = current
            } else {
                current = 0
            }
        }
        return max
    }

    /**
     * Получает последние N партий.
     * @param count количество последних партий для получения
     * @return список последних партий (максимум count элементов)
     */
    fun getLastGames(count: Int): List<GameStats> {
        return statsList.takeLast(count)
    }

    /**
     * Победители по партиям (для графика по партиям).
     * @return список пар (номер партии, победитель: 1 или 2)
     */
    fun getWinsByGame(): List<Pair<Int, Int>> {
        return statsList.map { it.gameNumber to it.winner }
    }

    /**
     * Победы по дням (для графика по дням).
     * @return список DayWins: дата, победы игрока 1, победы игрока 2. Дни без партий не включаются.
     */
    fun getWinsByDay(): List<DayWins> {
        val dayMap = mutableMapOf<Long, Pair<Int, Int>>() // dayStartMillis -> (p1Wins, p2Wins)
        val cal = Calendar.getInstance(Locale.getDefault())
        for (stat in statsList) {
            if (stat.timestamp <= 0) continue // старые записи без даты не учитываем
            val ts = stat.timestamp
            cal.timeInMillis = ts
            cal.set(Calendar.HOUR_OF_DAY, 0)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            val dayStart = cal.timeInMillis
            val (p1, p2) = dayMap.getOrPut(dayStart) { 0 to 0 }
            when (stat.winner) {
                1 -> dayMap[dayStart] = (p1 + 1) to p2
                2 -> dayMap[dayStart] = p1 to (p2 + 1)
            }
        }
        val format = java.text.SimpleDateFormat("d MMM", Locale.getDefault())
        return dayMap.entries
            .sortedBy { it.key }
            .map { (start, wins) -> DayWins(format.format(start), start, wins.first, wins.second) }
    }

    /**
     * Очищает всю статистику.
     * Удаляет все данные о партиях и сохраняет изменения.
     */
    fun clearAllStats() {
        statsList.clear()
        saveStatsToPreferences()
    }

    /**
     * Сохраняет имена игроков в настройках.
     * @param player1Name имя первого игрока
     * @param player2Name имя второго игрока
     */
    fun savePlayerNames(player1Name: String, player2Name: String) {
        sharedPreferences.edit()
            .putString(KEY_PLAYER1_NAME, player1Name)
            .putString(KEY_PLAYER2_NAME, player2Name)
            .apply()
    }

    /**
     * Загружает имена игроков из настроек.
     * @return Pair с именами первого и второго игрока
     */
    fun loadPlayerNames(): Pair<String, String> {
        val player1Name = sharedPreferences.getString(KEY_PLAYER1_NAME, GameEngine.DEFAULT_PLAYER1_NAME)
            ?: GameEngine.DEFAULT_PLAYER1_NAME
        val player2Name = sharedPreferences.getString(KEY_PLAYER2_NAME, GameEngine.DEFAULT_PLAYER2_NAME)
            ?: GameEngine.DEFAULT_PLAYER2_NAME
        return Pair(player1Name, player2Name)
    }

    /**
     * Сохраняет статистику в SharedPreferences в формате JSON.
     * При ошибке сериализации выводит stack trace.
     */
    private fun saveStatsToPreferences() {
        try {
            val jsonArray = org.json.JSONArray()
            statsList.forEach { stat ->
                val jsonObject = org.json.JSONObject().apply {
                    put("gameNumber", stat.gameNumber)
                    put("player1Balls", stat.player1Balls)
                    put("player2Balls", stat.player2Balls)
                    put("duration", stat.duration)
                    put("winner", stat.winner)
                    put("timestamp", stat.timestamp)
                }
                jsonArray.put(jsonObject)
            }

            sharedPreferences.edit()
                .putString(KEY_GAME_STATS, jsonArray.toString())
                .apply()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /**
     * Загружает статистику из SharedPreferences.
     * При ошибке десериализации очищает список и выводит stack trace.
     */
    private fun loadStatsFromPreferences() {
        try {
            val statsJson = sharedPreferences.getString(KEY_GAME_STATS, "[]") ?: "[]"
            val jsonArray = org.json.JSONArray(statsJson)

            statsList.clear()
            for (i in 0 until jsonArray.length()) {
                val jsonObject = jsonArray.getJSONObject(i)
                val stat = GameStats(
                    gameNumber = jsonObject.getInt("gameNumber"),
                    player1Balls = jsonObject.getInt("player1Balls"),
                    player2Balls = jsonObject.getInt("player2Balls"),
                    duration = jsonObject.getLong("duration"),
                    winner = jsonObject.getInt("winner"),
                    timestamp = jsonObject.optLong("timestamp", 0L)
                )
                statsList.add(stat)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            statsList.clear()
        }
    }

    /**
     * Сохраняет состояние игры в SharedPreferences.
     * @param gameState текущее состояние игры для сохранения
     */
    fun saveGameState(gameState: GameState) {
        sharedPreferences.edit()
            .putInt(KEY_GAME_NUMBER, gameState.gameNumber)
            .putInt(KEY_PLAYER1_SCORE, gameState.player1Score)
            .putInt(KEY_PLAYER2_SCORE, gameState.player2Score)
            .putInt(KEY_STARTING_PLAYER, gameState.startingPlayer)
            .putInt(KEY_LAST_STARTING_PLAYER, gameState.lastStartingPlayer)
            .putLong(KEY_GAME_START_TIME, gameState.gameStartTime)
            .putBoolean(KEY_IS_GAME_RUNNING, gameState.isGameRunning)
            .apply()
    }

    /**
     * Загружает состояние игры из SharedPreferences.
     * @return GameState если данные найдены, null в противном случае
     */
    fun loadGameState(): GameState? {
        val gameNumber = sharedPreferences.getInt(KEY_GAME_NUMBER, 1)
        val player1Score = sharedPreferences.getInt(KEY_PLAYER1_SCORE, 0)
        val player2Score = sharedPreferences.getInt(KEY_PLAYER2_SCORE, 0)
        val startingPlayer = sharedPreferences.getInt(KEY_STARTING_PLAYER, 1)
        val lastStartingPlayer = sharedPreferences.getInt(KEY_LAST_STARTING_PLAYER, 1)
        val gameStartTime = sharedPreferences.getLong(KEY_GAME_START_TIME, 0)
        val isGameRunning = sharedPreferences.getBoolean(KEY_IS_GAME_RUNNING, false)

        return GameState(
            gameNumber, player1Score, player2Score,
            startingPlayer, lastStartingPlayer, gameStartTime, isGameRunning
        )
    }
}
