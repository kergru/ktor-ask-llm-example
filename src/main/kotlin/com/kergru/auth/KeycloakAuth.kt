package com.kergru.auth

import com.kergru.config.KeycloakConfig
import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.http.HttpMethod
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.auth.Authentication
import io.ktor.server.auth.OAuthServerSettings
import io.ktor.server.auth.oauth
import io.ktor.server.response.respondText
import io.ktor.server.sessions.Sessions
import io.ktor.server.sessions.cookie
import kotlinx.serialization.Serializable
import org.slf4j.LoggerFactory

@Serializable
data class UserPrincipal(
    val id: String,
    val name: String
)

private val logger = LoggerFactory.getLogger("KeycloakAuth")

fun Application.configureKeycloakAuth(config: KeycloakConfig) {

    logger.info(
        "Configuring Keycloak OAuth with issuer={} clientId={} callbackUrl={}",
        config.issuer,
        config.clientId,
        config.callbackUrl
    )

    install(Sessions) {
        cookie<UserPrincipal>("USER_SESSION") {
            cookie.path = "/"
            cookie.httpOnly = true
        }
    }

    install(Authentication) {
        oauth("keycloak-oauth") {
            client = HttpClient(CIO)

            urlProvider = { config.callbackUrl }

            providerLookup = {
                OAuthServerSettings.OAuth2ServerSettings(
                    name = "keycloak",
                    authorizeUrl = "${config.issuer}/protocol/openid-connect/auth",
                    accessTokenUrl = "${config.issuer}/protocol/openid-connect/token",
                    requestMethod = HttpMethod.Post,
                    clientId = config.clientId,
                    clientSecret = config.clientSecret,
                    defaultScopes = listOf("openid", "profile", "email")
                )
            }

            fallback = { cause ->
                logger.error(
                    "OAuth authentication failed before route handler: {}",
                    cause.message
                )
                respondText("OAuth authentication failed: ${cause.message}")
            }
        }
    }
}
