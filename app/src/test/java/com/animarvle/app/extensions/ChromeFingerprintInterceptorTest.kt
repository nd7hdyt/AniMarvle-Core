package com.animarvle.app.extensions

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChromeFingerprintInterceptorTest {

    @Test
    fun `buildEdgeProxyUrl routes hls segments and mp4 without client-forged secrets`() {
        val base = "https://animarvle-edge.grandfootball21.workers.dev"
        val m3u8 = ChromeFingerprintInterceptor.buildEdgeProxyUrl(
            base,
            "https://cdn.example.com/video/master.m3u8?token=abc",
            "https://example.com/",
        )
        assertTrue(m3u8.startsWith("$base/proxy/m3u8?url="))
        assertTrue(!m3u8.contains("&sig="))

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
    fun `interceptor injects Chrome 133 headers and retries eligible GET 403 via edge proxy with safe headers only`() {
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
                .header("Range", "bytes=0-1023")
                .header("X-Custom-Secret", "should-not-leak")
                .build(),
        ).execute()

        assertEquals(200, response.code)
        assertEquals(2, seenRequests.size)
        val directReq = seenRequests[0]
        assertEquals(ChromeFingerprintInterceptor.CHROME_133_UA, directReq.header("User-Agent"))
        assertEquals("?0", directReq.header("sec-ch-ua-mobile"))
        assertEquals("\"Windows\"", directReq.header("sec-ch-ua-platform"))
        val proxyReq = seenRequests[1]
        assertEquals("animarvle-edge.grandfootball21.workers.dev", proxyReq.url.host)
        assertEquals("/proxy/m3u8", proxyReq.url.encodedPath)
        assertEquals("bytes=0-1023", proxyReq.header("Range"))
        assertNull(proxyReq.header("X-Custom-Secret"))
        assertNull(proxyReq.header("Authorization"))
    }

    @Test
    fun `interceptor never retries authenticated API or POST requests to streaming worker`() {
        val seenRequests = mutableListOf<Request>()
        val client = OkHttpClient.Builder()
            .addInterceptor(ChromeFingerprintInterceptor("https://animarvle-edge.grandfootball21.workers.dev"))
            .addInterceptor { chain ->
                val req = chain.request()
                seenRequests += req
                Response.Builder()
                    .request(req)
                    .protocol(Protocol.HTTP_1_1)
                    .code(403)
                    .message("Forbidden")
                    .body("""{"error":"access_denied"}""".toResponseBody(null))
                    .build()
            }
            .build()

        // 1. Authenticated Drive GET request returning 403
        val driveResp = client.newCall(
            Request.Builder()
                .url("https://www.googleapis.com/drive/v3/files")
                .header("Authorization", "Bearer secret-token")
                .get()
                .build(),
        ).execute()
        assertEquals(403, driveResp.code)
        assertEquals(1, seenRequests.size)
        assertEquals("www.googleapis.com", seenRequests[0].url.host)

        // 2. Non-GET POST request returning 403
        val postResp = client.newCall(
            Request.Builder()
                .url("https://cdn.example.com/upload")
                .post("{}".toRequestBody("application/json".toMediaType()))
                .build(),
        ).execute()
        assertEquals(403, postResp.code)
        assertEquals(2, seenRequests.size)
        assertEquals("cdn.example.com", seenRequests[1].url.host)
    }

    @Test
    fun `bcdn direct-only hosts preserve okhttp UA omit browser headers and skip worker 403 recovery`() {
        val seenRequests = mutableListOf<Request>()
        val client = OkHttpClient.Builder()
            .addInterceptor(ChromeFingerprintInterceptor("https://animarvle-edge.grandfootball21.workers.dev"))
            .addInterceptor { chain ->
                val req = chain.request()
                seenRequests += req
                Response.Builder()
                    .request(req)
                    .protocol(Protocol.HTTP_1_1)
                    .code(403)
                    .message("Forbidden")
                    .body("Blocked".toResponseBody(null))
                    .build()
            }
            .build()

        val resp1 = client.newCall(
            Request.Builder()
                .url("https://bcdn.hakunaymatata.com/video/123.mp4")
                .header("User-Agent", ChromeFingerprintInterceptor.OKHTTP_DIRECT_UA)
                .build(),
        ).execute()
        assertEquals(403, resp1.code)
        assertEquals(1, seenRequests.size)
        assertEquals("bcdn.hakunaymatata.com", seenRequests[0].url.host)
        assertEquals(ChromeFingerprintInterceptor.OKHTTP_DIRECT_UA, seenRequests[0].header("User-Agent"))
        assertNull(seenRequests[0].header("Referer"))
        assertNull(seenRequests[0].header("Origin"))
        assertNull(seenRequests[0].header("sec-ch-ua"))
        assertNull(seenRequests[0].header("sec-ch-ua-mobile"))
        assertNull(seenRequests[0].header("sec-ch-ua-platform"))
        assertNull(seenRequests[0].header("Accept-Language"))

        // Default runtime UA on acdn/bcdn normalizes to okhttp/4.12.0 without Chrome/Referer injection
        client.newCall(
            Request.Builder()
                .url("https://acdn.hakunaymatata.com/video/456.mp4")
                .build(),
        ).execute()
        assertEquals(2, seenRequests.size)
        assertEquals(ChromeFingerprintInterceptor.OKHTTP_DIRECT_UA, seenRequests[1].header("User-Agent"))
        assertNull(seenRequests[1].header("Referer"))
        assertNull(seenRequests[1].header("sec-ch-ua"))
    }

    @Test
    fun `filmboom bcdnxw and explicit playback UAs preserve contract`() {
        val seenRequests = mutableListOf<Request>()
        val client = OkHttpClient.Builder()
            .addInterceptor(ChromeFingerprintInterceptor("https://animarvle-edge.grandfootball21.workers.dev"))
            .addInterceptor { chain ->
                val req = chain.request()
                seenRequests += req
                val code = if (req.url.host.endsWith("workers.dev")) 200 else 403
                Response.Builder()
                    .request(req)
                    .protocol(Protocol.HTTP_1_1)
                    .code(code)
                    .message(if (code == 200) "OK" else "Forbidden")
                    .body("ok".toResponseBody(null))
                    .build()
            }
            .build()

        // filmboom and bcdnxw remain eligible for worker 403 recovery
        val filmboomResp = client.newCall(
            Request.Builder()
                .url("https://bcdnxw.example.com/hls/master.m3u8")
                .build(),
        ).execute()
        assertEquals(200, filmboomResp.code)
        assertEquals(2, seenRequests.size)
        assertEquals(ChromeFingerprintInterceptor.CHROME_133_UA, seenRequests[0].header("User-Agent"))
        assertEquals("animarvle-edge.grandfootball21.workers.dev", seenRequests[1].url.host)

        // Explicit non-Chrome playback User-Agent on a general host is honored without Chrome client hints
        client.newCall(
            Request.Builder()
                .url("https://other-cdn.example.com/stream.mp4")
                .header("User-Agent", ChromeFingerprintInterceptor.OKHTTP_DIRECT_UA)
                .build(),
        ).execute()
        assertEquals(4, seenRequests.size)
        assertEquals(ChromeFingerprintInterceptor.OKHTTP_DIRECT_UA, seenRequests[2].header("User-Agent"))
        assertNull(seenRequests[2].header("sec-ch-ua"))
        assertNull(seenRequests[2].header("sec-ch-ua-mobile"))

        // Media3 default AndroidXMedia3 User-Agent is upgraded to Chrome 133 headers
        client.newCall(
            Request.Builder()
                .url("https://strict-sub-cdn.example.com/sub.vtt")
                .header("User-Agent", "AndroidXMedia3/1.11.1 (Linux;Android 14)")
                .build(),
        ).execute()
        assertEquals(ChromeFingerprintInterceptor.CHROME_133_UA, seenRequests[4].header("User-Agent"))
        assertEquals("?0", seenRequests[4].header("sec-ch-ua-mobile"))
    }
}
