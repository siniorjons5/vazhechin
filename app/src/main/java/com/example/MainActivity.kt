package com.example

import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.theme.WordchinTheme
import com.example.wordchin.presentation.GameViewModel
import com.example.wordchin.presentation.ui.WordchinGameScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            WordchinTheme {
                val context = LocalContext.current
                val app = context.applicationContext as Application
                val gameViewModel: GameViewModel = viewModel(factory = GameViewModel.Factory(app))
                WordchinGameScreen(viewModel = gameViewModel)
            }
        }
    }
}
