package br.com.eloadv.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import br.com.eloadv.app.data.AccessState
import br.com.eloadv.app.ui.AdvIcon
import br.com.eloadv.app.ui.EloAdvTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val model: EloAdvViewModel = viewModel()
            val ui by model.ui.collectAsStateWithLifecycle()
            val dark = ui.dark ?: isSystemInDarkTheme()
            SideEffect {
                val systemBars = WindowCompat.getInsetsController(window, window.decorView)
                systemBars.isAppearanceLightStatusBars = !dark
                systemBars.isAppearanceLightNavigationBars = !dark
            }
            EloAdvTheme(dark) { EloAdvApp(model, ui, dark) }
        }
    }
}

@Composable
@OptIn(ExperimentalComposeUiApi::class)
private fun EloAdvApp(model: EloAdvViewModel, ui: UiControls, dark: Boolean) {
    val state by model.scenario.collectAsStateWithLifecycle()
    val active = state.access == AccessState.DEMO_SESSION
    key(active) {
        val nav = rememberNavController()
        val entry by nav.currentBackStackEntryAsState()
        val selectedTab = tabFor(entry?.destination?.route)
        val snackbar = remember { SnackbarHostState() }
        val latestState by rememberUpdatedState(state)
        val latestUi by rememberUpdatedState(ui)
        LaunchedEffect(ui.message) {
            ui.message?.let {
                snackbar.showSnackbar(it)
                model.clearMessage()
            }
        }

        Scaffold(
            modifier = Modifier.semantics { testTagsAsResourceId = true },
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                AppHeader(
                    dark, ui,
                    onTheme = { model.setDark(!dark) },
                    onAuth = if (active) ({ nav.openTab(Paths.Auth) }) else null,
                    restore = { model.setOffline(false) },
                )
            },
            bottomBar = {
                if (active) AppTabs(selectedTab) { nav.openTab(it) }
            },
            snackbarHost = { SnackbarHost(snackbar) },
        ) { insets ->
            EloAdvNavigation(
                nav, active, scenario = { latestState }, controls = { latestUi }, model = model,
                modifier = Modifier.fillMaxSize().padding(insets).consumeWindowInsets(insets).imePadding(),
            )
        }
    }
}

@Composable
private fun AppHeader(dark: Boolean, ui: UiControls, onTheme: () -> Unit, onAuth: (() -> Unit)?, restore: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(color = colors.background) {
        Column(
            Modifier.fillMaxWidth().statusBarsPadding()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
        ) {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 60.dp).padding(horizontal = 17.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    Image(painterResource(R.drawable.ic_eloadv), contentDescription = null, modifier = Modifier.size(32.dp))
                    Text("EloADV", style = MaterialTheme.typography.titleLarge)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onTheme, modifier = Modifier.testTag("toggle_theme")) {
                        AdvIcon(if (dark) R.drawable.ic_sun else R.drawable.ic_moon, description = if (dark) "Ativar tema claro" else "Ativar tema escuro")
                    }
                    if (onAuth != null) {
                        IconButton(onClick = onAuth) { AdvIcon(R.drawable.ic_bell, description = "Ver pedidos") }
                    }
                }
            }
            Surface(color = colors.primaryContainer) {
                Text(
                    "Modo de teste · Dados de exemplo",
                    Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 5.dp),
                    textAlign = TextAlign.Center, color = colors.onSurfaceVariant,
                    style = MaterialTheme.typography.labelSmall,
                )
            }
            if (ui.offline) {
                Row(
                    Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Sem internet (teste)", Modifier.weight(1f), style = MaterialTheme.typography.labelMedium)
                    TextButton(onClick = restore) { Text("Voltar ao normal") }
                }
            }
            if (ui.busy) LinearProgressIndicator(Modifier.fillMaxWidth().testTag("loading"))
        }
    }
}

private data class Tab(val route: String, val title: String, val icon: Int)

private val tabs = listOf(
    Tab(Paths.Home, "Início", R.drawable.ic_home), Tab(Paths.Auth, "Pedidos", R.drawable.ic_shield),
    Tab(Paths.Clients, "Clientes", R.drawable.ic_users), Tab(Paths.Settings, "Ajustes", R.drawable.ic_settings),
)

@Composable
private fun AppTabs(tab: String, onSelect: (String) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column {
        HorizontalDivider(color = colors.outline)
        NavigationBar(containerColor = colors.surface, tonalElevation = 0.dp) {
            tabs.forEach {
                NavigationBarItem(
                    selected = it.route == tab,
                    onClick = { onSelect(it.route) },
                    icon = {
                        AdvIcon(
                            it.icon, tint = if (it.route == tab) colors.primary else colors.onSurfaceVariant,
                        )
                    },
                    label = { Text(it.title, style = MaterialTheme.typography.labelMedium) },
                    modifier = Modifier.testTag("tab_${it.route}"),
                    colors = NavigationBarItemDefaults.colors(
                        indicatorColor = colors.primaryContainer, selectedTextColor = colors.primary,
                        unselectedTextColor = colors.onSurfaceVariant,
                    ),
                )
            }
        }
    }
}

private fun tabFor(route: String?): String = when (route?.substringBefore('/')) {
    Paths.Auth, Paths.History, "request", "proof", "approve_auth", "refuse_auth" -> Paths.Auth
    Paths.Clients, Paths.Pair, Paths.PairApproval, "client" -> Paths.Clients
    Paths.Settings, Paths.Sessions, Paths.Privacy, Paths.Emergency, Paths.Check, Paths.Methods, "method" -> Paths.Settings
    else -> Paths.Home
}
