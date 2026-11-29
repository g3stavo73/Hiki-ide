package dev.hiki.ide.data

import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class JsonHikiBridgeTest {

    @Test
    fun decodesProjectListAndEncodesEnvelope() = runTest {
        var request: String? = null
        val bridge = JsonHikiBridge { payload ->
            request = payload
            """
            {"api":"hiki","version":1,"id":"r1","status":"ok","result":{"projects":[
              {"id":"demo","name":"Demo","kind":"application","root":"/work/demo","workspaces":[]}
            ]}}
            """.trimIndent()
        }

        val projects = bridge.listProjects()

        assertEquals(
            listOf(ProjectSummary("demo", "Demo", "application", "/work/demo")),
            projects,
        )
        val envelope = Json.parseToJsonElement(requireNotNull(request)).jsonObject
        assertEquals("hiki", envelope["api"]?.jsonPrimitive?.content)
        assertEquals(1, envelope["version"]?.jsonPrimitive?.int)
        assertEquals("project_list", envelope["op"]?.jsonObject?.get("op")?.jsonPrimitive?.content)
    }

    @Test
    fun createsProjectWithApiEnvelope() = runTest {
        var request: String? = null
        val bridge = JsonHikiBridge { payload ->
            request = payload
            """
            {"api":"hiki","version":1,"id":"r2","status":"ok","result":{"project":
              {"id":"my-app","name":"My App","kind":"application","root":"/work/my-app","workspaces":[]}
            }}
            """.trimIndent()
        }

        val project = bridge.createProject("  My App ")

        assertEquals("my-app", project.id)
        val operation = Json.parseToJsonElement(requireNotNull(request))
            .jsonObject["op"]?.jsonObject
        assertEquals("project_create", operation?.get("op")?.jsonPrimitive?.content)
        assertEquals("My App", operation?.get("name")?.jsonPrimitive?.content)
        assertEquals("application", operation?.get("kind")?.jsonPrimitive?.content)
        assertEquals("/work/my-app", operation?.get("root")?.jsonPrimitive?.content)
    }

    @Test
    fun mapsErrorEnvelopeToException() = runTest {
        val bridge = JsonHikiBridge {
            """{"api":"hiki","version":1,"id":"r3","status":"error","error":{"code":"project_exists","message":"exists"}}"""
        }

        val error = runCatching { bridge.listProjects() }.exceptionOrNull()

        assertTrue(error is HikiApiException)
        assertEquals("project_exists", (error as HikiApiException).code)
        assertEquals("exists", error.message)
    }
}
