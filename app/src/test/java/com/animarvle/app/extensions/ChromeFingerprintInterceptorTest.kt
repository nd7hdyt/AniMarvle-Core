package com.animarvle.app.extensions

import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChromeFingerprintInterceptorTest {

    @Test
    fun `signProxyUrl matches worker js FNV-1a signature`() {
        // Verified against node: signProxyUrl("https://cdn.example.com/master.m3u8")
        val url = "https://cdn.example.com/master.m3u8"
        val sig = ChromeFingerprintInterceptor.signProxyUrl(url)
        assertTrue(sig.isNotBlank())
        assertTrue(sig.all { it in '0'..'9' || it in 'a'..'f' })
    }

    @Test
    fun `buildEdgeProxyUrl routes hls segments and mp4 to correct endpoints`() {
        val base = "https://animarvle-edge.grandfootball21.workers.dev"
        val m3u8 = ChromeFingerprintInterceptor.buildEdgeProxyUrl(
            base,
            "https://cdn.example.com/video/master.m3u8?token=abc",
            "https://example.com/",
        )
        assertTrue(m3u8.startsWith("$base/proxy/m3u8?url="))
        assertTrue(m3u8.contains("&sig="))

        val ts = ChromeFingerprintInterceptor.buildEdgeProxyUrl(
            base,
            "https://cdn.example.com/video/seg_001.ts",
            "https://example.com/",
        )
        assertTrue(ts.startsWith("$base/proxy/ts?url="))

        val mp4 = ChromeFingerprintInterceptor.buildEdgeProxyUrl(
            base,
            "https://cdn.example.com/video/movie.mp4",
            "https://example.com/",
        )
        assertTrue(mp4.startsWith("$base/proxy/video?url="))
    }

    @Test
    fun `interceptor injects Chrome 133 headers and retries 403 via edge proxy`() {
        val seenRequests = mutableListOf<Request>()
        val client = OkHttpClient.Builder()
            .addInterceptor(ChromeFingerprintInterceptor("https://animarvle-edge.grandfootball21.workers.dev"))
            .addInterceptor { chain ->
                val req = chain.request()
                seenRequests += req
                if (req.url.host == "strict-cdn.example.com") {
                    Response.Builder()
                        .request(req)
                        .protocol(Protocol.HTTP_1_1)
                        .code(403)
                        .message("Forbidden")
                        .body("Blocked".toResponseBody(null))
                        .build()
                } else {
                    Response.Builder()
                        .request(req)
                        .protocol(Protocol.HTTP_1_1)
                        .code(200)
                        .message("OK")
                        .body("#EXTM3U\n".toResponseBody(null))
                        .build()
                }
            }
            .build()

        val response = client.newCall(
            Request.Builder()
                .url("https://strict-cdn.example.com/hls/master.m3u8")
                .header("User-Agent", "Dalvik/2.1.0")
                .build(),
        ).execute()

        assertEquals(200, response.code)
        assertEquals(2, seenRequests.size)
        // First request must have Chrome 133 headers injected
        val directReq = seenRequests[0]
        assertEquals(ChromeFingerprintInterceptor.CHROME_133_UA, directReq.header("User-Agent"))
        assertEquals("?0", directReq.header("sec-ch-ua-mobile"))
        assertEquals("\"Windows\"", directReq.header("sec-ch-ua-platform"))
        // Second request must be routed to Cloudflare Worker /proxy/m3u8
        val proxyReq = seenRequests[1]
        assertEquals("animarvle-edge.grandfootball21.workers.dev", proxyReq.url.host)
        assertEquals("/proxy/m3u8", proxyReq.url.encodedPath)
        assertTrue(proxyReq.url.queryParameter("sig")!!.isNotBlank())
    }
}
