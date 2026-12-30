package app.learnnihongo.data.backup

import android.content.ContentResolver
import android.net.Uri
import android.provider.DocumentsContract
import java.io.IOException

/** The file could not be opened for writing, so whatever it held is untouched. */
class CannotOpen(cause: Throwable? = null) : IOException("cannot open", cause)

/** The files the learner picks in the system's picker. */
interface BackupFiles {
    /** Stops after [limit] bytes and one more, so that the caller can tell that there was more. */
    fun read(uri: Uri, limit: Int): ByteArray

    /** Throws [CannotOpen] if nothing was written, any other exception if the file may be half written. */
    fun write(uri: Uri, bytes: ByteArray)

    fun delete(uri: Uri)
}

class AndroidBackupFiles(private val resolver: ContentResolver) : BackupFiles {
    override fun read(uri: Uri, limit: Int): ByteArray =
        (resolver.openInputStream(uri) ?: throw IOException("cannot open")).use { it.readNBytes(limit + 1) }

    override fun write(uri: Uri, bytes: ByteArray) {
        // "wt" cuts off what a chosen existing file held.
        val stream = try {
            resolver.openOutputStream(uri, "wt")
        } catch (e: Exception) {
            throw CannotOpen(e)
        }
        (stream ?: throw CannotOpen()).use { it.write(bytes) }
    }

    override fun delete(uri: Uri) {
        DocumentsContract.deleteDocument(resolver, uri)
    }
}
