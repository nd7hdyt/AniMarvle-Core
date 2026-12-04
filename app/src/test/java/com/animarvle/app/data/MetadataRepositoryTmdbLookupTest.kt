package com.animarvle.app.data

import com.animarvle.app.data.simkl.SimklApi
import com.animarvle.app.data.tmdb.TmdbApi
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class MetadataRepositoryTmdbLookupTest {

    private fun fakeClient(
        tvResponses: Map<Long, Pair<Int, String>> = emptyMap(),
        movieResponses: Map<Long, Pair<Int, String>> = emptyMap(),
    ): OkHttpClient = OkHttpClient.Builder()
        .addInterceptor { chain ->
            val url = chain.request().url
            val segs = url.pathSegments // ["3", "tv"|"movie", "{id}"]
            val kind = segs.getOrNull(1)
            val id = segs.getOrNull(2)?.toLongOrNull() ?: -1L
            val (code, body) = when (kind) {
                "tv" -> tvResponses[id] ?: (404 to "{}")
                "movie" -> movieResponses[id] ?: (404 to "{}")
                else -> 404 to "{}"
            }
            Response.Builder()
                .request(chain.request())
                .protocol(Protocol.HTTP_1_1)
                .code(code)
                .message(if (code == 200) "OK" else "Not Found")
                .body(body.toResponseBody("application/json".toMediaType()))
                .build()
        }
        .build()

    private fun repoWith(
        tvResponses: Map<Long, Pair<Int, String>> = emptyMap(),
        movieResponses: Map<Long, Pair<Int, String>> = emptyMap(),
    ): MetadataRepository {
        val client = fakeClient(tvResponses, movieResponses)
        return MetadataRepository(
            tmdb = TmdbApi(client = client, apiKey = "test-key"),
            simkl = SimklApi(client = client, clientId = ""),
        )
    }

    @Test
    fun `tv lookup failure without expected title never returns colliding movie`() = runBlocking {
        val repo = repoWith(
            tvResponses = mapOf(550L to (404 to "{}")),
            movieResponses = mapOf(550L to (200 to """{"id":550,"title":"Fight Club","release_date":"1999-10-15","popularity":90.0}""")),
        )

        val result = repo.detailsByIdentity(
            id = 550L,
            metadataProvider = MetadataIdentity.PROVIDER_TMDB,
            preferTmdb = true,
            mediaType = MetadataIdentity.TYPE_TV,
            expectedTitle = null,
        )
        assertNull(result)
    }

    @Test
    fun `movie lookup failure without expected title never returns colliding tv show`() = runBlocking {
        val repo = repoWith(
            tvResponses = mapOf(550L to (200 to """{"id":550,"name":"Unrelated TV Show","first_air_date":"2020-01-01","popularity":80.0}""")),
            movieResponses = mapOf(550L to (404 to "{}")),
        )

        val result = repo.detailsByIdentity(
            id = 550L,
            metadataProvider = MetadataIdentity.PROVIDER_TMDB,
            preferTmdb = true,
            mediaType = MetadataIdentity.TYPE_MOVIE,
            expectedTitle = null,
        )
        assertNull(result)
    }

    @Test
    fun `tv lookup failure rejects other-kind movie whose title does not match expectedTitle`() = runBlocking {
        val repo = repoWith(
            tvResponses = mapOf(550L to (404 to "{}")),
            movieResponses = mapOf(550L to (200 to """{"id":550,"title":"Fight Club","release_date":"1999-10-15","popularity":90.0}""")),
        )

        val mismatch = repo.detailsByIdentity(
            id = 550L,
            metadataProvider = MetadataIdentity.PROVIDER_TMDB,
            preferTmdb = true,
            mediaType = MetadataIdentity.TYPE_TV,
            expectedTitle = "Breaking Bad",
        )
        assertNull(mismatch)

        val exactMatchFallback = repo.detailsByIdentity(
            id = 550L,
            metadataProvider = MetadataIdentity.PROVIDER_TMDB,
            preferTmdb = true,
            mediaType = MetadataIdentity.TYPE_TV,
            expectedTitle = "Fight Club",
            expectedYear = 1999,
        )
        assertNotNull(exactMatchFallback)
        assertEquals("MOVIE", exactMatchFallback?.format)
    }

    @Test
    fun `providerAmbiguous strict mode returns null when neither endpoint matches expectedTitle`() = runBlocking {
        val repo = repoWith(
            tvResponses = mapOf(550L to (200 to """{"id":550,"name":"Wrong TV","first_air_date":"2020-01-01","popularity":50.0}""")),
            movieResponses = mapOf(550L to (200 to """{"id":550,"title":"Fight Club","release_date":"1999-10-15","popularity":90.0}""")),
        )

        val result = repo.detailsByIdentity(
            id = 550L,
            metadataProvider = MetadataIdentity.PROVIDER_TMDB,
            preferTmdb = true,
            mediaType = MetadataIdentity.TYPE_TV,
            providerAmbiguous = true,
            expectedTitle = "Completely Different Show",
        )
        assertNull(result)
    }
}
