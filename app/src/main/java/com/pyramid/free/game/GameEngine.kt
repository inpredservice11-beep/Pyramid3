package com.pyramid.free.game

import android.os.SystemClock

/**
 * Движок игры - управляет всей логикой игрового процесса.
 * Отвечает за состояние игры, управление шарами игроков,
 * определение победителя и управление таймером.
 *
 * Время для расчёта длительности берётся из [SystemClock.elapsedRealtime]
 * (монотонные часы, не зависящие от перевода системного времени);
 * метка начала партии в epoch-миллисекундах сохраняется только для восстановления.
 */
class GameEngine(
    private val elapsedRealtime: () -> Long = { SystemClock.elapsedRealtime() },
    private val currentTimeMillis: () -> Long = { System.currentTimeMillis() }
) {

    companion object {
        /** Количество шаров, необходимое для победы в партии. */
        const val BALLS_TO_WIN = 8

        /** Имена игроков по умолчанию. */
        const val DEFAULT_PLAYER1_NAME = "Андрей"
        const val DEFAULT_PLAYER2_NAME = "Олег"
    }

    // Состояние игры
    var currentGameNumber = 1
        private set // Номер текущей партии (доступен только для чтения извне)
    var player1Score = 0
        private set // Счет первого игрока (доступен только для чтения извне)
    var player2Score = 0
        private set // Счет второго игрока (доступен только для чтения извне)
    var startingPlayer = 1 // Чередуется между партиями
        private set // Игрок, начинающий партию (доступен только для чтения извне)
    var lastStartingPlayer = 1 // Последний игрок, начинавший игру (для чередования при сбросе)

    // Имена игроков
    var player1Name = DEFAULT_PLAYER1_NAME // Имя первого игрока
    var player2Name = DEFAULT_PLAYER2_NAME // Имя второго игрока

    // Состояние таймера
    var gameStartTime: Long = 0 // Время начала партии в epoch-миллисекундах (для сохранения)
        private set
    private var gameStartElapsed: Long = 0 // Показание elapsedRealtime на момент начала партии
    var isGameRunning = false // Флаг, указывающий, запущена ли игра

    /**
     * Начинает новую партию.
     * Сбрасывает счетчики, чередует начинающего игрока и запускает таймер.
     */
    fun startNewGame() {
        // Сбросить счетчики
        player1Score = 0
        player2Score = 0

        // Чередовать начинающего игрока
        lastStartingPlayer = startingPlayer
        startingPlayer = if (startingPlayer == 1) 2 else 1

        // Запустить таймер
        startTimer()
        isGameRunning = true
    }

    /**
     * Запускает таймер с текущего момента, если он ещё не запущен.
     */
    fun ensureTimerStarted() {
        if (gameStartTime == 0L) {
            startTimer()
        }
    }

    /**
     * Сбрасывает отметки таймера, не меняя флаг [isGameRunning].
     */
    fun resetTimer() {
        gameStartTime = 0
        gameStartElapsed = 0
    }

    /**
     * Восстанавливает таймер по сохранённой epoch-метке начала партии.
     * Длительность учитывает время, прошедшее с момента старта партии.
     */
    fun restoreTimer(savedStartEpochMillis: Long) {
        gameStartTime = savedStartEpochMillis
        gameStartElapsed = if (savedStartEpochMillis > 0) {
            val alreadyElapsed = (currentTimeMillis() - savedStartEpochMillis).coerceAtLeast(0)
            elapsedRealtime() - alreadyElapsed
        } else {
            // Нет сохранённой метки — отсчёт начнётся с текущего момента.
            elapsedRealtime()
        }
    }

    private fun startTimer() {
        gameStartTime = currentTimeMillis()
        gameStartElapsed = elapsedRealtime()
    }

    /**
     * Добавляет шар указанному игроку.
     * @param player Номер игрока (1 или 2)
     * @return true если шар был добавлен, false если достигнут максимум (8 шаров)
     */
    fun addBall(player: Int): Boolean {
        return when (player) {
            1 -> {
                if (player1Score < BALLS_TO_WIN) {
                    player1Score++
                    true
                } else false
            }
            2 -> {
                if (player2Score < BALLS_TO_WIN) {
                    player2Score++
                    true
                } else false
            }
            else -> false
        }
    }

    /**
     * Убирает шар у указанного игрока.
     * @param player Номер игрока (1 или 2)
     * @return true если шар был убран, false если шаров уже 0
     */
    fun removeBall(player: Int): Boolean {
        return when (player) {
            1 -> {
                if (player1Score > 0) {
                    player1Score--
                    true
                } else false
            }
            2 -> {
                if (player2Score > 0) {
                    player2Score--
                    true
                } else false
            }
            else -> false
        }
    }

    /**
     * Определяет победителя текущей партии.
     * @return 1 если победил первый игрок, 2 если второй, 0 если победителя нет
     */
    fun getWinner(): Int {
        return when {
            player1Score >= BALLS_TO_WIN -> 1
            player2Score >= BALLS_TO_WIN -> 2
            else -> 0 // Победителя еще нет
        }
    }

    /**
     * Проверяет, завершена ли текущая партия.
     * @return true если партия окончена (кто-то набрал 8 шаров)
     */
    fun isGameFinished(): Boolean {
        return getWinner() != 0
    }

    /**
     * Получает длительность текущей партии в миллисекундах.
     * @return длительность партии или 0 если игра не запущена
     */
    fun getGameDuration(): Long {
        return if (isGameRunning) {
            (elapsedRealtime() - gameStartElapsed).coerceAtLeast(0)
        } else 0
    }

    /**
     * Получает длительность партии в формате "ММ:СС".
     * @return отформатированная строка времени
     */
    fun getFormattedDuration(): String {
        return TimeFormat.timer(getGameDuration())
    }

    /**
     * Полностью сбрасывает состояние игры.
     * Используется при нажатии кнопки "Сбросить игру".
     */
    fun resetGame() {
        currentGameNumber = 1
        player1Score = 0
        player2Score = 0
        // Чередовать начального игрока при сбросе игры
        startingPlayer = if (lastStartingPlayer == 1) 2 else 1
        lastStartingPlayer = startingPlayer
        isGameRunning = false
        resetTimer()
    }

    /**
     * Переходит к следующей партии.
     * Увеличивает номер партии и начинает новую игру.
     */
    fun nextGame() {
        currentGameNumber++
        startNewGame()
    }

    /**
     * Загружает состояние игры из сохраненных данных.
     * @param gameNumber Номер партии
     * @param p1Score Счет первого игрока
     * @param p2Score Счет второго игрока
     * @param startingPlayer Начинающий игрок
     */
    fun loadGameState(gameNumber: Int, p1Score: Int, p2Score: Int, startingPlayer: Int) {
        this.currentGameNumber = gameNumber
        this.player1Score = p1Score
        this.player2Score = p2Score
        this.startingPlayer = startingPlayer
        // lastStartingPlayer будет установлен отдельно в MainActivity
    }

    /**
     * Сохраняет текущее состояние игры.
     * @return объект GameState с текущими данными
     */
    fun saveGameState(): GameState {
        return GameState(
            currentGameNumber,
            player1Score,
            player2Score,
            startingPlayer,
            lastStartingPlayer,
            gameStartTime,
            isGameRunning
        )
    }
}
