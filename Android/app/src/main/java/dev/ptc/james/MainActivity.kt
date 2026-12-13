package dev.ptc.james

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.ptc.james.presentation.JamesViewModel
import dev.ptc.james.presentation.MainScreen
import dev.ptc.james.ui.theme.JamesTheme

/**
 * Einstiegspunkt der App: zeigt den Hauptbildschirm ([MainScreen]).
 * Der Darstellungsmodus (System/Hell/Dunkel) kommt aus dem ViewModel-State.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val viewModel: JamesViewModel = viewModel()
            val state by viewModel.state.collectAsState()
            JamesTheme(themeMode = state.themeMode) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    MainScreen(viewModel)
                }
            }
        }
    }
}
