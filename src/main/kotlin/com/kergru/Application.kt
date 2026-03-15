package com.kergru

import com.kergru.auth.configureKeycloakAuth
import com.kergru.config.OpenAiConfig
import com.kergru.config.loadAppConfig
import com.kergru.openai.OpenAiClient
import com.kergru.routes.configureAppRoutes
import com.kergru.service.AskService
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.plugins.calllogging.CallLogging
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.thymeleaf.Thymeleaf
import io.ktor.server.config.HoconApplicationConfig
import com.typesafe.config.ConfigFactory
import org.koin.dsl.module
import org.koin.ktor.plugin.Koin
import org.koin.logger.slf4jLogger
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver

fun main() {
    embeddedServer(Netty, port = 8080, module = Application::module)
        .start(wait = true)
}

fun Application.module() {
    val hoconConfig = HoconApplicationConfig(ConfigFactory.load())
    val appConfig = loadAppConfig(hoconConfig)

    install(ContentNegotiation) {
        json()
    }

    install(CallLogging)

    install(Thymeleaf) {
        setTemplateResolver(ClassLoaderTemplateResolver().apply {
            prefix = "templates/"
            suffix = ".html"
            characterEncoding = "UTF-8"
        })
    }

    // Set up Koin for dependency injection
    install(Koin) {
        slf4jLogger()
        modules(
            module {
                single<OpenAiConfig> { appConfig.openAi }
                single { OpenAiClient(get()) }
                single { AskService(get(), get()) }
            }
        )
    }

    configureKeycloakAuth(appConfig.keycloak)
    configureAppRoutes(appConfig.keycloak)
}
