package com.example.aircraftwarandroid

import android.app.AlertDialog
import android.database.sqlite.SQLiteException
import android.os.Bundle
import android.util.Log
import android.view.Window
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.ListView
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.activity.ComponentActivity
import edu.hitsz.application.ImageManager

class MainActivity : ComponentActivity() {
    private var game: BaseGame? = null
    private var playerName = ""
    private val records by lazy { RecordAdapter(this) }
    private val returnToMenu = object : OnBackPressedCallback(false) {
        override fun handleOnBackPressed() {
            showDifficultyMenu()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        playerName = savedInstanceState?.getString("player_name").orEmpty()
        requestWindowFeature(Window.FEATURE_NO_TITLE)
        ImageManager.init(applicationContext)
        onBackPressedDispatcher.addCallback(this, returnToMenu)
        showDifficultyMenu()
        window.decorView.post { hideSystemBars() }
    }

    private fun showDifficultyMenu() {
        game?.releaseGame()
        game = null
        returnToMenu.isEnabled = false
        val menu = layoutInflater.inflate(R.layout.activity_main, null)
        val nameInput = menu.findViewById<EditText>(R.id.player_name)
        nameInput.setText(playerName)
        menu.findViewById<Button>(R.id.open_leaderboard).setOnClickListener {
            playerName = nameInput.text.toString().trim()
            getSystemService(InputMethodManager::class.java)
                .hideSoftInputFromWindow(nameInput.windowToken, 0)
            showLeaderboard()
        }
        BaseGame.bindDifficultyMenu(menu, {
            val name = nameInput.text.toString().trim()
            if (name.isEmpty()) {
                nameInput.requestFocus()
                nameInput.error = getString(R.string.player_name_required)
                null
            } else {
                playerName = name
                name
            }
        }, ::onGameOver) { newGame ->
            getSystemService(InputMethodManager::class.java)
                .hideSoftInputFromWindow(nameInput.windowToken, 0)
            game = newGame
            returnToMenu.isEnabled = true
            setContentView(newGame)
        }
        setContentView(menu)
    }

    private fun onGameOver(finishedGame: BaseGame, name: String, score: Int) {
        val message = try {
            records.write(name, score)
            getString(R.string.final_score, score)
        } catch (error: SQLiteException) {
            Log.e("MainActivity", "Could not save game record", error)
            getString(R.string.score_save_failed, score)
        }
        if (game !== finishedGame || isFinishing || isDestroyed) return
        AlertDialog.Builder(this)
            .setTitle(R.string.game_over)
            .setMessage(message)
            .setPositiveButton(R.string.open_leaderboard) { _, _ -> showLeaderboard() }
            .setNegativeButton(R.string.back_to_menu) { _, _ -> showDifficultyMenu() }
            .setCancelable(false)
            .show()
    }

    private fun showLeaderboard() {
        game?.releaseGame()
        game = null
        returnToMenu.isEnabled = true
        setContentView(R.layout.activity_leaderboard)
        val list = findViewById<ListView>(R.id.record_list)
        val empty = findViewById<TextView>(R.id.record_empty)
        try {
            records.getData()
            list.adapter = records
        } catch (error: SQLiteException) {
            Log.e("MainActivity", "Could not query game records", error)
            empty.setText(R.string.records_load_failed)
        }
        list.emptyView = empty
        findViewById<Button>(R.id.leaderboard_back).setOnClickListener { showDifficultyMenu() }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        val nameInput = findViewById<EditText>(R.id.player_name)
        outState.putString("player_name", nameInput?.text?.toString() ?: playerName)
        super.onSaveInstanceState(outState)
    }

    override fun onResume() {
        super.onResume()
        game?.resumeGame()
    }

    override fun onPause() {
        game?.stopGame()
        super.onPause()
    }

    override fun onDestroy() {
        game?.releaseGame()
        super.onDestroy()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }

    private fun hideSystemBars() {
        window.decorView.windowInsetsController?.let { controller ->
            controller.hide(WindowInsets.Type.systemBars())
            controller.systemBarsBehavior =
                WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }
}
