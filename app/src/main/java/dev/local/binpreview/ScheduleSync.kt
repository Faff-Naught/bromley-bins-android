package dev.local.binpreview

import android.content.Context
import androidx.core.content.edit
import java.io.IOException
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

private val refreshLock = Mutex()

/** Foreground and WorkManager refreshes share one request path and a property-bound cache. */
internal suspend fun refreshSchedule(context: Context, force: Boolean = false): Boolean =
    refreshLock.withLock {
        val app = context.applicationContext
        val prefs = binPrefs(app)
        val id = prefs.connectedId() ?: return@withLock true
        val previous = liveSchedule(app)
        if (!force && !needsRefresh(prefs.getLong(CHECKED, 0L), Instant.now(), previous)) {
            return@withLock true
        }
        val failure = try {
            val json = CollectionsApi.fetch(id)
            val incoming = withContext(Dispatchers.Default) { parseSchedule(json, id) }
            if (keepPrevious(previous, incoming, LocalDate.now(London))) {
                throw IOException("Schedule regressed")
            }
            synchronized(prefs) {
                if (prefs.connectedId() != id) return@withLock true
                prefs.edit {
                    putString(CACHE, json)
                    putLong(CHECKED, System.currentTimeMillis())
                    remove(FAILURE)
                }
            }
            null
        } catch (_: PropertyNotFoundException) {
            "No schedule found for this property. Check the address in Settings."
        } catch (_: IOException) {
            "Couldn’t reach the collection service or read its dates. Please try again later."
        }
        if (failure != null) {
            synchronized(prefs) {
                if (prefs.connectedId() != id) return@withLock true
                prefs.edit { putString(FAILURE, failure) }
            }
        }
        BinWidget.refresh(app)
        Reminders.sync(app)
        failure == null
    }
