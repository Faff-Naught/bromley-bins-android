package dev.local.binpreview

import java.io.IOException
import java.net.URL
import java.time.Instant
import java.time.LocalDate
import javax.net.ssl.HttpsURLConnection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONException
import org.json.JSONObject

data class LiveSchedule(
    val propertyId: String,
    val days: List<CollectionDay>,
    val lastUpdated: Instant,
    val stale: Boolean
) : ScheduleSource {
    override val isSample: Boolean = false

    override fun load(today: LocalDate): List<CollectionDay> = days
}

class PropertyNotFoundException(message: String) : IOException(message)

@Throws(IOException::class)
fun parseSchedule(json: String, expectedId: String): LiveSchedule {
    if (!expectedId.matches(Regex("[0-9]+"))) throw IOException("Invalid property ID")
    try {
        val root = JSONObject(json)
        val propertyId = root.requiredString("propertyId")
        if (!propertyId.matches(Regex("[0-9]+")) || propertyId != expectedId) {
            throw IOException("Schedule property ID did not match")
        }
        val updated = try {
            Instant.parse(root.requiredString("lastUpdated"))
        } catch (e: Exception) {
            throw IOException("Invalid lastUpdated value", e)
        }
        if (!root.has("stale") || root.isNull("stale")) throw IOException("Missing stale value")
        val stale = root.get("stale") as? Boolean ?: throw IOException("Invalid stale value")
        val collections = root.getJSONArray("collections")
        val grouped = sortedMapOf<LocalDate, LinkedHashSet<BinType>>()
        for (index in 0 until collections.length()) {
            val item = collections.getJSONObject(index)
            val date = try {
                LocalDate.parse(item.requiredString("date"))
            } catch (e: Exception) {
                throw IOException("Invalid collection date", e)
            }
            val normalized = item.requiredString("normalizedType").lowercase()
            val bin = when (normalized) {
                "food" -> BinType.FOOD
                "recycling" -> BinType.RECYCLING
                "refuse" -> BinType.REFUSE
                "paper" -> BinType.PAPER
                "garden" -> BinType.GARDEN
                else -> BinType.OTHER
            }
            grouped.getOrPut(date) { linkedSetOf() }.add(bin)
        }
        return LiveSchedule(propertyId, grouped.map { (date, bins) -> CollectionDay(date, bins.toList()) }, updated, stale)
    } catch (e: IOException) {
        throw e
    } catch (e: JSONException) {
        throw IOException("Invalid schedule payload", e)
    } catch (e: RuntimeException) {
        throw IOException("Invalid schedule payload", e)
    }
}

private fun JSONObject.requiredString(key: String): String {
    if (!has(key) || isNull(key)) throw IOException("Missing $key value")
    return optString(key).takeIf { it.isNotBlank() && it != "null" }
        ?: throw IOException("Invalid $key value")
}

object CollectionsApi {
    private const val ENDPOINT = "https://api.skynolimit.dev/bromley-bins/api/bins/"
    private const val MAX_RESPONSE_BYTES = 1_048_576

    @Throws(IOException::class)
    suspend fun fetch(propertyId: String): String {
        if (!propertyId.matches(Regex("[0-9]+"))) throw IOException("Invalid property ID")
        return withContext(Dispatchers.IO) {
            val connection = URL("$ENDPOINT$propertyId/collections").openConnection() as HttpsURLConnection
            try {
                connection.instanceFollowRedirects = false
                connection.connectTimeout = 10_000
                connection.readTimeout = 10_000
                connection.requestMethod = "GET"
                connection.useCaches = false
                connection.setRequestProperty("Accept", "application/json")
                val status = connection.responseCode
                if (status == 404) throw PropertyNotFoundException("No schedule found for this property")
                if (status !in 200..299) throw IOException("Collections API returned HTTP $status")
                if (connection.contentLengthLong > MAX_RESPONSE_BYTES) throw IOException("Schedule response too large")
                connection.inputStream.use { input ->
                    val output = java.io.ByteArrayOutputStream()
                    val buffer = ByteArray(8192)
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        if (output.size().toLong() + count > MAX_RESPONSE_BYTES) throw IOException("Schedule response too large")
                        output.write(buffer, 0, count)
                    }
                    output.toString(Charsets.UTF_8.name())
                }
            } finally {
                connection.disconnect()
            }
        }
    }
}
