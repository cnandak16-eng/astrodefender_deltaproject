package com.example.astrodefender.game

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.View
import android.graphics.Path
import android.view.MotionEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import com.example.astrodefender.api.RetrofitClient
import kotlin.random.Random
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaPlayer
import java.io.File
import android.graphics.Rect



private var mediaPlayer: MediaPlayer? = null
class GameView(context: Context): View(context) {
    private val paint = Paint()
    private var score = 0

    init {
        fetchLaserColor()
        fetchBackgroundImage()
        fetchBackgroundAudio()
    }
    private var survivalTime = 0
    private var timeCounter = 0
    private val spaceship = Spaceship()
    private var rotateLeft = false
    private var rotateRight = false
    private val bullets = mutableListOf<Bullet>()
    private var asteroids = mutableListOf<Asteroid>()
    private var asteroidTimer = 0
    private var GameOver = false
    private var laserColor = Color.WHITE
    private var backgroundBitmap: Bitmap? = null
    private var loading = true

    private fun fetchBackgroundAudio() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val response = RetrofitClient.api.getBackgroundAudio()
                if (response.isSuccessful) {
                    val body = response.body()
                    if (body != null) {
                        val tempFile = File(
                            context.cacheDir,
                            "theme_music.mp3"
                        )
                        tempFile.outputStream().use { output ->
                            body.byteStream().copyTo(output)
                        }
                        mediaPlayer?.release()
                        mediaPlayer = MediaPlayer().apply {
                            setDataSource(
                                tempFile.absolutePath
                            )
                            prepare()
                            isLooping = true
                            start()
                        }
                    }
                }

            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun fetchBackgroundImage() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val response = RetrofitClient.api.getBackgroundImage()
                if (response.isSuccessful) {
                    val stream = response.body()?.byteStream()
                    backgroundBitmap = BitmapFactory.decodeStream(stream)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
            loading = false
            postInvalidate()
        }
    }

    private fun fetchLaserColor() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val response = RetrofitClient.api.getColor()
                laserColor = Color.parseColor(response.color)
            } catch (e: Exception) {
                e.printStackTrace()
                laserColor = Color.WHITE
            }
        }
    }

    private fun fireBullet() {
        val radians = Math.toRadians(spaceship.angle.toDouble())
        val tipX = spaceship.x + kotlin.math.sin(radians).toFloat() * 60f
        val tipY = spaceship.y - kotlin.math.cos(radians).toFloat() * 60f
        bullets.add(
            Bullet(
                tipX,
                tipY,
                spaceship.angle
            )
        )
    }

    override fun onDraw(canvas: Canvas) {
        if (loading) {
            canvas.drawColor(Color.BLACK)
            paint.color = Color.WHITE
            paint.textSize = 80f
            canvas.drawText(
                "Loading...",
                width / 2f - 180f,
                height / 2f,
                paint
            )
            return
        }
        if (GameOver) {
            drawGameOver(canvas)
            return
        }
        super.onDraw(canvas)
        backgroundBitmap?.let {
            canvas.drawBitmap(
                it,
                null,
                android.graphics.Rect(
                    0,
                    0,
                    width,
                    height
                ),
                null
            )
        } ?: canvas.drawColor(Color.BLACK)
        paint.color = Color.WHITE
        paint.textSize = 60f
        paint.style = Paint.Style.FILL
        canvas.drawText(
            "Score: $score",
            50f,
            80f,
            paint
        )
        val hours = survivalTime / 3600
        val minutes = (survivalTime % 3600) / 60
        val seconds = survivalTime % 60
        val formattedTime = String.format("%02d:%02d:%02d", hours, minutes, seconds)
        canvas.drawText(
            "Time: $formattedTime",
            50f,
            150f,
            paint
        )
        paint.color = Color.WHITE
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 5f
        spaceship.x = width / 2f
        spaceship.y = height / 2f
        if (rotateLeft) {
            spaceship.angle -= 5f
        }

        if (rotateRight) {
            spaceship.angle += 5f
        }
        for (bullet in bullets) {
            val radians = Math.toRadians(bullet.angle.toDouble())
            bullet.x += kotlin.math.sin(radians).toFloat() * 20f
            bullet.y -= kotlin.math.cos(radians).toFloat() * 20f
        }
        bullets.removeAll { it.x < 0 || it.x > width || it.y < 0 || it.y > height }
        asteroidTimer++
        timeCounter++
        if (timeCounter >= 60) {
            timeCounter = 0
            survivalTime++
        }
        if (asteroidTimer % 120 == 0) {
            spawnAsteroid()
        }
        asteroids.removeAll { it.x < -100 || it.x > width + 100 || it.y < -100 || it.y > height + 100 }
        for (asteroid in asteroids) {
            asteroid.x += asteroid.dx
            asteroid.y += asteroid.dy
        }
        checkBulletAsteroidCollision()
        checkShipCollision()
        paint.style = Paint.Style.FILL
        paint.color = laserColor
        for (bullet in bullets) {
            canvas.drawCircle(
                bullet.x,
                bullet.y,
                10f,
                paint
            )
        }
        paint.color = Color.WHITE
        val ship = Path()
        ship.moveTo(
            spaceship.x,
            spaceship.y - 60f
        )

        ship.lineTo(
            spaceship.x - 40f,
            spaceship.y + 40f
        )

        ship.lineTo(
            spaceship.x + 40f,
            spaceship.y + 40f
        )
        ship.close()
        canvas.save()

        canvas.rotate(
            spaceship.angle,
            spaceship.x,
            spaceship.y
        )
        paint.style = Paint.Style.STROKE
        paint.color = Color.WHITE
        canvas.drawPath(ship, paint)
        canvas.restore()
        canvas.drawRect(
            0f,
            height - 300f,
            width / 3f,
            height.toFloat(),
            paint
        )
        canvas.drawRect(
            width / 3f,
            height - 300f,
            width * (2f / 3f),
            height.toFloat(),
            paint
        )
        canvas.drawRect(
            width * (2f / 3f),
            height - 300f,
            width.toFloat(),
            height.toFloat(),
            paint
        )
        paint.style = Paint.Style.FILL
        paint.color=Color.DKGRAY
        for (asteroid in asteroids) {
            val radius =
                if (asteroid.large) 60f
                else 30f
            canvas.drawCircle(
                asteroid.x,
                asteroid.y,
                radius,
                paint
            )

        }
        invalidate()
    }
        override fun onTouchEvent(event: MotionEvent): Boolean {
            if (GameOver) {
                if (event.action == MotionEvent.ACTION_DOWN) {
                    restartGame()
                }
                return true
            }
            val third = width / 3f
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    when {
                        event.x < third -> {
                            rotateLeft = true
                        }

                        event.x > third * 2 -> {
                            rotateRight = true
                        }

                        else -> {
                            fireBullet()
                        }
                    }
                }

                MotionEvent.ACTION_UP -> {
                    rotateRight = false
                    rotateLeft = false
                }
            }
            return true

        }

        private fun spawnAsteroid() {
            val side = Random.nextInt(4)
            var x = 0f
            var y = 0f
            var dx = 0f
            var dy = 0f
            if (side == 0) {
                x = Random.nextInt(width).toFloat()
                y = 0f
                dx = Random.nextFloat() * 8f - 4f
                dy = 4f
            } else if (side == 1) {
                x = Random.nextInt(width).toFloat()
                y = height.toFloat()
                dx = Random.nextFloat() * 8f - 4f
                dy = -4f
            } else if (side == 2) {
                x = 0f
                y = Random.nextInt(height).toFloat()
                dx = 4f
                dy = Random.nextFloat() * 8f - 4f
            } else if (side == 3) {
                x = width.toFloat()
                y = Random.nextInt(height).toFloat()
                dx = -4f
                dy = Random.nextFloat() * 8f - 4f
            }
            asteroids.add(
                Asteroid(
                    x,
                    y,
                    dx,
                    dy,
                    true
                )
            )
        }

        private fun checkBulletAsteroidCollision() {
            var bulletsToRemove = mutableListOf<Bullet>()
            var asteroidsToRemove = mutableListOf<Asteroid>()
            val asteroidsToAdd = mutableListOf<Asteroid>()
            for (asteroid in asteroids) {
                for (bullet in bullets) {
                    val dx = asteroid.x - bullet.x
                    val dy = asteroid.y - bullet.y
                    val distance = kotlin.math.sqrt(dx * dx + dy * dy)
                    val asteroidRadius =
                        if (asteroid.large) 60f
                        else 30f
                    if (distance < asteroidRadius + 10f) {
                        bulletsToRemove.add(bullet)
                        asteroidsToRemove.add(asteroid)
                        if (asteroid.large) {
                            score += 10
                            asteroidsToAdd.add(
                                Asteroid(
                                    asteroid.x,
                                    asteroid.y,
                                    asteroid.dx + 2f,
                                    asteroid.dy + 2f,
                                    false
                                )
                            )
                            asteroidsToAdd.add(
                                Asteroid(
                                    asteroid.x,
                                    asteroid.y,
                                    asteroid.dx - 2f,
                                    asteroid.dy - 2f,
                                    false
                                )
                            )
                        } else {
                            score += 20
                        }
                        break
                    }
                }
            }
            bullets.removeAll(bulletsToRemove)
            asteroids.removeAll(asteroidsToRemove)
            asteroids.addAll(asteroidsToAdd)
        }

        private fun drawGameOver(canvas: Canvas) {
            canvas.drawColor(Color.BLACK)
            paint.color = Color.RED
            paint.textSize = 100f
            canvas.drawText(
                "GAME OVER",
                width / 2f - 250f,
                height / 2f,
                paint,
            )
            paint.textSize = 60f

            canvas.drawText(
                "Final Score: $score",
                width / 2f - 180f,
                height / 2f + 100f,
                paint
            )
            val hours = survivalTime / 3600
            val minutes = (survivalTime % 3600) / 60
            val seconds = survivalTime % 60
            val formattedTime = String.format("%02d:%02d:%02d", hours, minutes, seconds)
            canvas.drawText(
                "Survived: $formattedTime",
                width / 2f - 220f,
                height / 2f + 200f,
                paint
            )
            paint.textSize = 60f
            canvas.drawText(
                "Tap Anywhere to restart",
                width / 2f - 280f,
                height / 2f - 280f,
                paint
            )
        }

        private fun checkShipCollision() {
            val shipRadius = 50f
            for (asteroid in asteroids) {
                val dx = asteroid.x - spaceship.x
                val dy = asteroid.y - spaceship.y
                val distance = kotlin.math.sqrt(dx * dx + dy * dy)
                val asteroidRadius =
                    if (asteroid.large) 60f
                    else 30f
                if (distance < asteroidRadius + shipRadius) {
                    GameOver = true
                    mediaPlayer?.pause()
                }
            }
        }

        private fun restartGame() {
            score = 0
            survivalTime = 0
            timeCounter = 0
            asteroidTimer = 0
            GameOver = false
            bullets.clear()
            asteroids.clear()
            spaceship.angle = 0f
            fetchLaserColor()
            mediaPlayer?.seekTo(0)
            mediaPlayer?.start()
            invalidate()
        }

        fun releaseResources() {

            mediaPlayer?.release()
            mediaPlayer = null
        }
    }


