package kolt.crashlogs

import android.content.Context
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

/** Set by [CrashLogsInitializer]; null until the app has started. */
internal var appContext: Context? = null

internal actual fun createCrashStorage(): CrashStorage? =
    appContext?.let { FileCrashStorage(File(it.filesDir, "crashlogs")) }

internal actual fun formatTime(millis: Long): String =
    java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date(millis))

internal actual fun shareText(title: String, text: String) {
    val ctx = appContext ?: return
    val send = android.content.Intent(android.content.Intent.ACTION_SEND)
        .setType("text/plain")
        .putExtra(android.content.Intent.EXTRA_SUBJECT, title)
        .putExtra(android.content.Intent.EXTRA_TEXT, text)
    ctx.startActivity(android.content.Intent.createChooser(send, title).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
}

internal actual fun shareFile(fileName: String, text: String) {
    val ctx = appContext ?: return
    val dir = File(ctx.cacheDir, "crashlogs-share").apply { mkdirs() }
    val file = File(dir, fileName).apply { writeText(text) }
    val uri = androidx.core.content.FileProvider.getUriForFile(ctx, "${ctx.packageName}.crashlogs.fileprovider", file)
    val send = android.content.Intent(android.content.Intent.ACTION_SEND)
        .setType("text/plain")
        .putExtra(android.content.Intent.EXTRA_STREAM, uri)
        .addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
    ctx.startActivity(android.content.Intent.createChooser(send, fileName).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
}
