package com.example.aircraftwarandroid

import android.app.Activity
import android.os.Bundle
import android.view.Window
import android.view.WindowInsets
import android.view.WindowInsetsController
import edu.hitsz.application.ImageManager

class MainActivity : Activity() {
    private lateinit var game: BaseGame
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        ImageManager.init(
            applicationContext
        );
        game = BaseGame(this);
        setContentView(game);
        window.decorView.post { hideSystemBars() }
    }

    override fun onResume() {
        super.onResume(); if (::game.isInitialized) game.resumeGame()
    }

    override fun onPause() {
        if (::game.isInitialized) game.stopGame(); super.onPause()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus); if (hasFocus) hideSystemBars()
    }

    private fun hideSystemBars() {
        window.decorView.windowInsetsController?.let { controller ->
            controller.hide(WindowInsets.Type.statusBars() or WindowInsets.Type.navigationBars())
            controller.systemBarsBehavior =
                WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }
}
