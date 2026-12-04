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
 *    on public GET/HEAD media requests when not carrying credentials.
 * 3. On strict CDN HTTP 403 responses for eligible public streaming GET/HEAD requests,
 *    retries through the Animarvle Cloudflare Worker edge proxy (`/proxy/m3u8`, `/proxy/ts`,
 *    or `/proxy/video`) using a clean request with only an explicit safe header allowlist.
 */
class ChromeFingerprintInterceptor(
    private val workerBaseUrl: String = AnimarvleStreamSource.DEFAULT_WORKER_URL,
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val host = original.url.host.lowercase()
        val method = original.method.uppercase()
        val isSafeMethod = method == "GET" || method == "HEAD"
        val hasSensitiveAuthHeaders = original.header("Authorization") != null ||
            original.header("Proxy-Authorization") != null ||
            original.header("Cookie") != null ||
            original.header("X-Api-Key") != null ||
            original.header("X-Auth-Token") != null

        if (!isSafeMethod || isWorkerOrPrivateHost(host) || isSensitiveApiHost(host) || hasSensitiveAuthHeaders) {
            return chain.proceed(original)
        }

        val existingUa = original.header("User-Agent").orEmpty()
        if (isDirectOnlyPlaybackHost(host)) {
            val directBuilder = original.newBuilder()
            if (existingUa.isBlank() ||
                existingUa.contains("Dalvik", ignoreCase = true) ||
                existingUa.contains("ExoPlayer", ignoreCase = true)
            ) {
                directBuilder.header("User-Agent", OKHTTP_DIRECT_UA)
            }
            return chain.proceed(directBuilder.build())
        }

        val builder = original.newBuilder()
        val isRuntimeDefaultUa = existingUa.isBlank() ||
            existingUa.contains("Dalvik", ignoreCase = true) ||
            existingUa.contains("ExoPlayer", ignoreCase = true) ||
            existingUa.contains("AndroidXMedia3", ignoreCase = true)
        val effectiveUa = if (isRuntimeDefaultUa) {
            builder.header("User-Agent", CHROME_133_UA)
            CHROME_133_UA
        } else {
            existingUa
        }
        val usesChromeUa = effectiveUa.contains("Chrome/", ignoreCase = true)
        if (usesChromeUa) {
            if (original.header("sec-ch-ua") == null) {
                builder.header("sec-ch-ua", SEC_CH_UA)
            }
            if (original.header("sec-ch-ua-mobile") == null) {
                builder.header("sec-ch-ua-mobile", "?0")
            }
            if (original.header("sec-ch-ua-platform") == null) {
                builder.header("sec-ch-ua-platform", "\"Windows\"")
            }
        }
        if (original.header("Accept-Language") == null && isRuntimeDefaultUa) {
            builder.header("Accept-Language", "en-US,en;q=0.9")
        }
        val requestWithFingerprint = builder.build()

        val response = chain.proceed(requestWithFingerprint)

        // Strict CDN 403 bypass: only retry eligible unauthenticated streaming GET/HEAD requests
        if (response.code == 403 && !original.url.encodedPath.contains("/proxy/")) {
            val targetUrl = original.url.toString()
            val proxiedUrl = buildEdgeProxyUrl(
                workerBaseUrl = workerBaseUrl,
                targetUrl = targetUrl,
                referer = original.header("Referer") ?: "${original.url.scheme}://${original.url.host}/",
                origin = original.header("Origin"),
            )
            runCatching { Log.w(TAG, "Strict CDN 403 on ${original.url.host}; retrying via Cloudflare Edge Proxy") }
            response.close()

            // Construct a brand-new request forwarding ONLY safe playback headers (never Authorization/Cookie/body)
            val retryReqBuilder = okhttp3.Request.Builder()
                .url(proxiedUrl)
                .method(method, null)
            for (safeHeader in SAFE_RETRY_HEADERS) {
                original.header(safeHeader)?.let { retryReqBuilder.header(safeHeader, it) }
            }
            return chain.proceed(retryReqBuilder.build())
        }

        return response
    }

    companion object {
        private const val TAG = "ChromeFingerprint"
        const val OKHTTP_DIRECT_UA = "okhttp/4.12.0"
        const val CHROME_133_UA =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/133.0.0.0 Safari/537.36"
        private const val SEC_CH_UA =
            "\"Not(A:Brand\";v=\"99\", \"Google Chrome\";v=\"133\", \"Chromium\";v=\"133\""
        private val SAFE_RETRY_HEADERS = listOf("Range", "Accept")

        fun isDirectOnlyPlaybackHost(host: String): Boolean {
            val clean = host.trim().lowercase()
            if (clean.isEmpty()) return false
            if (clean.contains("filmboom") || clean.startsWith("bcdnxw.")) return false
            return clean == "hakunaymatata.com" ||
                clean.endsWith(".hakunaymatata.com") ||
                clean.startsWith("bcdn.") ||
                clean.startsWith("acdn.") ||
                clean.startsWith("vcdn.") ||
                clean.startsWith("fcdn.") ||
                clean.startsWith("watch32.")
        }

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
            val base = workerBaseUrl.trimEnd('/')
            val encUrl = URLEncoder.encode(targetUrl, "UTF-8")
            val encRef = URLEncoder.encode(referer, "UTF-8")
            val originQs = if (!origin.isNullOrBlank()) "&origin=${URLEncoder.encode(origin, "UTF-8")}" else ""
            return "$base$endpoint?url=$encUrl&referer=$encRef$originQs"
        }

        private fun isSensitiveApiHost(host: String): Boolean {
            return host == "googleapis.com" ||
                host.endsWith(".googleapis.com") ||
                host == "accounts.google.com" ||
                host.endsWith(".google.com") ||
                host == "api.themoviedb.org" ||
                host == "graphql.anilist.co" ||
                host == "api.myanimelist.net" ||
                host == "api.simkl.com" ||
                host == "github.com" ||
                host.endsWith(".github.com") ||
                host.endsWith(".githubusercontent.com") ||
                host == "gitlab.com"
        }

        private fun isWorkerOrPrivateHost(host: String): Boolean {
            val bare = host.removePrefix("[").removeSuffix("]")
            return bare.endsWith(".workers.dev") ||
                bare == "localhost" ||
                bare == "127.0.0.1" ||
                bare == "::1" ||
                bare.startsWith("10.") ||
                bare.startsWith("192.168.") ||
                bare.startsWith("169.254.") ||
                bare.startsWith("172.")
        }
    }
}
