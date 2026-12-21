package com.pyramid.free.ui

/**
 * Неизменяемый снимок состояния главного экрана для отрисовки UI.
 */
data class MainUiState(
    val gameNumber: Int,
    val player1Score: Int,
    val player2Score: Int,
    val player1Name: String,
    val player2Name: String,
    val player1Wins: Int,
    val player2Wins: Int,
    val startingPlayer: Int,
    val isGameRunning: Boolean
) {
    val isGameStart: Boolean get() = player1Score == 0 && player2Score == 0
}
