package br.com.eloadv.app

import androidx.lifecycle.viewModelScope
import br.com.eloadv.app.data.AccessState
import br.com.eloadv.app.data.CheckQuery
import br.com.eloadv.app.data.CheckResult
import br.com.eloadv.app.data.DemoAction
import br.com.eloadv.app.data.DemoFixtures
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class EloAdvViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private lateinit var model: EloAdvViewModel

    @Before
    fun start() {
        Dispatchers.setMain(dispatcher)
        model = EloAdvViewModel()
    }

    @After
    fun stop() {
        model.viewModelScope.cancel()
        Dispatchers.resetMain()
    }

    @Test
    fun reportsLoadingAndCredentialErrorBeforeSuccessfulDemoSession() = runTest(dispatcher.scheduler) {
        model.execute(DemoAction.SignIn("inválido", "exemplo"))
        assertTrue(model.ui.value.busy)
        advanceTimeBy(251)
        runCurrent()
        assertFalse(model.ui.value.busy)
        assertNotNull(model.ui.value.message)
        model.execute(DemoAction.SignIn(DemoFixtures.identification, DemoFixtures.password))
        advanceTimeBy(251)
        runCurrent()
        assertEquals(AccessState.DEMO_SESSION, model.scenario.value.access)
        model.viewModelScope.cancel()
    }

    @Test
    fun keepsUnavailableCheckSeparateFromUnconfirmed() = runTest(dispatcher.scheduler) {
        val query = CheckQuery("DEMO-1001", "PI", DemoFixtures.temporaryNumber)
        val results = mutableListOf<CheckResult>()
        model.setOffline(true)
        model.consult(query) { results.add(it) }
        assertEquals(listOf(CheckResult.UNAVAILABLE), results)
        assertFalse(model.ui.value.busy)
        model.setOffline(false)
        model.consult(query) { results.add(it) }
        advanceTimeBy(251)
        runCurrent()
        assertEquals(listOf(CheckResult.UNAVAILABLE, CheckResult.UNCONFIRMED), results)
        model.viewModelScope.cancel()
    }
}
