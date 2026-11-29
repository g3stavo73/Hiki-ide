package dev.hiki.ide.editor

private val KOTLIN_KEYWORDS = setOf(
    "as", "break", "class", "companion", "const", "constructor", "continue", "crossinline",
    "data", "delegate", "do", "dynamic", "else", "enum", "expect", "external", "false", "field",
    "finally", "for", "fun", "if", "import", "in", "infix", "init", "inline", "inner", "interface",
    "internal", "is", "lateinit", "noinline", "null", "object", "open", "operator", "out", "override",
    "package", "param", "private", "property", "protected", "public", "receiver", "reified", "return",
    "sealed", "setparam", "super", "suspend", "tailrec", "this", "throw", "true", "try", "typealias",
    "val", "var", "vararg", "when", "where", "while",
)

private val JAVA_KEYWORDS = setOf(
    "abstract", "assert", "boolean", "break", "byte", "case", "catch", "char", "class", "const",
    "continue", "default", "do", "double", "else", "enum", "extends", "false", "final", "finally",
    "float", "for", "if", "implements", "import", "instanceof", "int", "interface", "long", "native",
    "new", "null", "package", "permits", "private", "protected", "public", "record", "return", "sealed",
    "short", "static", "strictfp", "super", "switch", "synchronized", "this", "throw", "throws",
    "transient", "true", "try", "var", "void", "volatile", "while", "yield",
)

private val SCRIPT_KEYWORDS = setOf(
    "as", "async", "await", "break", "case", "catch", "class", "const", "continue", "debugger",
    "default", "delete", "do", "else", "enum", "export", "extends", "false", "finally", "for",
    "from", "function", "if", "implements", "import", "in", "instanceof", "interface", "let", "new",
    "null", "of", "private", "protected", "public", "readonly", "return", "satisfies", "static",
    "super", "switch", "this", "throw", "true", "try", "type", "typeof", "undefined", "var", "void",
    "while", "with", "yield",
)

private val PYTHON_KEYWORDS = setOf(
    "False", "None", "True", "and", "as", "assert", "async", "await", "break", "class", "continue",
    "def", "del", "elif", "else", "except", "finally", "for", "from", "global", "if", "import", "in",
    "is", "lambda", "nonlocal", "not", "or", "pass", "raise", "return", "try", "while", "with", "yield",
)

private val RUST_KEYWORDS = setOf(
    "Self", "as", "async", "await", "break", "const", "continue", "crate", "dyn", "else", "enum",
    "extern", "false", "fn", "for", "if", "impl", "in", "let", "loop", "match", "mod", "move", "mut",
    "pub", "ref", "return", "self", "static", "struct", "super", "trait", "true", "type", "unsafe",
    "use", "where", "while",
)

private val SHELL_KEYWORDS = setOf(
    "case", "cd", "do", "done", "echo", "elif", "else", "esac", "exit", "export", "fi", "for",
    "function", "if", "in", "local", "read", "return", "set", "then", "while",
)

/** Source language of an open file, used for syntax highlighting. */
enum class Language(
    val label: String,
    val lineComment: String? = null,
    val blockComment: Pair<String, String>? = null,
    val keywords: Set<String> = emptySet(),
    val singleQuotedStrings: Boolean = false,
    val backtickStrings: Boolean = false,
) {
    Kotlin("Kotlin", "//", "/*" to "*/", KOTLIN_KEYWORDS),
    Java("Java", "//", "/*" to "*/", JAVA_KEYWORDS),
    TypeScript("TypeScript", "//", "/*" to "*/", SCRIPT_KEYWORDS, backtickStrings = true),
    JavaScript("JavaScript", "//", "/*" to "*/", SCRIPT_KEYWORDS, backtickStrings = true),
    Python("Python", "#", keywords = PYTHON_KEYWORDS, singleQuotedStrings = true),
    Rust("Rust", "//", "/*" to "*/", RUST_KEYWORDS),
    Shell("Shell", "#", keywords = SHELL_KEYWORDS, singleQuotedStrings = true, backtickStrings = true),
    Json("JSON", keywords = setOf("true", "false", "null")),
    Toml("TOML", "#", keywords = setOf("true", "false")),
    Yaml("YAML", "#", keywords = setOf("true", "false", "null", "yes", "no")),
    Xml("XML"),
    Markdown("Markdown"),
    Plain("Plain text"),
}

/** Detects the language from a file path, falling back to [Language.Plain]. */
fun languageForPath(path: String): Language =
    when (path.substringAfterLast('.', "").lowercase()) {
        "kt", "kts" -> Language.Kotlin
        "java" -> Language.Java
        "ts", "tsx", "mts", "cts" -> Language.TypeScript
        "js", "jsx", "mjs", "cjs" -> Language.JavaScript
        "py", "pyi" -> Language.Python
        "rs" -> Language.Rust
        "sh", "bash", "zsh", "fish" -> Language.Shell
        "json", "jsonc" -> Language.Json
        "toml" -> Language.Toml
        "yaml", "yml" -> Language.Yaml
        "xml", "html", "htm", "svg" -> Language.Xml
        "md", "markdown" -> Language.Markdown
        else -> Language.Plain
    }
