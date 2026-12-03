package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.service.BlockerForegroundService
import com.example.ui.navigation.LimitItAppShell
import com.example.ui.theme.LimitItTheme
import com.example.ui.viewmodel.LimitItViewModel

/**
 * SETUP NOTE — Building the APK in Android Studio:
 * 1. Open this project folder in Android Studio.
 * 2. Wait for Gradle Sync to finish.
 * 3. Select Build > Build Bundle(s) / APK(s) > Build APK(s) from the top menu.
 * 4. Click "locate" in the bottom-right notification to find app/build/outputs/apk/debug/app-debug.apk.
 *
 * Runtime Permissions Setup:
 * On first launch, LimitIt guides the user through enabling Usage Access, Accessibility Service,
 * Display over other apps, and Notifications via system Settings screens.
 */
class MainActivity : ComponentActivity() {

    private val viewModel: LimitItViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        BlockerForegroundService.start(this)

        setContent {
            LimitItTheme {
                LimitItAppShell(viewModel = viewModel)
            }
        }
    }
}
