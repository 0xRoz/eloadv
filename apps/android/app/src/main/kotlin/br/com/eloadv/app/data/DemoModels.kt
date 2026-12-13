package br.com.eloadv.app.data

object DemoFixtures {
    const val identification = "000.000.000-00"
    const val password = "EloDemo123"
    const val registration = "000000"
    const val confirmationCode = "000000"
    const val officeNumber = "+55 (00) 90000-5678"
    const val personalNumber = "+55 (00) 90000-1234"
    const val temporaryNumber = "+55 (00) 90000-0089"
    const val clientName = "Maria"
    val regions = listOf(
        "AC", "AL", "AM", "AP", "BA", "CE", "DF", "ES", "GO", "MA", "MG", "MS",
        "MT", "PA", "PB", "PE", "PI", "PR", "RJ", "RN", "RO", "RR", "RS", "SC",
        "SE", "SP", "TO",
    )
}

enum class AccessState { SIGNED_OUT, WHATSAPP_PENDING, IDENTITY_PENDING, DEMO_SESSION }

enum class ChannelStatus { PENDING, OBSERVED, AUTHORIZED, SUSPENDED }

enum class AuthStatus { PENDING, CONFIRMED, REJECTED, EXPIRED, INCONCLUSIVE }

enum class InviteStatus { OPEN, CLAIMED, EXPIRED }

enum class CheckResult { AUTHORIZED, UNCONFIRMED, UNAVAILABLE }

data class CheckQuery(val registration: String, val region: String, val number: String)

data class DemoChannel(
    val id: Int,
    val label: String,
    val number: String,
    val status: ChannelStatus,
    internal val revision: Int = 0,
)

data class DemoClient(
    val id: Int,
    val label: String,
    val paired: Boolean,
    internal val version: Int = 1,
)

data class DemoInvite(
    val label: String,
    val code: String,
    val expiresAt: Long,
    val status: InviteStatus,
)

data class AuthRequestView(
    val id: Int,
    val client: String,
    val number: String,
    val createdAt: Long,
    val expiresAt: Long,
    val status: AuthStatus,
    val observed: Boolean,
    val registered: Boolean,
    val approvedAt: Long? = null,
)

data class DemoState(
    val access: AccessState = AccessState.SIGNED_OUT,
    val identityPending: Boolean = false,
    val channels: List<DemoChannel> = emptyList(),
    val clients: List<DemoClient> = emptyList(),
    val requests: List<AuthRequestView> = emptyList(),
    val invite: DemoInvite? = null,
)

sealed interface DemoAction {
    class SignIn(val identification: String, val password: String) : DemoAction
    class Register(
        val cpf: String,
        val registration: String,
        val region: String,
        val number: String,
        val password: String,
    ) : DemoAction
    class ConfirmWhatsApp(val code: String) : DemoAction
    data object OpenDemo : DemoAction
    data object SignOut : DemoAction
    data class AddChannel(val label: String, val number: String) : DemoAction
    data class ObserveChannel(val id: Int) : DemoAction
    data class AuthorizeChannel(val id: Int) : DemoAction
    data class SuspendChannel(val id: Int) : DemoAction
    data object SuspendAllChannels : DemoAction
    data class CreateInvite(val label: String) : DemoAction
    data class ClaimInvite(val code: String) : DemoAction
    data object ApproveInvite : DemoAction
    data object DismissInvite : DemoAction
    data class SuspendClient(val id: Int) : DemoAction
    data class RequestAuth(val clientId: Int, val number: String) : DemoAction
    data class ObserveAuth(val id: Int, val matchingOrigin: Boolean) : DemoAction
    data class DecideAuth(val id: Int, val approve: Boolean) : DemoAction
}

class DemoProblem(message: String) : IllegalStateException(message)
