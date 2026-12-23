package dev.local.binpreview

import java.io.IOException
import java.net.URL
import java.net.URLEncoder
import javax.net.ssl.HttpsURLConnection
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jsoup.Jsoup

data class CouncilAddress(val propertyId: String, val label: String)

/** Returns a canonical, spaced UK postcode, or null when the input is not a postcode. */
fun normalizePostcode(input: String): String? {
    val compact = input.filterNot(Char::isWhitespace).uppercase()
    if (compact == "GIR0AA") return "GIR 0AA"
    if (compact.length !in 5..7) return null
    val inward = compact.takeLast(3)
    val outward = compact.dropLast(3)
    if (!inward.matches(Regex("[0-9][A-Z]{2}"))) return null
    if (!outward.matches(Regex("[A-Z]{1,2}[0-9][A-Z0-9]?"))) return null
    return "$outward $inward"
}

/** Parses Bromley's address selector, or the council's explicitly identified no-results page. */
@Throws(IOException::class)
fun parseAddresses(html: String): List<CouncilAddress> {
    val doc = Jsoup.parse(html)
    val select = doc.selectFirst("select#address")
    if (select != null) {
        val seen = HashSet<String>()
        val addresses = select.select("option").mapNotNull { option ->
            val id = option.attr("value").trim()
            val label = option.text().replace(Regex("\\s+"), " ").trim()
            if (id.isEmpty() || !id.matches(Regex("[0-9]+")) || label.isEmpty() || !seen.add(id)) null
            else CouncilAddress(id, label)
        }.sortedWith { a, b -> compareNaturalLabels(a.label, b.label) }
        if (addresses.isEmpty()) throw IOException("Address selector contained no valid addresses")
        return addresses
    }
    val postcodeField = doc.selectFirst("form input[name=postcode]")
    val error = doc.selectFirst(".govuk-error-summary")?.text().orEmpty()
    if (postcodeField != null && error.contains("Sorry, we did not find any results for that postcode", ignoreCase = true)) {
        return emptyList()
    }
    throw IOException("Unexpected response from Bromley address lookup")
}

/** Compares digit runs by magnitude without parsing them into a bounded numeric type. */
private fun compareNaturalLabels(left: String, right: String): Int {
    val a = left.lowercase(Locale.ROOT)
    val b = right.lowercase(Locale.ROOT)
    var i = 0
    var j = 0
    while (i < a.length && j < b.length) {
        val aDigit = a[i].isDigit()
        val bDigit = b[j].isDigit()
        if (aDigit && bDigit) {
            val aEnd = run { var p = i; while (p < a.length && a[p].isDigit()) p++; p }
            val bEnd = run { var p = j; while (p < b.length && b[p].isDigit()) p++; p }
            var aSignificant = i
            var bSignificant = j
            while (aSignificant < aEnd && a[aSignificant] == '0') aSignificant++
            while (bSignificant < bEnd && b[bSignificant] == '0') bSignificant++
            val aLength = aEnd - aSignificant
            val bLength = bEnd - bSignificant
            if (aLength != bLength) return aLength.compareTo(bLength)
            for (offset in 0 until aLength) {
                val difference = a[aSignificant + offset].compareTo(b[bSignificant + offset])
                if (difference != 0) return difference
            }
            i = aEnd
            j = bEnd
        } else {
            val difference = a[i].compareTo(b[j])
            if (difference != 0) return difference
            i++
            j++
        }
    }
    return (a.length - i).compareTo(b.length - j)
}

fun interface AddressLookup {
    suspend fun find(postcode: String): List<CouncilAddress>
}

object BromleyLookup : AddressLookup {
    private const val ENDPOINT = "https://recyclingservices.bromley.gov.uk/waste"

    override suspend fun find(postcode: String): List<CouncilAddress> {
        val normalized = normalizePostcode(postcode)
            ?: throw IOException("Invalid UK postcode")
        return withContext(Dispatchers.IO) {
            val connection = URL(ENDPOINT).openConnection() as HttpsURLConnection
            try {
                connection.instanceFollowRedirects = false
                connection.connectTimeout = 10_000
                connection.readTimeout = 10_000
                connection.requestMethod = "POST"
                connection.doOutput = true
                connection.useCaches = false
                connection.setRequestProperty("Accept", "text/html")
                connection.setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
                val body = "postcode=" + URLEncoder.encode(normalized, "UTF-8")
                connection.outputStream.use { it.write(body.toByteArray()) }
                if (connection.responseCode !in 200..299) {
                    throw IOException("Address lookup returned HTTP ${connection.responseCode}")
                }
                val html = connection.inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
                    val buffer = CharArray(8192)
                    val result = StringBuilder()
                    while (true) {
                        val n = reader.read(buffer)
                        if (n < 0) break
                        if (result.length + n > 1_048_576) throw IOException("Address page too large")
                        result.append(buffer, 0, n)
                    }
                    result.toString()
                }
                parseAddresses(html)
            } finally {
                connection.disconnect()
            }
        }
    }
}
