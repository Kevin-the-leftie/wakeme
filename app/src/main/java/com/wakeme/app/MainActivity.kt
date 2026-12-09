package com.wakeme.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.wakeme.app.ui.screens.WakeMeAppRoot
import com.wakeme.app.ui.theme.WakeMeTheme
import com.wakeme.app.ui.viewmodel.WakeMeViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: WakeMeViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            WakeMeTheme {
                WakeMeAppRoot(viewModel = viewModel)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshPermissions()
    }
}
