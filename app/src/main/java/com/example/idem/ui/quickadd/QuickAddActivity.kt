package com.example.idem.ui.quickadd

import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.idem.IdemApplication
import com.example.idem.di.AppViewModelFactory
import com.example.idem.ui.theme.IDEMTheme

/**
 * Small floating record window, launched from the quick-add notification.
 * `setShowWhenLocked` lets it appear over the keyguard without unlocking.
 */
class QuickAddActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON,
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val container = (application as IdemApplication).container
        val factory = AppViewModelFactory(container)
        setContent {
            IDEMTheme {
                val vm: QuickAddViewModel = viewModel(factory = factory)
                QuickAddScreen(
                    vm,
                    onClose = { finish() },
                    onSaved = { container.quickAddNotifier.show() },
                )
            }
        }
    }
}
