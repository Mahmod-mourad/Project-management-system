package com.rafqio.projects

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.rafqio.projects.core.designsystem.ProjectsTheme
import com.rafqio.projects.feature.startup.StartupGate
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ProjectsTheme {
                StartupGate(versionCode = BuildConfig.VERSION_CODE.toLong()) { AppRoot() }
            }
        }
    }
}
