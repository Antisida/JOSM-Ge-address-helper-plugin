package org.openstreetmap.josm.plugins.dl.geaddresshelper.napr.api

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.openstreetmap.josm.data.coor.EastNorth
import org.openstreetmap.josm.data.osm.OsmPrimitive
import org.openstreetmap.josm.plugins.dl.geaddresshelper.napr.cache.Cache
import org.openstreetmap.josm.tools.Logging
import kotlin.random.Random

//response.body(): {
//    "status":true,
//    "result":[]
//}

class NaprService(
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val retryPolicy: RetryPolicy = RetryPolicy()
) {
    private val semaphore = Semaphore(10)
    suspend fun fetchData(
        centerToBuildings: List<Pair<EastNorth, OsmPrimitive>>
    ): List<Triple<EastNorth, OsmPrimitive, RawNaprDto>> =
        withContext(ioDispatcher) {
            centerToBuildings.map { (coordinate, primitive) ->
                async {
                    val fromCache: RawNaprDto? = Cache.get(coordinate)
                    if (fromCache != null) {
                        Logging.debug("Cached: $coordinate -> $fromCache")
                        return@async Triple(coordinate, primitive, fromCache)
                    }

                    val response = retryWhen(
                        policy = retryPolicy,
                        shouldRetryException = { ex -> isTransientNetworkError(ex) },
                        shouldRetryResult = { dto -> isRetryableDto(dto) }
                    ) {
                        semaphore.withPermit {
                            NaprClient.executeRequest(coordinate)
                        }
                    }
                    if (response != null && !response.result.isNullOrEmpty()) Cache.put(coordinate, response)
                    response?.let { Triple(coordinate, primitive, it) }
                }
            }.awaitAll().filterNotNull()
        }

    private fun isTransientNetworkError(ex: Throwable): Boolean =
        ex is java.io.IOException && ex.cause !is InterruptedException

    private fun isRetryableDto(dto: RawNaprDto?): Boolean {
//        return false
        return dto?.result.isNullOrEmpty()
    }


    data class RetryPolicy(
        val maxRetries: Int = 3,
        val initialDelayMs: Long = 100L,
        val maxDelayMs: Long = 500L,
        val factor: Double = 2.0
    )

    private suspend fun <T> retryWhen(
        policy: RetryPolicy = RetryPolicy(),
        shouldRetryException: (Throwable) -> Boolean = { it !is CancellationException },
        shouldRetryResult: (T?) -> Boolean = { false },
        requestFunction: suspend () -> T?
    ): T? {
        var attempt = 0
        var currentDelay = policy.initialDelayMs

        while (true) {
            try {
                val result = requestFunction()
                if (attempt < policy.maxRetries && shouldRetryResult(result)) {
                    attempt++
                    delay(withJitter(currentDelay))
                    currentDelay = (currentDelay * policy.factor).toLong().coerceAtMost(policy.maxDelayMs)
                    continue
                }
                return result
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                if (isThreadInterrupted(e)) throw e
                if (attempt >= policy.maxRetries || !shouldRetryException(e)) {
                    //после всех неуспешных ретраев
                    return null
                    //throw e
                }
                attempt++
                delay(withJitter(currentDelay))
                currentDelay = (currentDelay * policy.factor).toLong().coerceAtMost(policy.maxDelayMs)
                Logging.debug("to retry: $attempt")
            }
        }
    }

    private fun withJitter(baseDelayMs: Long): Long {
        val jitter = (baseDelayMs * 0.2 * Random.nextDouble()).toLong()
        return baseDelayMs + jitter
    }

    fun isThreadInterrupted(ex: Throwable): Boolean =
        ex is InterruptedException || (ex is java.io.IOException && ex.cause is InterruptedException)

}
