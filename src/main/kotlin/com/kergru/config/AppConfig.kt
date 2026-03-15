package com.kergru.config

import io.ktor.server.config.ApplicationConfig

data class KeycloakConfig(
    val issuer: String,
    val clientId: String,
    val clientSecret: String,
    val callbackUrl: String
)

data class OpenAiConfig(
    val apiKey: String,
    val maxModels: Int,
    val models: List<String>
)

data class AppConfig(
    val keycloak: KeycloakConfig,
    val openAi: OpenAiConfig
)

fun loadAppConfig(config: ApplicationConfig): AppConfig {
    return AppConfig(
        keycloak = KeycloakConfig(
            issuer = config.property("keycloak.issuer").getString(),
            clientId = config.property("keycloak.clientId").getString(),
            clientSecret = config.property("keycloak.clientSecret").getString(),
            callbackUrl = config.property("keycloak.callbackUrl").getString()
        ),
        openAi = OpenAiConfig(
            apiKey = config.property("openai.apiKey").getString(),
            maxModels = config.property("openai.maxModels").getString().toInt(),
            models = config.property("openai.models").getList()
        )
    )
}
