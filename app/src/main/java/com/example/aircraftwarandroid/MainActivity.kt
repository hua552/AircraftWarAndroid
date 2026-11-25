package com.example.aircraftwarandroid

import android.os.Bundle
import android.view.Window
import android.view.WindowInsets
import android.view.WindowInsetsController
import androidx.activity.OnBackPressedCallback
import androidx.activity.ComponentActivity
import edu.hitsz.application.ImageManager

class MainActivity : ComponentActivity() {
    private var game: BaseGame? = null
    private val returnToMenu = object : OnBackPressedCallback(false) {
        override fun handleOnBackPressed() {
            game?.releaseGame()
            game = null
            showDifficultyMenu()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestWindowFeature(Window.FEATURE_NO_TITLE)
        ImageManager.init(applicationContext)
        onBackPressedDispatcher.addCallback(this, returnToMenu)
        showDifficultyMenu()
        window.decorView.post { hideSystemBars() }
    }

    private fun showDifficultyMenu() {
        returnToMenu.isEnabled = false
        val menu = layoutInflater.inflate(R.layout.activity_main, null)
        BaseGame.bindDifficultyMenu(menu) { newGame ->
            game = newGame
            returnToMenu.isEnabled = true
            setContentView(newGame)
        }
        setContentView(menu)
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
