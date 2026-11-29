package dev.hiki.ide.data

import dev.hiki.ide.testing.FakeHikiBridge
import dev.hiki.ide.testing.FakeHikiLocalStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProjectRepositoryTest {

    private val cached = ProjectSummary("hiki-cached", "Cached", "application", "/work/cached")
    private val remote = ProjectSummary("hiki-remote", "Remote", "application", "/work/remote")

    @Test
    fun refreshReplacesCacheWithBridgeProjects() = runTest {
        val store = FakeHikiLocalStore(projects = listOf(cached))
        val repository = ProjectRepository(FakeHikiBridge(listOf(remote)), store)

        val result = repository.refresh()

        assertTrue(result.isSuccess)
        assertEquals(listOf(remote), store.projects.first())
    }

    @Test
    fun createProjectWritesThroughToCache() = runTest {
        val store = FakeHikiLocalStore()
        val repository = ProjectRepository(FakeHikiBridge(), store)

        val result = repository.createProject("My App")

        assertEquals("my-app", result.getOrNull()?.id)
        assertEquals(listOf("my-app"), store.projects.first().map { it.id })
    }

    @Test
    fun refreshFailureKeepsCachedProjects() = runTest {
        val store = FakeHikiLocalStore(projects = listOf(cached))
        val bridge = FakeHikiBridge().apply { failure = IllegalStateException("offline") }
        val repository = ProjectRepository(bridge, store)

        val result = repository.refresh()

        assertTrue(result.isFailure)
        assertEquals(listOf(cached), store.projects.first())
    }

    @Test
    fun createFailureDoesNotTouchCache() = runTest {
        val store = FakeHikiLocalStore(projects = listOf(cached))
        val bridge = FakeHikiBridge().apply { failure = IllegalStateException("offline") }
        val repository = ProjectRepository(bridge, store)

        val result = repository.createProject("My App")

        assertTrue(result.isFailure)
        assertEquals(listOf(cached), store.projects.first())
    }
}
