package com.pyramid.free

import android.content.res.Configuration
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.webkit.WebView
import android.widget.ImageView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.ViewModelProvider
import com.pyramid.free.databinding.ActivityMainBinding
import com.pyramid.free.databinding.DialogChangeNamesBinding
import com.pyramid.free.game.GameEngine
import com.pyramid.free.game.TimeFormat
import com.pyramid.free.ui.MainUiState
import com.pyramid.free.ui.MainViewModel
import com.pyramid.free.ui.stats.ChartsHtmlBuilder
import com.pyramid.free.ui.stats.HtmlPalette
import com.pyramid.free.ui.stats.StatsHtmlBuilder

/**
 * Главная активность приложения "Свободная пирамида".
 * Отображает состояние игры и делегирует действия в [MainViewModel].
 */
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var viewModel: MainViewModel

    private lateinit var player1Balls: List<ImageView>
    private lateinit var player2Balls: List<ImageView>

    private val timerHandler = Handler(Looper.getMainLooper())
    private var timerRunnable: Runnable? = null

    private fun isNightMode(): Boolean =
        (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                Configuration.UI_MODE_NIGHT_YES

    /**
     * Настраивает системные бары под текущую тему:
     * статус-бар всегда цвета шапки со светлыми иконками,
     * навигационная панель — цвета фона с контрастными иконками.
     */
    @Suppress("DEPRECATION")
    private fun applySystemBars() {
        val night = isNightMode()
        val controller = WindowInsetsControllerCompat(window, window.decorView)

        window.statusBarColor = ContextCompat.getColor(this, R.color.primary)
        controller.isAppearanceLightStatusBars = false

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            window.navigationBarColor = ContextCompat.getColor(this, R.color.background_primary)
            controller.isAppearanceLightNavigationBars = !night
        } else {
            // На Android 7 и ниже тёмные иконки навигации недоступны — используем тёмный фон.
            window.navigationBarColor = ContextCompat.getColor(this, R.color.primary_dark)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        try {
            super.onCreate(savedInstanceState)

            applySystemBars()

            binding = ActivityMainBinding.inflate(layoutInflater)
            setContentView(binding.root)

            viewModel = ViewModelProvider(this)[MainViewModel::class.java]
            viewModel.load()

            initializeViews()
            render(viewModel.uiState())

            if (viewModel.isGameRunning()) {
                startGameTimer()
            }

            setupButtonListeners()
        } catch (e: Exception) {
            e.printStackTrace()
            finish()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        stopGameTimer()
    }

    override fun onCreateOptionsMenu(menu: android.view.Menu?): Boolean {
        menuInflater.inflate(R.menu.toolbar_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: android.view.MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_change_names -> {
                showChangeNamesDialog(); true
            }
            R.id.action_reset_game -> {
                showResetConfirmationDialog(); true
            }
            R.id.action_show_stats -> {
                showGameStatsDialog(); true
            }
            R.id.action_show_charts -> {
                showChartsDialog(); true
            }
            R.id.action_about -> {
                showAboutDialog(); true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun initializeViews() {
        setSupportActionBar(binding.toolbar)
        player1Balls = listOf(
            binding.player1Ball1,
            binding.player1Ball2,
            binding.player1Ball3,
            binding.player1Ball4,
            binding.player1Ball5,
            binding.player1Ball6,
            binding.player1Ball7,
            binding.player1Ball8
        )
        player2Balls = listOf(
            binding.player2Ball1,
            binding.player2Ball2,
            binding.player2Ball3,
            binding.player2Ball4,
            binding.player2Ball5,
            binding.player2Ball6,
            binding.player2Ball7,
            binding.player2Ball8
        )
    }

    private fun setupButtonListeners() {
        binding.player1AddBall.setOnClickListener { addBall(1) }
        binding.player1RemoveBall.setOnClickListener { removeBall(1) }
        binding.player2AddBall.setOnClickListener { addBall(2) }
        binding.player2RemoveBall.setOnClickListener { removeBall(2) }
        binding.player1Wins.setOnLongClickListener { showGameStatsDialog(); true }
    }

    private fun addBall(player: Int) {
        val finished = viewModel.addBall(player)
        if (finished) {
            stopGameTimer()
            startGameTimer()
        }
        render(viewModel.uiState())
    }

    private fun removeBall(player: Int) {
        if (viewModel.removeBall(player)) {
            render(viewModel.uiState())
        }
    }

    private fun resetGame() {
        viewModel.resetGame()
        startGameTimer()
        render(viewModel.uiState())
    }

    private fun showResetConfirmationDialog() {
        AlertDialog.Builder(this)
            .setTitle(R.string.dialog_reset_title)
            .setMessage(R.string.dialog_reset_message)
            .setPositiveButton(R.string.action_reset) { _, _ -> resetGame() }
            .setNegativeButton(R.string.action_cancel, null)
            .show()
    }

    private fun showGameStatsDialog() {
        if (!viewModel.hasStats()) {
            Toast.makeText(this, R.string.toast_stats_empty, Toast.LENGTH_SHORT).show()
            return
        }

        val night = isNightMode()
        val state = viewModel.uiState()
        val html = StatsHtmlBuilder.build(
            this,
            viewModel.statistics,
            state.player1Name,
            state.player2Name,
            night
        )
        val webView = createHtmlWebView(html, HtmlPalette.of(night).pageBg, horizontalScroll = true)

        val dialog = AlertDialog.Builder(this)
            .setView(webView)
            .setPositiveButton(android.R.string.ok, null)
            .create()

        dialog.show()

        val okButton = dialog.getButton(AlertDialog.BUTTON_POSITIVE)
        okButton.textSize = 20f
        okButton.setPadding(32, 16, 32, 16)
    }

    private fun showChartsDialog() {
        if (!viewModel.hasChartData()) {
            Toast.makeText(this, R.string.charts_empty, Toast.LENGTH_SHORT).show()
            return
        }

        val night = isNightMode()
        val state = viewModel.uiState()
        val html = ChartsHtmlBuilder.build(
            this,
            viewModel.statistics,
            state.player1Name,
            state.player2Name,
            night
        )
        val webView = createHtmlWebView(html, HtmlPalette.of(night).pageBg)

        AlertDialog.Builder(this)
            .setTitle(R.string.charts_title)
            .setView(webView)
            .setPositiveButton(android.R.string.ok, null)
            .show()
    }

    private fun createHtmlWebView(
        html: String,
        pageBg: String,
        horizontalScroll: Boolean = false
    ): WebView {
        val webView = WebView(this)
        webView.settings.javaScriptEnabled = false
        webView.setBackgroundColor(Color.parseColor(pageBg))
        webView.isVerticalScrollBarEnabled = true
        webView.isHorizontalScrollBarEnabled = horizontalScroll
        webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
        return webView
    }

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

    private fun render(state: MainUiState) {
        binding.gameNumberText.text = state.gameNumber.toString()

        if (state.isGameStart) {
            binding.player1TurnIndicator.visibility =
                if (state.startingPlayer == 1) View.VISIBLE else View.INVISIBLE
            binding.player2TurnIndicator.visibility =
                if (state.startingPlayer == 2) View.VISIBLE else View.INVISIBLE
        } else {
            binding.player1TurnIndicator.visibility = View.INVISIBLE
            binding.player2TurnIndicator.visibility = View.INVISIBLE
        }

        binding.player1Name.text = state.player1Name
        binding.player2Name.text = state.player2Name
        binding.player1AddBall.contentDescription =
            getString(R.string.player1_add_ball_desc, state.player1Name)
        binding.player1RemoveBall.contentDescription =
            getString(R.string.player1_remove_ball_desc, state.player1Name)
        binding.player2AddBall.contentDescription =
            getString(R.string.player2_add_ball_desc, state.player2Name)
        binding.player2RemoveBall.contentDescription =
            getString(R.string.player2_remove_ball_desc, state.player2Name)
        binding.player1Wins.contentDescription = getString(R.string.player1_wins_desc)

        binding.player1Score.text = getString(R.string.score_format, state.player1Score)
        binding.player2Score.text = getString(R.string.score_format, state.player2Score)
        binding.player1Score.contentDescription =
            getString(R.string.player1_score_desc, binding.player1Score.text)
        binding.player2Score.contentDescription =
            getString(R.string.player2_score_desc, binding.player2Score.text)

        binding.player1Wins.text = getString(R.string.wins_format, state.player1Wins, state.player2Wins)

        binding.player1AddBall.isEnabled = state.player1Score < GameEngine.BALLS_TO_WIN
        binding.player1RemoveBall.isEnabled = state.player1Score > 0
        binding.player2AddBall.isEnabled = state.player2Score < GameEngine.BALLS_TO_WIN
        binding.player2RemoveBall.isEnabled = state.player2Score > 0

        val isPlayer1Starting = state.startingPlayer == 1
        binding.player1Name.setTextColor(
            ContextCompat.getColor(this, if (isPlayer1Starting) R.color.player1_primary else R.color.text_primary)
        )
        binding.player2Name.setTextColor(
            ContextCompat.getColor(this, if (isPlayer1Starting) R.color.text_primary else R.color.player2_primary)
        )

        updatePlayerBalls(state.player1Score, state.player2Score)
    }

    private fun updatePlayerBalls(player1Score: Int, player2Score: Int) {
        player1Balls.forEachIndexed { i, ball ->
            ball.setImageResource(if (i < player1Score) R.drawable.ball_light else R.drawable.ball_gray)
        }
        player2Balls.forEachIndexed { i, ball ->
            ball.setImageResource(if (i < player2Score) R.drawable.ball_light else R.drawable.ball_gray)
        }
    }

    private fun startGameTimer() {
        stopGameTimer()

        if (!viewModel.isGameRunning()) {
            return
        }
        viewModel.ensureTimerStarted()

        val runnable = object : Runnable {
            override fun run() {
                if (!viewModel.isGameRunning()) {
                    stopGameTimer()
                    return
                }
                binding.gameTimerText.text = TimeFormat.timer(viewModel.getGameDuration())
                timerHandler.postDelayed(this, 1000)
            }
        }
        timerRunnable = runnable
        timerHandler.post(runnable)
    }

    private fun stopGameTimer() {
        timerRunnable?.let { timerHandler.removeCallbacks(it) }
        timerRunnable = null
    }

    private fun showChangeNamesDialog() {
        val dialogBinding = DialogChangeNamesBinding.inflate(layoutInflater)
        val state = viewModel.uiState()
        dialogBinding.player1NameEdit.setText(state.player1Name)
        dialogBinding.player2NameEdit.setText(state.player2Name)

        AlertDialog.Builder(this)
            .setTitle(R.string.dialog_change_names_title)
            .setView(dialogBinding.root)
            .setPositiveButton(R.string.action_save) { _, _ ->
                val newPlayer1Name = dialogBinding.player1NameEdit.text.toString().trim()
                val newPlayer2Name = dialogBinding.player2NameEdit.text.toString().trim()

                if (newPlayer1Name.isNotEmpty() && newPlayer2Name.isNotEmpty()) {
                    viewModel.changeNames(newPlayer1Name, newPlayer2Name)
                    render(viewModel.uiState())
                    Toast.makeText(this, R.string.toast_names_saved, Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this, R.string.toast_names_empty, Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton(R.string.action_cancel, null)
            .show()
    }
}
