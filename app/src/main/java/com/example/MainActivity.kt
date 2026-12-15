package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AppThemeMode
import com.example.ui.BakirKhataApp
import com.example.ui.LedgerViewModel
import com.example.ui.theme.BakirKhataTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: LedgerViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            BakirKhataTheme(
                darkTheme = uiState.settings.themeMode == AppThemeMode.DARK,
            ) {
                BakirKhataApp(viewModel = viewModel)
            }
        }
    }
}
