package com.pyramid.free.ui.stats

import android.content.Context
import com.pyramid.free.R
import com.pyramid.free.data.StatisticsManager

/**
 * Собирает HTML-диаграммы побед по партиям и по дням для показа в WebView.
 */
object ChartsHtmlBuilder {

    private const val LAST_GAMES_LIMIT = 40

    fun build(
        context: Context,
        statistics: StatisticsManager,
        player1Name: String,
        player2Name: String,
        night: Boolean
    ): String {
        val palette = HtmlPalette.of(night)
        val safePlayer1Name = player1Name.escapeHtml()
        val safePlayer2Name = player2Name.escapeHtml()
        val html = StringBuilder()

        html.append("<html><head><meta charset='UTF-8'><style>")
        html.append("body{font-family:Arial,sans-serif;margin:0;padding:12px;font-size:14px;background:${palette.pageBg};color:${palette.headingColor};}")
        html.append(".chart-block{margin-bottom:24px;}")
        html.append(".chart-title{margin:0 0 8px 0;font-weight:bold;color:${palette.headingColor};}")
        html.append(".chart-hint{font-size:12px;color:${palette.hintColor};margin-bottom:8px;}")
        html.append(".bar-row{display:flex;flex-wrap:wrap;gap:2px;margin-bottom:4px;}")
        html.append(".bar-game{height:24px;min-width:8px;flex:1;border-radius:2px;}")
        html.append(".day-row{display:flex;align-items:center;margin-bottom:6px;}")
        html.append(".day-label{width:52px;flex-shrink:0;font-size:12px;color:${palette.headingColor};}")
        html.append(".day-bars{display:flex;flex:1;height:20px;border-radius:3px;overflow:hidden;}")
        html.append(".day-bar{height:100%;}")
        html.append("</style></head><body style='background:${palette.pageBg};color:${palette.headingColor};'>")

        // График по партиям (последние 40)
        val winsByGame = statistics.getWinsByGame()
        if (winsByGame.isNotEmpty()) {
            val lastGames = winsByGame.takeLast(LAST_GAMES_LIMIT)
            html.append("<div class='chart-block'>")
            html.append("<p class='chart-title'>${context.getString(R.string.chart_by_game_title)}</p>")
            html.append("<p class='chart-hint'>${context.getString(R.string.chart_by_game_hint, safePlayer1Name, safePlayer2Name)}</p>")
            html.append("<div class='bar-row'>")
            for ((_, winner) in lastGames) {
                val color = if (winner == 1) palette.player1Color else palette.player2Color
                html.append("<span class='bar-game' style='background:$color' title='${context.getString(R.string.stats_col_game)}'></span>")
            }
            html.append("</div>")
            html.append("<p class='chart-hint'>${context.getString(R.string.chart_games_range, lastGames.first().first, lastGames.last().first)}</p>")
            html.append("</div>")
        }

        // График по дням
        val winsByDay = statistics.getWinsByDay()
        if (winsByDay.isNotEmpty()) {
            html.append("<div class='chart-block'>")
            html.append("<p class='chart-title'>${context.getString(R.string.chart_by_day_title)}</p>")
            for (day in winsByDay) {
                val total = day.player1Wins + day.player2Wins
                val p1Percent = if (total > 0) (day.player1Wins * 100 / total) else 0
                val p2Percent = if (total > 0) (day.player2Wins * 100 / total) else 0
                html.append("<div class='day-row'>")
                html.append("<span class='day-label'>${day.dayLabel.escapeHtml()}</span>")
                html.append("<div class='day-bars'>")
                if (day.player1Wins > 0) {
                    html.append("<span class='day-bar' style='background:${palette.player1Color};width:${p1Percent}%' title='$safePlayer1Name: ${day.player1Wins}'></span>")
                }
                if (day.player2Wins > 0) {
                    html.append("<span class='day-bar' style='background:${palette.player2Color};width:${p2Percent}%' title='$safePlayer2Name: ${day.player2Wins}'></span>")
                }
                html.append("</div>")
                html.append("<span style='font-size:12px;margin-left:6px;color:${palette.hintColor};'>${day.player1Wins}:${day.player2Wins}</span>")
                html.append("</div>")
            }
            html.append("</div>")
        }

        html.append("</body></html>")
        return html.toString()
    }
}
