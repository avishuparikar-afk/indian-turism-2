package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.example.core.AppContainer
import com.example.core.configureAppCheck
import com.example.ui.IndiaExplorerApp
import com.example.ui.theme.IndiaExplorerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before any UI, ViewModels, or Firebase calls
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            val container = remember { AppContainer(applicationContext) }
            IndiaExplorerTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    IndiaExplorerApp(container = container)
                }
            }
        }
    }
}
