package com.example.aircraftwarandroid

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.TextView
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

class RecordAdapter(context: Context) : BaseAdapter() {
    private val inflater = LayoutInflater.from(context)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val records = mutableListOf<UserInfo>()

    // 按难度异步查询排行榜，并在主线程更新列表。
    fun getData(difficulty: String, onComplete: (Result<Unit>) -> Unit) {
        records.clear()
        notifyDataSetChanged()
        val request = Request.Builder()
            .url("$BASE_URL/api/leaderboard?difficulty=$difficulty&limit=100")
            .get()
            .build()

        client.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, error: IOException) {
                mainHandler.post { onComplete(Result.failure(error)) }
            }

            override fun onResponse(call: Call, response: Response) {
                response.use {
                    if (!it.isSuccessful) {
                        mainHandler.post {
                            onComplete(Result.failure(IOException("HTTP ${it.code}")))
                        }
                        return
                    }
                    val result = runCatching {
                        val body = it.body?.string()
                            ?: throw IOException("The rank response was empty")
                        parseRecords(JSONArray(body))
                    }
                    mainHandler.post {
                        result.onSuccess { updatedRecords ->
                            records.clear()
                            records.addAll(updatedRecords)
                            notifyDataSetChanged()
                        }
                        onComplete(result.map { Unit })
                    }
                }
            }
        })
    }

    // 提交玩家名、分数和本局难度，在主线程通知界面请求结果。
    fun write(name: String, score: Int, difficulty: String, onComplete: (Result<Unit>) -> Unit) {
        val json = JSONObject()
            .put("name", name)
            .put("score", score)
            .put("difficulty", difficulty)
            .toString()
        val body = json.toRequestBody(JSON_MEDIA_TYPE)
        val request = Request.Builder()
            .url("$BASE_URL/api/leaderboard")
            .post(body)
            .build()

        client.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, error: IOException) {
                mainHandler.post { onComplete(Result.failure(error)) }
            }

            override fun onResponse(call: Call, response: Response) {
                response.use {
                    val result: Result<Unit> = if (it.isSuccessful) {
                        Result.success(Unit)
                    } else {
                        Result.failure(IOException("HTTP ${it.code}"))
                    }
                    mainHandler.post { onComplete(result) }
                }
            }
        })
    }

    // 从 JSON 数组提取列表需要的姓名和分数。
    private fun parseRecords(json: JSONArray): List<UserInfo> {
        return List(json.length()) { index ->
            val item = json.getJSONObject(index)
            UserInfo().apply {
                userid = index
                name = item.getString("name")
                score = item.getInt("score")
            }
        }
    }

    override fun getCount(): Int = records.size

    override fun getItem(position: Int): UserInfo = records[position]

    override fun getItemId(position: Int): Long = position.toLong()

    override fun hasStableIds(): Boolean = false

    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        val row = convertView ?: inflater.inflate(R.layout.item_record, parent, false)
        val record = getItem(position)
        row.findViewById<TextView>(R.id.record_name).text = record.name
        row.findViewById<TextView>(R.id.record_score).text = record.score.toString()
        return row
    }

    private companion object {
        const val BASE_URL = "http://8.134.160.203:8080"
        val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
        val client = OkHttpClient.Builder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(5, TimeUnit.SECONDS)
            .writeTimeout(5, TimeUnit.SECONDS)
            .build()
    }
}
