package com.ganpanchange.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ganpanchange.app.di.ViewModels
import com.ganpanchange.app.ui.AppScreen
import com.ganpanchange.app.ui.AppViewModel
import com.ganpanchange.app.ui.theme.GanpanTheme

/** AppCompatActivity so per-app language works on every Android version (NFR-30). */
class MainActivity : AppCompatActivity() {

    private val appViewModel: AppViewModel by viewModels {
        ViewModels.app((application as GanpanApplication).container)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Light theme only (NFR-32): keep dark system-bar icons even when the device is in dark mode,
        // otherwise the auto style turns them white on the cream background.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        setContent {
            GanpanTheme {
                val state by appViewModel.state.collectAsStateWithLifecycle()
                AppScreen(state, appViewModel::onAction)
            }
        }
    }
}
