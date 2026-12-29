package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sameer.deletedmessageviewer.DeletedMessageViewerApp
import com.sameer.deletedmessageviewer.data.model.ThemeMode
import com.sameer.deletedmessageviewer.ui.MainViewModel
import com.sameer.deletedmessageviewer.ui.navigation.DeletedMessageViewerAppContent
import com.sameer.deletedmessageviewer.ui.theme.DeletedMessageViewerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as DeletedMessageViewerApp
        val viewModel = ViewModelProvider(
            this,
            MainViewModel.Factory(app, app.container)
        )[MainViewModel::class.java]

        setContent {
            val preferences by viewModel.preferences.collectAsStateWithLifecycle()
            val darkTheme = when (preferences.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            DeletedMessageViewerTheme(darkTheme = darkTheme) {
                DeletedMessageViewerAppContent(viewModel = viewModel)
            }
        }
    }
}
