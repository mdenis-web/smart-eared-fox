package com.smartearedfox.data

import android.content.Context
import android.provider.OpenableColumns
import androidx.core.net.toUri
import com.smartearedfox.domain.model.MarkdownFile
import com.smartearedfox.domain.repository.PickedFile
import com.smartearedfox.domain.repository.PickedFileRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Android cannot read a row of the database that is larger than 2 MB. */
private const val MAX_BYTES = 1_000_000

/** Errors are not logged: they may have the name of the file. */
class PickedFiles @Inject constructor(@ApplicationContext private val context: Context) : PickedFileRepository {
    override suspend fun read(address: String): PickedFile = withContext(Dispatchers.IO) {
        try {
            val bytes = context.contentResolver.openInputStream(address.toUri())?.use { it.readAtMost(MAX_BYTES + 1) }
            when {
                bytes == null -> PickedFile.Unreadable
                bytes.size > MAX_BYTES -> PickedFile.TooLarge
                else -> bytes.toText()?.let { PickedFile.Text(MarkdownFile(name(address), it)) } ?: PickedFile.NotText
            }
        } catch (_: IOException) {
            PickedFile.Unreadable
        } catch (_: SecurityException) {
            PickedFile.Unreadable
        }
    }

    private fun name(address: String): String {
        val columns = arrayOf(OpenableColumns.DISPLAY_NAME)
        val name = context.contentResolver.query(address.toUri(), columns, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
        return name ?: address.toUri().lastPathSegment.orEmpty().substringAfterLast('/')
    }
}

internal fun InputStream.readAtMost(max: Int): ByteArray {
    val bytes = ByteArrayOutputStream()
    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
    while (bytes.size() < max) {
        val read = read(buffer, 0, minOf(buffer.size, max - bytes.size()))
        if (read < 0) break
        bytes.write(buffer, 0, read)
    }
    return bytes.toByteArray()
}

/** Null for a picture or a text in another encoding: it is better to refuse than to save nonsense. */
internal fun ByteArray.toText(): String? = try {
    Charsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(this)).toString().takeIf { '\u0000' !in it }
} catch (_: CharacterCodingException) {
    null
}

@Module
@InstallIn(SingletonComponent::class)
interface PickedFilesModule {
    @Binds
    fun files(files: PickedFiles): PickedFileRepository
}
