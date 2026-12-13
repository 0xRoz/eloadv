package br.com.eloadv.app

import br.com.eloadv.app.data.AccessState
import br.com.eloadv.app.data.AuthStatus
import br.com.eloadv.app.data.ChannelStatus
import br.com.eloadv.app.data.CheckQuery
import br.com.eloadv.app.data.CheckResult
import br.com.eloadv.app.data.DemoAction
import br.com.eloadv.app.data.DemoFixtures
import br.com.eloadv.app.data.DemoProblem
import br.com.eloadv.app.data.InMemoryDemoRepository
import br.com.eloadv.app.data.InviteStatus
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DemoRepositoryTest {
    @Test
    fun registrationUsesDemoDataAndKeepsProfessionalIdentityPending() = runTest {
        val repository = InMemoryDemoRepository()
        val registration = DemoAction.Register(
            DemoFixtures.identification, DemoFixtures.registration, "PI",
            DemoFixtures.personalNumber, DemoFixtures.password,
        )
        repository.execute(registration)
        assertEquals(AccessState.WHATSAPP_PENDING, repository.state.value.access)
        blocked { repository.execute(DemoAction.ConfirmWhatsApp("000001")) }
        repository.execute(DemoAction.ConfirmWhatsApp(DemoFixtures.confirmationCode))
        assertEquals(AccessState.IDENTITY_PENDING, repository.state.value.access)
        assertTrue(repository.state.value.identityPending)
        repository.execute(DemoAction.OpenDemo)
        assertTrue(repository.state.value.identityPending)
        repository.execute(DemoAction.SignOut)
        blocked { repository.execute(DemoAction.SuspendAllChannels) }
    }

    @Test
    fun temporaryAuthRequiresObservationAndPreservesCheckRegistry() = runTest {
        val repository = signedIn()
        val request = repository.state.value.requests.first()
        assertFalse(request.registered)
        blocked { repository.execute(DemoAction.DecideAuth(request.id, approve = true)) }
        repository.execute(DemoAction.ObserveAuth(request.id, matchingOrigin = true))
        repository.execute(DemoAction.DecideAuth(request.id, approve = true))
        assertEquals(AuthStatus.CONFIRMED, repository.state.value.requests.first().status)
        assertFalse(repository.state.value.requests.first().registered)
        assertEquals(CheckResult.UNCONFIRMED, repository.check(CheckQuery("DEMO-1001", "PI", request.number)))
        blocked { repository.execute(DemoAction.DecideAuth(request.id, approve = true)) }
    }

    @Test
    fun expiryAndDivergenceCannotProduceApproval() = runTest {
        val clock = MutableClock()
        val repository = signedIn(clock)
        val first = repository.state.value.requests.first().id
        repository.execute(DemoAction.ObserveAuth(first, matchingOrigin = false))
        assertEquals(AuthStatus.INCONCLUSIVE, repository.state.value.requests.first().status)
        assertNull(repository.state.value.requests.first().approvedAt)
        blocked { repository.execute(DemoAction.DecideAuth(first, approve = true)) }

        repository.execute(DemoAction.RequestAuth(1, DemoFixtures.temporaryNumber))
        val last = repository.state.value.requests.first().id
        clock.seconds += 300
        repository.refresh()
        assertEquals(AuthStatus.EXPIRED, repository.state.value.requests.first().status)
        blocked { repository.execute(DemoAction.ObserveAuth(last, matchingOrigin = true)) }
    }

    @Test
    fun suspendingPairingInvalidatesApprovalAndBlocksNewRequests() = runTest {
        val repository = signedIn()
        val id = repository.state.value.requests.first().id
        repository.execute(DemoAction.ObserveAuth(id, matchingOrigin = true))
        repository.execute(DemoAction.DecideAuth(id, approve = true))
        repository.execute(DemoAction.SuspendClient(1))
        assertEquals(AuthStatus.INCONCLUSIVE, repository.state.value.requests.first().status)
        assertNull(repository.state.value.requests.first().approvedAt)
        blocked { repository.execute(DemoAction.RequestAuth(1, DemoFixtures.temporaryNumber)) }
    }

    @Test
    fun channelApprovalRequiresProofAndEmergencySuspensionUpdatesCheck() = runTest {
        val repository = signedIn()
        val number = "+55 (00) 90000-0063"
        repository.execute(DemoAction.AddChannel("Exemplo", number))
        val id = repository.state.value.channels.last().id
        blocked { repository.execute(DemoAction.AuthorizeChannel(id)) }
        repository.execute(DemoAction.ObserveChannel(id))
        repository.execute(DemoAction.AuthorizeChannel(id))
        val query = CheckQuery("DEMO-1001", "PI", number)
        assertEquals(CheckResult.AUTHORIZED, repository.check(query))
        repository.execute(DemoAction.SuspendAllChannels)
        assertTrue(repository.state.value.channels.all { it.status == ChannelStatus.SUSPENDED })
        assertEquals(CheckResult.UNCONFIRMED, repository.check(query))
        assertEquals(CheckResult.UNAVAILABLE, repository.check(query.copy(number = "formato inválido")))
    }

    @Test
    fun invitationExpiresAndRequiresClaimBeforeExplicitApproval() = runTest {
        val clock = MutableClock()
        val repository = signedIn(clock)
        repository.execute(DemoAction.CreateInvite("Cliente fictício"))
        val invite = requireNotNull(repository.state.value.invite)
        blocked { repository.execute(DemoAction.ApproveInvite) }
        repository.execute(DemoAction.ClaimInvite(invite.code))
        blocked { repository.execute(DemoAction.ClaimInvite(invite.code)) }
        repository.execute(DemoAction.ApproveInvite)
        assertTrue(repository.state.value.clients.last().paired)
        assertNull(repository.state.value.invite)
        repository.execute(DemoAction.CreateInvite("Outro exemplo"))
        val next = requireNotNull(repository.state.value.invite)
        clock.seconds += 600
        repository.refresh()
        assertEquals(InviteStatus.EXPIRED, repository.state.value.invite?.status)
        blocked { repository.execute(DemoAction.ClaimInvite(next.code)) }
    }

    private suspend fun signedIn(clock: Clock = MutableClock()): InMemoryDemoRepository =
        InMemoryDemoRepository(clock).also {
            it.execute(DemoAction.SignIn(DemoFixtures.identification, DemoFixtures.password))
        }

    private suspend fun blocked(action: suspend () -> Unit) {
        assertTrue(runCatching { action() }.exceptionOrNull() is DemoProblem)
    }

    private class MutableClock(var seconds: Long = 1_800_000_000) : Clock() {
        override fun getZone(): ZoneId = ZoneOffset.UTC
        override fun withZone(zone: ZoneId): Clock = fixed(instant(), zone)
        override fun instant(): Instant = Instant.ofEpochSecond(seconds)
    }
}
