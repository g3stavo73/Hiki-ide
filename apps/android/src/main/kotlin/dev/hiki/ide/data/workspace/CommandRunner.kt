package dev.hiki.ide.data.workspace

import java.io.File
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

/** Result of one shell command. */
data class CommandResult(
    val exitCode: Int,
    val output: String,
) {
    val isSuccess: Boolean get() = exitCode == 0
}

/** Runs commands inside a workspace directory. */
fun interface CommandRunner {
    suspend fun run(command: String, workingDirectory: File): CommandResult
}

/**
 * [CommandRunner] backed by the platform shell.
 *
 * Commands run as the app user inside the workspace directory, so they see exactly the files the
 * editor writes, with the app sandbox as the only privilege boundary. Long commands are killed
 * when they exceed [timeoutMs].
 */
class ShellCommandRunner(
    private val shell: String = "/system/bin/sh",
    private val timeoutMs: Long = 30_000L,
) : CommandRunner {

    override suspend fun run(command: String, workingDirectory: File): CommandResult =
        withContext(Dispatchers.IO) {
            val process = ProcessBuilder(shell, "-c", command)
                .directory(workingDirectory)
                .redirectErrorStream(true)
                .start()
            try {
                val output = withTimeout(timeoutMs) {
                    process.inputStream.bufferedReader().use { it.readText() }
                }
                val finished = process.waitFor(5, TimeUnit.SECONDS)
                if (!finished) {
                    process.destroyForcibly()
                }
                CommandResult(if (finished) process.exitValue() else -1, output)
            } catch (timeout: TimeoutCancellationException) {
                process.destroyForcibly()
                CommandResult(
                    exitCode = TIMEOUT_EXIT_CODE,
                    output = "Command timed out after ${timeoutMs / 1000}s",
                )
            } finally {
                process.destroy()
            }
        }

    private companion object {
        const val TIMEOUT_EXIT_CODE = 124
    }
}
