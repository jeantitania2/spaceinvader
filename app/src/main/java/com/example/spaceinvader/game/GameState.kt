package com.example.spaceinvader.game

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size

/**
 * Nave del jugador en la parte inferior.
 */
data class Player(
    val position: Offset,
    val size: Size = Size(48f, 32f),
    val speed: Float = 320f
)

/**
 * Enemigo (nave invasora).
 */
data class Enemy(
    val id: Int,
    val position: Offset,
    val size: Size = Size(36f, 28f),
    val velocityY: Float
)

/**
 * Disparo del jugador.
 */
data class Bullet(
    val id: Int,
    val position: Offset,
    val size: Size = Size(4f, 16f),
    val speed: Float = -600f
)

/**
 * Estado posible del juego.
 */
sealed class GameStatus {
    data object Playing : GameStatus()
    data object LevelComplete : GameStatus()
    data object GameOver : GameStatus()
    data object Victory : GameStatus()
}

/**
 * Configuración por nivel: número de enemigos y velocidad de bajada.
 * Nivel 1: 6 enemigos, velocidad base. Nivel 20: muchos más y más rápido.
 */
object LevelConfig {
    private const val BASE_ENEMIES = 6
    private const val ENEMIES_PER_LEVEL = 2
    private const val BASE_SPEED = 80f
    private const val SPEED_INCREMENT = 25f
    private const val ROWS = 4
    private const val PADDING = 24f
    private const val ENEMY_SPACING_X = 12f
    private const val ENEMY_SPACING_Y = 8f

    fun enemyCount(level: Int): Int {
        val n = (BASE_ENEMIES + (level - 1) * ENEMIES_PER_LEVEL).coerceAtMost(55)
        return (n.coerceAtLeast(BASE_ENEMIES) / ROWS) * ROWS
    }

    fun enemySpeed(level: Int): Float =
        BASE_SPEED + (level - 1) * SPEED_INCREMENT

    fun enemyRows(): Int = ROWS

    fun padding(): Float = PADDING

    fun spacingX(): Float = ENEMY_SPACING_X

    fun spacingY(): Float = ENEMY_SPACING_Y
}
