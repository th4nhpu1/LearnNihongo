package app.learnnihongo.data.backup

import android.content.ContentResolver
import android.net.Uri
import android.provider.DocumentsContract
import java.io.IOException

/** The files the learner picks in the system's picker. */
interface BackupFiles {
    /** Stops after [limit] bytes and one more, so that the caller can tell that there was more. */
    fun read(uri: Uri, limit: Int): ByteArray

    fun write(uri: Uri, bytes: ByteArray)

    fun delete(uri: Uri)
}

class AndroidBackupFiles(private val resolver: ContentResolver) : BackupFiles {
    override fun read(uri: Uri, limit: Int): ByteArray =
        (resolver.openInputStream(uri) ?: throw IOException("cannot open")).use { it.readNBytes(limit + 1) }

    override fun write(uri: Uri, bytes: ByteArray) {
        // "wt" cuts off what a chosen existing file held.
        (resolver.openOutputStream(uri, "wt") ?: throw IOException("cannot open")).use { it.write(bytes) }
    }

    override fun delete(uri: Uri) {
        DocumentsContract.deleteDocument(resolver, uri)
    }
}
