package com.example.rssreader.companion

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.rssreader.companion.ui.CompanionScreen
import com.example.rssreader.companion.ui.CompanionViewModel
import com.example.rssreader.companion.ui.theme.CompanionTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as CompanionApplication

        setContent {
            CompanionTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    val viewModel: CompanionViewModel = viewModel(
                        factory = CompanionViewModel.factory(app, app.repository),
                    )
                    CompanionScreen(viewModel = viewModel)
                }
            }
        }
    }
}
