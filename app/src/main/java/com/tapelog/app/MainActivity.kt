package com.tapelog.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.mutableStateOf
import com.tapelog.app.core.TapeLogTheme
import com.tapelog.app.ui.nav.AppNavHost

class MainActivity : ComponentActivity() {
    private val widgetAction = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        widgetAction.value = intent?.action
        setContent {
            TapeLogTheme {
                AppNavHost(
                    widgetAction = widgetAction.value,
                    onWidgetActionConsumed = { widgetAction.value = null },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        widgetAction.value = intent.action
    }
}
