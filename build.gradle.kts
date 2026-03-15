val kotlinVersion = "2.3.10"
val ktorVersion = "3.4.1"
val logbackVersion = "1.4.11"
val koinBomVersion = "4.1.1"

plugins {
    kotlin("jvm") version "2.3.10"
    kotlin("plugin.serialization") version "2.3.10"
    application
}

application {
    mainClass.set("com.kergru.ApplicationKt")
    // Ktor erkennt application.conf automatisch, keine weitere Konfiguration nötig
}

group = "com.kergru"
version = "1.0.0"

repositories {
    mavenCentral()
}

dependencies {
    // Ktor server
    implementation("io.ktor:ktor-server-core-jvm:$ktorVersion")
    implementation("io.ktor:ktor-server-netty-jvm:$ktorVersion")
    implementation("io.ktor:ktor-server-auth-jvm:$ktorVersion")
    implementation("io.ktor:ktor-server-sessions-jvm:$ktorVersion")
    implementation("io.ktor:ktor-server-html-builder-jvm:$ktorVersion")
    implementation("io.ktor:ktor-server-call-logging-jvm:$ktorVersion")
    implementation("io.ktor:ktor-server-content-negotiation-jvm:$ktorVersion")
    implementation("io.ktor:ktor-server-thymeleaf-jvm:$ktorVersion")

    // OpenAPI
    implementation("io.ktor:ktor-server-openapi-jvm:${ktorVersion}")
    implementation("io.ktor:ktor-server-routing-openapi-jvm:${ktorVersion}")

    // Ktor client
    implementation("io.ktor:ktor-client-core-jvm:$ktorVersion")
    implementation("io.ktor:ktor-client-cio-jvm:$ktorVersion")
    implementation("io.ktor:ktor-client-content-negotiation-jvm:$ktorVersion")

    // JSON
    implementation("io.ktor:ktor-serialization-kotlinx-json-jvm:$ktorVersion")

    // DI
    implementation(platform("io.insert-koin:koin-bom:$koinBomVersion"))
    implementation("io.insert-koin:koin-ktor")
    implementation("io.insert-koin:koin-logger-slf4j")

    implementation("ch.qos.logback:logback-classic:$logbackVersion")

    testImplementation("io.ktor:ktor-server-test-host-jvm:$ktorVersion")
    testImplementation("org.jetbrains.kotlin:kotlin-test-junit:$kotlinVersion")
}

// Ktor-Konfiguration: application.conf muss im src/main/resources liegen und wird automatisch übernommen
// Keine YAML- oder alternative Konfiguration aktivieren
