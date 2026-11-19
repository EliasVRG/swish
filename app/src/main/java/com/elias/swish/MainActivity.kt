package com.elias.swish

import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.elias.swish.remote.ShotRemote
import com.elias.swish.ui.SwishApp
import com.elias.swish.ui.theme.SwishTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SwishTheme {
                SwishApp()
            }
        }
    }

    // Durante o treino, os botões de volume marcam cesta/erro em vez de mudar o volume.
    override fun dispatchKeyEvent(event: KeyEvent): Boolean =
        ShotRemote.onKeyEvent(event) || super.dispatchKeyEvent(event)
}
