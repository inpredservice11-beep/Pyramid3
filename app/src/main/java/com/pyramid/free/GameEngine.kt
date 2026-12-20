package com.pyramid.free

/**
 * Движок игры - управляет всей логикой игрового процесса.
 * Отвечает за состояние игры, управление шарами игроков,
 * определение победителя и управление таймером.
 */
class GameEngine {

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
    var player1Name = "Андрей" // Имя первого игрока
    var player2Name = "Олег" // Имя второго игрока

    // Состояние таймера
    var gameStartTime: Long = 0 // Время начала партии в миллисекундах
    var isGameRunning = false // Флаг, указывающий, запущена ли игра

    /**
     * Начинает новую партию.
     * Сбрасывает счетчики, чередует начинающего игрока и запускает таймер.
     */
    fun startNewGame() {
        // Сохранить статистику предыдущей игры (делается в StatisticsManager)

        // Сбросить счетчики
        player1Score = 0
        player2Score = 0

        // Чередовать начинающего игрока
        lastStartingPlayer = startingPlayer
        startingPlayer = if (startingPlayer == 1) 2 else 1

        // Запустить таймер
        gameStartTime = System.currentTimeMillis()
        isGameRunning = true
    }

    /**
     * Добавляет шар указанному игроку.
     * @param player Номер игрока (1 или 2)
     * @return true если шар был добавлен, false если достигнут максимум (8 шаров)
     */
    fun addBall(player: Int): Boolean {
        return when (player) {
            1 -> {
                if (player1Score < 8) {
                    player1Score++
                    true
                } else false
            }
            2 -> {
                if (player2Score < 8) {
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
            player1Score >= 8 -> 1
            player2Score >= 8 -> 2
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
            System.currentTimeMillis() - gameStartTime
        } else 0
    }

    /**
     * Получает длительность партии в формате "ММ:СС".
     * @return отформатированная строка времени
     */
    fun getFormattedDuration(): String {
        val duration = getGameDuration()
        val minutes = (duration / 1000 / 60).toInt()
        val seconds = (duration / 1000 % 60).toInt()
        return String.format("%02d:%02d", minutes, seconds)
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

/**
 * Модель данных для сохранения состояния игры.
 * Содержит все необходимые данные для восстановления игры после перезапуска приложения.
 */
data class GameState(
    val gameNumber: Int, // Номер текущей партии
    val player1Score: Int, // Счет первого игрока
    val player2Score: Int, // Счет второго игрока
    val startingPlayer: Int, // Игрок, начинающий следующую партию
    val lastStartingPlayer: Int, // Последний игрок, начинавший игру
    val gameStartTime: Long, // Время начала партии
    val isGameRunning: Boolean // Флаг активности игры
)
