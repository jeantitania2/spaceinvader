package com.example.spaceinvader.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.dp
import kotlin.random.Random
import kotlinx.coroutines.delay

private const val TARGET_FPS = 60
private const val FRAME_MS = 1000L / TARGET_FPS

@Composable
fun SpaceInvaderGame(
    modifier: Modifier = Modifier,
    onGameOver: () -> Unit = {},
    onVictory: () -> Unit = {}
) {
    var gameStatus by remember { mutableStateOf<GameStatus>(GameStatus.Playing) }
    var level by remember { mutableIntStateOf(1) }
    var score by remember { mutableIntStateOf(0) }
    var lives by remember { mutableIntStateOf(3) }

    var player by remember {
        mutableStateOf(
            Player(position = Offset(0f, 0f))
        )
    }
    val enemies = remember { mutableStateListOf<Enemy>() }
    val bullets = remember { mutableStateListOf<Bullet>() }
    var nextBulletId by remember { mutableIntStateOf(0) }
    var nextEnemyId by remember { mutableIntStateOf(0) }

    var touchX by remember { mutableFloatStateOf(0f) }
    var screenWidth by remember { mutableFloatStateOf(800f) }
    var screenHeight by remember { mutableFloatStateOf(1200f) }

    // Escala según ancho de pantalla: naves más grandes que ocupen bien la pantalla
    val scale = (screenWidth / 360f).coerceIn(1.2f, 3.5f)
    val playerW = 100f * scale
    val playerH = 68f * scale
    val enemyW = 80f * scale
    val enemyH = 62f * scale
    val bulletW = 10f * scale
    val bulletH = 28f * scale
    val pad = 40f * scale
    val spaceX = 24f * scale
    val spaceY = 18f * scale
    val playerMargin = 120f * scale
    val enemySize = Size(enemyW, enemyH)
    val playerSize = Size(playerW, playerH)

    fun spawnLevel(lvl: Int) {
        enemies.clear()
        bullets.clear()
        val count = LevelConfig.enemyCount(lvl)
        val speed = LevelConfig.enemySpeed(lvl)
        val rows = LevelConfig.enemyRows()
        val maxCols = 6
        val cols = minOf(count / rows, maxCols)
        val actualCount = cols * rows
        val totalW = cols * (enemyW + spaceX) - spaceX
        val startX = (screenWidth - totalW) / 2f + enemyW / 2 + spaceX / 2
        val startY = pad + enemyH / 2
        for (row in 0 until rows) {
            for (col in 0 until cols) {
                if (enemies.size >= actualCount) break
                val x = startX + col * (enemyW + spaceX)
                val y = startY + row * (enemyH + spaceY)
                enemies.add(
                    Enemy(
                        id = nextEnemyId++,
                        position = Offset(x, y),
                        size = enemySize,
                        velocityY = speed
                    )
                )
            }
        }
        player = player.copy(
            position = Offset(screenWidth / 2f, screenHeight - playerMargin),
            size = playerSize
        )
    }

    LaunchedEffect(level, screenWidth, screenHeight) {
        if (screenWidth > 0 && screenHeight > 0) {
            spawnLevel(level)
        }
    }

    LaunchedEffect(gameStatus) {
        if (gameStatus != GameStatus.Playing) return@LaunchedEffect
        while (true) {
            delay(FRAME_MS)
            if (gameStatus != GameStatus.Playing) break

            val dt = FRAME_MS / 1000f

            // Movimiento del jugador (seguir dedo)
            val halfW = player.size.width / 2f
            val newX = (touchX - halfW)
                .coerceIn(halfW, screenWidth - halfW)
            player = player.copy(
                position = player.position.copy(x = newX)
            )

            // Mover balas
            val toRemoveBullets = mutableListOf<Bullet>()
            bullets.forEach { bullet ->
                val newY = bullet.position.y + bullet.speed * dt
                if (newY < -bullet.size.height) {
                    toRemoveBullets.add(bullet)
                } else {
                    val idx = bullets.indexOf(bullet)
                    if (idx >= 0) {
                        bullets[idx] = bullet.copy(position = Offset(bullet.position.x, newY))
                    }
                }
            }
            toRemoveBullets.forEach { bullets.remove(it) }

            // Mover enemigos
            val toRemoveEnemies = mutableListOf<Enemy>()
            bullets.forEach { bullet ->
                enemies.forEach { enemy ->
                    if (bullet.position.x >= enemy.position.x - enemy.size.width / 2 &&
                        bullet.position.x <= enemy.position.x + enemy.size.width / 2 &&
                        bullet.position.y >= enemy.position.y - enemy.size.height / 2 &&
                        bullet.position.y <= enemy.position.y + enemy.size.height / 2
                    ) {
                        toRemoveEnemies.add(enemy)
                        toRemoveBullets.add(bullet)
                        score += 10 * level
                    }
                }
            }
            toRemoveBullets.forEach { bullets.remove(it) }
            toRemoveEnemies.forEach { enemies.remove(it) }

            enemies.forEach { enemy ->
                val newY = enemy.position.y + enemy.velocityY * dt
                if (newY > screenHeight) {
                    gameStatus = GameStatus.GameOver
                    return@LaunchedEffect
                }
                val idx = enemies.indexOf(enemy)
                if (idx >= 0) {
                    enemies[idx] = enemy.copy(position = Offset(enemy.position.x, newY))
                }
            }

            if (enemies.isEmpty()) {
                if (level >= 20) {
                    gameStatus = GameStatus.Victory
                } else {
                    gameStatus = GameStatus.LevelComplete
                }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0D0D1A))
            .onSizeChanged { size ->
                screenWidth = size.width.toFloat()
                screenHeight = size.height.toFloat()
                if (touchX <= 0f) touchX = screenWidth / 2f
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { touchX = it.x },
                    onDrag = { change, _ -> touchX = change.position.x }
                )
            }
            .pointerInput(screenWidth, screenHeight) {
                detectTapGestures(onTap = { offset ->
                    touchX = offset.x
                    if (gameStatus == GameStatus.Playing && bullets.size < 5) {
                        bullets.add(
                            Bullet(
                                id = nextBulletId++,
                                position = Offset(
                                    player.position.x,
                                    player.position.y - player.size.height / 2 - 12f
                                ),
                                size = Size(bulletW, bulletH)
                            )
                        )
                    }
                })
            }
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawGame(
                player = player,
                enemies = enemies,
                bullets = bullets,
                screenWidth = size.width,
                screenHeight = size.height
            )
        }

        // HUD
        Column(
            Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                "Nivel $level  |  Puntos: $score  |  Vidas: $lives",
                color = Color.White,
                style = MaterialTheme.typography.titleSmall
            )
        }

        when (val status = gameStatus) {
            is GameStatus.LevelComplete -> {
                LevelCompleteOverlay(
                    level = level,
                    onNext = {
                        level++
                        gameStatus = GameStatus.Playing
                        spawnLevel(level)
                    }
                )
            }
            is GameStatus.GameOver -> {
                GameOverOverlay(score = score, onRestart = {
                    level = 1
                    score = 0
                    lives = 3
                    gameStatus = GameStatus.Playing
                    spawnLevel(level)
                })
            }
            is GameStatus.Victory -> {
                VictoryOverlay(score = score, onRestart = {
                    level = 1
                    score = 0
                    gameStatus = GameStatus.Playing
                    spawnLevel(level)
                })
            }
            else -> {}
        }
    }
}

@Composable
private fun LevelCompleteOverlay(level: Int, onNext: () -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.7f)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                "¡Nivel $level completado!",
                color = Color(0xFF00E676),
                style = MaterialTheme.typography.headlineMedium
            )
            Button(onClick = onNext) {
                Text("Siguiente nivel")
            }
        }
    }
}

@Composable
private fun GameOverOverlay(score: Int, onRestart: () -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.8f)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                "Game Over",
                color = Color(0xFFFF5252),
                style = MaterialTheme.typography.headlineLarge
            )
            Text("Puntos: $score", color = Color.White)
            Button(onClick = onRestart) {
                Text("Reintentar")
            }
        }
    }
}

@Composable
private fun VictoryOverlay(score: Int, onRestart: () -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.8f)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                "¡Victoria!",
                color = Color(0xFF00E676),
                style = MaterialTheme.typography.headlineLarge
            )
            Text("Puntos finales: $score", color = Color.White)
            Button(onClick = onRestart) {
                Text("Jugar de nuevo")
            }
        }
    }
}

private fun DrawScope.drawGame(
    player: Player,
    enemies: List<Enemy>,
    bullets: List<Bullet>,
    screenWidth: Float,
    screenHeight: Float
) {
    // Estrellas de fondo
    repeat(60) {
        val x = Random.nextFloat() * screenWidth
        val y = Random.nextFloat() * screenHeight
        drawCircle(
            color = Color.White.copy(alpha = 0.3f + Random.nextFloat() * 0.4f),
            radius = 2f,
            center = Offset(x, y)
        )
    }

    bullets.forEach { bullet ->
        drawRect(
            color = Color(0xFF00E676),
            topLeft = Offset(
                bullet.position.x - bullet.size.width / 2,
                bullet.position.y - bullet.size.height / 2
            ),
            size = bullet.size
        )
    }

    enemies.forEach { enemy ->
        drawEnemy(enemy.position, enemy.size)
    }

    drawPlayer(player.position, player.size)
}

private fun DrawScope.drawEnemy(center: Offset, size: Size) {
    val w = size.width / 2f
    val h = size.height / 2f
    val path = Path().apply {
        moveTo(center.x, center.y - h)
        lineTo(center.x + w * 0.8f, center.y)
        lineTo(center.x + w * 0.4f, center.y + h * 0.8f)
        lineTo(center.x, center.y + h)
        lineTo(center.x - w * 0.4f, center.y + h * 0.8f)
        lineTo(center.x - w * 0.8f, center.y)
        close()
    }
    drawPath(path, Color(0xFFFF5252))
    drawPath(path, Color(0xFFE040FB).copy(alpha = 0.5f))
}

private fun DrawScope.drawPlayer(center: Offset, size: Size) {
    val w = size.width / 2f
    val h = size.height / 2f
    val path = Path().apply {
        moveTo(center.x, center.y + h)
        lineTo(center.x + w, center.y - h * 0.5f)
        lineTo(center.x + w * 0.4f, center.y)
        lineTo(center.x, center.y - h)
        lineTo(center.x - w * 0.4f, center.y)
        lineTo(center.x - w, center.y - h * 0.5f)
        close()
    }
    drawPath(path, Color(0xFF00E676))
    drawPath(path, Color(0xFF69F0AE).copy(alpha = 0.6f))
}
