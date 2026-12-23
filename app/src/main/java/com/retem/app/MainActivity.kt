package com.retem.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.retem.app.ui.RetemNavHost
import com.retem.app.ui.RetemViewModel
import com.retem.app.ui.theme.RetemTheme

class MainActivity : ComponentActivity() {

    private val viewModel: RetemViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            RetemTheme {
                RetemNavHost(viewModel = viewModel)
            }
        }
    }
}
