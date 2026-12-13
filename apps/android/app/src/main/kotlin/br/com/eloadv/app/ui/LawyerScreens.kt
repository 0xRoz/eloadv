package br.com.eloadv.app.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import br.com.eloadv.app.R
import br.com.eloadv.app.data.AuthStatus
import br.com.eloadv.app.data.ChannelStatus
import br.com.eloadv.app.data.DemoChannel
import br.com.eloadv.app.data.DemoClient
import br.com.eloadv.app.data.DemoInvite
import br.com.eloadv.app.data.DemoState
import br.com.eloadv.app.data.InviteStatus
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import kotlin.math.floor

@Composable
internal fun HomeScreen(
    state: DemoState,
    onChannels: () -> Unit,
    onPair: () -> Unit,
    onClients: () -> Unit,
    onHistory: () -> Unit,
    onAuth: () -> Unit,
) {
    val pending = state.requests.filter { it.status == AuthStatus.PENDING }
    Screen(Modifier.testTag("home_screen")) {
        Heading("Olá, Roberto.", "Veja seus números e pedidos.")
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(HeroBackground)) {
            Canvas(Modifier.matchParentSize()) {
                val center = Offset(size.width - 11.dp.toPx(), 30.dp.toPx())
                drawCircle(Color.White.copy(alpha = 0.035f), 113.dp.toPx(), center)
                drawCircle(Color.White.copy(alpha = 0.035f), 92.dp.toPx(), center)
                drawCircle(HeroBackground, 72.dp.toPx(), center)
            }
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                AdvIcon(R.drawable.ic_shield, tint = Color(0xFFA3C5FF), size = 30.dp)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(7.dp).clip(RoundedCornerShape(50)).background(Color(0xFF8AB4FF)))
                    Text(
                        if (state.identityPending) "Falta confirmar sua identidade" else "Conta de teste",
                        style = MaterialTheme.typography.labelMedium, color = HeroSecondary,
                    )
                }
                Text("Números de atendimento", style = MaterialTheme.typography.titleLarge, color = Color.White)
                Text(
                    "Você escolhe quais números autorizar.",
                    style = MaterialTheme.typography.bodySmall, color = HeroSecondary,
                )
                HorizontalDivider(color = Color.White.copy(alpha = 0.17f))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    HeroMetric(
                        state.channels.count { it.status == ChannelStatus.AUTHORIZED },
                        "Números autorizados", Modifier.weight(1f),
                    )
                    HeroMetric(state.clients.count { it.paired }, "Clientes ativos", Modifier.weight(1f))
                }
            }
        }
        MenuRow(
            when (pending.size) {
                0 -> "Tudo em dia"
                1 -> "1 pedido para responder"
                else -> "${pending.size} pedidos para responder"
            },
            pending.firstOrNull()?.let { "${it.client} espera sua resposta." } ?: "Veja seus pedidos.",
            R.drawable.ic_shield,
            modifier = Modifier.testTag("open_pending_auth"),
            container = MaterialTheme.colorScheme.primaryContainer,
            onClick = onAuth,
        )
        Text("Acesso rápido", style = MaterialTheme.typography.titleMedium)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Shortcut("Meus números", R.drawable.ic_chat, Modifier.weight(1f).testTag("open_channels"), onChannels)
                Shortcut("Convidar cliente", R.drawable.ic_qr, Modifier.weight(1f).testTag("open_pair"), onPair)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Shortcut("Meus clientes", R.drawable.ic_users, Modifier.weight(1f), onClients)
                Shortcut("Pedidos anteriores", R.drawable.ic_history, Modifier.weight(1f), onHistory)
            }
        }
    }
}

@Composable
private fun HeroMetric(count: Int, label: String, modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(count.toString(), style = MaterialTheme.typography.headlineMedium, color = Color.White)
        Text(label, style = MaterialTheme.typography.bodySmall, color = HeroSecondary)
    }
}

@Composable
private fun Shortcut(label: String, @DrawableRes icon: Int, modifier: Modifier, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 92.dp),
        shape = RoundedCornerShape(17.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            AdvIcon(icon, tint = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
internal fun ChannelsScreen(channels: List<DemoChannel>, back: () -> Unit, add: () -> Unit, detail: (Int) -> Unit) {
    Screen(Modifier.testTag("channels_screen")) {
        BackLink(back)
        Heading("Meus números", "Números de WhatsApp que você usa para atender.")
        if (channels.isEmpty()) {
            Panel { Muted("Você ainda não cadastrou um número.") }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                channels.forEach { channel ->
                    MenuRow(
                        channel.label, channel.number, R.drawable.ic_chat,
                        modifier = Modifier.testTag("channel_${channel.id}"),
                        detail = { ChannelBadge(channel.status) },
                        onClick = { detail(channel.id) },
                    )
                }
            }
        }
        AdvButton("Adicionar número", add, Modifier.testTag("add_channel"), icon = R.drawable.ic_plus)
        Muted("Só você vê esta lista. O cliente confere um número por vez.", small = true)
    }
}

@Composable
internal fun AddChannelScreen(busy: Boolean, back: () -> Unit, save: (String, String) -> Unit) {
    var label by remember { mutableStateOf("") }
    var number by remember { mutableStateOf("") }
    Screen {
        BackLink(back)
        Heading("Adicionar número", "Use um número de WhatsApp seu ou do escritório.")
        AdvField("Nome para o número", label, { label = it }, "Ex.: Escritório")
        AdvField("WhatsApp", number, { number = it }, "(00) 00000-0000", keyboard = KeyboardType.Phone)
        AdvButton("Continuar", { save(label, number) }, enabled = !busy)
        Muted("Só você vê o nome. Na próxima tela, confirme que usa esse número.", small = true)
    }
}

@Composable
internal fun ChannelDetail(
    channel: DemoChannel?, busy: Boolean, back: () -> Unit,
    observe: () -> Unit, authorize: () -> Unit, suspend: () -> Unit,
) {
    var confirmSuspension by remember { mutableStateOf(false) }
    Screen {
        BackLink(back)
        Heading("Editar número")
        if (channel == null) {
            Panel { Muted("Esse número não está disponível.") }
        } else {
            Panel {
                Text(channel.label, style = MaterialTheme.typography.titleLarge)
                Muted(channel.number)
                ChannelBadge(channel.status)
            }
            when (channel.status) {
                ChannelStatus.PENDING, ChannelStatus.SUSPENDED -> {
                    AdvButton("Testar confirmação", observe, enabled = !busy)
                    Muted("Esta confirmação usa dados de teste.", small = true)
                }
                ChannelStatus.OBSERVED -> AdvButton("Autorizar número", authorize, enabled = !busy)
                ChannelStatus.AUTHORIZED -> AdvButton(
                    "Suspender número", { confirmSuspension = true }, enabled = !busy, style = ButtonStyle.Danger,
                )
            }
        }
    }
    if (confirmSuspension) {
        AlertDialog(
            onDismissRequest = { confirmSuspension = false },
            title = { Text("Suspender número?") },
            text = { Text("Quem conferir esse número verá “Número não confirmado”.") },
            confirmButton = { TextButton({ confirmSuspension = false; suspend() }) { Text("Suspender") } },
            dismissButton = { TextButton({ confirmSuspension = false }) { Text("Cancelar") } },
        )
    }
}

@Composable
internal fun ClientsScreen(clients: List<DemoClient>, back: () -> Unit, pair: () -> Unit, select: (Int) -> Unit) {
    Screen(Modifier.testTag("clients_screen")) {
        BackLink(back)
        Heading("Meus clientes", "Veja quem pode pedir confirmação de conversa.")
        if (clients.isEmpty()) {
            Panel { Muted("Você ainda não confirmou nenhum cliente.") }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                clients.forEach { client ->
                    MenuRow(
                        client.label, if (client.paired) "Pode fazer pedidos" else "Pedidos suspensos", R.drawable.ic_user,
                        modifier = Modifier.testTag("client_${client.id}"),
                        detail = {
                            if (client.paired) StatusLabel("Ativo", LocalStatusColors.current.success, R.drawable.ic_check)
                            else StatusLabel("Suspenso", MaterialTheme.colorScheme.error, R.drawable.ic_x)
                        },
                        onClick = { select(client.id) },
                    )
                }
            }
        }
        AdvButton("Convidar cliente", pair, Modifier.testTag("clients_pair"), icon = R.drawable.ic_plus)
    }
}

@Composable
internal fun ClientDetail(client: DemoClient?, busy: Boolean, back: () -> Unit, suspend: () -> Unit, request: () -> Unit) {
    var confirmSuspension by remember { mutableStateOf(false) }
    Screen {
        BackLink(back)
        Heading("Cliente")
        if (client == null) {
            Panel { Muted("Esse cliente não está disponível.") }
        } else {
            Panel {
                Text(client.label, style = MaterialTheme.typography.titleLarge)
                Muted(if (client.paired) "Pode pedir confirmação de conversa." else "Pedidos suspensos.")
            }
            if (client.paired) {
                AdvButton("Testar pedido", request, enabled = !busy)
                AdvButton("Suspender pedidos", { confirmSuspension = true }, enabled = !busy, style = ButtonStyle.Danger)
            }
        }
    }
    if (confirmSuspension) {
        AlertDialog(
            onDismissRequest = { confirmSuspension = false },
            title = { Text("Suspender pedidos?") },
            text = { Text("Esse cliente deixa de poder pedir novas confirmações.") },
            confirmButton = { TextButton({ confirmSuspension = false; suspend() }) { Text("Suspender") } },
            dismissButton = { TextButton({ confirmSuspension = false }) { Text("Cancelar") } },
        )
    }
}

@Composable
internal fun PairScreen(invite: DemoInvite?, busy: Boolean, back: () -> Unit, create: (String) -> Unit, claim: (String) -> Unit, approve: () -> Unit) {
    var label by remember { mutableStateOf(invite?.label.orEmpty()) }
    Screen(Modifier.testTag("pair_screen")) {
        BackLink(back)
        Heading("Convidar cliente", "Só você vê o nome que usar aqui.")
        AdvField("Nome do cliente", label, { label = it }, "Ex.: Maria", tag = "invite_label")
        when (invite?.status) {
            null, InviteStatus.EXPIRED -> {
                if (invite != null) Panel { Muted("O prazo do convite acabou. Crie outro.") }
                AdvButton("Criar convite", { create(label) }, Modifier.testTag("create_invite"), enabled = !busy)
            }
            InviteStatus.OPEN -> {
                Panel {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        InviteQr(invite.code)
                        Text("Convite para usar uma vez", style = MaterialTheme.typography.titleMedium)
                        Muted("Código QR de teste. Use até as ${localTime(invite.expiresAt)}.", small = true)
                    }
                }
                AdvButton("Testar aceite", { claim(invite.code) }, Modifier.testTag("claim_invite"), enabled = !busy)
            }
            InviteStatus.CLAIMED -> AdvButton("Ver quem aceitou", approve, enabled = !busy)
        }
        Muted("Antes de aprovar, confirme quem aceitou por um contato que você já conhece.", small = true)
    }
}

@Composable
internal fun ApprovePair(invite: DemoInvite?, busy: Boolean, back: () -> Unit, approve: () -> Unit, reject: () -> Unit) {
    Screen {
        BackLink(back)
        Heading("Aprovar cliente", "Veja quem aceitou o convite.")
        if (invite?.status == InviteStatus.CLAIMED) {
            Panel {
                Text(invite.label, style = MaterialTheme.typography.titleMedium)
                Muted("Convite de teste aceito.")
            }
            AdvButton("Aprovar cliente", approve, Modifier.testTag("approve_invite"), enabled = !busy)
            AdvButton("Recusar convite", reject, enabled = !busy, style = ButtonStyle.Danger)
        } else {
            Panel { Muted("Você ainda não tem um convite aceito.") }
        }
    }
}

@Composable
private fun InviteQr(code: String) {
    val matrix = remember(code) { QRCodeWriter().encode(code, BarcodeFormat.QR_CODE, 0, 0) }
    Canvas(
        Modifier.size(146.dp).clip(RoundedCornerShape(8.dp)).background(Color.White)
            .testTag("pair_qr").semantics { contentDescription = "Código QR do convite de teste" },
    ) {
        val unit = floor(size.minDimension / matrix.width)
        val start = (size.width - unit * matrix.width) / 2f
        for (y in 0 until matrix.height) {
            for (x in 0 until matrix.width) {
                if (matrix[x, y]) drawRect(HeroBackground, Offset(start + x * unit, start + y * unit), Size(unit, unit))
            }
        }
    }
}
