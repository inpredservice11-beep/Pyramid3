package com.pyramid.free.ui.stats

import android.content.Context
import com.pyramid.free.R
import com.pyramid.free.data.StatisticsManager
import com.pyramid.free.game.TimeFormat

/**
 * Собирает HTML-таблицу статистики последних партий для показа в WebView.
 */
object StatsHtmlBuilder {

    private const val LAST_GAMES_LIMIT = 20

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
        html.append("body { font-family: Arial, sans-serif; margin: 0; padding: 10px; background: ${palette.pageBg}; color: ${palette.textColor}; }")
        html.append("table { border-collapse: collapse; width: 100%; }")
        html.append("td, th { border: 1px solid ${palette.borderColor}; padding: 8px; text-align: center; color: ${palette.textColor}; }")
        html.append("</style></head><body style='background:${palette.pageBg}; color:${palette.textColor};'>")

        // Расширенная статистика
        html.append("<div style='margin-bottom: 16px; padding: 12px; background: ${palette.cardBg}; border-radius: 8px;'>")
        html.append("<h4 style='margin: 0 0 10px 0; color: ${palette.headingColor};'>${context.getString(R.string.stats_extended_title)}</h4>")
        val avgMs = statistics.getAverageGameDuration()
        if (avgMs > 0) {
            html.append("<p style='margin: 4px 0; font-size: 14px;'>${context.getString(R.string.stats_avg_duration, TimeFormat.short(avgMs))}</p>")
        }
        statistics.getShortestGame()?.let { game ->
            html.append("<p style='margin: 4px 0; font-size: 14px;'>${context.getString(R.string.stats_shortest_game, TimeFormat.short(game.duration), game.gameNumber)}</p>")
        }
        statistics.getLongestGame()?.let { game ->
            html.append("<p style='margin: 4px 0; font-size: 14px;'>${context.getString(R.string.stats_longest_game, TimeFormat.short(game.duration), game.gameNumber)}</p>")
        }
        val streak1 = statistics.getPlayer1MaxWinStreak()
        val streak2 = statistics.getPlayer2MaxWinStreak()
        if (streak1 > 0) {
            html.append("<p style='margin: 4px 0; font-size: 14px;'>${context.getString(R.string.stats_win_streak, safePlayer1Name, streak1)}</p>")
        }
        if (streak2 > 0) {
            html.append("<p style='margin: 4px 0; font-size: 14px;'>${context.getString(R.string.stats_win_streak, safePlayer2Name, streak2)}</p>")
        }
        html.append("</div>")

        html.append("<h3 style='text-align: center; margin-bottom: 10px; color: ${palette.headingColor};'>${context.getString(R.string.stats_table_title)}</h3>")
        html.append("<table>")
        html.append("<tr style='background-color: ${palette.tableHeaderBg};'>")
        html.append("<th style='padding: 8px; text-align: center; font-weight: bold; width: 15%;'>${context.getString(R.string.stats_col_game)}</th>")
        html.append("<th style='padding: 8px; text-align: center; font-weight: bold; width: 25%;'>${context.getString(R.string.stats_col_time)}</th>")
        html.append("<th style='padding: 8px; text-align: center; font-weight: bold; width: 30%;'>$safePlayer1Name</th>")
        html.append("<th style='padding: 8px; text-align: center; font-weight: bold; width: 30%;'>$safePlayer2Name</th>")
        html.append("</tr>")

        for (stats in statistics.getLastGames(LAST_GAMES_LIMIT)) {
            val player1Text = if (stats.winner == 1) {
                "<b><font color='${palette.winColor}'>${stats.player1Balls}</font></b>"
            } else {
                stats.player1Balls.toString()
            }
            val player2Text = if (stats.winner == 2) {
                "<b><font color='${palette.winColor}'>${stats.player2Balls}</font></b>"
            } else {
                stats.player2Balls.toString()
            }
            val rowBg = if (stats.gameNumber % 2 == 0) palette.rowEvenBg else palette.rowOddBg

            html.append("<tr style='background-color: $rowBg;'>")
            html.append("<td style='padding: 8px; text-align: center;'>${stats.gameNumber}</td>")
            html.append("<td style='padding: 8px; text-align: center;'>${TimeFormat.short(stats.duration)}</td>")
            html.append("<td style='padding: 8px; text-align: center;'>$player1Text</td>")
            html.append("<td style='padding: 8px; text-align: center;'>$player2Text</td>")
            html.append("</tr>")
        }

        // Итоговая строка
        html.append("<tr style='background-color: ${palette.summaryBg}; font-weight: bold;'>")
        html.append("<td colspan='2' style='padding: 8px; text-align: center; border-top: 2px solid ${palette.borderColor};'>${context.getString(R.string.stats_total_row)}</td>")
        html.append("<td style='padding: 8px; text-align: center; border-top: 2px solid ${palette.borderColor};'>${statistics.getPlayer1WinsCount()}</td>")
        html.append("<td style='padding: 8px; text-align: center; border-top: 2px solid ${palette.borderColor};'>${statistics.getPlayer2WinsCount()}</td>")
        html.append("</tr>")

        html.append("</table></body></html>")
        return html.toString()
    }
}
