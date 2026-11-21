package kolt.crashlogs

import java.io.File

internal class FileCrashStorage(private val dir: File) : CrashStorage {
    init {
        dir.mkdirs()
    }

    override fun read(name: String): String? =
        File(dir, name).takeIf { it.isFile }?.readText()

    override fun write(name: String, text: String) {
        val tmp = File(dir, "$name.tmp")
        tmp.writeText(text)
        if (!tmp.renameTo(File(dir, name))) {
            // renameTo fails over an existing file on some platforms.
            File(dir, name).delete()
            tmp.renameTo(File(dir, name))
        }
    }

    override fun delete(name: String) {
        File(dir, name).delete()
    }
}

private val lock = Any()

internal actual fun <T> locked(block: () -> T): T = synchronized(lock, block)

internal actual fun nowMillis(): Long = System.currentTimeMillis()

internal actual fun installUncaughtHook(onCrash: (Throwable) -> Unit) {
    val previous = Thread.getDefaultUncaughtExceptionHandler()
    Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
        onCrash(throwable)
        previous?.uncaughtException(thread, throwable)
    }
}

internal actual fun createCrashStorage(): CrashStorage? =
    FileCrashStorage(File(System.getProperty("user.home"), ".kolt/crashlogs"))

internal actual fun formatTime(millis: Long): String =
    java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(java.util.Date(millis))

internal actual fun shareText(title: String, text: String) {
    runCatching {
        java.awt.Toolkit.getDefaultToolkit().systemClipboard
            .setContents(java.awt.datatransfer.StringSelection(text), null)
    }
}

internal actual fun shareFile(fileName: String, text: String) {
    runCatching {
        File(System.getProperty("user.home"), ".kolt/crashlogs/export").apply { mkdirs() }
            .resolve(fileName).writeText(text)
    }
}
