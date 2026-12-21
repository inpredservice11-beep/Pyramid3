package com.pyramid.free.game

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
    val gameStartTime: Long, // Время начала партии (epoch-миллисекунды)
    val isGameRunning: Boolean // Флаг активности игры
)
