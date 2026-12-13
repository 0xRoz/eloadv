package br.com.eloadv.app

import android.graphics.Bitmap
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.ext.junit.rules.ActivityScenarioRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.StaleObjectException
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import androidx.test.uiautomator.waitForStableInActiveWindow
import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EloAdvAndroidTest {
    @get:Rule
    val rule = ActivityScenarioRule(MainActivity::class.java)
    private val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())

    @Test
    fun registrationKeepsProfessionalIdentityPending() {
        await("Entre na sua conta")
        capture("01-acesso-claro")
        scrollTap("open_register")
        await("Crie sua conta")
        capture("02-cadastro-claro")
        scrollTap("register_example")
        find(By.res("register_phone").textContains("90000-1234"))
        scrollTap("register_continue")
        await("Confirme seu WhatsApp")
        capture("15-confirmacao-whatsapp-claro")
        find(By.res("otp_code")).text = "000000"
        hideKeyboard()
        scrollTap("confirm_otp")
        await("Cadastro recebido")
        await("Ainda falta confirmar sua identidade.")
        capture("03-validacao-pendente-claro")
        scrollTap("open_demo")
        await("Olá, Roberto.")
        await("Falta confirmar sua identidade")
    }

    @Test
    fun dashboardAndTemporaryAuthInBothThemes() {
        signIn()
        capture("04-painel-claro")
        scrollTap("open_channels")
        await("Meus números")
        capture("05-canais-claro")
        tap("tab_auth")
        await("Número fora da sua lista")
        capture("06-auth-temporario-claro")
        scrollTap("start_proof")
        scrollTap("observe_match")
        await("Confirmar conversa")
        capture("16-aprovacao-auth-claro")
        scrollTap("approve_auth")
        await("Confirmada")
        tap("toggle_theme")
        await("Veja quem pediu para confirmar uma conversa.")
        capture("07-auth-confirmado-escuro")
        tap("tab_home")
        await("Olá, Roberto.")
        capture("08-painel-escuro")
    }

    @Test
    fun invitationQrAppearsAfterCreationAndAcceptanceRequiresApproval() {
        signIn()
        scrollTap("open_pair")
        find(By.res("invite_label")).text = "Cliente fictício"
        hideKeyboard()
        scrollTap("create_invite")
        await("Convite para usar uma vez")
        find(By.res("pair_qr"))
        capture("09-pareamento-claro")
        scrollTap("claim_invite")
        await("Aprovar cliente")
        scrollTap("approve_invite")
        await("Meus clientes")
        await("Cliente fictício")
        capture("14-clientes-claro")
    }

    @Test
    fun offlineCheckAndEmergencySuspensionHaveDifferentResults() {
        signIn()
        tap("tab_settings")
        await("Cuide da sua conta e dos seus números.")
        capture("10-ajustes-claro")
        scrollTap("offline_switch")
        click(By.text("Conferir número"), scroll = true)
        click(By.text("Conferir"), scroll = true)
        await("Não foi possível conferir")
        capture("11-check-sem-rede-claro")
        click(By.text("Voltar ao normal"))
        click(By.text("Conferir"), scroll = true)
        await("Número autorizado")
        find(By.res("check_number")).text = "(00) 90000-0089"
        hideKeyboard()
        assertTrue("O resultado anterior deve sumir ao editar a consulta", device.wait(Until.gone(By.res("check_result")), 4_000))
        tap("tab_settings")
        scrollTap("open_emergency")
        scrollTap("suspend_all")
        await("Suspender todos os números?")
        click(By.text("Suspender todos"))
        await("Suspenso")
        capture("12-canais-suspensos-claro")
        tap("tab_settings")
        click(By.text("Conferir número"), scroll = true)
        await("Confira se o advogado autorizou esse número.")
        assertTrue("Uma nova consulta deve começar sem resultado", device.wait(Until.gone(By.res("check_result")), 4_000))
        click(By.text("Conferir"), scroll = true)
        await("Número não confirmado")
    }

    @Test
    fun divergentEvidenceAndRefusalRemainInconclusiveAndRejected() {
        signIn()
        tap("tab_auth")
        scrollTap("start_proof")
        scrollTap("observe_mismatch")
        await("Sem confirmação")
        capture("13-auth-inconclusivo-claro")
        tap("tab_clients")
        await("Meus clientes")
        scrollTap("client_1")
        await("Pode pedir confirmação de conversa.")
        click(By.text("Testar pedido"), scroll = true)
        await("Aguardando")
        scrollTap("start_refusal")
        scrollTap("refuse_auth")
        await("Recusada")
    }

    private fun signIn() {
        scrollTap("login_example")
        scrollTap("sign_in")
        await("Olá, Roberto.")
    }

    private fun tap(tag: String) {
        click(By.res(tag))
    }

    private fun scrollTap(tag: String) {
        click(By.res(tag), scroll = true)
    }

    private fun await(text: String) {
        find(By.textContains(text))
    }

    private fun find(selector: BySelector): UiObject2 = requireNotNull(device.wait(Until.findObject(selector), 8_000)) {
        "Elemento indisponível no emulador: $selector"
    }

    private fun click(selector: BySelector, scroll: Boolean = false) {
        repeat(3) {
            try {
                device.waitForIdle()
                val target = if (scroll) scrollFind(selector) else find(selector)
                target.click()
                return
            } catch (_: StaleObjectException) {
                // A navigation transition can replace the accessibility node before the tap.
            }
        }
        error("Elemento substituído durante a navegação: $selector")
    }

    private fun scrollFind(selector: BySelector): UiObject2 {
        repeat(4) {
            device.wait(Until.findObject(selector), 1_000)?.let { return it }
            val x = device.displayWidth / 2
            device.swipe(x, device.displayHeight * 4 / 5, x, device.displayHeight / 3, 56)
            device.waitForStableInActiveWindow(
                stableTimeoutMs = 3_000,
                stableIntervalMs = 350,
                requireStableScreenshot = false,
            )
        }
        return find(selector)
    }

    private fun hideKeyboard() {
        rule.scenario.onActivity {
            WindowCompat.getInsetsController(it.window, it.window.decorView)
                .hide(WindowInsetsCompat.Type.ime())
        }
        device.waitForIdle()
    }

    private fun capture(name: String) {
        val stable = device.waitForStableInActiveWindow(
            stableTimeoutMs = 8_000,
            stableIntervalMs = 700,
            requireStableScreenshot = true,
        )
        stable.screenshot?.recycle()
        assertTrue("A janela ainda estava em transição ao capturar $name", !stable.isTimeout)
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val directory = requireNotNull(context.getExternalFilesDir("captures"))
        val prefix = if (context.resources.configuration.screenWidthDp <= 360) "compacto-" else ""
        val bitmap = requireNotNull(instrumentation.uiAutomation.takeScreenshot())
        try {
            File(directory, "$prefix$name.png").outputStream().use {
                assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it))
            }
        } finally {
            bitmap.recycle()
        }
    }
}
