package com.example.aircraftwarandroid

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.Log
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView
import edu.hitsz.application.AndroidGameEngine
import edu.hitsz.application.ImageManager
import edu.hitsz.basic.AbstractFlyingObject

class BaseGame(context: Context) : SurfaceView(context), SurfaceHolder.Callback, Runnable {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG);
    private val engine = AndroidGameEngine();

    @Volatile
    private var running = false;

    @Volatile
    private var surfaceReady = false;
    private var gameThread: Thread? = null;
    private var backgroundTop = 0f;
    private var scale = 1f

    init {
        holder.setFormat(android.graphics.PixelFormat.RGBA_8888); setZOrderOnTop(true); holder.addCallback(
            this
        ); setBackgroundColor(Color.BLACK)
    }

    override fun surfaceCreated(holder: SurfaceHolder) {
        Log.i(TAG, "surfaceCreated valid=${holder.surface.isValid}"); surfaceReady =
            true; resumeGame()
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
        scale = width / LOGICAL_WIDTH
        engine.setPlayfieldHeight((height / scale).toInt())
        Log.i(
            TAG,
            "surfaceChanged ${width}x$height logicalHeight=${(height / scale).toInt()}"
        )
    }

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        surfaceReady = false; stopGame()
    }

    @Synchronized
    fun resumeGame() {
        if (!surfaceReady || running) return; running = true; gameThread =
            Thread(this, "aircraft-war-loop").also { it.start() }
    }

    @Synchronized
    fun stopGame() {
        running = false;
        val thread = gameThread; gameThread =
            null; if (thread != null && thread !== Thread.currentThread()) {
            thread.join(500)
        }
    }

    override fun run() {
        var firstFrame = true; while (running) {
            try {
                synchronized(engine) {
                    if (engine.hero.hp > 0) {
                        engine.update(); backgroundTop =
                            (backgroundTop + 3f) % height.coerceAtLeast(1)
                    }
                }; drawFrame(firstFrame); firstFrame = false; Thread.sleep(40)
            } catch (error: InterruptedException) {
                running = false
            } catch (error: Throwable) {
                Log.e(TAG, "Game loop failed", error); running = false
            }
        }
    }

    private fun drawFrame(firstFrame: Boolean) {
        val canvas = holder.lockCanvas() ?: run {
            if (firstFrame) Log.e(
                TAG,
                "lockCanvas returned null, surfaceValid=${holder.surface.isValid}"
            ); return
        }; try {
            canvas.drawColor(Color.BLACK); drawBackground(canvas); synchronized(engine) {
                canvas.save(); canvas.scale(
                scale,
                scale
            ); drawObject(
                canvas,
                ImageManager.HERO_IMAGE,
                engine.hero
            ); engine.enemies.forEach {
                drawObject(
                    canvas,
                    it.image,
                    it
                )
            }; engine.heroBullets.forEach {
                drawObject(
                    canvas,
                    it.image,
                    it
                )
            }; engine.enemyBullets.forEach { drawObject(canvas, it.image, it) }; paint.color =
                Color.WHITE; paint.textSize = 22f; canvas.drawText(
                "SCORE: ${engine.score}",
                14f,
                28f,
                paint
            ); canvas.drawText(
                "LIFE: ${engine.hero.hp}",
                14f,
                56f,
                paint
            ); if (engine.hero.hp <= 0) {
                paint.color = Color.RED; paint.textSize = 42f; canvas.drawText(
                    "GAME OVER",
                    140f,
                    (height / scale) / 2f,
                    paint
                )
            };engine.props.forEach { drawObject(canvas, it.image, it) }; canvas.restore() };
            if (firstFrame) Log.i(
                TAG,
                "first frame posted size=${canvas.width}x${canvas.height} bg=${ImageManager.BACKGROUND_IMAGE?.width}x${ImageManager.BACKGROUND_IMAGE?.height}"
            )
        } finally {
            holder.unlockCanvasAndPost(canvas)
        }
    }

    private fun drawBackground(canvas: Canvas) {
        val image = ImageManager.BACKGROUND_IMAGE ?: return;
        val first = RectF(0f, backgroundTop - height, width.toFloat(), backgroundTop);
        val second =
            RectF(0f, backgroundTop, width.toFloat(), backgroundTop + height); canvas.drawBitmap(
            image,
            null,
            first,
            paint
        ); canvas.drawBitmap(image, null, second, paint)
    }

    private fun drawObject(
        canvas: Canvas,
        image: android.graphics.Bitmap?,
        state: AbstractFlyingObject
    ) {
        if (image != null) canvas.drawBitmap(
            image,
            state.locationX - image.width / 2f,
            state.locationY - image.height / 2f,
            paint
        )
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_DOWN || event.action == MotionEvent.ACTION_MOVE) {
            scale = width / 512f; synchronized(engine) {
                engine.hero.setLocation(
                    (event.x / scale).coerceIn(
                        46f,
                        466f
                    ).toDouble(),
                    (event.y / scale).coerceIn(48f, (height / scale - 48f).coerceAtLeast(48f))
                        .toDouble()
                )
            }
        }; return true
    }

    companion object {
        private const val TAG = "BaseGame"
        private const val LOGICAL_WIDTH = 512f
    }
}
