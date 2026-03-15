package com.kergru.routes

import com.kergru.auth.UserPrincipal
import com.kergru.config.KeycloakConfig
import com.kergru.service.AskService
import com.kergru.service.ModelAnswer
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.URLBuilder
import io.ktor.http.encodedPath
import io.ktor.server.application.Application
import io.ktor.server.auth.OAuthAccessTokenResponse
import io.ktor.server.auth.authenticate
import io.ktor.server.auth.principal
import io.ktor.server.request.receive
import io.ktor.server.request.receiveParameters
import io.ktor.server.request.uri
import io.ktor.server.response.respond
import io.ktor.server.response.respondRedirect
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.routing
import io.ktor.server.routing.openapi.hide
import io.ktor.server.sessions.clear
import io.ktor.server.sessions.get
import io.ktor.server.sessions.sessions
import io.ktor.server.sessions.set
import io.ktor.server.thymeleaf.ThymeleafContent
import io.ktor.utils.io.ExperimentalKtorApi
import kotlinx.serialization.Serializable
import org.koin.ktor.ext.inject
import org.slf4j.LoggerFactory

@Serializable
data class AskRequest(val prompt: String)

@Serializable
data class AskResponse(
    val model: String,
    val answer: String
)

@Serializable
data class ErrorResponse(
    val error: String,
    val message: String
)

private val logger = LoggerFactory.getLogger("AppRoutes")

@OptIn(ExperimentalKtorApi::class)
fun Application.configureAppRoutes(keycloakConfig: KeycloakConfig) {
    val askService: AskService by inject()
    val postLogoutRedirectUrl = URLBuilder(keycloakConfig.callbackUrl).apply {
        encodedPath = LOGIN_URL
        parameters.clear()
        fragment = ""
    }.buildString()
    val keycloakLogoutUrl = URLBuilder("${keycloakConfig.issuer}/protocol/openid-connect/logout").apply {
        parameters.append("post_logout_redirect_uri", postLogoutRedirectUrl)
        parameters.append("client_id", keycloakConfig.clientId)
    }.buildString()

    routing {
        get("/$OPENAPI_PATH") {
            call.respondText(OPENAPI_SPEC, ContentType.Application.Json)
        }

        get(OPENAPI_UI_PATH) {
            call.respondText(OPENAPI_UI_HTML, ContentType.Text.Html)
        }

        get("/") {
            logger.info("Rendering landing page")
            call.respond(
                ThymeleafContent(
                    template = "index",
                    model = mapOf<String, Any>(
                        "loginUrl" to LOGIN_URL
                    )
                )
            )
        }.hide()

        get("/login") {
            logger.info("Starting OAuth login flow via {}", CALLBACK_URL)
            call.respondRedirect(CALLBACK_URL)
        }.hide()

        authenticate("keycloak-oauth") {
            get("/callback") {
                logger.info("Received OAuth callback: uri={}", call.request.uri)
                val principal: OAuthAccessTokenResponse.OAuth2? =
                    call.principal<OAuthAccessTokenResponse.OAuth2>()

                if (principal == null) {
                    logger.warn("OAuth callback completed without principal")
                    call.respond(
                        ThymeleafContent(
                            template = "error",
                            model = mapOf<String, Any>(
                                "message" to "Login failed."
                            )
                        )
                    )
                    return@get
                }

                logger.info(
                    "OAuth callback returned principal, storing session. accessTokenPresent={}, refreshTokenPresent={}",
                    principal.accessToken.isNotBlank(),
                    principal.refreshToken != null
                )
                call.sessions.set(
                    UserPrincipal(
                        id = principal.accessToken,
                        name = "User"
                    )
                )

                logger.info("Session stored, redirecting authenticated user to /app")
                call.respondRedirect("/app")
            }.hide()
        }

        get("/app") {
            val user: UserPrincipal? = call.sessions.get<UserPrincipal>()
            if (user == null) {
                logger.warn("Missing session on /app, redirecting to login")
                call.respondRedirect(LOGIN_URL)
                return@get
            }

            logger.info("Rendering app page for authenticated session")
            call.respond(
                ThymeleafContent(
                    template = "app",
                    model = mapOf<String, Any>(
                        "prompt" to "",
                        "answers" to emptyList<AskResponse>()
                    )
                )
            )
        }.hide()

        post("/ask") {
            val user: UserPrincipal? = call.sessions.get<UserPrincipal>()

            // If the user is not authenticated, redirect to the login page instead of returning 401
            if (user == null) {
                logger.warn("Missing session on /ask, redirecting to login")
                call.respondRedirect(LOGIN_URL)
                return@post
            }

            val prompt = call.receiveParameters()["prompt"]?.trim().orEmpty()
            if (prompt.isBlank()) {
                logger.warn("Received blank prompt on /ask")
                call.respond(
                    ThymeleafContent(
                        template = "app",
                        model = mapOf<String, Any>(
                            "prompt" to "",
                            "answers" to emptyList<AskResponse>()
                        )
                    )
                )
                return@post
            }

            try {
                logger.info("Submitting prompt to AskService via /ask")
                val answers: List<ModelAnswer> = askService.askAI(prompt)
                call.respond(
                    ThymeleafContent(
                        template = "app",
                        model = mapOf<String, Any>(
                            "prompt" to prompt,
                            "answers" to answers.map {
                                AskResponse(
                                    model = it.model,
                                    answer = it.answer
                                )
                            }
                        )
                    )
                )
            } catch (e: IllegalArgumentException) {
                logger.warn("Bad request on /ask: {}", e.message)
                call.respond(
                    ThymeleafContent(
                        template = "error",
                        model = mapOf<String, Any>(
                            "message" to (e.message ?: "Invalid request.")
                        )
                    )
                )
            } catch (e: Exception) {
                logger.error("Unexpected error on /ask", e)
                call.respond(
                    ThymeleafContent(
                        template = "error",
                        model = mapOf<String, Any>(
                            "message" to (e.message ?: "Unexpected server error.")
                        )
                    )
                )
            }
        }.hide()

        post("/api/ask") {
            val user: UserPrincipal? = call.sessions.get<UserPrincipal>()
            if (user == null) {
                logger.warn("Missing session on /api/ask, returning 401")
                call.respond(
                    HttpStatusCode.Unauthorized,
                    ErrorResponse(
                        error = "unauthorized",
                        message = "User is not authenticated."
                    )
                )
                return@post
            }

            val askRequest = try {
                call.receive<AskRequest>()
            } catch (_: Exception) {
                call.respond(
                    HttpStatusCode.BadRequest,
                    ErrorResponse(
                        error = "bad_request",
                        message = "Invalid JSON body."
                    )
                )
                return@post
            }

            try {
                logger.info("Submitting prompt to AskService via /api/ask")
                val answers: List<ModelAnswer> = askService.askAI(askRequest.prompt)

                call.respond(
                    HttpStatusCode.OK,
                    answers.map {
                        AskResponse(
                            model = it.model,
                            answer = it.answer
                        )
                    }
                )
            } catch (e: IllegalArgumentException) {
                logger.warn("Bad request on /api/ask: {}", e.message)
                call.respond(
                    HttpStatusCode.BadRequest,
                    ErrorResponse(
                        error = "bad_request",
                        message = e.message ?: "Invalid request."
                    )
                )
            } catch (e: Exception) {
                logger.error("Unexpected error on /api/ask", e)
                call.respond(
                    HttpStatusCode.InternalServerError,
                    ErrorResponse(
                        error = "internal_server_error",
                        message = e.message ?: "Unexpected server error."
                    )
                )
            }
        }.hide()

        get("/logout") {
            logger.info("Clearing session and redirecting to Keycloak logout")
            call.sessions.clear<UserPrincipal>()
            call.respondRedirect(keycloakLogoutUrl)
        }.hide()
    }
}

const val LOGIN_URL = "/login"
const val CALLBACK_URL = "/callback"
const val OPENAPI_PATH = "openapi.json"
const val OPENAPI_UI_PATH = "/openapi"
private const val OPENAPI_SPEC = """
{
  "openapi": "3.0.3",
  "info": {
    "title": "ktor-ask-llm-example API",
    "version": "1.0.0"
  },
  "paths": {
    "/api/ask": {
      "post": {
        "summary": "Ask configured AI models",
        "requestBody": {
          "required": true,
          "content": {
              "application/json": {
                "schema": {
                  "${'$'}ref": "#/components/schemas/AskRequest"
                }
              }
            }
        },
        "responses": {
          "200": {
            "description": "Answers from configured models",
            "content": {
              "application/json": {
                "schema": {
                  "type": "array",
                  "items": {
                    "${'$'}ref": "#/components/schemas/AskResponse"
                  }
                }
              }
            }
          },
          "400": {
            "description": "Invalid JSON body or blank prompt",
            "content": {
              "application/json": {
                "schema": {
                  "${'$'}ref": "#/components/schemas/ErrorResponse"
                }
              }
            }
          },
          "401": {
            "description": "User is not authenticated",
            "content": {
              "application/json": {
                "schema": {
                  "${'$'}ref": "#/components/schemas/ErrorResponse"
                }
              }
            }
          },
          "500": {
            "description": "Unexpected server error",
            "content": {
              "application/json": {
                "schema": {
                  "${'$'}ref": "#/components/schemas/ErrorResponse"
                }
              }
            }
          }
        }
      }
    }
  },
  "components": {
    "schemas": {
      "AskRequest": {
        "type": "object",
        "required": ["prompt"],
        "properties": {
          "prompt": {
            "type": "string"
          }
        }
      },
      "AskResponse": {
        "type": "object",
        "required": ["model", "answer"],
        "properties": {
          "model": {
            "type": "string"
          },
          "answer": {
            "type": "string"
          }
        }
      },
      "ErrorResponse": {
        "type": "object",
        "required": ["error", "message"],
        "properties": {
          "error": {
            "type": "string"
          },
          "message": {
            "type": "string"
          }
        }
      }
    }
  }
}
"""
private const val OPENAPI_UI_HTML = """
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="utf-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1" />
  <title>OpenAPI</title>
  <link rel="stylesheet" href="https://cdn.jsdelivr.net/npm/swagger-ui-dist@5/swagger-ui.css" />
</head>
<body>
  <div id="swagger-ui"></div>
  <script src="https://cdn.jsdelivr.net/npm/swagger-ui-dist@5/swagger-ui-bundle.js"></script>
  <script>
    window.ui = SwaggerUIBundle({
      url: "/openapi.json",
      dom_id: "#swagger-ui"
    });
  </script>
</body>
</html>
"""
