package com.kergru.com.kergru

import com.kergru.module
import io.ktor.http.HttpStatusCode
import io.ktor.client.request.get
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.routing
import io.ktor.server.testing.testApplication
import kotlin.test.Test
import kotlin.test.assertEquals

class ApplicationTest {

    @Test
    fun testRoot() = testApplication {
        routing {
            get("/") {
                call.respondText("OK")
            }
        }
        val response = client.get("/")
        assertEquals(HttpStatusCode.OK, response.status)
    }

}
