package br.com.eloadv.app

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import br.com.eloadv.app.data.AuthStatus
import br.com.eloadv.app.data.DemoAction
import br.com.eloadv.app.data.DemoFixtures
import br.com.eloadv.app.data.DemoState
import br.com.eloadv.app.ui.AccessMethod
import br.com.eloadv.app.ui.AccessMethods
import br.com.eloadv.app.ui.AddChannelScreen
import br.com.eloadv.app.ui.ApprovePair
import br.com.eloadv.app.ui.AuthApproval
import br.com.eloadv.app.ui.AuthHistory
import br.com.eloadv.app.ui.AuthProof
import br.com.eloadv.app.ui.AuthRefusal
import br.com.eloadv.app.ui.AuthScreen
import br.com.eloadv.app.ui.ChannelDetail
import br.com.eloadv.app.ui.ChannelsScreen
import br.com.eloadv.app.ui.CheckScreen
import br.com.eloadv.app.ui.ClientDetail
import br.com.eloadv.app.ui.ClientsScreen
import br.com.eloadv.app.ui.EmergencyScreen
import br.com.eloadv.app.ui.HomeScreen
import br.com.eloadv.app.ui.LoginScreen
import br.com.eloadv.app.ui.PairScreen
import br.com.eloadv.app.ui.PendingIdentity
import br.com.eloadv.app.ui.PrivacyScreen
import br.com.eloadv.app.ui.RegisterScreen
import br.com.eloadv.app.ui.SessionsScreen
import br.com.eloadv.app.ui.SettingsScreen
import br.com.eloadv.app.ui.WhatsAppConfirmation

internal object Paths {
    const val Home = "home"
    const val Login = "login"
    const val Register = "register"
    const val Otp = "otp"
    const val Pending = "pending"
    const val Methods = "methods"
    const val Channels = "channels"
    const val AddChannel = "add_channel"
    const val Clients = "clients"
    const val Pair = "pair"
    const val PairApproval = "approve_pair"
    const val Auth = "auth"
    const val History = "history"
    const val Settings = "settings"
    const val Sessions = "sessions"
    const val Privacy = "privacy"
    const val Emergency = "emergency"
    const val Check = "check"
}

internal fun NavHostController.openTab(route: String) {
    navigate(route) {
        popUpTo(Paths.Home)
        launchSingleTop = true
    }
}

@Composable
internal fun EloAdvNavigation(
    nav: NavHostController,
    active: Boolean,
    scenario: () -> DemoState,
    controls: () -> UiControls,
    model: EloAdvViewModel,
    modifier: Modifier,
) {
    NavHost(nav, startDestination = if (active) Paths.Home else Paths.Login, modifier = modifier) {
        if (active) {
            lawyerScreens(nav, scenario, controls, model)
            authScreens(nav, scenario, controls, model)
            settingsScreens(nav, controls, model)
        } else {
            accessScreens(nav, controls, model)
        }
        composable(Paths.Methods) {
            AccessMethods(
                back = { nav.popBackStack() },
                onPassword = {
                    if (active) nav.navigate("method/" + Uri.encode("Senha")) else nav.popBackStack(Paths.Login, false)
                },
                onMethod = { nav.navigate("method/" + Uri.encode(it)) },
            )
        }
        composable("method/{title}") { entry ->
            AccessMethod(entry.arguments?.getString("title").orEmpty()) { nav.popBackStack() }
        }
    }
}

private fun NavGraphBuilder.accessScreens(nav: NavHostController, controls: () -> UiControls, model: EloAdvViewModel) {
    composable(Paths.Login) {
        LoginScreen(
            controls().busy, onSignIn = { model.execute(it) },
            onRegister = { nav.navigate(Paths.Register) }, onMethods = { nav.navigate(Paths.Methods) },
        )
    }
    composable(Paths.Register) {
        RegisterScreen(controls().busy, onBack = { nav.popBackStack() }) {
            model.execute(it) { nav.navigate(Paths.Otp) }
        }
    }
    composable(Paths.Otp) {
        WhatsAppConfirmation(controls().busy, onBack = { nav.popBackStack() }) {
            model.execute(DemoAction.ConfirmWhatsApp(it)) { nav.navigate(Paths.Pending) }
        }
    }
    composable(Paths.Pending) {
        PendingIdentity(controls().busy) { model.execute(DemoAction.OpenDemo) }
    }
}

private fun NavGraphBuilder.lawyerScreens(
    nav: NavHostController, scenario: () -> DemoState, controls: () -> UiControls, model: EloAdvViewModel,
) {
    val back: () -> Unit = { nav.popBackStack() }
    composable(Paths.Home) {
        HomeScreen(
            scenario(),
            onChannels = { nav.navigate(Paths.Channels) }, onPair = { nav.navigate(Paths.Pair) },
            onClients = { nav.openTab(Paths.Clients) }, onHistory = { nav.navigate(Paths.History) },
            onAuth = { nav.openTab(Paths.Auth) },
        )
    }
    composable(Paths.Channels) {
        ChannelsScreen(scenario().channels, back, add = { nav.navigate(Paths.AddChannel) }) { nav.navigate("channel/$it") }
    }
    composable(Paths.AddChannel) {
        AddChannelScreen(controls().busy, back) { label, number ->
            model.execute(DemoAction.AddChannel(label, number)) {
                val id = model.scenario.value.channels.last().id
                nav.navigate("channel/$id") { popUpTo(Paths.AddChannel) { inclusive = true } }
            }
        }
    }
    withId("channel") { id ->
        ChannelDetail(
            scenario().channels.find { it.id == id }, controls().busy, back,
            observe = { model.execute(DemoAction.ObserveChannel(id)) },
            authorize = { model.execute(DemoAction.AuthorizeChannel(id)) },
            suspend = { model.execute(DemoAction.SuspendChannel(id)) },
        )
    }
    composable(Paths.Clients) {
        ClientsScreen(scenario().clients, back, pair = { nav.navigate(Paths.Pair) }) { nav.navigate("client/$it") }
    }
    withId("client") { id ->
        ClientDetail(
            scenario().clients.find { it.id == id }, controls().busy, back,
            suspend = { model.execute(DemoAction.SuspendClient(id)) },
            request = {
                model.execute(DemoAction.RequestAuth(id, DemoFixtures.temporaryNumber)) { nav.openTab(Paths.Auth) }
            },
        )
    }
    composable(Paths.Pair) {
        PairScreen(
            scenario().invite, controls().busy, back,
            create = { model.execute(DemoAction.CreateInvite(it)) },
            claim = { model.execute(DemoAction.ClaimInvite(it)) { nav.navigate(Paths.PairApproval) } },
            approve = { nav.navigate(Paths.PairApproval) },
        )
    }
    composable(Paths.PairApproval) {
        ApprovePair(
            scenario().invite, controls().busy, back,
            approve = { model.execute(DemoAction.ApproveInvite) { nav.openTab(Paths.Clients) } },
            reject = { model.execute(DemoAction.DismissInvite) { nav.openTab(Paths.Clients) } },
        )
    }
}

private fun NavGraphBuilder.authScreens(
    nav: NavHostController, scenario: () -> DemoState, controls: () -> UiControls, model: EloAdvViewModel,
) {
    val proof: (Int) -> Unit = { nav.navigate("proof/$it") }
    val approve: (Int) -> Unit = { nav.navigate("approve_auth/$it") }
    val refuse: (Int) -> Unit = { nav.navigate("refuse_auth/$it") }
    val history: () -> Unit = { nav.navigate(Paths.History) }
    val back: () -> Unit = { nav.popBackStack() }

    composable(Paths.Auth) {
        val requests = scenario().requests
        val current = requests.firstOrNull { it.status == AuthStatus.PENDING } ?: requests.firstOrNull()
        AuthScreen(current, controls().busy, proof, approve, refuse, history)
    }
    composable(Paths.History) {
        AuthHistory(scenario().requests, back) { nav.navigate("request/$it") }
    }
    withId("request") { id ->
        AuthScreen(scenario().requests.find { it.id == id }, controls().busy, proof, approve, refuse, history, back)
    }
    withId("proof") { id ->
        AuthProof(scenario().requests.find { it.id == id }, controls().busy, back) { matches ->
            model.execute(DemoAction.ObserveAuth(id, matches)) {
                if (matches) approve(id) else nav.openTab(Paths.Auth)
            }
        }
    }
    withId("approve_auth") { id ->
        AuthApproval(scenario().requests.find { it.id == id }, controls().busy, back) {
            model.execute(DemoAction.DecideAuth(id, approve = true)) { nav.openTab(Paths.Auth) }
        }
    }
    withId("refuse_auth") { id ->
        AuthRefusal(controls().busy, back) {
            model.execute(DemoAction.DecideAuth(id, approve = false)) { nav.openTab(Paths.Auth) }
        }
    }
}

private fun NavGraphBuilder.settingsScreens(
    nav: NavHostController, controls: () -> UiControls, model: EloAdvViewModel,
) {
    val back: () -> Unit = { nav.popBackStack() }
    val signOut: () -> Unit = { model.execute(DemoAction.SignOut) }
    composable(Paths.Settings) {
        SettingsScreen(
            controls().offline, model::setOffline, onMethods = { nav.navigate(Paths.Methods) },
            onSessions = { nav.navigate(Paths.Sessions) }, onPrivacy = { nav.navigate(Paths.Privacy) },
            onEmergency = { nav.navigate(Paths.Emergency) }, onCheck = { nav.navigate(Paths.Check) }, onSignOut = signOut,
        )
    }
    composable(Paths.Sessions) { SessionsScreen(back, signOut) }
    composable(Paths.Privacy) { PrivacyScreen(back) }
    composable(Paths.Emergency) {
        EmergencyScreen(controls().busy, back) {
            model.execute(DemoAction.SuspendAllChannels) {
                nav.navigate(Paths.Channels) { popUpTo(Paths.Home) }
            }
        }
    }
    composable(Paths.Check) {
        CheckScreen(controls().busy, back, model::consult)
    }
}

private fun NavGraphBuilder.withId(path: String, content: @Composable (Int) -> Unit) {
    composable("$path/{id}", arguments = listOf(navArgument("id") { type = NavType.IntType })) {
        content(requireNotNull(it.arguments).getInt("id"))
    }
}
