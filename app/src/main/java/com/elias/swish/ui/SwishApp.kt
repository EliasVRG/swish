package com.elias.swish.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import com.elias.swish.R
import com.elias.swish.data.sampleSessions
import com.elias.swish.ui.screens.HistoryScreen
import com.elias.swish.ui.screens.HomeScreen
import com.elias.swish.ui.screens.RecordingScreen
import com.elias.swish.ui.screens.SetupScreen
import com.elias.swish.ui.screens.SummaryScreen

@Composable
fun SwishApp() {
    // rememberSaveable mantém a tela atual quando o celular gira ou o app volta do fundo.
    var screen by rememberSaveable { mutableStateOf(Screen.Home) }
    // Dados de exemplo até o banco de dados entrar.
    val sessions = remember { sampleSessions() }

    // Botão/gesto de voltar do Android: sobe para a tela "pai". No Início, fecha o app.
    BackHandler(enabled = screen.parent != null) {
        screen = screen.parent ?: Screen.Home
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (screen.showsBottomBar) {
                BottomBar(current = screen, onSelect = { screen = it })
            }
        },
    ) { padding ->
        val modifier = Modifier.padding(padding)
        when (screen) {
            Screen.Home -> HomeScreen(sessions, onStartTraining = { screen = Screen.Setup }, modifier)
            Screen.History -> HistoryScreen(sessions, modifier)
            Screen.Setup -> SetupScreen(
                onBack = { screen = Screen.Home },
                onStartRecording = { screen = Screen.Recording },
                modifier = modifier,
            )
            Screen.Recording -> RecordingScreen(onFinish = { screen = Screen.Summary }, modifier)
            Screen.Summary -> SummaryScreen(
                onDiscard = { screen = Screen.Home },
                onSave = { screen = Screen.History },
                modifier = modifier,
            )
        }
    }
}

@Composable
private fun BottomBar(current: Screen, onSelect: (Screen) -> Unit) {
    val colors = NavigationBarItemDefaults.colors(
        selectedIconColor = MaterialTheme.colorScheme.primary,
        selectedTextColor = MaterialTheme.colorScheme.primary,
        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
        indicatorColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    )
    NavigationBar(containerColor = MaterialTheme.colorScheme.background) {
        NavigationBarItem(
            selected = current == Screen.Home,
            onClick = { onSelect(Screen.Home) },
            icon = { Icon(painterResource(R.drawable.ic_home), contentDescription = null) },
            label = { Text("Início") },
            colors = colors,
        )
        NavigationBarItem(
            selected = current == Screen.History,
            onClick = { onSelect(Screen.History) },
            icon = { Icon(painterResource(R.drawable.ic_history), contentDescription = null) },
            label = { Text("Histórico") },
            colors = colors,
        )
    }
}
