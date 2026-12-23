package dev.local.binpreview

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class AddressState(
    val postcode: String = "",
    val loading: Boolean = false,
    val error: String? = null,
    val results: List<CouncilAddress> = emptyList()
)

class AddressViewModel(
    private val lookup: AddressLookup = BromleyLookup
) : ViewModel() {
    private val _state = MutableStateFlow(AddressState())
    val state: StateFlow<AddressState> = _state.asStateFlow()

    private var searchJob: Job? = null
    // Cancellation is cooperative; this token also rejects results from lookups that ignore it.
    private var requestId = 0L

    fun edit(value: String) {
        cancelSearch()
        _state.value = AddressState(postcode = value.replace(Regex("[\\r\\n]"), "").take(MAX_POSTCODE_INPUT_LENGTH))
    }

    fun search() {
        if (_state.value.loading) return

        val postcode = normalizePostcode(_state.value.postcode)
        if (postcode == null) {
            cancelSearch()
            _state.update { it.copy(loading = false, error = INVALID_POSTCODE, results = emptyList()) }
            return
        }

        cancelSearch()
        val id = requestId
        _state.value = AddressState(postcode = postcode, loading = true)
        searchJob = viewModelScope.launch {
            try {
                val addresses = withTimeout(LOOKUP_TIMEOUT_MILLIS) { lookup.find(postcode) }
                if (id != requestId) return@launch
                val validAddresses = addresses.filter { it.propertyId.isNotBlank() && it.label.isNotBlank() }
                _state.value = if (addresses.isNotEmpty() && validAddresses.isEmpty()) {
                    AddressState(postcode = postcode, error = UNAVAILABLE)
                } else if (validAddresses.isEmpty()) {
                    AddressState(postcode = postcode, error = NO_MATCHES)
                } else {
                    AddressState(postcode = postcode, results = validAddresses)
                }
            } catch (error: TimeoutCancellationException) {
                if (id == requestId) _state.value = AddressState(postcode = postcode, error = UNAVAILABLE)
            } catch (error: IOException) {
                if (id == requestId) _state.value = AddressState(postcode = postcode, error = UNAVAILABLE)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                // Unexpected or malformed service responses are shown as a recoverable lookup failure.
                if (id == requestId) _state.value = AddressState(postcode = postcode, error = UNAVAILABLE)
            }
        }
    }

    fun reset() {
        cancelSearch()
        _state.value = AddressState()
    }

    private fun cancelSearch() {
        requestId++
        searchJob?.cancel()
        searchJob = null
    }

    private companion object {
        const val LOOKUP_TIMEOUT_MILLIS = 15_000L
        const val MAX_POSTCODE_INPUT_LENGTH = 16
        const val INVALID_POSTCODE = "Enter a valid UK postcode."
        const val NO_MATCHES = "No addresses found for this postcode."
        const val UNAVAILABLE = "Address search is unavailable. Check your connection and try again."
    }
}
