package com.alfredang.mindfulnesspractice

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb

/** Bottom-tab navigation: Practice, Settings, Feedback, About (mirrors iOS MainTabView). */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Theme.background.toArgb()),
        )
        super.onCreate(savedInstanceState)
        val settings = PracticeSettings.get(this)
        val engine = PlayerEngine.get(this)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(primary = Theme.accent, onPrimary = Theme.auraBottom, background = Theme.background,
                surface = Theme.background)) {
                var tab by rememberSaveable { mutableIntStateOf(0) }
                val tabs = listOf(
                    "Practice" to Icons.Filled.Spa, "Settings" to Icons.Filled.Tune,
                    "Feedback" to Icons.AutoMirrored.Filled.Chat, "About" to Icons.Filled.Info,
                )
                Scaffold(
                    containerColor = Theme.background,
                    bottomBar = {
                        NavigationBar(containerColor = Theme.auraBottom) {
                            tabs.forEachIndexed { i, (label, icon) ->
                                NavigationBarItem(
                                    selected = tab == i, onClick = { tab = i },
                                    icon = { Icon(icon, null) }, label = { Text(label) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = Theme.accent, selectedTextColor = Theme.accent,
                                        indicatorColor = Theme.surfaceStrong,
                                        unselectedIconColor = Theme.ink, unselectedTextColor = Theme.ink),
                                )
                            }
                        }
                    },
                ) { inner ->
                    Box(Modifier.fillMaxSize().padding(bottom = inner.calculateBottomPadding())) {
                        when (tab) {
                            0 -> PracticeScreen(settings, engine)
                            1 -> SettingsScreen(settings)
                            2 -> FeedbackScreen()
                            else -> AboutScreen()
                        }
                    }
                }
            }
        }
    }
}
