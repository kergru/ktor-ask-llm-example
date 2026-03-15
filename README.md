# ktor-ask-llm-example

Ktor sample application with:

- Ktor server
- Ktor async HTTP client
- Kotlin coroutines for parallel OpenAI requests
- Keycloak login via OAuth2 / OpenID Connect
- server-rendered HTML views with Thymeleaf
- prompt submission to multiple configured OpenAI models
- a simple JSON API at `/api/ask`
- OpenAPI documentation at `/openapi`

## Run locally

Start Keycloak:

```bash
docker compose up
```

The local realm import is located at keycloak/demo-realm.json

Start the application:

```bash
./gradlew run
```

Application URL:

- `http://localhost:8080`

## Main routes

- `/` landing page
- `/login` start OAuth flow
- `/callback` OAuth callback
- `/app` prompt form
- `/ask` HTML form submit
- `/api/ask` JSON API
- `/openapi` OpenAPI UI
- `/openapi.json` OpenAPI document
- `/logout` local session clear plus Keycloak logout redirect

## Configuration

Runtime configuration lives in application.conf

Important values:

- `keycloak.issuer`
- `keycloak.clientId`
- `keycloak.clientSecret`
- `keycloak.callbackUrl`
- `openai.apiKey` - your OpenAI API key
- `openai.models`
- `openai.maxModels`


## Build

```bash
./gradlew build
./gradlew test
./gradlew run
```

