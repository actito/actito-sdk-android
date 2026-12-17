package com.actito.e2e.device

import com.actito.Actito
import com.actito.ActitoNotReadyException
import com.actito.rules.ActitoConfigurationTestRule
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * Runs the unlaunch races against the API in local.properties (restApi). Each round launches a new device, starts
 * unlaunch() and, after each of [DELAYS_MS], another call that overlaps it.
 */
@RunWith(RobolectricTestRunner::class)
class ActitoUnlaunchRaceE2ETest {

    @get:Rule
    val configurationRule = ActitoConfigurationTestRule(
        workflow = ActitoConfigurationTestRule.Workflow.CONFIGURATION_ONLY,
    )

    @After
    fun tearDown() {
        runBlocking {
            if (Actito.isReady) runCatching { Actito.unlaunch() }
        }
        Actito.sharedPreferences.device = null
    }

    @Test
    fun `updateUser overlapping unlaunch is rejected and does not restore the device`() = sweep { delayMs ->
        val unlaunch = async(Dispatchers.IO) { Actito.unlaunch() }
        val update = async(Dispatchers.IO) {
            delay(delayMs)
            runCatching { Actito.device().updateUser(USER_ID, null) }
        }

        unlaunch.await()
        val result = update.await()

        when {
            !result.isOkOrNotReady() -> "updateUser() failed: $result"
            Actito.device().currentDevice != null -> "the deleted device was saved again"
            else -> null
        }
    }

    @Test
    fun `second unlaunch overlapping the first is rejected`() = sweep { delayMs ->
        val first = async(Dispatchers.IO) { runCatching { Actito.unlaunch() } }
        val second = async(Dispatchers.IO) {
            delay(delayMs)
            runCatching { Actito.unlaunch() }
        }

        val results = listOf(first.await(), second.await())

        if (results.all { it.isOkOrNotReady() } && results.count { it.isSuccess } == 1) {
            null
        } else {
            "expected one unlaunch() to succeed and the other to be rejected: $results"
        }
    }

    @Test
    fun `launch overlapping unlaunch is rejected or launches the SDK`() = sweep { delayMs ->
        val unlaunch = async(Dispatchers.IO) { Actito.unlaunch() }
        val launch = async(Dispatchers.IO) {
            delay(delayMs)
            runCatching { Actito.launch() }
        }

        unlaunch.await()
        val result = launch.await()

        when {
            !result.isOkOrNotReady() -> "launch() failed: $result"
            result.isSuccess && !Actito.isReady -> "launch() succeeded but the SDK is not ready"
            else -> null
        }
    }

    private fun Result<Unit>.isOkOrNotReady() = isSuccess || exceptionOrNull() is ActitoNotReadyException

    private fun sweep(round: suspend CoroutineScope.(delayMs: Long) -> String?) {
        val failures = DELAYS_MS.mapNotNull { delayMs ->
            runBlocking {
                Actito.sharedPreferences.device = null
                Actito.launch()

                val failure = withTimeout(ROUND_TIMEOUT_MS) { round(delayMs) }

                if (Actito.isReady) runCatching { Actito.unlaunch() }
                failure?.let { "delay ${delayMs}ms: $it" }
            }
        }

        assertTrue(failures.joinToString("\n"), failures.isEmpty())
    }

    private companion object {
        const val USER_ID = "unlaunch-race-e2e"
        val DELAYS_MS = listOf(50L, 100L, 150L)
        const val ROUND_TIMEOUT_MS = 30_000L
    }
}
