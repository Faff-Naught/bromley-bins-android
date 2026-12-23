package dev.local.binpreview

import java.io.IOException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class AddressViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before fun setUp() { kotlinx.coroutines.Dispatchers.setMain(dispatcher) }
    @After fun tearDown() { kotlinx.coroutines.Dispatchers.resetMain() }

    @Test fun editPreservesTypingAndInvalidSearchDoesNotCallLookup() = runTest(dispatcher) {
        var calls = 0
        val vm = AddressViewModel(AddressLookup { calls++; emptyList() })
        vm.edit("bad input")
        assertEquals("bad input", vm.state.value.postcode)
        vm.search()
        advanceUntilIdle()
        assertEquals(0, calls)
        assertFalse(vm.state.value.loading)
        assertTrue(vm.state.value.error != null)
    }

    @Test fun searchNormalizesAndReturnsAddresses() = runTest(dispatcher) {
        var requested = ""
        val expected = listOf(CouncilAddress("42", "1 Example Road, Bromley"))
        val vm = AddressViewModel(AddressLookup { requested = it; expected })
        vm.edit("br1 1aa")
        assertEquals("br1 1aa", vm.state.value.postcode)
        vm.search()
        assertTrue(vm.state.value.loading)
        advanceUntilIdle()
        assertEquals("BR1 1AA", requested)
        assertEquals(expected, vm.state.value.results)
        assertNull(vm.state.value.error)
        assertFalse(vm.state.value.loading)
    }

    @Test fun noMatchesAndOfflineFailureAreRecoverable() = runTest(dispatcher) {
        var fail = false
        val vm = AddressViewModel(AddressLookup { if (fail) throw IOException("offline") else emptyList() })
        vm.edit("BR1 1AA")
        vm.search()
        advanceUntilIdle()
        assertTrue(vm.state.value.error!!.contains("No addresses"))
        fail = true
        vm.search()
        advanceUntilIdle()
        assertTrue(vm.state.value.error!!.contains("connection"))
        assertFalse(vm.state.value.loading)
    }

    @Test fun editsCancelAndRejectLateResults() = runTest(dispatcher) {
        val started = CompletableDeferred<Unit>()
        val vm = AddressViewModel(AddressLookup { postcode ->
            if (postcode == "BR1 1AA") {
                started.complete(Unit)
                withContext(NonCancellable) { delay(100) }
                listOf(CouncilAddress("old", "Old result"))
            } else listOf(CouncilAddress("new", "New result"))
        })
        vm.edit("BR1 1AA")
        vm.search()
        runCurrent()
        assertTrue(started.isCompleted)
        assertTrue(vm.state.value.loading)
        vm.edit("BR2 2BB")
        vm.search()
        advanceUntilIdle()
        assertEquals(listOf(CouncilAddress("new", "New result")), vm.state.value.results)
        assertEquals("BR2 2BB", vm.state.value.postcode)
    }

    @Test fun simultaneousSearchPressesCallLookupOnce() = runTest(dispatcher) {
        var calls = 0
        val vm = AddressViewModel(AddressLookup { calls++; delay(100); emptyList() })
        vm.edit("BR1 1AA")
        vm.search()
        vm.search()
        runCurrent()
        assertEquals(1, calls)
        advanceUntilIdle()
        assertEquals(1, calls)
    }

    @Test fun resetClearsAndCancelsState() = runTest(dispatcher) {
        val vm = AddressViewModel(AddressLookup { delay(500); emptyList() })
        vm.edit("BR1 1AA")
        vm.search()
        runCurrent()
        assertTrue(vm.state.value.loading)
        vm.reset()
        advanceUntilIdle()
        assertEquals(AddressState(), vm.state.value)
    }

    @Test fun timeoutLeavesSearchRetryable() = runTest(dispatcher) {
        val vm = AddressViewModel(AddressLookup { delay(20_000); emptyList() })
        vm.edit("BR1 1AA")
        vm.search()
        advanceTimeBy(15_001)
        advanceUntilIdle()
        assertFalse(vm.state.value.loading)
        assertTrue(vm.state.value.error!!.contains("unavailable"))
    }
}
