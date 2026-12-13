package br.com.eloadv.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import br.com.eloadv.app.R
import br.com.eloadv.app.data.DemoAction
import br.com.eloadv.app.data.DemoFixtures
import androidx.compose.ui.unit.dp

@Composable
internal fun LoginScreen(
    busy: Boolean,
    onSignIn: (DemoAction.SignIn) -> Unit,
    onRegister: () -> Unit,
    onMethods: () -> Unit,
) {
    var cpf by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    Screen(Modifier.testTag("login_screen")) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            IconTile(R.drawable.ic_shield, size = 76.dp, iconSize = 38.dp)
        }
        Heading("Entre na sua conta")
        AdvButton("Usar exemplo", {
            cpf = DemoFixtures.identification
            password = DemoFixtures.password
        }, Modifier.testTag("login_example"), style = ButtonStyle.Text)
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            AdvField("CPF", cpf, { cpf = it }, DemoFixtures.identification, tag = "login_cpf")
            AdvField("Senha", password, { password = it }, "Sua senha", keyboard = KeyboardType.Password, secret = true, limit = 64, tag = "login_password")
        }
        AdvButton("Entrar", {
            val action = DemoAction.SignIn(cpf, password)
            password = ""
            onSignIn(action)
        }, Modifier.testTag("sign_in"), enabled = !busy)
        AdvButton("Formas de entrar", onMethods, style = ButtonStyle.Secondary, icon = R.drawable.ic_key)
        AdvButton("Criar conta", onRegister, Modifier.testTag("open_register"), style = ButtonStyle.Text)
    }
}

@Composable
internal fun RegisterScreen(busy: Boolean, onBack: () -> Unit, onContinue: (DemoAction.Register) -> Unit) {
    var cpf by remember { mutableStateOf("") }
    var registration by remember { mutableStateOf("") }
    var region by remember { mutableStateOf("") }
    var number by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    Screen(Modifier.testTag("register_screen")) {
        BackLink(onBack)
        Heading("Crie sua conta", "Cadastro de advogado.")
        AdvButton("Usar exemplo", {
            cpf = DemoFixtures.identification
            registration = DemoFixtures.registration
            region = "PI"
            number = DemoFixtures.personalNumber
            password = DemoFixtures.password
        }, Modifier.testTag("register_example"), style = ButtonStyle.Text)
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            AdvField("CPF", cpf, { cpf = it }, DemoFixtures.identification, tag = "register_cpf")
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                AdvField(
                    "Número da OAB", registration, { registration = it }, DemoFixtures.registration,
                    Modifier.weight(2f), keyboard = KeyboardType.Number, tag = "register_oab",
                )
                RegionField(region, { region = it }, Modifier.weight(1f))
            }
            AdvField("WhatsApp", number, { number = it }, "(00) 00000-0000", keyboard = KeyboardType.Phone, tag = "register_phone")
            AdvField("Senha", password, { password = it }, "Crie uma senha", keyboard = KeyboardType.Password, secret = true, limit = 64)
        }
        AdvButton("Continuar", {
            val action = DemoAction.Register(cpf, registration, region, number, password)
            password = ""
            onContinue(action)
        }, Modifier.testTag("register_continue"), enabled = !busy)
        Muted("Primeiro confirme o WhatsApp. Depois, sua identidade será conferida.", small = true)
    }
}

@Composable
internal fun WhatsAppConfirmation(busy: Boolean, onBack: () -> Unit, onConfirm: (String) -> Unit) {
    var code by remember { mutableStateOf("") }
    Screen(Modifier.testTag("otp_screen")) {
        BackLink(onBack)
        Heading("Confirme seu WhatsApp", "Neste teste, digite o código 000000.")
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            IconTile(R.drawable.ic_chat, size = 76.dp, iconSize = 38.dp)
        }
        AdvField("Código", code, { code = it }, "000000", keyboard = KeyboardType.Number, limit = 6, tag = "otp_code")
        AdvButton("Continuar", { onConfirm(code) }, Modifier.testTag("confirm_otp"), enabled = !busy)
    }
}

@Composable
internal fun PendingIdentity(busy: Boolean, onContinue: () -> Unit) {
    Screen(Modifier.testTag("identity_pending")) {
        Heading("Cadastro recebido", "Ainda falta confirmar sua identidade.")
        Panel {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                IconTile(R.drawable.ic_clock)
                Column {
                    Text("Sua identidade", style = MaterialTheme.typography.titleMedium)
                    Muted("Vamos conferir seu cadastro antes de liberar números de atendimento.", small = true)
                }
            }
        }
        AdvButton("Abrir área de teste", onContinue, Modifier.testTag("open_demo"), enabled = !busy)
    }
}

@Composable
internal fun AccessMethods(back: () -> Unit, onPassword: () -> Unit, onMethod: (String) -> Unit) {
    Screen {
        BackLink(back)
        Heading("Formas de entrar")
        MenuRow("Senha", "Entrar com a senha de teste", R.drawable.ic_lock, onClick = onPassword)
        MenuRow("Palavras de recuperação", "Opção prevista", R.drawable.ic_key) { onMethod("Recuperação") }
        MenuRow("Chave de acesso", "Opção prevista", R.drawable.ic_finger) { onMethod("Chave de acesso") }
        MenuRow("Chave física", "Opção prevista", R.drawable.ic_key) { onMethod("Chave física") }
    }
}

@Composable
internal fun AccessMethod(title: String, back: () -> Unit) {
    Screen {
        BackLink(back)
        Heading(title, "Opção prevista para as contas reais.")
        Panel {
            Text(
                "Para entrar na conta de teste, use a senha de exemplo.",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}
