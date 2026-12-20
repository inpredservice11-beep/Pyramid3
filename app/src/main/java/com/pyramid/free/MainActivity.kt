package com.pyramid.free

import android.content.SharedPreferences
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.webkit.WebView
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

/**
 * Главная активность приложения "Свободная пирамида".
 * Управляет пользовательским интерфейсом и координирует работу
 * GameEngine и StatisticsManager для обеспечения игрового процесса.
 */
class MainActivity : AppCompatActivity() {

    companion object {
        private const val PREF_LAYOUT_TYPE = "layout_type"
        private const val LAYOUT_DEFAULT = "default"
        private const val LAYOUT_ALTERNATIVE = "alternative"
    }

    // Элементы пользовательского интерфейса
    private lateinit var toolbar: androidx.appcompat.widget.Toolbar // Панель инструментов
    private lateinit var gameNumberText: TextView // Текст с номером текущей партии
    private lateinit var gameTimerText: TextView // Таймер партии
    private lateinit var player1TurnIndicator: TextView // Индикатор хода первого игрока
    private lateinit var player2TurnIndicator: TextView // Индикатор хода второго игрока
    private lateinit var player1Name: TextView // Имя первого игрока
    private lateinit var player1Score: TextView // Счет первого игрока
    private lateinit var player1Wins: TextView // Количество побед первого игрока
    private lateinit var player1AddBall: Button // Кнопка добавления шара первому игроку
    private lateinit var player1RemoveBall: Button // Кнопка удаления шара у первого игрока
    private lateinit var player2Name: TextView // Имя второго игрока
    private lateinit var player2Score: TextView // Счет второго игрока
    private lateinit var player2AddBall: Button // Кнопка добавления шара второму игроку
    private lateinit var player2RemoveBall: Button // Кнопка удаления шара у второго игрока

    // Шары игроков
    private lateinit var player1Balls: Array<ImageView?> // Массив шаров первого игрока
    private lateinit var player2Balls: Array<ImageView?> // Массив шаров второго игрока

    // Компоненты приложения
    private lateinit var sharedPreferences: SharedPreferences // Настройки приложения
    private lateinit var gameEngine: GameEngine // Движок игры
    private lateinit var statisticsManager: StatisticsManager // Менеджер статистики

    // Таймер
    private var timerHandler = Handler(Looper.getMainLooper()) // Обработчик таймера
    private var timerRunnable: Runnable? = null // Задача обновления таймера

    /**
     * Создание активности. Инициализирует все компоненты и восстанавливает состояние.
     */
    override fun onCreate(savedInstanceState: Bundle?) {
        try {
            super.onCreate(savedInstanceState)

            // Инициализация SharedPreferences для хранения настроек
            sharedPreferences = getSharedPreferences("PyramidGame", MODE_PRIVATE)

            // Выбираем layout в зависимости от настроек
            val layoutId = getCurrentLayoutId()
            try {
                setContentView(layoutId)

                // Если это альтернативный layout, инициализируем минимально необходимые элементы
                if (layoutId == R.layout.activity_main_alternative) {
                    initializeMinimalViews()
                    return
                }
            } catch (e: Exception) {
                // Если возникла проблема с layout, используем основной
                e.printStackTrace()
                sharedPreferences.edit().putString(PREF_LAYOUT_TYPE, LAYOUT_DEFAULT).apply()
                setContentView(R.layout.activity_main)
                Toast.makeText(this, "Ошибка загрузки интерфейса. Используется основной.", Toast.LENGTH_LONG).show()
            }

            // Инициализация игрового движка и менеджера статистики
            gameEngine = GameEngine()
            statisticsManager = StatisticsManager(sharedPreferences)

            // Загрузка сохраненного состояния игры
            loadSavedState()

            // Инициализация элементов интерфейса
            initializeViews()

            // Обновление отображения данных
            updateUI()

            // Запускаем таймер если игра активна
            if (gameEngine.isGameRunning) {
                startGameTimer()
            }

            // Настройка обработчиков нажатий кнопок
            setupButtonListeners()
        } catch (e: Exception) {
            e.printStackTrace()
            // В случае критической ошибки завершаем приложение
            finish()
        }
    }

    /**
     * Уничтожение активности. Останавливает таймер для предотвращения утечек памяти.
     */
    override fun onDestroy() {
        super.onDestroy()
        // Останавливаем таймер для предотвращения утечек памяти
        timerRunnable?.let { timerHandler.removeCallbacks(it) }
    }

    override fun onCreateOptionsMenu(menu: android.view.Menu?): Boolean {
        menuInflater.inflate(R.menu.toolbar_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: android.view.MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_change_names -> {
                showChangeNamesDialog()
                true
            }
            R.id.action_switch_layout -> {
                switchLayout()
                true
            }
            R.id.action_reset_game -> {
                showResetConfirmationDialog()
                true
            }
            R.id.action_show_stats -> {
                showGameStatsDialog()
                true
            }
            R.id.action_show_charts -> {
                showChartsDialog()
                true
            }
            R.id.action_about -> {
                showAboutDialog()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    /**
     * Инициализирует минимально необходимые элементы для альтернативного layout.
     */
    private fun initializeMinimalViews() {
        try {
            toolbar = findViewById(R.id.toolbar)
            setSupportActionBar(toolbar)

            // Находим кнопку возврата к основному интерфейсу
            val switchButton = findViewById<Button>(R.id.switchToMainLayout)
            switchButton?.setOnClickListener {
                // Переключаемся на основной layout
                sharedPreferences.edit().putString(PREF_LAYOUT_TYPE, LAYOUT_DEFAULT).apply()
                recreate()
            }

            Toast.makeText(this, "Используется альтернативный интерфейс", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            e.printStackTrace()
            // Если произошла ошибка, переключаемся на основной layout
            setContentView(R.layout.activity_main)
            initializeViews()
            sharedPreferences.edit().putString(PREF_LAYOUT_TYPE, LAYOUT_DEFAULT).apply()
            Toast.makeText(this, "Ошибка альтернативного интерфейса. Переключен на основной.", Toast.LENGTH_LONG).show()
        }
    }

    /**
     * Инициализирует массивы шаров игроков.
     */
    private fun initializePlayerBalls() {
        try {
            // Инициализация шаров первого игрока
            player1Balls = arrayOf(
                findViewById(R.id.player1Ball1),
                findViewById(R.id.player1Ball2),
                findViewById(R.id.player1Ball3),
                findViewById(R.id.player1Ball4),
                findViewById(R.id.player1Ball5),
                findViewById(R.id.player1Ball6),
                findViewById(R.id.player1Ball7),
                findViewById(R.id.player1Ball8)
            )

            // Инициализация шаров второго игрока
            player2Balls = arrayOf(
                findViewById(R.id.player2Ball1),
                findViewById(R.id.player2Ball2),
                findViewById(R.id.player2Ball3),
                findViewById(R.id.player2Ball4),
                findViewById(R.id.player2Ball5),
                findViewById(R.id.player2Ball6),
                findViewById(R.id.player2Ball7),
                findViewById(R.id.player2Ball8)
            )
        } catch (e: Exception) {
            // Игнорируем ошибки - шары могут отсутствовать в альтернативном layout
            e.printStackTrace()
        }
    }

    /**
     * Инициализирует все элементы пользовательского интерфейса.
     * Находит View по ID и сохраняет ссылки на них.
     */
    private fun initializeViews() {
        try {
            toolbar = findViewById(R.id.toolbar)
            setSupportActionBar(toolbar)

            gameNumberText = findViewById(R.id.gameNumberText)
            gameTimerText = findViewById(R.id.gameTimerText)
            player1TurnIndicator = findViewById(R.id.player1TurnIndicator)
            player2TurnIndicator = findViewById(R.id.player2TurnIndicator)
            player1Name = findViewById(R.id.player1Name)
            player1Score = findViewById(R.id.player1Score)
            player1Wins = findViewById(R.id.player1Wins)
            player1AddBall = findViewById(R.id.player1AddBall)
            player1RemoveBall = findViewById(R.id.player1RemoveBall)
            player2Name = findViewById(R.id.player2Name)
            player2Score = findViewById(R.id.player2Score)
            player2AddBall = findViewById(R.id.player2AddBall)
            player2RemoveBall = findViewById(R.id.player2RemoveBall)

            // Инициализация шаров игроков
            initializePlayerBalls()
        } catch (e: Exception) {
            e.printStackTrace()
            // Если произошла ошибка инициализации, завершаем приложение
            finish()
        }
    }

    /**
     * Настраивает обработчики нажатий для всех интерактивных элементов.
     */
    private fun setupButtonListeners() {
        player1AddBall.setOnClickListener { addBall(1) }
        player1RemoveBall.setOnClickListener { removeBall(1) }
        player2AddBall.setOnClickListener { addBall(2) }
        player2RemoveBall.setOnClickListener { removeBall(2) }
        player1Wins.setOnLongClickListener { showGameStatsDialog(); true }
    }

    /**
     * Добавляет шар указанному игроку.
     * @param player номер игрока (1 или 2)
     */
    private fun addBall(player: Int) {
        if (gameEngine.addBall(player)) {
            checkGameEnd()
            saveGameState()
            updateUI()
        }
    }

    /**
     * Убирает шар у указанного игрока.
     * @param player номер игрока (1 или 2)
     */
    private fun removeBall(player: Int) {
        if (gameEngine.removeBall(player)) {
            saveGameState()
            updateUI()
        }
    }

    /**
     * Проверяет, завершилась ли партия, и выполняет необходимые действия.
     * Если партия окончена, сохраняет статистику и начинает новую.
     */
    private fun checkGameEnd() {
        val winner = gameEngine.getWinner()
        if (winner != 0) {
            // Останавливаем таймер текущей партии
            stopGameTimer()
            
            val gameStats = GameStats(
                gameEngine.currentGameNumber,
                gameEngine.player1Score,
                gameEngine.player2Score,
                gameEngine.getGameDuration(),
                winner,
                System.currentTimeMillis()
            )
            statisticsManager.addGameResult(gameStats)
            gameEngine.nextGame()
            startGameTimer()
            saveGameState()
            updateUI()
        }
    }

    /**
     * Полностью сбрасывает игру и всю статистику.
     * Используется при нажатии кнопки "Сбросить игру".
     */
    private fun resetGame() {
        // Сбрасываем все данные через GameEngine и StatisticsManager
        gameEngine.resetGame()
        statisticsManager.clearAllStats()

        // Запускаем таймер для новой игры
        gameEngine.isGameRunning = true
        gameEngine.gameStartTime = 0 // Сбрасываем время начала
        startGameTimer()
        
        saveGameState()
        updateUI()
    }

    /**
     * Показывает диалог подтверждения сброса игры.
     * Предупреждает пользователя о потере всех данных.
     */
    private fun showResetConfirmationDialog() {
        AlertDialog.Builder(this)
            .setTitle("Подтверждение сброса")
            .setMessage("Вы действительно хотите сбросить всю игру? Все результаты будут потеряны.")
            .setPositiveButton("Сбросить") { _, _ ->
                resetGame()
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    /**
     * Показывает диалог со статистикой последних партий в виде HTML-таблицы.
     * Использует WebView для отображения форматированного контента.
     */
    private fun formatDuration(ms: Long): String {
        val totalSeconds = (ms / 1000).toInt()
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        return String.format("%d:%02d", minutes, seconds)
    }

    private fun showGameStatsDialog() {
        val statsList = statisticsManager.getStatsList()
        if (statsList.isEmpty()) {
            Toast.makeText(this, "Статистика партий пуста", Toast.LENGTH_SHORT).show()
            return
        }

        val statsText = StringBuilder()
        statsText.append("<html><head><meta charset='UTF-8'><style>body { font-family: Arial, sans-serif; margin: 0; padding: 10px; }</style></head><body>")

        // Расширенная статистика
        statsText.append("<div style='margin-bottom: 16px; padding: 12px; background: #f5f5f5; border-radius: 8px;'>")
        statsText.append("<h4 style='margin: 0 0 10px 0; color: #333;'>${getString(R.string.stats_extended_title)}</h4>")
        val avgMs = statisticsManager.getAverageGameDuration()
        if (avgMs > 0) {
            statsText.append("<p style='margin: 4px 0; font-size: 14px;'>${getString(R.string.stats_avg_duration, formatDuration(avgMs))}</p>")
        }
        statisticsManager.getShortestGame()?.let { game ->
            statsText.append("<p style='margin: 4px 0; font-size: 14px;'>${getString(R.string.stats_shortest_game, formatDuration(game.duration), game.gameNumber)}</p>")
        }
        statisticsManager.getLongestGame()?.let { game ->
            statsText.append("<p style='margin: 4px 0; font-size: 14px;'>${getString(R.string.stats_longest_game, formatDuration(game.duration), game.gameNumber)}</p>")
        }
        val streak1 = statisticsManager.getPlayer1MaxWinStreak()
        val streak2 = statisticsManager.getPlayer2MaxWinStreak()
        if (streak1 > 0 || streak2 > 0) {
            if (streak1 > 0) statsText.append("<p style='margin: 4px 0; font-size: 14px;'>${getString(R.string.stats_win_streak, gameEngine.player1Name, streak1)}</p>")
            if (streak2 > 0) statsText.append("<p style='margin: 4px 0; font-size: 14px;'>${getString(R.string.stats_win_streak, gameEngine.player2Name, streak2)}</p>")
        }
        statsText.append("</div>")

        statsText.append("<h3 style='text-align: center; margin-bottom: 10px;'>Статистика последних 20 партий:</h3>")
        statsText.append("<table border='1' cellpadding='8' cellspacing='0' style='border-collapse: collapse; width: 100%; margin: 0 auto; font-size: 14px;'>")
        statsText.append("<tr style='background-color: #f0f0f0;'>")
        statsText.append("<th style='padding: 8px; text-align: center; font-weight: bold; width: 15%;'>Партия</th>")
        statsText.append("<th style='padding: 8px; text-align: center; font-weight: bold; width: 25%;'>Время</th>")
        statsText.append("<th style='padding: 8px; text-align: center; font-weight: bold; width: 30%;'>${gameEngine.player1Name}</th>")
        statsText.append("<th style='padding: 8px; text-align: center; font-weight: bold; width: 30%;'>${gameEngine.player2Name}</th>")
        statsText.append("</tr>")

        for (stats in statisticsManager.getLastGames(20)) { // Show last 20 games
            val minutes = (stats.duration / 1000 / 60).toInt()
            val seconds = (stats.duration / 1000 % 60).toInt()
            val timeStr = "${minutes}:${seconds.toString().padStart(2, '0')}"

            val player1Text = if (stats.winner == 1) {
                "<b><font color='#4CAF50'>${stats.player1Balls}</font></b>"
            } else {
                stats.player1Balls.toString()
            }

            val player2Text = if (stats.winner == 2) {
                "<b><font color='#4CAF50'>${stats.player2Balls}</font></b>"
            } else {
                stats.player2Balls.toString()
            }

            statsText.append("<tr style='background-color: ${if (stats.gameNumber % 2 == 0) "#fafafa" else "white"};'>")
            statsText.append("<td style='padding: 8px; text-align: center;'>${stats.gameNumber}</td>")
            statsText.append("<td style='padding: 8px; text-align: center;'>$timeStr</td>")
            statsText.append("<td style='padding: 8px; text-align: center;'>$player1Text</td>")
            statsText.append("<td style='padding: 8px; text-align: center;'>$player2Text</td>")
            statsText.append("</tr>")
        }

        // Add summary row
        statsText.append("<tr style='background-color: #e0e0e0; font-weight: bold;'>")
        statsText.append("<td colspan='2' style='padding: 8px; text-align: center; border-top: 2px solid #000;'>Итого по партиям</td>")
        statsText.append("<td style='padding: 8px; text-align: center; border-top: 2px solid #000;'>${statisticsManager.getPlayer1WinsCount()}</td>")
        statsText.append("<td style='padding: 8px; text-align: center; border-top: 2px solid #000;'>${statisticsManager.getPlayer2WinsCount()}</td>")
        statsText.append("</tr>")

        statsText.append("</table></body></html>")

        val webView = WebView(this)
        webView.settings.javaScriptEnabled = false
        webView.isVerticalScrollBarEnabled = true
        webView.isHorizontalScrollBarEnabled = true
        webView.loadDataWithBaseURL(null, statsText.toString(), "text/html", "UTF-8", null)

        val dialog = AlertDialog.Builder(this)
            .setView(webView)
            .setPositiveButton("OK", null)
            .create()

        dialog.show()

        // Increase OK button size
        val okButton = dialog.getButton(AlertDialog.BUTTON_POSITIVE)
        okButton.textSize = 20f
        okButton.setPadding(32, 16, 32, 16)
    }

    /**
     * Показывает диалог с графиками побед по партиям и по дням.
     */
    private fun showChartsDialog() {
        val winsByGame = statisticsManager.getWinsByGame()
        val winsByDay = statisticsManager.getWinsByDay()
        if (winsByGame.isEmpty() && winsByDay.isEmpty()) {
            Toast.makeText(this, getString(R.string.charts_empty), Toast.LENGTH_SHORT).show()
            return
        }

        val color1 = "#1976D2"
        val color2 = "#FF6D00"
        val html = StringBuilder()
        html.append("<html><head><meta charset='UTF-8'><style>")
        html.append("body{font-family:Arial,sans-serif;margin:0;padding:12px;font-size:14px;}")
        html.append(".chart-block{margin-bottom:24px;}")
        html.append(".chart-title{margin:0 0 8px 0;font-weight:bold;color:#333;}")
        html.append(".chart-hint{font-size:12px;color:#666;margin-bottom:8px;}")
        html.append(".bar-row{display:flex;flex-wrap:wrap;gap:2px;margin-bottom:4px;}")
        html.append(".bar-game{height:24px;min-width:8px;flex:1;border-radius:2px;}")
        html.append(".day-row{display:flex;align-items:center;margin-bottom:6px;}")
        html.append(".day-label{width:52px;flex-shrink:0;font-size:12px;}")
        html.append(".day-bars{display:flex;flex:1;height:20px;border-radius:3px;overflow:hidden;}")
        html.append(".day-bar{height:100%;}")
        html.append("</style></head><body>")

        // График по партиям (последние 40)
        if (winsByGame.isNotEmpty()) {
            val lastGames = winsByGame.takeLast(40)
            html.append("<div class='chart-block'>")
            html.append("<p class='chart-title'>${getString(R.string.chart_by_game_title)}</p>")
            html.append("<p class='chart-hint'>${getString(R.string.chart_by_game_hint, gameEngine.player1Name, gameEngine.player2Name)}</p>")
            html.append("<div class='bar-row'>")
            for ((_, winner) in lastGames) {
                val color = if (winner == 1) color1 else color2
                html.append("<span class='bar-game' style='background:$color' title='Партия'></span>")
            }
            html.append("</div>")
            html.append("<p class='chart-hint'>Партии: ${lastGames.first().first} – ${lastGames.last().first}</p>")
            html.append("</div>")
        }

        // График по дням
        if (winsByDay.isNotEmpty()) {
            html.append("<div class='chart-block'>")
            html.append("<p class='chart-title'>${getString(R.string.chart_by_day_title)}</p>")
            for (day in winsByDay) {
                val total = day.player1Wins + day.player2Wins
                val p1Percent = if (total > 0) (day.player1Wins * 100 / total) else 0
                val p2Percent = if (total > 0) (day.player2Wins * 100 / total) else 0
                html.append("<div class='day-row'>")
                html.append("<span class='day-label'>${day.dayLabel}</span>")
                html.append("<div class='day-bars'>")
                if (day.player1Wins > 0) {
                    html.append("<span class='day-bar' style='background:$color1;width:${p1Percent}%' title='${gameEngine.player1Name}: ${day.player1Wins}'></span>")
                }
                if (day.player2Wins > 0) {
                    html.append("<span class='day-bar' style='background:$color2;width:${p2Percent}%' title='${gameEngine.player2Name}: ${day.player2Wins}'></span>")
                }
                html.append("</div>")
                html.append("<span style='font-size:12px;margin-left:6px;color:#666;'>${day.player1Wins}:${day.player2Wins}</span>")
                html.append("</div>")
            }
            html.append("</div>")
        }

        html.append("</body></html>")

        val webView = WebView(this)
        webView.settings.javaScriptEnabled = false
        webView.isVerticalScrollBarEnabled = true
        webView.loadDataWithBaseURL(null, html.toString(), "text/html", "UTF-8", null)

        AlertDialog.Builder(this)
            .setTitle(R.string.charts_title)
            .setView(webView)
            .setPositiveButton(android.R.string.ok, null)
            .show()
    }

    /**
     * Показывает диалог «О приложении» с версией и правилами игры.
     */
    private fun showAboutDialog() {
        val versionName = try {
            packageManager.getPackageInfo(packageName, 0).versionName ?: "1.0"
        } catch (e: Exception) {
            "1.0"
        }
        val message = getString(R.string.about_version, versionName) +
                "\n\n" + getString(R.string.about_rules_title) + "\n\n" + getString(R.string.about_rules)

        AlertDialog.Builder(this)
            .setTitle(R.string.about_title)
            .setMessage(message)
            .setPositiveButton(android.R.string.ok, null)
            .show()
    }

    /**
     * Обновляет все элементы пользовательского интерфейса текущими данными игры.
     */
    private fun updateUI() {
        // Обновляем номер партии
        gameNumberText.text = "${gameEngine.currentGameNumber}"

        // Обновляем индикаторы хода - показываем только в начале партии (0:0)
        val isGameStart = gameEngine.player1Score == 0 && gameEngine.player2Score == 0
        if (isGameStart) {
            if (gameEngine.startingPlayer == 1) {
                player1TurnIndicator.visibility = View.VISIBLE
                player2TurnIndicator.visibility = View.INVISIBLE
            } else {
                player1TurnIndicator.visibility = View.INVISIBLE
                player2TurnIndicator.visibility = View.VISIBLE
            }
        } else {
            // Скрываем индикаторы после начала игры
            player1TurnIndicator.visibility = View.INVISIBLE
            player2TurnIndicator.visibility = View.INVISIBLE
        }

        // Обновляем имена игроков
        player1Name.text = gameEngine.player1Name
        player2Name.text = gameEngine.player2Name

        // Обновляем счета
        player1Score.text = getString(R.string.score_format, gameEngine.player1Score)
        player2Score.text = getString(R.string.score_format, gameEngine.player2Score)

        // Обновляем счет побед
        player1Wins.text = getString(R.string.wins_format, statisticsManager.getPlayer1WinsCount(), statisticsManager.getPlayer2WinsCount())

        // Обновляем состояние кнопок
        updateButtonStates()

        // Обновляем состояние шаров игроков
        updatePlayerBalls()
    }

    /**
     * Обновляет состояние кнопок в зависимости от текущего счета игроков.
     * Также обеспечивает визуальную обратную связь о том, чей ход начинать.
     */
    private fun updateButtonStates() {
        // Включаем/отключаем кнопки - кнопки + и - всегда доступны
        player1AddBall.isEnabled = gameEngine.player1Score < 8
        player1RemoveBall.isEnabled = gameEngine.player1Score > 0
        player2AddBall.isEnabled = gameEngine.player2Score < 8
        player2RemoveBall.isEnabled = gameEngine.player2Score > 0

        // Визуальная обратная связь для начинающего игрока
        val isPlayer1Starting = gameEngine.startingPlayer == 1
        if (isPlayer1Starting) {
            player1Name.setTextColor(ContextCompat.getColor(this, R.color.player1_primary))
            player2Name.setTextColor(ContextCompat.getColor(this, R.color.text_primary))
        } else {
            player1Name.setTextColor(ContextCompat.getColor(this, R.color.text_primary))
            player2Name.setTextColor(ContextCompat.getColor(this, R.color.player2_primary))
        }
    }

    /**
     * Обновляет состояние шаров игроков в зависимости от их счета.
     * Первые N шаров закрашиваются в светлый цвет, остальные остаются серыми.
     */
    private fun updatePlayerBalls() {
        try {
            // Обновляем шары первого игрока
            for (i in player1Balls.indices) {
                val ballImage = player1Balls[i]
                ballImage?.let {
                    if (i < gameEngine.player1Score) {
                        it.setImageResource(R.drawable.ball_light)
                    } else {
                        it.setImageResource(R.drawable.ball_gray)
                    }
                }
            }

            // Обновляем шары второго игрока
            for (i in player2Balls.indices) {
                val ballImage = player2Balls[i]
                ballImage?.let {
                    if (i < gameEngine.player2Score) {
                        it.setImageResource(R.drawable.ball_light)
                    } else {
                        it.setImageResource(R.drawable.ball_gray)
                    }
                }
            }
        } catch (e: Exception) {
            // Игнорируем ошибки - массивы шаров могут быть не инициализированы
            // или отсутствовать в альтернативном layout
        }
    }

    /**
     * Сохраняет текущее состояние игры через StatisticsManager.
     */
    private fun saveGameState() {
        statisticsManager.saveGameState(gameEngine.saveGameState())
    }

    /**
     * Загружает сохраненное состояние игры и восстанавливает его.
     */
    private fun loadSavedState() {
        // Загружаем состояние игры из StatisticsManager
        statisticsManager.loadGameState()?.let { gameState ->
            gameEngine.loadGameState(
                gameState.gameNumber,
                gameState.player1Score,
                gameState.player2Score,
                gameState.startingPlayer
            )
            gameEngine.lastStartingPlayer = gameState.lastStartingPlayer
            gameEngine.isGameRunning = gameState.isGameRunning
            
            // Корректируем время начала игры при восстановлении
            if (gameEngine.isGameRunning && gameState.gameStartTime > 0) {
                // Вычисляем прошедшее время на момент сохранения
                // (время между началом игры и моментом сохранения)
                val savedElapsedTime = System.currentTimeMillis() - gameState.gameStartTime
                // Устанавливаем новое время начала так, чтобы таймер продолжил отсчет
                // с того же момента (как будто игра не останавливалась)
                gameEngine.gameStartTime = System.currentTimeMillis() - savedElapsedTime
            } else {
                gameEngine.gameStartTime = gameState.gameStartTime
            }
        }

        // Загружаем имена игроков
        val (player1Name, player2Name) = statisticsManager.loadPlayerNames()
        gameEngine.player1Name = player1Name
        gameEngine.player2Name = player2Name
    }

    /**
     * Запускает или перезапускает таймер партии.
     * Обновляет текстовое поле таймера каждую секунду.
     */
    private fun startGameTimer() {
        // Останавливаем существующий таймер
        stopGameTimer()

        // Запускаем новый таймер только если игра активна
        if (!gameEngine.isGameRunning) {
            return
        }

        // Устанавливаем время начала, если оно еще не установлено
        if (gameEngine.gameStartTime == 0L) {
            gameEngine.gameStartTime = System.currentTimeMillis()
        }

        // Создаем и запускаем новый таймер
        timerRunnable = object : Runnable {
            override fun run() {
                if (gameEngine.isGameRunning && gameEngine.gameStartTime > 0) {
                    val elapsedTime = System.currentTimeMillis() - gameEngine.gameStartTime
                    val seconds = (elapsedTime / 1000).toInt()
                    val minutes = seconds / 60
                    val remainingSeconds = seconds % 60

                    gameTimerText.text = String.format("%02d:%02d", minutes, remainingSeconds)

                    // Обновляем каждую секунду
                    timerHandler.postDelayed(this, 1000)
                } else {
                    // Если игра остановлена, останавливаем таймер
                    stopGameTimer()
                }
            }
        }

        // Запускаем таймер немедленно
        timerRunnable?.let { timerHandler.post(it) }
    }

    /**
     * Останавливает таймер партии.
     */
    private fun stopGameTimer() {
        timerRunnable?.let { timerHandler.removeCallbacks(it) }
        timerRunnable = null
    }

    /**
     * Показывает диалог для изменения имен игроков.
     * Позволяет пользователю ввести новые имена и сохраняет их.
     */
    private fun showChangeNamesDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_change_names, null)
        val player1EditText = dialogView.findViewById<EditText>(R.id.player1NameEdit)
        val player2EditText = dialogView.findViewById<EditText>(R.id.player2NameEdit)

        // Устанавливаем текущие имена
        player1EditText.setText(gameEngine.player1Name)
        player2EditText.setText(gameEngine.player2Name)

        AlertDialog.Builder(this)
            .setTitle("Изменить имена игроков")
            .setView(dialogView)
            .setPositiveButton("Сохранить") { _, _ ->
                val newPlayer1Name = player1EditText.text.toString().trim()
                val newPlayer2Name = player2EditText.text.toString().trim()

                if (newPlayer1Name.isNotEmpty() && newPlayer2Name.isNotEmpty()) {
                    gameEngine.player1Name = newPlayer1Name
                    gameEngine.player2Name = newPlayer2Name
                    statisticsManager.savePlayerNames(newPlayer1Name, newPlayer2Name)
                    updateUI()
                    Toast.makeText(this, "Имена сохранены", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this, "Имена не могут быть пустыми", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    /**
     * Возвращает ID текущего layout в зависимости от настроек.
     */
    private fun getCurrentLayoutId(): Int {
        val layoutType = sharedPreferences.getString(PREF_LAYOUT_TYPE, LAYOUT_DEFAULT)
        return when (layoutType) {
            LAYOUT_ALTERNATIVE -> {
                // Проверяем, что альтернативный layout доступен
                try {
                    resources.getLayout(R.layout.activity_main_alternative)
                    R.layout.activity_main_alternative
                } catch (e: Exception) {
                    // Если layout недоступен, сбрасываем настройки и используем основной
                    sharedPreferences.edit().putString(PREF_LAYOUT_TYPE, LAYOUT_DEFAULT).apply()
                    R.layout.activity_main
                }
            }
            else -> R.layout.activity_main
        }
    }

    /**
     * Переключает тип layout и перезапускает активность.
     */
    private fun switchLayout() {
        val currentLayout = sharedPreferences.getString(PREF_LAYOUT_TYPE, LAYOUT_DEFAULT)
        val newLayout = if (currentLayout == LAYOUT_DEFAULT) LAYOUT_ALTERNATIVE else LAYOUT_DEFAULT

        // Показываем сообщение
        val message = if (newLayout == LAYOUT_ALTERNATIVE) {
            "Переключаюсь на компактный интерфейс..."
        } else {
            "Переключаюсь на обычный интерфейс..."
        }
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()

        // Сохраняем новый выбор
        sharedPreferences.edit()
            .putString(PREF_LAYOUT_TYPE, newLayout)
            .apply()

        // Перезапускаем активность через небольшую задержку
        Handler(Looper.getMainLooper()).postDelayed({
            recreate()
        }, 500)
    }

}

