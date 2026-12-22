package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.ui.YesStyleHubApp
import com.example.ui.theme.YesStyleHubTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Required: configure Firebase App Check with launch intent before UI or Firebase operations.
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            YesStyleHubTheme {
                YesStyleHubApp()
            }
        }
    }
}
