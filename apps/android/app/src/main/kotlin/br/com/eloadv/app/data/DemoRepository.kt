package br.com.eloadv.app.data

import java.time.Clock
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

interface EloAdvRepository {
    val state: StateFlow<DemoState>
    suspend fun execute(action: DemoAction)
    suspend fun refresh()
    suspend fun check(query: CheckQuery): CheckResult
}

/**
 * In-process transport, identities and registry for the Android demonstration.
 * This repository has no enrollment, messaging or production authentication adapter.
 */
class InMemoryDemoRepository(
    private val clock: Clock = Clock.systemUTC(),
) : EloAdvRepository {
    private val mutex = Mutex()
    private var access = AccessState.SIGNED_OUT
    private var identityPending = false
    private var invite: DemoInvite? = null
    private val channels = mutableListOf(
        DemoChannel(1, "WhatsApp pessoal", DemoFixtures.personalNumber, ChannelStatus.AUTHORIZED, 1),
        DemoChannel(2, "Escritório", DemoFixtures.officeNumber, ChannelStatus.AUTHORIZED, 1),
    )
    private val clients = mutableListOf(
        DemoClient(1, DemoFixtures.clientName, paired = true),
        DemoClient(2, "João", paired = true),
    )
    private val requests = mutableListOf(
        newRequest(1, clients[1], DemoFixtures.officeNumber, now() - 86_400),
        newRequest(2, clients[0], DemoFixtures.temporaryNumber, now()),
    )
    private val snapshots = MutableStateFlow(snapshot())
    override val state: StateFlow<DemoState> = snapshots.asStateFlow()

    override suspend fun execute(action: DemoAction) = mutex.withLock {
        when (action) {
            is DemoAction.SignIn -> signIn(action)
            is DemoAction.Register -> register(action)
            is DemoAction.ConfirmWhatsApp -> confirmWhatsApp(action.code)
            DemoAction.OpenDemo -> {
                requireState(access == AccessState.IDENTITY_PENDING, "Confirme seu WhatsApp no teste primeiro.")
                access = AccessState.DEMO_SESSION
            }
            DemoAction.SignOut -> {
                access = AccessState.SIGNED_OUT
                invite = null
            }
            else -> {
                requireState(access == AccessState.DEMO_SESSION, "Entre na área de teste.")
                applyLawyerAction(action)
            }
        }
        snapshots.value = snapshot()
    }

    override suspend fun refresh() = mutex.withLock {
        snapshots.value = snapshot()
    }

    private fun signIn(action: DemoAction.SignIn) {
        requireState(
            action.identification.filter(Char::isDigit) == "00000000000" &&
                action.password == DemoFixtures.password,
            "Toque em Usar exemplo para preencher o CPF e a senha de teste.",
        )
        access = AccessState.DEMO_SESSION
    }

    private fun register(action: DemoAction.Register) {
        requireState(
            action.cpf.filter(Char::isDigit) == "00000000000" &&
                action.registration == DemoFixtures.registration &&
                action.region in DemoFixtures.regions,
            "Use o CPF e o número da OAB de teste. Escolha o estado.",
        )
        demoPhone(action.number)
        requireState(action.password.length >= 8, "A senha de teste precisa ter oito caracteres.")
        access = AccessState.WHATSAPP_PENDING
    }

    private fun confirmWhatsApp(code: String) {
        requireState(access == AccessState.WHATSAPP_PENDING, "Comece pelo cadastro de teste.")
        requireState(code == DemoFixtures.confirmationCode, "Digite o código de teste 000000.")
        identityPending = true
        access = AccessState.IDENTITY_PENDING
    }

    private fun applyLawyerAction(action: DemoAction) {
        when (action) {
            is DemoAction.AddChannel -> addChannel(action)
            is DemoAction.ObserveChannel -> updateChannel(action.id) { channel ->
                requireState(
                    channel.status == ChannelStatus.PENDING || channel.status == ChannelStatus.SUSPENDED,
                    "Você já confirmou esse número.",
                )
                channel.copy(status = ChannelStatus.OBSERVED)
            }
            is DemoAction.AuthorizeChannel -> updateChannel(action.id) { channel ->
                requireState(channel.status == ChannelStatus.OBSERVED, "Confirme que usa esse número antes de autorizar.")
                channel.copy(status = ChannelStatus.AUTHORIZED, revision = channel.revision + 1)
            }
            is DemoAction.SuspendChannel -> updateChannel(action.id, ::suspended)
            DemoAction.SuspendAllChannels -> channels.indices.forEach { channels[it] = suspended(channels[it]) }
            is DemoAction.CreateInvite -> createInvite(action.label)
            is DemoAction.ClaimInvite -> claimInvite(action.code)
            DemoAction.ApproveInvite -> approveInvite()
            DemoAction.DismissInvite -> invite = null
            is DemoAction.SuspendClient -> suspendClient(action.id)
            is DemoAction.RequestAuth -> requestAuth(action)
            is DemoAction.ObserveAuth -> observeAuth(action)
            is DemoAction.DecideAuth -> decideAuth(action)
            else -> error("Unexpected lawyer action")
        }
    }

    private fun addChannel(action: DemoAction.AddChannel) {
        val number = demoPhone(action.number)
        requireState(channels.size < 12, "O teste já tem doze números.")
        requireState(channels.none { it.number == number }, "Esse número já está cadastrado.")
        channels += DemoChannel((channels.lastOrNull()?.id ?: 0) + 1, validLabel(action.label), number, ChannelStatus.PENDING)
    }

    private fun updateChannel(id: Int, update: (DemoChannel) -> DemoChannel) {
        val index = channels.indexOfFirst { it.id == id }
        requireState(index >= 0, "Esse número não está disponível.")
        channels[index] = update(channels[index])
    }

    private fun suspended(channel: DemoChannel): DemoChannel =
        if (channel.status == ChannelStatus.SUSPENDED) channel
        else channel.copy(status = ChannelStatus.SUSPENDED, revision = channel.revision + 1)

    private fun createInvite(label: String) {
        requireState(clients.size < 12, "O cenário já tem doze clientes.")
        invite = DemoInvite(validLabel(label), "ELOADV-DEMO:${UUID.randomUUID()}", now() + 600, InviteStatus.OPEN)
    }

    private fun claimInvite(code: String) {
        val current = activeInvite()
        requireState(current.status == InviteStatus.OPEN && current.code == code, "O convite já foi usado ou é inválido.")
        invite = current.copy(status = InviteStatus.CLAIMED)
    }

    private fun approveInvite() {
        val current = activeInvite()
        requireState(current.status == InviteStatus.CLAIMED, "Espere o cliente aceitar o convite.")
        clients += DemoClient((clients.lastOrNull()?.id ?: 0) + 1, current.label, paired = true)
        invite = null
    }

    private fun activeInvite(): DemoInvite {
        val current = invite ?: throw DemoProblem("Gere um convite primeiro.")
        requireState(now() < current.expiresAt, "O prazo do convite acabou. Crie outro.")
        return current
    }

    private fun suspendClient(id: Int) {
        val index = clients.indexOfFirst { it.id == id }
        requireState(index >= 0, "Esse cliente não está disponível.")
        val client = clients[index]
        if (client.paired) clients[index] = client.copy(paired = false, version = client.version + 1)
    }

    private fun requestAuth(action: DemoAction.RequestAuth) {
        val client = clients.find { it.id == action.clientId && it.paired }
            ?: throw DemoProblem("O cliente precisa aceitar o convite e ter sua aprovação.")
        requireState(requests.size < 32, "O teste já tem 32 pedidos.")
        requests += newRequest(requests.last().id + 1, client, demoPhone(action.number), now())
    }

    private fun observeAuth(action: DemoAction.ObserveAuth) {
        val index = pendingRequest(action.id)
        val request = requests[index]
        requireState(request.evidence == null, "O número deste pedido já foi conferido.")
        if (!action.matchingOrigin) {
            requests[index] = request.copy(decision = AuthStatus.INCONCLUSIVE)
            return
        }
        val entry = channels.find { it.number == request.context.number }
        requireState(entry == null || entry.status == ChannelStatus.AUTHORIZED, "Esse número não está autorizado.")
        requests[index] = request.copy(evidence = AuthEvidence(request.context, entry?.revision))
    }

    private fun decideAuth(action: DemoAction.DecideAuth) {
        val index = pendingRequest(action.id)
        val request = requests[index]
        if (action.approve) requireState(currentEvidence(request), "Confira seu número antes de confirmar a conversa.")
        requests[index] = request.copy(
            decision = if (action.approve) AuthStatus.CONFIRMED else AuthStatus.REJECTED,
            approvedAt = if (action.approve) now() else null,
        )
    }

    private fun pendingRequest(id: Int): Int {
        val index = requests.indexOfFirst { it.id == id }
        requireState(index >= 0, "Esse pedido não está disponível.")
        requireState(effectiveStatus(requests[index], now()) == AuthStatus.PENDING, "O prazo acabou ou o pedido já foi respondido.")
        return index
    }

    private fun effectiveStatus(request: AuthRequest, currentTime: Long): AuthStatus {
        request.decision?.let { if (it != AuthStatus.CONFIRMED) return it }
        if (currentTime >= request.context.expiresAt) return AuthStatus.EXPIRED
        val client = clients.find { it.id == request.context.clientId }
        if (client?.paired != true || client.version != request.context.version ||
            request.evidence != null && !currentEvidence(request)
        ) return AuthStatus.INCONCLUSIVE
        return request.decision ?: AuthStatus.PENDING
    }

    private fun currentEvidence(request: AuthRequest): Boolean {
        val evidence = request.evidence ?: return false
        if (evidence.context != request.context) return false
        val channel = channels.find { it.number == request.context.number }
        return if (evidence.channelRevision == null) {
            channel == null
        } else {
            channel?.status == ChannelStatus.AUTHORIZED && channel.revision == evidence.channelRevision
        }
    }

    override suspend fun check(query: CheckQuery): CheckResult = mutex.withLock {
        val number = canonicalPhone(query.number) ?: return@withLock CheckResult.UNAVAILABLE
        if (!query.registration.matches(Regex("DEMO-[0-9]{4}")) || query.region !in DemoFixtures.regions) {
            return@withLock CheckResult.UNAVAILABLE
        }
        if (query.registration == "DEMO-1001" && query.region == "PI" &&
            channels.any { it.number == number && it.status == ChannelStatus.AUTHORIZED }
        ) CheckResult.AUTHORIZED else CheckResult.UNCONFIRMED
    }

    private fun snapshot(): DemoState {
        val currentTime = now()
        return DemoState(
            access = access,
            identityPending = identityPending,
            channels = channels.toList(),
            clients = clients.toList(),
            requests = requests.asReversed().map { request ->
                val status = effectiveStatus(request, currentTime)
                AuthRequestView(
                    request.id, request.clientLabel, request.context.number, request.createdAt,
                    request.context.expiresAt, status, currentEvidence(request),
                    channels.any { it.number == request.context.number },
                    request.approvedAt?.takeIf { status == AuthStatus.CONFIRMED },
                )
            },
            invite = invite?.let { if (currentTime >= it.expiresAt) it.copy(status = InviteStatus.EXPIRED) else it },
        )
    }

    private fun now(): Long = clock.instant().epochSecond

    private fun validLabel(raw: String): String = raw.trim().also {
        requireState(it.length in 1..32, "Digite um nome curto para o teste.")
    }

    private fun demoPhone(raw: String): String =
        canonicalPhone(raw) ?: throw DemoProblem("Use um número fictício com DDD 00.")

    private fun canonicalPhone(raw: String): String? {
        if (!raw.matches(Regex("[+0-9 ()-]{1,32}"))) return null
        val digits = raw.filter { it in '0'..'9' }
        val local = when {
            digits.length == 13 && digits.startsWith("5500") -> digits.substring(4)
            digits.length == 11 && digits.startsWith("00") -> digits.substring(2)
            else -> return null
        }
        return "+55 (00) ${local.take(5)}-${local.takeLast(4)}"
    }

    private fun newRequest(id: Int, client: DemoClient, number: String, createdAt: Long) = AuthRequest(
        id, client.label, createdAt,
        AuthContext(1, client.id, client.version, number, UUID.randomUUID(), createdAt + 300),
    )

    private fun requireState(condition: Boolean, message: String) {
        if (!condition) throw DemoProblem(message)
    }

    private data class AuthContext(
        val lawyerId: Int,
        val clientId: Int,
        val version: Int,
        val number: String,
        val nonce: UUID,
        val expiresAt: Long,
    )

    private data class AuthEvidence(val context: AuthContext, val channelRevision: Int?)

    private data class AuthRequest(
        val id: Int,
        val clientLabel: String,
        val createdAt: Long,
        val context: AuthContext,
        val evidence: AuthEvidence? = null,
        val decision: AuthStatus? = null,
        val approvedAt: Long? = null,
    )
}
