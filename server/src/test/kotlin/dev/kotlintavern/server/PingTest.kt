package dev.kotlintavern.server

import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.ktor.server.testing.testApplication
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PingTest {
    @Test
    fun pingReturnsOk() = testApplication {
        application { tavernModule() }
        val response = client.get("/api/ping")
        assertEquals(HttpStatusCode.OK, response.status)
        assertTrue(response.bodyAsText().contains("ok"))
    }

    @Test
    fun versionReportsPhaseAndUpstreamCompat() = testApplication {
        application { tavernModule() }
        val body = client.get("/version").bodyAsText()
        assertTrue(body.contains(KOTLIN_TAVERN_VERSION))
        assertTrue(body.contains(UPSTREAM_COMPAT_VERSION))
    }
}
