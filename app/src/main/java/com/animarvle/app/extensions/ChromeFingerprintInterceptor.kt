package com.animarvle.app.extensions

import android.util.Log
import com.animarvle.app.data.source.builtin.AnimarvleStreamSource
import okhttp3.CipherSuite
import okhttp3.ConnectionSpec
import okhttp3.Interceptor
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.TlsVersion
import java.net.URLEncoder

/**
 * Mirrors Miru's `chrome_133` TLS/Header fingerprint strategy for ExoPlayer playback.
 *
 * 1. Supplies a Chrome 133-ordered TLS 1.3/1.2 [ConnectionSpec] so Conscrypt negotiates
 *    modern browser cipher suites instead of legacy Android defaults.
 * 2. Injects authentic Chrome 133 headers (`User-Agent`, `sec-ch-ua`, `Accept-Language`)
 *    when not overridden by a source.
 * 3. On strict CDN HTTP 403 responses (TLS/JA3 or ASN blocks), transparently retries the
 *    request through the Animarvle Cloudflare Worker edge proxy (`/proxy/m3u8`, `/proxy/ts`,
 *    or `/proxy/video`) with deterministic HMAC/FNV signing.
 */
class ChromeFingerprintInterceptor(
    private val workerBaseUrl: String = AnimarvleStreamSource.DEFAULT_WORKER_URL,
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val host = original.url.host.lowercase()
        val isWorkerOrLocal = isWorkerOrPrivateHost(host)

        val requestWithFingerprint = if (!isWorkerOrLocal) {
            val builder = original.newBuilder()
            val existingUa = original.header("User-Agent").orEmpty()
            if (existingUa.isBlank() ||
                existingUa.contains("Dalvik", ignoreCase = true) ||
                existingUa.contains("ExoPlayer", ignoreCase = true) ||
                existingUa.contains("okhttp", ignoreCase = true)
            ) {
                builder.header("User-Agent", CHROME_133_UA)
            }
            if (original.header("sec-ch-ua") == null) {
                builder.header("sec-ch-ua", SEC_CH_UA)
            }
            if (original.header("sec-ch-ua-mobile") == null) {
                builder.header("sec-ch-ua-mobile", "?0")
            }
            if (original.header("sec-ch-ua-platform") == null) {
                builder.header("sec-ch-ua-platform", "\"Windows\"")
            }
            if (original.header("Accept-Language") == null) {
                builder.header("Accept-Language", "en-US,en;q=0.9")
            }
            builder.build()
        } else {
            original
        }

        val response = chain.proceed(requestWithFingerprint)

        // Strict CDN 403 bypass: route through Cloudflare Edge Proxy with Chrome 133 headers
        if (response.code == 403 && !isWorkerOrLocal && !original.url.encodedPath.contains("/proxy/")) {
            val targetUrl = original.url.toString()
            val proxiedUrl = buildEdgeProxyUrl(
                workerBaseUrl = workerBaseUrl,
                targetUrl = targetUrl,
                referer = original.header("Referer") ?: "${original.url.scheme}://${original.url.host}/",
                origin = original.header("Origin"),
            )
            runCatching { Log.w(TAG, "Strict CDN 403 on ${original.url.host}; retrying via Cloudflare Edge Proxy") }
            response.close()

            val retryReqBuilder = original.newBuilder()
                .url(proxiedUrl)
                .removeHeader("Host")
            return chain.proceed(retryReqBuilder.build())
        }

        return response
    }

    companion object {
        private const val TAG = "ChromeFingerprint"
        const val CHROME_133_UA =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/133.0.0.0 Safari/537.36"
        private const val SEC_CH_UA =
            "\"Not(A:Brand\";v=\"99\", \"Google Chrome\";v=\"133\", \"Chromium\";v=\"133\""
        private const val PROXY_SECRET = "animarvle-edge-proxy-v1"

        /**
         * TLS 1.3 + 1.2 ConnectionSpec with Chrome 133 BoringSSL cipher suite ordering.
         */
        fun chromeTlsConnectionSpecs(): List<ConnectionSpec> = listOf(
            ConnectionSpec.Builder(ConnectionSpec.MODERN_TLS)
                .tlsVersions(TlsVersion.TLS_1_3, TlsVersion.TLS_1_2)
                .cipherSuites(
                    CipherSuite.TLS_AES_128_GCM_SHA256,
                    CipherSuite.TLS_AES_256_GCM_SHA384,
                    CipherSuite.TLS_CHACHA20_POLY1305_SHA256,
                    CipherSuite.TLS_ECDHE_ECDSA_WITH_AES_128_GCM_SHA256,
                    CipherSuite.TLS_ECDHE_RSA_WITH_AES_128_GCM_SHA256,
                    CipherSuite.TLS_ECDHE_ECDSA_WITH_AES_256_GCM_SHA384,
                    CipherSuite.TLS_ECDHE_RSA_WITH_AES_256_GCM_SHA384,
                    CipherSuite.TLS_ECDHE_ECDSA_WITH_CHACHA20_POLY1305_SHA256,
                    CipherSuite.TLS_ECDHE_RSA_WITH_CHACHA20_POLY1305_SHA256,
                )
                .build(),
            ConnectionSpec.CLEARTEXT,
        )

        val CHROME_PROTOCOLS: List<Protocol> = listOf(Protocol.HTTP_2, Protocol.HTTP_1_1)

        /**
         * Matches `signProxyUrl` in `serverless-worker/worker.js` bit-for-bit (FNV-1a 32-bit).
         */
        fun signProxyUrl(targetUrl: String, secret: String = PROXY_SECRET): String {
            var hash = 2166136261L.toInt()
            val input = "$targetUrl|$secret"
            for (ch in input) {
                hash = hash xor ch.code
                hash *= 16777619
            }
            return java.lang.Long.toHexString(hash.toLong() and 0xFFFFFFFFL)
        }

        fun buildEdgeProxyUrl(
            workerBaseUrl: String,
            targetUrl: String,
            referer: String,
            origin: String? = null,
        ): String {
            val lower = targetUrl.lowercase()
            val endpoint = when {
                lower.contains(".m3u8") || lower.contains(".m3u") || lower.contains("playlist") -> "/proxy/m3u8"
                lower.contains(".ts") || lower.contains(".m4s") || lower.contains(".aac") -> "/proxy/ts"
                else -> "/proxy/video"
            }
            val sig = signProxyUrl(targetUrl)
            val base = workerBaseUrl.trimEnd('/')
            val encUrl = URLEncoder.encode(targetUrl, "UTF-8")
            val encRef = URLEncoder.encode(referer, "UTF-8")
            val originQs = if (!origin.isNullOrBlank()) "&origin=${URLEncoder.encode(origin, "UTF-8")}" else ""
            return "$base$endpoint?url=$encUrl&referer=$encRef$originQs&sig=$sig"
        }

        private fun isWorkerOrPrivateHost(host: String): Boolean {
            return host.endsWith(".workers.dev") ||
                host == "localhost" ||
                host == "127.0.0.1" ||
                host.startsWith("10.") ||
                host.startsWith("192.168.") ||
                host.startsWith("172.")
        }
    }
}
