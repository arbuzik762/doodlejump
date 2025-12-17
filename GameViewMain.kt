package com.example.doodlejump

import android.content.Context
import android.graphics.*
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.MotionEvent
import kotlin.random.Random

class GameViewMain(context: Context) : SurfaceView(context), SurfaceHolder.Callback {

    private lateinit var thread: GameThread
    private lateinit var doodler: Doodler
    private val platforms = mutableListOf<Platform>()
    private var score = 0
    private var isGameOver = false
    private var initialized = false

    init {
        holder.addCallback(this)
    }

    private fun initGame() {
        if (initialized) return
        val startX = width / 2f
        val startY = height - 300f
        doodler = Doodler(startX, startY)
        platforms.clear()
        platforms.add(Platform(startX - 100f, startY + 100f, 200f, 40f)) // начальная платформа
        thread = GameThread(holder, this)
        initialized = true
    }

    fun update() {
        if (!isGameOver) {
            doodler.update()
            handlePlatformCollisions()
            moveWorld()
            generatePlatforms()
            checkGameOver()
        }
    }

    private fun moveWorld() {
        val midScreen = height / 2f
        if (doodler.y < midScreen) {
            val dy = midScreen - doodler.y
            doodler.y = midScreen
            platforms.forEach { it.y += dy }
            score += dy.toInt()
        }
    }

    private fun handlePlatformCollisions() {
        platforms.forEach { platform ->
            if (doodler.vy > 0 &&
                doodler.x + doodler.width > platform.x &&
                doodler.x < platform.x + platform.width &&
                doodler.y + doodler.height > platform.y &&
                doodler.y + doodler.height < platform.y + platform.height
            ) {
                doodler.jump()
            }
        }
    }

    private fun generatePlatforms() {
        val minY = platforms.minOfOrNull { it.y } ?: height.toFloat()
        var currentY = minY
        while (currentY > 0) {
            val x = Random.nextFloat() * (width - 200)
            currentY -= Random.nextInt(150, 300)
            platforms.add(Platform(x, currentY.toFloat(), 200f, 40f))
        }
    }

    private fun checkGameOver() {
        if (doodler.y > height) {
            isGameOver = true
        }
    }

    fun restartGame() {
        isGameOver = false
        score = 0
        val startX = width / 2f
        val startY = height - 300f
        doodler = Doodler(startX, startY)
        platforms.clear()
        platforms.add(Platform(startX - 100f, startY + 100f, 200f, 40f))
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (isGameOver && event.action == MotionEvent.ACTION_DOWN) {
            restartGame()
        } else {
            doodler.x = event.x - doodler.width / 2
        }
        return true
    }

    override fun draw(canvas: Canvas) {
        super.draw(canvas)
        canvas.drawColor(Color.WHITE)
        val paint = Paint().apply { color = Color.GREEN }
        platforms.forEach { platform ->
            canvas.drawRect(platform.x, platform.y, platform.x + platform.width, platform.y + platform.height, paint)
        }
        paint.color = Color.BLUE
        canvas.drawRect(doodler.x, doodler.y, doodler.x + doodler.width, doodler.y + doodler.height, paint)
        paint.color = Color.BLACK
        paint.textSize = 50f
        canvas.drawText("Score: $score", 50f, 100f, paint)

        if (isGameOver) {
            paint.textSize = 80f
            canvas.drawText("Game Over! Tap to restart", width / 4f, height / 2f, paint)
        }
    }

    fun resumeGame() {
        initGame()
        if (!thread.isAlive) {
            thread.running = true
            thread.start()
        }
    }

    fun pauseGame() {
        thread.running = false
        try {
            thread.join()
        } catch (e: InterruptedException) {
            e.printStackTrace()
        }
    }

    override fun surfaceCreated(holder: SurfaceHolder) {
        resumeGame()
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {}

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        pauseGame()
    }

    // --- Вспомогательные классы ---

    class Doodler(var x: Float, var y: Float) {
        var width = 100f
        var height = 100f
        var vy = 0f
        private val gravity = 1f
        private val jumpVelocity = -25f   // Прыжок выше (раньше было -20f)
        private val horizontalSpeedFactor = 1.1f // чуть быстрее движение по X

        fun update() {
            vy += gravity
            y += vy
        }

        fun jump() {
            vy = jumpVelocity
        }

        fun moveTo(targetX: Float) {
            // Двигаем к позиции курсора чуть быстрее
            val dx = targetX - x
            x += dx * 0.2f * horizontalSpeedFactor
        }
    }


    class Platform(var x: Float, var y: Float, val width: Float, val height: Float)

    class GameThread(private val surfaceHolder: SurfaceHolder, private val gameView: GameViewMain) : Thread() {
        var running = false

        override fun run() {
            while (running) {
                val canvas = surfaceHolder.lockCanvas()
                if (canvas != null) {
                    synchronized(surfaceHolder) {
                        gameView.update()
                        gameView.draw(canvas)
                    }
                    surfaceHolder.unlockCanvasAndPost(canvas)
                }
                sleep(16) // ~60 FPS
            }
        }
    }
}
