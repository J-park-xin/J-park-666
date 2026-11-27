package com.example.rssreader

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.example.rssreader.ui.navigation.RssReaderNavHost
import com.example.rssreader.ui.theme.RssReaderTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // 手动依赖注入：从 Application 容器中取出仓库
        val container = (application as RssReaderApplication).container

        setContent {
            RssReaderTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    RssReaderNavHost(
                        repository = container.rssRepository,
                        bookRepository = container.bookRepository,
                        onlineRepository = container.onlineContentRepository,
                    )
                }
            }
        }
    }
}
