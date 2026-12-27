package kz.rama.tracker

import android.Manifest
import android.content.Context
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import kz.rama.tracker.ui.Backdrop
import kz.rama.tracker.ui.Intro
import kz.rama.tracker.ui.MainScreen
import kz.rama.tracker.ui.RateTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val prefs = getSharedPreferences("settings", Context.MODE_PRIVATE)
        setContent {
            // Пайдаланушы таңдағанша жүйенің темасы қолданылады.
            var chosen by remember {
                mutableStateOf(if (prefs.contains("dark")) prefs.getBoolean("dark", false) else null)
            }
            val dark = chosen ?: isSystemInDarkTheme()
            LaunchedEffect(dark) {
                val style = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark }
                enableEdgeToEdge(style, style)
            }
            var entered by rememberSaveable { mutableStateOf(false) }
            RateTheme(dark) {
                Backdrop {
                    if (!entered) {
                        Intro(onEnter = { entered = true })
                    } else {
                        val permission = rememberLauncherForActivityResult(
                            ActivityResultContracts.RequestPermission()
                        ) {}
                        LaunchedEffect(Unit) {
                            if (Build.VERSION.SDK_INT >= 33) {
                                permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        }
                        MainScreen(
                            dark = dark,
                            onToggleTheme = {
                                chosen = !dark
                                prefs.edit { putBoolean("dark", !dark) }
                            },
                        )
                    }
                }
            }
        }
    }
}
