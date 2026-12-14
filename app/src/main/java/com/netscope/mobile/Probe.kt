package com.netscope.mobile

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket

data class Stats(val avg: Double?, val jitter: Double?, val loss: Double, val method: String)
data class Report(val gateway: Double?, val dns: Double?, val net: Stats)

object Probe {
    suspend fun icmp(host: String): Double? = withContext(Dispatchers.IO) {
        try {
            val p = ProcessBuilder("/system/bin/ping", "-c", "1", "-W", "2", host).redirectErrorStream(true).start()
            val out = p.inputStream.bufferedReader().readText(); p.waitFor()
            Regex("time=([0-9.]+)").find(out)?.groupValues?.get(1)?.toDouble()
        } catch (e: Exception) { null }
    }

    suspend fun tcp(host: String, port: Int): Double? = withContext(Dispatchers.IO) {
        val t = System.nanoTime()
        try { Socket().use { it.connect(InetSocketAddress(host, port), 2000) }; (System.nanoTime() - t) / 1e6 }
        catch (e: Exception) { null }
    }

    suspend fun gateway(ip: String): Double? = icmp(ip) ?: tcp(ip, 80)

    suspend fun dns(name: String = "www.google.com"): Double? = withContext(Dispatchers.IO) {
        val t = System.nanoTime()
        try { InetAddress.getByName(name); (System.nanoTime() - t) / 1e6 } catch (e: Exception) { null }
    }

    suspend fun series(host: String, n: Int = 10, gapMs: Long = 400): Stats {
        val useIcmp = icmp(host) != null
        val method = if (useIcmp) "ICMP" else "TCP:443"
        val ok = ArrayList<Double>(); var lost = 0
        repeat(n) {
            val v = if (useIcmp) icmp(host) else tcp(host, 443)
            if (v == null) lost++ else ok.add(v)
            delay(gapMs)
        }
        val jit = if (ok.size > 1) ok.zipWithNext { a, b -> Math.abs(b - a) }.average() else null
        return Stats(if (ok.isEmpty()) null else ok.average(), jit, lost * 100.0 / n, method)
    }

    fun score(s: Stats): Int? {
        val a = s.avg ?: return null
        val j = s.jitter ?: 0.0
        return (100 - minOf(40.0, a / 5) - minOf(30.0, j * 3) - minOf(30.0, s.loss * 3)).toInt().coerceIn(0, 100)
    }
}
