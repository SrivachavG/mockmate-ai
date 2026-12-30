package com.mockmate.ai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.mockmate.ai.core.theme.MockMateTheme
import com.mockmate.ai.ui.navigation.MockMateAppRoot

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as MockMateApp).container
        setContent {
            MockMateTheme(darkTheme = false) {
                MockMateAppRoot(container = container)
            }
        }
    }
}
