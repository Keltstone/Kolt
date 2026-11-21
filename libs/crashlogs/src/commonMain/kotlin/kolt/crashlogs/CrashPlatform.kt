package kolt.crashlogs

/** Local date-time, e.g. `2026-11-19 14:03:22`. */
internal expect fun formatTime(millis: Long): String

/** Opens the platform share UI with plain text (desktop: copies to the clipboard). */
internal expect fun shareText(title: String, text: String)

/** Shares [text] as a `.txt` file named [fileName] (desktop: saves it under `~/.kolt/crashlogs/export`). */
internal expect fun shareFile(fileName: String, text: String)

internal fun CrashEntry.toText(): String = buildString {
    appendLine("Time: ${formatTime(summary.timeMillis)}")
    appendLine("Tag: ${summary.tag}")
    appendLine("Class: ${summary.className}")
    summary.message?.let { appendLine("Message: $it") }
    appendLine()
    append(stackTrace)
}

internal fun allAsText(): String =
    CrashLogs.all().mapNotNull { CrashLogs.get(it.id) }.joinToString("\n\n${"=".repeat(40)}\n\n") { it.toText() }
