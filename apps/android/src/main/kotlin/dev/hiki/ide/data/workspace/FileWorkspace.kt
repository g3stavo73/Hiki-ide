package dev.hiki.ide.data.workspace

import java.io.File
import java.io.IOException

/**
 * [Workspace] over a real directory.
 *
 * Reads are bounded and reject binary payloads so the editor never renders a file it cannot save
 * back safely.
 */
class FileWorkspace(override val root: File) : Workspace {

    init {
        if (!root.exists() && !root.mkdirs()) {
            throw IOException("Cannot create workspace at ${root.absolutePath}")
        }
    }

    override fun entries(directory: String): List<WorkspaceEntry> {
        val dir = resolve(directory)
        if (!dir.isDirectory) {
            return emptyList()
        }
        return dir.listFiles().orEmpty()
            .filterNot { it.name in IGNORED_NAMES }
            .sortedWith(compareByDescending<File> { it.isDirectory }.thenBy { it.name.lowercase() })
            .map { file ->
                WorkspaceEntry(
                    path = relative(file),
                    name = file.name,
                    isDirectory = file.isDirectory,
                    size = if (file.isFile) file.length() else 0L,
                )
            }
    }

    override fun read(path: String): String {
        val file = resolve(path)
        if (!file.isFile) {
            throw IOException("${file.name} is not a file")
        }
        if (file.length() > MAX_FILE_BYTES) {
            throw IOException("${file.name} is too large to open (${file.length()} bytes)")
        }
        val bytes = file.readBytes()
        if (bytes.take(BINARY_PROBE_BYTES).any { it == 0.toByte() }) {
            throw IOException("${file.name} is not a text file")
        }
        return bytes.toString(Charsets.UTF_8)
    }

    override fun write(path: String, text: String) {
        val file = resolve(path)
        file.parentFile?.mkdirs()
        file.writeText(text, Charsets.UTF_8)
    }

    override fun createFile(path: String, initialContent: String) {
        val file = resolve(path)
        if (file.exists()) {
            throw IOException("${file.name} already exists")
        }
        file.parentFile?.mkdirs()
        if (!file.createNewFile()) {
            throw IOException("Cannot create ${file.name}")
        }
        if (initialContent.isNotEmpty()) {
            file.writeText(initialContent, Charsets.UTF_8)
        }
    }

    override fun createDirectory(path: String) {
        val dir = resolve(path)
        if (dir.exists()) {
            throw IOException("${dir.name} already exists")
        }
        if (!dir.mkdirs()) {
            throw IOException("Cannot create ${dir.name}")
        }
    }

    override fun rename(path: String, newName: String): String {
        val source = resolve(path)
        if (!source.exists()) {
            throw IOException("${source.name} does not exist")
        }
        val target = resolve(join(parentOf(path), newName))
        if (target.exists()) {
            throw IOException("$newName already exists")
        }
        if (!source.renameTo(target)) {
            throw IOException("Cannot rename ${source.name}")
        }
        return relative(target)
    }

    override fun delete(path: String) {
        val file = resolve(path)
        if (!file.exists()) {
            return
        }
        if (!file.deleteRecursively()) {
            throw IOException("Cannot delete ${file.name}")
        }
    }

    override fun exists(path: String): Boolean = resolve(path).exists()

    override fun isDirectory(path: String): Boolean = resolve(path).isDirectory

    override fun listFiles(): List<String> {
        val rootPath = root.canonicalPath
        return root.walkTopDown()
            .onEnter { it.canonicalPath == rootPath || it.name !in IGNORED_NAMES }
            .filter { it.isFile }
            .map { file ->
                file.canonicalPath
                    .removePrefix(rootPath)
                    .trimStart(File.separatorChar)
                    .replace(File.separatorChar, '/')
            }
            .sorted()
            .toList()
    }

    override fun search(query: String, limit: Int): List<SearchMatch> {
        if (query.isBlank()) {
            return emptyList()
        }
        val matches = mutableListOf<SearchMatch>()
        for (path in listFiles()) {
            if (matches.size >= limit) {
                break
            }
            val text = runCatching { read(path) }.getOrNull() ?: continue
            text.lineSequence().forEachIndexed { index, line ->
                if (matches.size < limit && line.contains(query, ignoreCase = true)) {
                    matches += SearchMatch(path, index + 1, line.trim())
                }
            }
        }
        return matches
    }

    private fun resolve(path: String): File {
        val base = root.canonicalFile
        val candidate = File(base, path).canonicalFile
        if (candidate != base && !candidate.path.startsWith(base.path + File.separator)) {
            throw IOException("Path escapes the workspace: $path")
        }
        return candidate
    }

    private fun relative(file: File): String =
        file.canonicalPath
            .removePrefix(root.canonicalPath)
            .trimStart(File.separatorChar)
            .replace(File.separatorChar, '/')

    private fun parentOf(path: String): String = path.substringBeforeLast('/', "")

    private fun join(parent: String, name: String): String =
        if (parent.isEmpty()) name else "$parent/$name"

    private companion object {
        const val MAX_FILE_BYTES = 2L * 1024 * 1024
        const val BINARY_PROBE_BYTES = 8 * 1024

        val IGNORED_NAMES = setOf(".git", ".gradle", "build", "node_modules", "__pycache__", ".idea")
    }
}
