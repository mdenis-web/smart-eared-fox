package com.smartearedfox.domain.repository

import com.smartearedfox.domain.model.Backup
import com.smartearedfox.domain.model.RestoredCount
import java.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/** The notes on the phone. */
interface BackupRepository {
    /** Null if there are no notes. */
    val lastChangeAt: Flow<Instant?>

    suspend fun read(): Backup

    /** What [restore] would do. Changes nothing. */
    suspend fun count(backup: Backup): RestoredCount

    /**
     * Adds what is missing or deleted, and replaces a note only with a newer one: everything or nothing.
     * Nothing is ever deleted.
     */
    suspend fun restore(backup: Backup): RestoredCount
}

/** The file that the user has chosen in the system picker. */
interface BackupFileRepository {
    /** When the last copy was saved on this phone. */
    val lastSavedAt: StateFlow<Instant?>

    /** When the user put a copy off, or the first start of the app. */
    val lastRemindedAt: StateFlow<Instant>

    fun setReminded(at: Instant)

    /** Returns false if the file could not be written. */
    suspend fun write(address: String, backup: Backup): Boolean
    suspend fun read(address: String): BackupFile
}

sealed interface BackupFile {
    data class Ready(val backup: Backup) : BackupFile

    /** @property name the part of the copy that cannot be read. */
    data class Damaged(val name: String) : BackupFile

    data object NewerVersion : BackupFile

    /** Another file, or there is no access to it. */
    data object NotBackup : BackupFile
}
