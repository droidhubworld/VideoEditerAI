package org.droidhubworld.videomaker

import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.server.testing.*
import kotlin.test.*

class ApplicationTest {

    @Test
    fun testHealth() = testApplication {
        application { module() }
        val response = client.get("/health")
        assertEquals(HttpStatusCode.OK, response.status)
        assertTrue(response.bodyAsText().contains("\"ok\":true"))
    }

    @Test
    fun unknownScriptRejected() = testApplication {
        application { module() }
        val response = client.post("/jobs") {
            contentType(ContentType.Application.Json)
            setBody("""{"script":"rm","args":[]}""")
        }
        assertEquals(HttpStatusCode.BadRequest, response.status)
    }

    @Test
    fun filesOutsideRootRejected() = testApplication {
        application { module() }
        assertEquals(HttpStatusCode.BadRequest, client.get("/files?path=/etc").status)
        assertEquals(HttpStatusCode.NotFound, client.get("/file?path=/etc/hosts").status)
    }
}
