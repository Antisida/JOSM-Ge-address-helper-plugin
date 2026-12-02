package org.openstreetmap.josm.plugins.dl.geaddresshelper.napr.cache


import org.openstreetmap.josm.data.coor.EastNorth
import org.openstreetmap.josm.plugins.dl.geaddresshelper.napr.api.RawNaprDto
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.TimeMark
import kotlin.time.TimeSource

object Cache {
    private const val MAX_SIZE = 10_000
    private val DEFAULT_TTL: Duration = 30.minutes
    private val timeSource: TimeSource = TimeSource.Monotonic

    private val cleanupInterval: Duration = 5.minutes
    private var lastCleanupMark: TimeMark = timeSource.markNow()

    private data class CacheEntry(
        val value: RawNaprDto,
        val expiresAt: TimeMark?
    ) {
        fun isExpired(): Boolean = expiresAt?.hasPassedNow() == true
    }

    private val lock = ReentrantLock()

    private val store = object : LinkedHashMap<EastNorth, CacheEntry>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<EastNorth, CacheEntry>?): Boolean {
            return size > MAX_SIZE
        }
    }

    fun put(key: EastNorth, value: RawNaprDto, ttl: Duration = DEFAULT_TTL) {
        val expiresAt = when {
            ttl == Duration.INFINITE -> null
            ttl.isFinite() && ttl > Duration.ZERO -> timeSource.markNow() + ttl
            else -> timeSource.markNow()
        }

        lock.withLock {
            if (lastCleanupMark.elapsedNow() >= cleanupInterval) {
                clearExpiredLocked()
                lastCleanupMark = timeSource.markNow()
            }
            store[key] = CacheEntry(value = value, expiresAt = expiresAt)
        }
    }

    fun get(key: EastNorth): RawNaprDto? {
        val raw = getRaw(key) ?: return null
        return raw
    }

    internal fun getRaw(key: EastNorth): RawNaprDto? = lock.withLock {
        val entry = store[key] ?: return null
        if (entry.isExpired()) {
            store.remove(key)
            return null
        }
        return entry.value
    }

    fun evict(key: EastNorth): RawNaprDto? = lock.withLock {
        val removed = store.remove(key) ?: return null
        if (removed.isExpired()) null else removed.value
    }

    fun clearExpired(): Int = lock.withLock {
        clearExpiredLocked()
    }

    private fun clearExpiredLocked(): Int {
        var removedCount = 0
        val iterator = store.entries.iterator()
        while (iterator.hasNext()) {
            val (_, entry) = iterator.next()
            if (entry.isExpired()) {
                iterator.remove()
                removedCount++
            }
        }
        return removedCount
    }
}

