package com.example.spaceinvader

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import com.example.spaceinvader.game.SpaceInvaderGame
import com.example.spaceinvader.ui.theme.SpaceInvaderTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SpaceInvaderTheme {
                SpaceInvaderGame(modifier = Modifier.fillMaxSize())
            }
        }
    }
}