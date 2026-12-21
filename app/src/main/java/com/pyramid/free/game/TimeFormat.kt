package com.pyramid.free.game

import java.util.Locale

/**
 * Форматирование длительности партии.
 */
object TimeFormat {

    /** Формат "ММ:СС" для таймера, например "01:05". */
    fun timer(ms: Long): String {
        val totalSeconds = ms.coerceAtLeast(0) / 1000
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        return String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }

    /** Короткий формат "М:СС" для статистики, например "1:05". */
    fun short(ms: Long): String {
        val totalSeconds = ms.coerceAtLeast(0) / 1000
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        return String.format(Locale.US, "%d:%02d", minutes, seconds)
    }
}
