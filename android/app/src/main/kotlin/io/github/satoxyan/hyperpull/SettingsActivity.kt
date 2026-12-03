package io.github.satoxyan.hyperpull

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.remember
import io.github.satoxyan.hyperpull.ui.MediaCardSettingsScreen
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController

class SettingsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val controller = remember {
                ThemeController(colorSchemeMode = ColorSchemeMode.System)
            }
            MiuixTheme(controller = controller) {
                MediaCardSettingsScreen()
            }
        }
    }
}
