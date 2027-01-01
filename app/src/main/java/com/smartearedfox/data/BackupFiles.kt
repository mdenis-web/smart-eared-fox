package com.smartearedfox.data

import android.content.Context
import android.provider.DocumentsContract
import androidx.core.content.edit
import androidx.core.net.toUri
import com.smartearedfox.domain.model.Backup
import com.smartearedfox.domain.model.MarkdownFile
import com.smartearedfox.domain.repository.BackupFile
import com.smartearedfox.domain.repository.BackupFileRepository
import com.smartearedfox.domain.usecase.toBackup
import com.smartearedfox.domain.usecase.toFiles
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.io.IOException
import java.time.Clock
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

private const val KEY_SAVED_AT = "savedAt"
private const val KEY_REMINDED_AT = "remindedAt"

/** Errors are not logged: they may have the names of files, and these are the titles of notes. */
@Singleton
class BackupFiles @Inject constructor(@ApplicationContext private val context: Context, private val clock: Clock) :
    BackupFileRepository {
    private val preferences = context.getSharedPreferences("backup", Context.MODE_PRIVATE)
    private val mutableSavedAt = MutableStateFlow(date(KEY_SAVED_AT))
    private val mutableRemindedAt =
        MutableStateFlow(date(KEY_REMINDED_AT) ?: clock.instant().also { save(KEY_REMINDED_AT, it) })
    override val lastSavedAt: StateFlow<Instant?> = mutableSavedAt.asStateFlow()
    override val lastRemindedAt: StateFlow<Instant> = mutableRemindedAt.asStateFlow()

    override fun setReminded(at: Instant) {
        save(KEY_REMINDED_AT, at)
        mutableRemindedAt.value = at
    }

    private fun date(key: String) = preferences.getLong(key, 0).takeIf { it > 0 }?.let(Instant::ofEpochMilli)

    private fun save(key: String, date: Instant) = preferences.edit { putLong(key, date.toEpochMilli()) }

    override suspend fun write(address: String, backup: Backup): Boolean = withContext(Dispatchers.IO) {
        val now = clock.instant()
        val isWritten = writeZip(address, backup.toFiles(now))
        if (isWritten) {
            save(KEY_SAVED_AT, now)
            mutableSavedAt.value = now
        } else {
            delete(address)
        }
        isWritten
    }

    private fun writeZip(address: String, files: List<MarkdownFile>): Boolean = try {
        // Without "t" the end of a longer old file would stay.
        context.contentResolver.openOutputStream(address.toUri(), "wt")?.use { files.writeZip(it) } != null
    } catch (_: IOException) {
        false
    } catch (_: SecurityException) {
        false
    }

    /** Half of a copy looks like a copy, so it is better to have none. */
    private fun delete(address: String) {
        try {
            DocumentsContract.deleteDocument(context.contentResolver, address.toUri())
        } catch (_: IOException) {
            // The user is told anyway that the copy is not saved.
        } catch (_: SecurityException) {
            // The same.
        } catch (_: UnsupportedOperationException) {
            // The same.
        }
    }

    override suspend fun read(address: String): BackupFile = withContext(Dispatchers.IO) {
        try {
            when (val zip = context.contentResolver.openInputStream(address.toUri())?.use { it.readZip() }) {
                null, ZipContent.NotZip -> BackupFile.NotBackup
                is ZipContent.Damaged -> BackupFile.Damaged(zip.name)
                is ZipContent.Files -> zip.files.toBackup()
            }
        } catch (_: IOException) {
            BackupFile.NotBackup
        } catch (_: SecurityException) {
            BackupFile.NotBackup
        }
    }
}

@Module
@InstallIn(SingletonComponent::class)
interface BackupFilesModule {
    @Binds
    fun files(files: BackupFiles): BackupFileRepository
}
