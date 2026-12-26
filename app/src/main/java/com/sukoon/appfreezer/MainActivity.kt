package com.sukoon.appfreezer

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.sukoon.appfreezer.ui.MainViewModel
import com.sukoon.appfreezer.ui.SukoonMainScreen
import com.sukoon.appfreezer.ui.theme.SukoonTheme

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.parseColor("#0A0F14")),
            navigationBarStyle = SystemBarStyle.dark(Color.parseColor("#0A0F14"))
        )
        super.onCreate(savedInstanceState)

        setContent {
            SukoonTheme {
                SukoonMainScreen(viewModel = viewModel)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshEnvironment()
        viewModel.loadApps()
    }
}
