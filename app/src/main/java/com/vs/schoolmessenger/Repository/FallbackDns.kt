package com.vs.schoolmessenger.Repository

import android.util.Log
import com.google.gson.JsonParser
import okhttp3.Dns
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.InetAddress
import java.net.UnknownHostException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

// Some phones/networks fail to resolve our API hosts (broken carrier or Wi-Fi DNS, Private DNS
// filters) although the domain is fine. Use the phone's DNS first, then DNS over HTTPS
// (Google, then Cloudflare), then the last address that worked. TLS still checks the real hostname.
object FallbackDns : Dns {

    private const val TAG = "FallbackDns"

    private class DohProvider(
        val host: String,
        val ips: List<ByteArray>,
        val url: (String) -> String
    )

    private val providers = listOf(
        DohProvider(
            "dns.google",
            listOf(byteArrayOf(8, 8, 8, 8), byteArrayOf(8, 8, 4, 4))
        ) { name -> "https://dns.google/resolve?name=$name&type=A" },
        DohProvider(
            "cloudflare-dns.com",
            listOf(byteArrayOf(1, 1, 1, 1), byteArrayOf(1, 0, 0, 1))
        ) { name -> "https://cloudflare-dns.com/dns-query?name=$name&type=A" }
    )

    private val lastKnownAddresses = ConcurrentHashMap<String, List<InetAddress>>()

    // The DNS-over-HTTPS hosts are reached by fixed IP, so this works even when DNS is broken
    private val dohClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .dns { hostname ->
                providers.firstOrNull { it.host == hostname }
                    ?.ips?.map { InetAddress.getByAddress(hostname, it) }
                    ?: Dns.SYSTEM.lookup(hostname)
            }
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(5, TimeUnit.SECONDS)
            .build()
    }

    override fun lookup(hostname: String): List<InetAddress> {
        try {
            return Dns.SYSTEM.lookup(hostname).also { lastKnownAddresses[hostname] = it }
        } catch (e: UnknownHostException) {
            Log.w(TAG, "System DNS failed for $hostname, trying DNS over HTTPS")

            for (provider in providers) {
                val addresses = resolveOverHttps(provider, hostname)
                if (addresses.isNotEmpty()) {
                    lastKnownAddresses[hostname] = addresses
                    return addresses
                }
            }
            lastKnownAddresses[hostname]?.let {
                Log.w(TAG, "Using last known address for $hostname")
                return it
            }
            throw e
        }
    }

    private fun resolveOverHttps(provider: DohProvider, hostname: String): List<InetAddress> {
        return try {
            val request = Request.Builder()
                .url(provider.url(hostname))
                .header("Accept", "application/dns-json")
                .build()
            dohClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return emptyList()
                val json = JsonParser.parseString(response.body.string()).asJsonObject
                json.getAsJsonArray("Answer")
                    ?.map { it.asJsonObject }
                    ?.filter { it.get("type")?.asInt == 1 } // A records (CNAMEs are skipped)
                    ?.map { InetAddress.getByName(it.get("data").asString) } // IP literal, no lookup
                    .orEmpty()
            }
        } catch (e: Exception) {
            Log.w(TAG, "DNS over HTTPS via ${provider.host} failed: ${e.message}")
            emptyList()
        }
    }
}
