package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import com.example.ui.MayaViewModel
import com.example.ui.theme.MayaTheme

class MainActivity : ComponentActivity() {

    private lateinit var container: MayaContainer

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Pure direct Google AI Studio Gemini REST API mode (zero Firebase)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        container = MayaContainer(applicationContext)
        val viewModel = ViewModelProvider(
            this,
            MayaViewModel.Factory(application, container)
        )[MayaViewModel::class.java]

        setContent {
            MayaTheme {
                MayaApp(viewModel = viewModel)
            }
        }
    }
}
