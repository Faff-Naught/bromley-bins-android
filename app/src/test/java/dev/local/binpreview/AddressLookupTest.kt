package dev.local.binpreview

import java.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class AddressLookupTest {
    @Test fun normalizesUkPostcodes() {
        assertEquals("BR3 1AG", normalizePostcode(" br31ag "))
        assertEquals("SW1A 1AA", normalizePostcode("sw1a   1aa"))
        assertEquals("GIR 0AA", normalizePostcode("gir 0aa"))
        assertNull(normalizePostcode("not a postcode"))
        assertNull(normalizePostcode("BR3 1A"))
    }

    @Test fun parsesOptionsDecodesEntitiesAndNaturallySortsLabels() {
        val html = """<select id="address"><option value=""></option><option value="2">10 Main Road, Town</option><option value="10">  2&nbsp;Main &amp; High Street, Town </option><option value="2">Duplicate</option><option value="x">Bad id</option></select>"""
        assertEquals(listOf(CouncilAddress("10", "2 Main & High Street, Town"), CouncilAddress("2", "10 Main Road, Town")), parseAddresses(html))
    }

    @Test fun rejectsSelectorWithNoValidAddresses() {
        assertThrows(IOException::class.java) { parseAddresses("<select id='address'><option value=''>Choose</option><option value='x'>Bad id</option></select>") }
    }

    @Test fun recognizesOnlyExplicitNoResults() {
        val html = """<form><input name="postcode" value="BR3 1AG"></form><div class="govuk-error-summary">Sorry, we did not find any results for that postcode</div>"""
        assertEquals(emptyList<CouncilAddress>(), parseAddresses(html))
    }

    @Test fun rejectsUnexpectedMarkup() {
        assertThrows(IOException::class.java) { parseAddresses("<html><body>No addresses</body></html>") }
        val unrelatedError = """<form><input name="postcode"></form><div class="govuk-error-summary">There was a problem processing your request</div>"""
        assertThrows(IOException::class.java) { parseAddresses(unrelatedError) }
    }
}
