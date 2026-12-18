package com.music.innertube

import com.music.innertube.models.IpVersion
import java.net.Inet4Address
import java.net.Inet6Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference

/**
 * Automatic IPv4/IPv6 DNS resolver for [IpVersion.AUTO].
 *
 * OkHttp 4.x tries resolved addresses sequentially, so putting an unreachable IP family first
 * can stall or fail requests. When both IPv4 and IPv6 addresses exist, [SmartDns] races one
 * TCP port-443 connection per family in parallel per host, caches the winning family for
 * [CACHE_TTL_MS], and orders that family first for subsequent lookups while keeping the other
 * as fallback.
 */
object SmartDns {
    private const val PROBE_PORT = 443
    private const val PROBE_TIMEOUT_MS = 1500
    private const val CACHE_TTL_MS = 5 * 60 * 1000L

    private data class CachedFamily(val family: IpVersion, val timestampMs: Long)

    private val probeExecutor = Executors.newCachedThreadPool { runnable ->
        Thread(runnable, "SmartDns-Probe").apply { isDaemon = true }
    }
    private val hostCache = ConcurrentHashMap<String, CachedFamily>()
    private val hostLocks = ConcurrentHashMap<String, Any>()

    fun reset() {
        hostCache.clear()
    }

    fun resolveAuto(hostname: String, addresses: List<InetAddress>): List<InetAddress> {
        val v4 = addresses.filterIsInstance<Inet4Address>()
        val v6 = addresses.filterIsInstance<Inet6Address>()
        if (v4.isEmpty() || v6.isEmpty()) return addresses

        cachedFamily(hostname)?.let { return orderByFamily(it, v4, v6) }

        val lock = hostLocks.computeIfAbsent(hostname) { Any() }
        val winner = synchronized(lock) {
            cachedFamily(hostname)?.let { return@synchronized it }
            val probed = probeFastestFamily(v4.first(), v6.first())
            if (probed != null) {
                hostCache[hostname] = CachedFamily(probed, System.currentTimeMillis())
            }
            probed
        }

        return if (winner != null) {
            orderByFamily(winner, v4, v6)
        } else {
            interleave(v4, v6)
        }
    }

    private fun cachedFamily(hostname: String): IpVersion? {
        val entry = hostCache[hostname] ?: return null
        return if (System.currentTimeMillis() - entry.timestampMs < CACHE_TTL_MS) {
            entry.family
        } else {
            hostCache.remove(hostname, entry)
            null
        }
    }

    private fun orderByFamily(
        family: IpVersion,
        v4: List<Inet4Address>,
        v6: List<Inet6Address>,
    ): List<InetAddress> = if (family == IpVersion.IPV6) v6 + v4 else v4 + v6

    private fun interleave(
        v4: List<Inet4Address>,
        v6: List<Inet6Address>,
    ): List<InetAddress> = buildList(v4.size + v6.size) {
        for (i in 0 until maxOf(v4.size, v6.size)) {
            if (i < v4.size) add(v4[i])
            if (i < v6.size) add(v6[i])
        }
    }

    private fun probeFastestFamily(v4: Inet4Address, v6: Inet6Address): IpVersion? {
        val winner = AtomicReference<IpVersion?>(null)
        val failures = AtomicInteger(0)
        val done = CountDownLatch(1)

        fun launchProbe(address: InetAddress, family: IpVersion) {
            probeExecutor.execute {
                val socket = Socket()
                try {
                    socket.connect(InetSocketAddress(address, PROBE_PORT), PROBE_TIMEOUT_MS)
                    if (winner.compareAndSet(null, family)) {
                        done.countDown()
                    }
                } catch (_: Exception) {
                    if (failures.incrementAndGet() >= 2) {
                        done.countDown()
                    }
                } finally {
                    try {
                        socket.close()
                    } catch (_: Exception) {
                    }
                }
            }
        }

        launchProbe(v4, IpVersion.IPV4)
        launchProbe(v6, IpVersion.IPV6)
        done.await(PROBE_TIMEOUT_MS + 100L, TimeUnit.MILLISECONDS)
        return winner.get()
    }
}

