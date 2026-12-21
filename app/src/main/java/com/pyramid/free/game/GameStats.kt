package com.pyramid.free.game

/**
 * Модель данных для хранения статистики одной партии.
 * Содержит информацию о результате игры, которая сохраняется в истории.
 */
data class GameStats(
    val gameNumber: Int,
    val player1Balls: Int,
    val player2Balls: Int,
    val duration: Long,
    val winner: Int,
    val timestamp: Long = 0L // Время окончания партии (мс), 0 = старые данные
)
