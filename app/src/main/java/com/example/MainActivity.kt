package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.Coil
import com.example.ai.configureAppCheck
import com.example.data.local.UserSettings
import com.example.ui.components.FoxImageLoader
import com.example.ui.navigation.FoxNavHost
import com.example.ui.theme.FoxPlayerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before any UI, ViewModels, or Firebase operations
        configureAppCheck(this, intent)

        Coil.setImageLoader { FoxImageLoader.get(applicationContext) }

        val settingsFlow = AppContainer.get(this).settingsDataStore.settingsFlow

        enableEdgeToEdge()
        setContent {
            val settings by settingsFlow.collectAsStateWithLifecycle(initialValue = UserSettings())
            FoxPlayerTheme(themeMode = settings.themeMode) {
                FoxNavHost()
            }
        }
    }
}
