package com.example.aircraftwarandroid

import android.app.AlertDialog
import android.os.Bundle
import android.util.Log
import android.view.View
import android.view.Window
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.ListView
import android.widget.Spinner
import android.widget.TextView
import android.widget.LinearLayout
import androidx.activity.OnBackPressedCallback
import androidx.activity.ComponentActivity
import edu.hitsz.application.ImageManager
import org.json.JSONObject

class MainActivity : ComponentActivity() {
    private var game: BaseGame? = null
    private var playerName = ""
    private var relay: RelayConnection? = null
    private var matchId: String? = null
    private var onlinePanel: LinearLayout? = null
    private val records by lazy { RecordAdapter(applicationContext) }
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
        relay?.close()
        relay = null
        matchId = null
        onlinePanel = null
        game?.releaseGame()
        game = null
        returnToMenu.isEnabled = false
        val menu = layoutInflater.inflate(R.layout.activity_main, null)
        val nameInput = menu.findViewById<EditText>(R.id.player_name)
        nameInput.setText(playerName)
        menu.findViewById<Button>(R.id.open_online).setOnClickListener {
            playerName = nameInput.text.toString().trim()
            showOnlineLobby()//联机按钮绑定联机界面
        }
        menu.findViewById<Button>(R.id.open_leaderboard).setOnClickListener {
            playerName = nameInput.text.toString().trim()
            getSystemService(InputMethodManager::class.java)
                .hideSoftInputFromWindow(nameInput.windowToken, 0)
            showLeaderboard()
        }
        BaseGame.bindDifficultyMenu(
            menu,
            {
                val name = nameInput.text.toString().trim()
                if (name.isEmpty()) {
                    nameInput.requestFocus()
                    nameInput.error = getString(R.string.player_name_required)
                    null
                } else {
                    playerName = name
                    name
                }
            },
            ::onGameOver)
        {
                newGame ->
                getSystemService(InputMethodManager::class.java)
                    .hideSoftInputFromWindow(nameInput.windowToken, 0)
                game = newGame
                returnToMenu.isEnabled = true
                setContentView(newGame)
        }
        setContentView(menu)
    }

    // 初始化联机大厅，并把连接事件转换成界面操作。
    private fun showOnlineLobby() {
        returnToMenu.isEnabled = true
        setContentView(R.layout.activity_online)
        val panel = findViewById<LinearLayout>(R.id.online_panel)
        // 保存当前大厅视图，供异步回调判断页面是否仍有效。
        onlinePanel = panel
        val status = findViewById<TextView>(R.id.online_status)
        val host = findViewById<EditText>(R.id.relay_host)
        val port = findViewById<EditText>(R.id.relay_port)
        val room = findViewById<EditText>(R.id.room_id)
        val name = findViewById<EditText>(R.id.online_name)
        name.setText(playerName)
        val join = findViewById<Button>(R.id.join_room)
        val difficulties = listOf(
            findViewById<Button>(R.id.online_easy) to "EASY",
            findViewById<Button>(R.id.online_medium) to "MEDIUM",
            findViewById<Button>(R.id.online_hard) to "HARD"
        )
        findViewById<Button>(R.id.online_back).setOnClickListener { showDifficultyMenu() }
        // 校验入房参数，连接期间禁用按钮以避免重复入房。
        join.setOnClickListener {//加入房间的回调
            val player = name.text.toString().trim()
            val roomId = room.text.toString().trim()
            val address = host.text.toString().trim()
            val portNumber = port.text.toString().trim().toIntOrNull()
            if (player.isEmpty() || roomId.isEmpty() || address.isEmpty() ||
                portNumber == null || portNumber !in 1..65535) {
                status.setText(R.string.online_input_required)
                return@setOnClickListener
            }
            playerName = player
            getSystemService(InputMethodManager::class.java)
                .hideSoftInputFromWindow(join.windowToken, 0)
            join.isEnabled = false
            status.setText(R.string.online_connecting)
            val connection = RelayConnection(
                // 业务消息已由 RelayConnection 切回主线程。
                onMessage = { message ->
                    try {
                        when (message.getString("type")) {
                            // 房间满两人后，只有房主可以选择难度。
                            "ROOM_STATE" -> if (onlinePanel === panel) {
                                val full = message.getInt("players") == 2
                                val owner = message.getBoolean("isHost")
                                status.setText(when {
                                    !full -> R.string.online_waiting
                                    owner -> R.string.online_choose
                                    else -> R.string.online_wait_host
                                })
                                difficulties.forEach { (button, _) -> button.isEnabled = full && owner }
                            }
                            "START" -> if (onlinePanel === panel && matchId == null) {
                                startOnlineGame(message)
                            }
                            // 通过 matchId 确认消息属于当前对局。
                            "OPPONENT_STATE" -> if (message.getString("matchId") == matchId) {
                                val score = message.getInt("score")
                                val alive = message.getBoolean("alive")
                                game?.opponentStatus = getString(
                                    if (alive) R.string.opponent_alive else R.string.opponent_dead,
                                    score
                                )
                            }
                            "MATCH_RESULT" -> if (message.getString("matchId") == matchId) {
                                showOnlineResult(
                                    getString(R.string.online_result, message.getInt("yourScore"),
                                        message.getInt("opponentScore"))
                                )
                            }
                            "MATCH_ABORTED" -> if (message.getString("matchId") == matchId) {
                                showOnlineResult(getString(R.string.online_disconnected))
                            }
                            "ERROR" -> if (onlinePanel === panel) {
                                status.text = message.optString("message", getString(R.string.online_disconnected))
                                if (message.optBoolean("fatal", true)) {
                                    relay?.close()
                                    relay = null
                                    join.isEnabled = true
                                    difficulties.forEach { (button, _) -> button.isEnabled = false }
                                }
                            }
                        }
                    } catch (error: Exception) {
                        Log.e("MainActivity", "Invalid relay message", error)
                        relay?.close()
                        relay = null
                        if (onlinePanel === panel) {
                            status.setText(R.string.online_disconnected)
                            join.isEnabled = true
                            difficulties.forEach { (button, _) -> button.isEnabled = false }
                        } else if (matchId != null) {
                            showOnlineResult(getString(R.string.online_disconnected))
                        }
                    }
                },
                // 大厅断线时恢复入房按钮，对局断线时显示结束提示。
                onDisconnected = {
                    relay = null
                    if (onlinePanel === panel) {
                        status.setText(R.string.online_disconnected)
                        join.isEnabled = true
                        difficulties.forEach { (button, _) -> button.isEnabled = false }
                    } else if (matchId != null) {
                        showOnlineResult(getString(R.string.online_disconnected))
                    }
                }
            )
            relay = connection
            connection.join(address, portNumber, roomId, player)//和服务器建立TCP连接
        }
        // 发送开局请求，收到 START 后才进入游戏。
        difficulties.forEach { (button, difficulty) ->
            button.setOnClickListener {
                relay?.send(JSONObject().put("type", "START_REQUEST").put("difficulty", difficulty))
            }
        }
    }

    private fun startOnlineGame(message: JSONObject) {
        val id = message.getString("matchId")
        val connection = checkNotNull(relay)
        fun sendState(score: Int, alive: Boolean) {
            connection.send(JSONObject().put("type", "PLAYER_STATE").put("matchId", id)
                .put("score", score).put("alive", alive))
        }
        val newGame = BaseGame.onlineGame(this, message.getString("difficulty")) { _, score ->
            sendState(score, false)
        }
        newGame.onLocalScoreChanged = { score -> sendState(score, true) }
        newGame.opponentStatus = getString(R.string.opponent_alive, 0)
        matchId = id
        onlinePanel = null
        game = newGame
        sendState(0, true)
        setContentView(newGame)
    }

    private fun showOnlineResult(message: String) {
        matchId = null
        relay?.close()
        relay = null
        game?.releaseGame()
        game = null
        if (isFinishing || isDestroyed) return
        AlertDialog.Builder(this)
            .setTitle(R.string.game_over)
            .setMessage(message)
            .setPositiveButton(R.string.back_to_menu) { _, _ -> showDifficultyMenu() }
            .setCancelable(false)
            .show()
    }

    private fun onGameOver(finishedGame: BaseGame, name: String, score: Int, difficulty: String) {
        if (game !== finishedGame || isFinishing || isDestroyed) return
        records.write(name, score, difficulty) { result ->
            if (game !== finishedGame || isFinishing || isDestroyed) return@write
            val message = result.fold(
                onSuccess = { getString(R.string.final_score, score) },
                onFailure = { error ->
                    Log.e("MainActivity", "Could not upload game record", error)
                    getString(R.string.score_save_failed, score)
                }
            )
            AlertDialog.Builder(this)
                .setTitle(R.string.game_over)
                .setMessage(message)
                .setPositiveButton(R.string.open_leaderboard) { _, _ -> showLeaderboard() }
                .setNegativeButton(R.string.back_to_menu) { _, _ -> showDifficultyMenu() }
                .setCancelable(false)
                .show()
        }
    }

    private fun showLeaderboard() {
        game?.releaseGame()
        game = null
        returnToMenu.isEnabled = true
        setContentView(R.layout.activity_leaderboard)
        val list = findViewById<ListView>(R.id.record_list)
        val empty = findViewById<TextView>(R.id.record_empty)
        val difficultyFilter = findViewById<Spinner>(R.id.record_difficulty)
        list.adapter = records
        empty.setText(R.string.records_loading)
        val adapter = ArrayAdapter.createFromResource(
            this,
            R.array.leaderboard_difficulties,
            android.R.layout.simple_spinner_item
        ).also {
            it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        difficultyFilter.adapter = adapter
        difficultyFilter.setSelection(1)
        difficultyFilter.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: AdapterView<*>?) = Unit

            override fun onItemSelected(
                parent: AdapterView<*>?,
                view: View?,
                position: Int,
                id: Long
            ) {
                empty.setText(R.string.records_loading)
                records.getData(LEADERBOARD_DIFFICULTIES[position]) { result ->
                    result.onFailure { error ->
                        Log.e("MainActivity", "Could not load remote records", error)
                        empty.setText(R.string.records_load_failed)
                    }
                }
            }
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
        relay?.close()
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

    private companion object {
        val LEADERBOARD_DIFFICULTIES = listOf("EASY", "MEDIUM", "HARD")
    }
}
