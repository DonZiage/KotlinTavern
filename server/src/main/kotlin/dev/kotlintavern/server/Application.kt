package dev.kotlintavern.server

import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.plugins.cors.routing.CORS
import io.ktor.server.response.respond
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.routing
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

const val KOTLIN_TAVERN_VERSION = "0.1.0-phase0"
const val UPSTREAM_COMPAT_VERSION = "1.19.1"

@Serializable
data class PingResponse(val result: String = "ok")

@Serializable
data class VersionResponse(val version: String, val upstreamCompat: String)

fun main() {
    embeddedServer(Netty, port = 8000, host = "127.0.0.1") {
        tavernModule()
    }.start(wait = true)
}

fun Application.tavernModule() {
    install(ContentNegotiation) {
        json(Json { ignoreUnknownKeys = true; prettyPrint = true })
    }
    install(CORS) {
        // Local-first, like upstream's default (listen=false, localhost only).
        // Remote access is an explicit, later configuration decision.
        allowHost("127.0.0.1:8000")
        allowHost("localhost:8000")
    }
    routing {
        get("/") { call.respondText("KotlinTavern $KOTLIN_TAVERN_VERSION — see /api/ping") }
        // Mirrors upstream /api/ping and /version (src/server-main.js).
        // Upstream uses POST for most reads; ping is kept GET here in
        // Phase 0 and will gain the POST shape in Phase 2.
        get("/api/ping") { call.respond(PingResponse()) }
        post("/api/ping") { call.respond(PingResponse()) }
        get("/version") { call.respond(VersionResponse(KOTLIN_TAVERN_VERSION, UPSTREAM_COMPAT_VERSION)) }
        get("/api/version") { call.respond(VersionResponse(KOTLIN_TAVERN_VERSION, UPSTREAM_COMPAT_VERSION)) }
        post("/api/characters") {
            // Phase 2 stub: list characters from data/<user>/characters.
            call.respond(HttpStatusCode.NotImplemented, mapOf("error" to "not implemented in Phase 0"))
        }
    }
}
