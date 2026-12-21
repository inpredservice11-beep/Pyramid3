package com.pyramid.free.ui.stats

/**
 * Цветовая палитра HTML-отчётов (статистика и графики) для светлой и тёмной темы.
 */
data class HtmlPalette(
    val pageBg: String,
    val textColor: String,
    val cardBg: String,
    val headingColor: String,
    val tableHeaderBg: String,
    val rowEvenBg: String,
    val rowOddBg: String,
    val summaryBg: String,
    val borderColor: String,
    val winColor: String,
    val hintColor: String,
    val player1Color: String,
    val player2Color: String
) {
    companion object {
        fun of(night: Boolean): HtmlPalette = if (night) {
            HtmlPalette(
                pageBg = "#121212",
                textColor = "#F2F2F2",
                cardBg = "#2A2A2A",
                headingColor = "#F2F2F2",
                tableHeaderBg = "#3A3A3A",
                rowEvenBg = "#1E1E1E",
                rowOddBg = "#252525",
                summaryBg = "#3A3A3A",
                borderColor = "#666666",
                winColor = "#81C784",
                hintColor = "#B3B3B3",
                player1Color = "#1976D2",
                player2Color = "#FF6D00"
            )
        } else {
            HtmlPalette(
                pageBg = "#FFFFFF",
                textColor = "#333333",
                cardBg = "#F5F5F5",
                headingColor = "#333333",
                tableHeaderBg = "#F0F0F0",
                rowEvenBg = "#FAFAFA",
                rowOddBg = "#FFFFFF",
                summaryBg = "#E0E0E0",
                borderColor = "#000000",
                winColor = "#4CAF50",
                hintColor = "#666666",
                player1Color = "#1976D2",
                player2Color = "#FF6D00"
            )
        }
    }
}

/**
 * Экранирование текста (имён игроков и т.п.) перед вставкой в HTML.
 */
internal fun String.escapeHtml(): String = buildString(length) {
    for (ch in this@escapeHtml) {
        when (ch) {
            '&' -> append("&amp;")
            '<' -> append("&lt;")
            '>' -> append("&gt;")
            '"' -> append("&quot;")
            '\'' -> append("&#39;")
            else -> append(ch)
        }
    }
}
