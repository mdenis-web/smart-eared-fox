package com.smartearedfox.data

import android.content.Context
import androidx.core.content.FileProvider
import com.smartearedfox.domain.model.MarkdownFile
import com.smartearedfox.domain.repository.SharedFileRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.io.File
import java.io.IOException
import java.time.Clock
import java.time.Duration
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Must be the same as in shared_files.xml. */
private const val FOLDER = "shared"

/** The other app may read the file a little later, but copies of notes must not pile up. */
private val KEEP = Duration.ofHours(1)

class SharedFiles @Inject constructor(@ApplicationContext private val context: Context, private val clock: Clock) :
    SharedFileRepository {
    override suspend fun write(file: MarkdownFile): String? = withContext(Dispatchers.IO) {
        val root = File(context.cacheDir, FOLDER)
        val now = clock.millis()
        root.listFiles().orEmpty()
            .filter { folder -> (folder.name.toLongOrNull() ?: 0) !in now - KEEP.toMillis()..now }
            .forEach(File::deleteRecursively)
        // Every file has a folder of its own, so the names stay clean.
        val target = File(File(root, "$now"), file.name)
        try {
            target.parentFile?.mkdirs()
            target.writeText(file.content)
            FileProvider.getUriForFile(context, "${context.packageName}.files", target).toString()
        } catch (_: IOException) {
            // The error is not logged: it has the title of the note.
            null
        }
    }
}

@Module
@InstallIn(SingletonComponent::class)
interface SharedFilesModule {
    @Binds
    fun files(files: SharedFiles): SharedFileRepository
}
