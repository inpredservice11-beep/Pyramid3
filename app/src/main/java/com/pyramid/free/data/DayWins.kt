package com.pyramid.free.data

/**
 * Победы по дням для графика.
 */
data class DayWins(
    val dayLabel: String,
    val dayStartMillis: Long,
    val player1Wins: Int,
    val player2Wins: Int
)
