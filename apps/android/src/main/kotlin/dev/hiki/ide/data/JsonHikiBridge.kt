package dev.hiki.ide.data

import java.util.concurrent.atomic.AtomicLong
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.put

/** Carries a JSON request to the Hiki API and returns its JSON response. */
fun interface HikiTransport {
    suspend fun dispatch(request: String): String
}

/** Raised when the Hiki API answers with an error envelope. */
class HikiApiException(
    val code: String,
    override val message: String,
) : Exception(message)

@Serializable
private data class ResponseEnvelope(
    val status: String,
    val result: JsonObject? = null,
    val error: ApiError? = null,
) {
    @Serializable
    data class ApiError(val code: String, val message: String)
}

@Serializable
private data class ProjectsResult(val projects: List<ProjectSummary>)

@Serializable
private data class ProjectResult(val project: ProjectSummary)

/**
 * [HikiBridge] over the language-independent Hiki API JSON envelope.
 *
 * `crates/hiki-ffi` exposes `hiki_dispatch`; the JNI shim wraps it in a [HikiTransport] without the
 * UI or the view models noticing.
 */
class JsonHikiBridge(
    private val transport: HikiTransport,
) : HikiBridge {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }
    private val sequence = AtomicLong()

    override suspend fun listProjects(): List<ProjectSummary> {
        val operation = buildJsonObject { put("op", "project_list") }
        return json.decodeFromJsonElement<ProjectsResult>(call(operation)).projects
    }

    override suspend fun createProject(name: String): ProjectSummary {
        val trimmed = name.trim()
        require(trimmed.isNotEmpty()) { "Project name must not be blank" }
        val slug = slug(trimmed)
        val operation = buildJsonObject {
            put("op", "project_create")
            put("name", trimmed)
            put("kind", "application")
            put("root", "/work/$slug")
        }
        return json.decodeFromJsonElement<ProjectResult>(call(operation)).project
    }

    private suspend fun call(operation: JsonObject): JsonObject {
        val request = buildJsonObject {
            put("api", API_NAME)
            put("version", API_VERSION)
            put("id", "android-${sequence.incrementAndGet()}")
            put("op", operation)
        }
        val response = json.decodeFromString<ResponseEnvelope>(transport.dispatch(request.toString()))
        if (response.status != STATUS_OK) {
            val error = response.error
            throw HikiApiException(
                code = error?.code ?: "unknown",
                message = error?.message ?: "Hiki API call failed",
            )
        }
        return response.result ?: JsonObject(emptyMap())
    }

    private fun slug(name: String): String =
        name.lowercase()
            .replace(Regex("[^a-z0-9]+"), "-")
            .trim('-')
            .ifEmpty { "project" }

    private companion object {
        const val API_NAME = "hiki"
        const val API_VERSION = 1
        const val STATUS_OK = "ok"
    }
}
