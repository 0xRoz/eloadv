package br.com.eloadv.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.unit.dp
import br.com.eloadv.app.R
import br.com.eloadv.app.data.AuthRequestView
import br.com.eloadv.app.data.AuthStatus
import br.com.eloadv.app.data.CheckQuery
import br.com.eloadv.app.data.CheckResult
import br.com.eloadv.app.data.DemoFixtures

@Composable
internal fun AuthScreen(
    request: AuthRequestView?,
    busy: Boolean,
    onProof: (Int) -> Unit,
    onApprove: (Int) -> Unit,
    onReject: (Int) -> Unit,
    onHistory: () -> Unit,
    back: (() -> Unit)? = null,
) {
    Screen(Modifier.testTag("auth_screen")) {
        back?.let { BackLink(it) }
        Heading("Pedidos", "Veja quem pediu para confirmar uma conversa.")
        if (request == null) {
            Panel { Muted("Você ainda não recebeu pedidos.") }
        } else {
            RequestPanel(request)
            if (request.status == AuthStatus.PENDING) {
                AdvButton(
                    if (request.observed) "Revisar resposta" else "Conferir meu número",
                    { if (request.observed) onApprove(request.id) else onProof(request.id) },
                    Modifier.testTag("start_proof"),
                    enabled = !busy,
                )
                AdvButton(
                    "Recusar pedido", { onReject(request.id) }, Modifier.testTag("start_refusal"),
                    enabled = !busy, style = ButtonStyle.Danger,
                )
                Muted("Sua resposta vale só para este pedido.", small = true)
            }
        }
        if (back == null) AdvButton("Pedidos anteriores", onHistory, style = ButtonStyle.Secondary, icon = R.drawable.ic_history)
    }
}

@Composable
private fun RequestPanel(request: AuthRequestView) {
    Panel {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            IconTile(R.drawable.ic_user)
            Column(Modifier.weight(1f)) {
                Text(request.client, style = MaterialTheme.typography.titleMedium)
                Muted(
                    "Pedido às ${localTime(request.createdAt)}",
                    small = true,
                )
            }
            AuthBadge(request.status)
        }
        HorizontalDivider()
        Muted(if (request.registered) "Número cadastrado" else "Número fora da sua lista", small = true)
        Text(request.number, style = MaterialTheme.typography.titleLarge)
        when (request.status) {
            AuthStatus.PENDING -> {
                Text("Você fala com ${request.client} por esse número?")
                Muted("Responda até as ${localTime(request.expiresAt)}.", small = true)
            }
            AuthStatus.CONFIRMED -> {
                request.approvedAt?.let { Muted("Confirmada às ${localTime(it)}. Vale até as ${localTime(request.expiresAt)}.", small = true) }
                Muted("Resultado de teste.", small = true)
            }
            AuthStatus.REJECTED -> Muted("Você recusou o pedido.")
            AuthStatus.EXPIRED -> Muted("O prazo para responder acabou.")
            AuthStatus.INCONCLUSIVE -> Muted("Não foi possível confirmar a conversa.")
        }
    }
}

@Composable
internal fun AuthProof(request: AuthRequestView?, busy: Boolean, back: () -> Unit, observe: (Boolean) -> Unit) {
    Screen(Modifier.testTag("auth_proof")) {
        BackLink(back)
        Heading("Confira seu número", "Veja se é o mesmo número que você usa no WhatsApp.")
        if (request?.status == AuthStatus.PENDING) {
            Panel {
                DetailLine("Cliente", request.client)
                DetailLine("Número", request.number)
            }
            AdvButton("Testar número igual", { observe(true) }, Modifier.testTag("observe_match"), enabled = !busy)
            AdvButton("Testar número diferente", { observe(false) }, Modifier.testTag("observe_mismatch"), enabled = !busy, style = ButtonStyle.Secondary)
            Muted("Aqui você pode testar as duas respostas.", small = true)
        } else {
            Panel { Muted("O pedido já foi encerrado.") }
        }
    }
}

@Composable
internal fun AuthApproval(request: AuthRequestView?, busy: Boolean, back: () -> Unit, approve: () -> Unit) {
    Screen(Modifier.testTag("auth_approval")) {
        BackLink(back)
        Heading("Confirmar conversa", "Confira o pedido antes de responder.")
        if (request?.status == AuthStatus.PENDING && request.observed) {
            Panel {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconTile(R.drawable.ic_finger)
                    Column {
                        Text("O número é o mesmo", style = MaterialTheme.typography.titleMedium)
                        Muted("Pedido de ${request.client}.", small = true)
                    }
                }
                Muted("A confirmação vale só para este pedido de teste.", small = true)
            }
            AdvButton("Confirmar no teste", approve, Modifier.testTag("approve_auth"), enabled = !busy)
            AdvButton("Cancelar", back, style = ButtonStyle.Secondary)
        } else {
            Panel { Muted("Este pedido não pode mais ser confirmado.") }
        }
    }
}

@Composable
internal fun AuthRefusal(busy: Boolean, back: () -> Unit, refuse: () -> Unit) {
    Screen {
        BackLink(back)
        Heading("Recusar pedido", "O cliente recebe a sua resposta.")
        AdvButton("Confirmar recusa", refuse, Modifier.testTag("refuse_auth"), enabled = !busy, style = ButtonStyle.Danger)
        AdvButton("Cancelar", back, style = ButtonStyle.Secondary)
    }
}

@Composable
internal fun AuthHistory(requests: List<AuthRequestView>, back: () -> Unit, select: (Int) -> Unit) {
    Screen(Modifier.testTag("auth_history")) {
        BackLink(back)
        Heading("Pedidos anteriores")
        if (requests.isEmpty()) Panel { Muted("Você ainda não recebeu pedidos.") }
        requests.forEach { request ->
            MenuRow(
                request.client, request.number, R.drawable.ic_history,
                detail = { AuthBadge(request.status) },
                onClick = { select(request.id) },
            )
        }
    }
}

@Composable
internal fun DetailLine(label: String, value: String) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Muted(label, Modifier.weight(1f), small = true)
        Text(value, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
internal fun CheckScreen(busy: Boolean, back: () -> Unit, consult: (CheckQuery, (CheckResult) -> Unit) -> Unit) {
    var query by remember { mutableStateOf(CheckQuery("DEMO-1001", "PI", DemoFixtures.personalNumber)) }
    var lastConsultation by remember { mutableStateOf<Pair<CheckQuery, CheckResult>?>(null) }
    Screen(Modifier.testTag("check_screen")) {
        BackLink(back)
        Heading("Conferir número", "Confira se o advogado autorizou esse número.")
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            AdvField("Número da OAB", query.registration, { query = query.copy(registration = it) }, "DEMO-1001", Modifier.weight(2f))
            RegionField(query.region, { query = query.copy(region = it) }, Modifier.weight(1f))
        }
        AdvField(
            "Número que mandou a mensagem", query.number, { query = query.copy(number = it) }, "(00) 00000-0000",
            keyboard = KeyboardType.Phone, tag = "check_number",
        )
        AdvButton("Conferir", {
            val submitted = query
            lastConsultation = null
            consult(submitted) { lastConsultation = submitted to it }
        }, enabled = !busy)
        lastConsultation?.takeIf { it.first == query }?.second?.let {
            val (label, nextStep, icon) = when (it) {
                CheckResult.AUTHORIZED -> Triple("Número autorizado", "O advogado cadastrou e autorizou esse número.", R.drawable.ic_shield)
                CheckResult.UNCONFIRMED -> Triple("Número não confirmado", "Fale com o advogado por um número que você já conhece.", R.drawable.ic_x)
                CheckResult.UNAVAILABLE -> Triple("Não foi possível conferir", "Confira os dados e tente de novo.", R.drawable.ic_alert)
            }
            Panel(Modifier.testTag("check_result")) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconTile(icon)
                    Column(Modifier.weight(1f)) {
                        Text(label, style = MaterialTheme.typography.titleMedium)
                        Muted(nextStep, small = true)
                    }
                }
            }
        }
    }
}
