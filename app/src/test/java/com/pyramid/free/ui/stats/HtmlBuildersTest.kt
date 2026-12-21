package com.pyramid.free.ui.stats

import android.content.Context
import com.pyramid.free.data.StatisticsManager
import com.pyramid.free.game.GameStats
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class HtmlBuildersTest {

    private lateinit var context: Context
    private lateinit var statistics: StatisticsManager

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        statistics = StatisticsManager(
            context.getSharedPreferences("html_test", Context.MODE_PRIVATE).also {
                it.edit().clear().commit()
            }
        )
    }

    private fun game(
        number: Int,
        p1: Int,
        p2: Int,
        duration: Long,
        winner: Int,
        timestamp: Long = 0L
    ) = GameStats(number, p1, p2, duration, winner, timestamp)

    @Test
    fun paletteHasDistinctLightAndDarkBackgrounds() {
        val light = HtmlPalette.of(false)
        val dark = HtmlPalette.of(true)
        assertEquals("#FFFFFF", light.pageBg)
        assertEquals("#121212", dark.pageBg)
        assertEquals("#333333", light.textColor)
        assertEquals("#F2F2F2", dark.textColor)
        assertFalse(light == dark)
    }

    @Test
    fun escapeHtmlHandlesSpecialCharacters() {
        assertEquals("&lt;b&gt;A &amp; B&lt;/b&gt;", "<b>A & B</b>".escapeHtml())
        assertEquals("&quot;x&quot; &#39;y&#39;", "\"x\" 'y'".escapeHtml())
    }

    @Test
    fun statsHtmlContainsRowsSummaryAndThemeColors() {
        statistics.addGameResult(game(1, 8, 3, 65_000, 1))
        statistics.addGameResult(game(2, 4, 8, 120_000, 2))

        val lightHtml = StatsHtmlBuilder.build(context, statistics, "Андрей", "Олег", night = false)
        val darkHtml = StatsHtmlBuilder.build(context, statistics, "Андрей", "Олег", night = true)

        assertTrue(lightHtml.contains("background: #FFFFFF"))
        assertTrue(darkHtml.contains("background: #121212"))
        assertTrue(lightHtml.contains("1:05"))
        assertTrue(lightHtml.contains("2:00"))
        assertTrue(lightHtml.contains("Андрей"))
        assertTrue(lightHtml.contains("Олег"))
        assertTrue(lightHtml.contains("Итого по партиям"))
        // Победитель подсвечивается, итог по победам — 1:1
        assertTrue(lightHtml.contains("<b><font color='#4CAF50'>8</font></b>"))
        assertTrue(darkHtml.contains("<b><font color='#81C784'>8</font></b>"))
    }

    @Test
    fun statsHtmlEscapesPlayerNames() {
        statistics.addGameResult(game(1, 8, 0, 1_000, 1))
        val html = StatsHtmlBuilder.build(context, statistics, "<b>Иван</b>", "O'X", night = false)
        assertTrue(html.contains("&lt;b&gt;Иван&lt;/b&gt;"))
        assertTrue(html.contains("O&#39;X"))
        assertFalse(html.contains("<b>Иван</b>"))
    }

    @Test
    fun statsHtmlWithoutAverageSkipsIt() {
        statistics.addGameResult(game(1, 8, 0, 1_000, 1))
        val html = StatsHtmlBuilder.build(context, statistics, "A", "B", night = false)
        assertTrue(html.contains("Средняя длительность партии"))
        assertTrue(html.contains("Серия побед A: 1"))
    }

    @Test
    fun chartsHtmlRendersBarsAndDaySummary() {
        val day = 1_700_000_000_000L
        statistics.addGameResult(game(1, 8, 0, 1_000, 1, day))
        statistics.addGameResult(game(2, 0, 8, 1_000, 2, day))

        val lightHtml = ChartsHtmlBuilder.build(context, statistics, "Андрей", "Олег", night = false)
        val darkHtml = ChartsHtmlBuilder.build(context, statistics, "Андрей", "Олег", night = true)

        assertTrue(lightHtml.contains("background:#FFFFFF"))
        assertTrue(darkHtml.contains("background:#121212"))
        assertTrue(lightHtml.contains("bar-game"))
        assertTrue(lightHtml.contains("width:50%"))
        assertTrue(lightHtml.contains("Партии: 1 – 2"))
        assertTrue(darkHtml.contains("title='Андрей: 1'"))
        assertTrue(darkHtml.contains("title='Олег: 1'"))
    }

    @Test
    fun chartsHtmlEscapesPlayerNames() {
        statistics.addGameResult(game(1, 8, 0, 1_000, 1, 1_700_000_000_000L))
        val html = ChartsHtmlBuilder.build(context, statistics, "<A>", "B&W", night = false)
        assertTrue(html.contains("&lt;A&gt;"))
        assertTrue(html.contains("B&amp;W"))
        assertFalse(html.contains("<A>"))
    }

    @Test
    fun buildersHandleEmptyStats() {
        val statsHtml = StatsHtmlBuilder.build(context, statistics, "A", "B", night = false)
        val chartsHtml = ChartsHtmlBuilder.build(context, statistics, "A", "B", night = false)
        assertTrue(statsHtml.contains("<table>"))
        assertFalse(statsHtml.contains("class='bar-game'"))
        assertFalse(chartsHtml.contains("class='bar-game'"))
        assertFalse(chartsHtml.contains("class='day-row'"))
        assertTrue(chartsHtml.contains("</body></html>"))
    }
}
