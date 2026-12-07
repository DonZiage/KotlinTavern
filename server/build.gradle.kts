// Ktor server — KotlinTavern (AGPL-3.0).
// Mirrors SillyTavern's Express API (Phase 2). Phase 0: /api/ping + /version.
plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)
    application
}

dependencies {
    implementation(project(":shared"))
    implementation(libs.ktor.server.core)
    implementation(libs.ktor.server.netty)
    implementation(libs.ktor.server.content.negotiation)
    implementation(libs.ktor.server.cors)
    implementation(libs.ktor.server.status.pages)
    implementation(libs.ktor.serialization.json)
    implementation(libs.logback.classic)
    testImplementation(kotlin("test"))
}

application {
    mainClass.set("dev.kotlintavern.server.ApplicationKt")
}

kotlin {
    jvmToolchain(21)
}
