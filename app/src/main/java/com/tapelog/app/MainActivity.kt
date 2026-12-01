package com.tapelog.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.tapelog.app.core.TapeLogTheme
import com.tapelog.app.ui.nav.AppNavHost

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            TapeLogTheme {
                AppNavHost()
            }
        }
    }
}
