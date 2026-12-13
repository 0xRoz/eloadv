package br.com.eloadv.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import br.com.eloadv.app.R

@Composable
internal fun SettingsScreen(
    offline: Boolean,
    setOffline: (Boolean) -> Unit,
    onMethods: () -> Unit,
    onSessions: () -> Unit,
    onPrivacy: () -> Unit,
    onEmergency: () -> Unit,
    onCheck: () -> Unit,
    onSignOut: () -> Unit,
) {
    Screen(Modifier.testTag("settings_screen")) {
        Heading("Ajustes", "Cuide da sua conta e dos seus números.")
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            MenuRow("Formas de entrar", "Senha e outras formas de acesso", R.drawable.ic_key, onClick = onMethods)
            MenuRow("Aparelhos", "Veja onde você entrou", R.drawable.ic_phone, onClick = onSessions)
            MenuRow("Seus dados", "Veja o que o EloADV mostra", R.drawable.ic_lock, onClick = onPrivacy)
            MenuRow("Perda ou roubo", "Suspenda todos os seus números", R.drawable.ic_alert, modifier = Modifier.testTag("open_emergency"), onClick = onEmergency)
            MenuRow("Conferir número", "Veja o que aparece para o cliente", R.drawable.ic_search, onClick = onCheck)
        }
        Panel {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(Modifier.weight(1f)) {
                    Text("Testar sem internet", style = MaterialTheme.typography.titleMedium)
                    Muted("Veja o que acontece quando a consulta falha.", small = true)
                }
                Switch(
                    checked = offline, onCheckedChange = setOffline,
                    modifier = Modifier.testTag("offline_switch").semantics { contentDescription = "Testar sem internet" },
                )
            }
        }
        AdvButton("Sair", onSignOut, style = ButtonStyle.Secondary, icon = R.drawable.ic_logout)
    }
}

@Composable
internal fun EmergencyScreen(busy: Boolean, back: () -> Unit, onSuspend: () -> Unit) {
    var confirming by remember { mutableStateOf(false) }
    Screen(Modifier.testTag("emergency_screen")) {
        BackLink(back)
        Heading("Perda ou roubo", "Use se perder o celular ou se alguém usar seu número.")
        Panel {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                IconTile(R.drawable.ic_alert)
                Column {
                    Text("Suspender números", style = MaterialTheme.typography.titleMedium)
                    Muted("Seus números deixam de aparecer como autorizados.", small = true)
                }
            }
        }
        AdvButton(
            "Suspender todos", { confirming = true }, Modifier.testTag("suspend_all"),
            enabled = !busy, style = ButtonStyle.Danger,
        )
        AdvButton("Cancelar", back, style = ButtonStyle.Secondary)
    }
    if (confirming) {
        AlertDialog(
            onDismissRequest = { confirming = false },
            title = { Text("Suspender todos os números?") },
            text = { Text("Quem conferir seus números verá “Número não confirmado”. As confirmações desses números perdem a validade.") },
            confirmButton = {
                TextButton(
                    { confirming = false; onSuspend() }, modifier = Modifier.testTag("confirm_suspend_all"),
                ) { Text("Suspender todos") }
            },
            dismissButton = { TextButton({ confirming = false }) { Text("Cancelar") } },
        )
    }
}

@Composable
internal fun SessionsScreen(back: () -> Unit, signOut: () -> Unit) {
    Screen {
        BackLink(back)
        Heading("Aparelhos", "Veja onde você entrou no EloADV.")
        Panel {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                IconTile(R.drawable.ic_phone)
                Column {
                    Text("Este aparelho", style = MaterialTheme.typography.titleMedium)
                    Muted("Conta de teste", small = true)
                }
            }
        }
        AdvButton("Sair", signOut, style = ButtonStyle.Danger)
    }
}

@Composable
internal fun PrivacyScreen(back: () -> Unit) {
    Screen {
        BackLink(back)
        Heading("Seus dados")
        Panel {
            Text("Dados de teste", style = MaterialTheme.typography.titleMedium)
            Muted("O teste usa dados de exemplo. Quem confere um número recebe só a resposta sobre ele.")
        }
        Panel {
            Text("Excluir conta", style = MaterialTheme.typography.titleMedium)
            Muted("Essa opção está prevista para as contas reais.")
        }
    }
}
