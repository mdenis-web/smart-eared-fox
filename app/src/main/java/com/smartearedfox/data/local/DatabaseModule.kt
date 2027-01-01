package com.smartearedfox.data.local

import android.content.Context
import androidx.room.Room
import com.smartearedfox.domain.repository.BackupRepository
import com.smartearedfox.domain.repository.ImportRepository
import com.smartearedfox.domain.repository.NoteRepository
import com.smartearedfox.domain.repository.PageRepository
import com.smartearedfox.domain.repository.TrashRepository
import com.smartearedfox.domain.repository.VoiceDraftRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.time.Clock
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun database(@ApplicationContext context: Context): NotebookDatabase =
        Room.databaseBuilder(context, NotebookDatabase::class.java, "notebook.db").build()

    @Provides
    fun pages(database: NotebookDatabase): PageDao = database.pages()

    @Provides
    fun notes(database: NotebookDatabase): NoteDao = database.notes()

    @Provides
    fun trash(database: NotebookDatabase): TrashDao = database.trash()

    @Provides
    fun drafts(database: NotebookDatabase): VoiceDraftDao = database.drafts()

    @Provides
    fun imports(database: NotebookDatabase): ImportDao = database.imports()

    @Provides
    fun backup(database: NotebookDatabase): BackupDao = database.backup()

    @Provides
    fun clock(): Clock = Clock.systemUTC()
}

@Module
@InstallIn(SingletonComponent::class)
interface RepositoryModule {
    @Binds
    @Singleton
    fun pages(repository: RoomPageRepository): PageRepository

    @Binds
    @Singleton
    fun notes(repository: RoomNoteRepository): NoteRepository

    @Binds
    @Singleton
    fun trash(repository: RoomTrashRepository): TrashRepository

    @Binds
    @Singleton
    fun drafts(repository: RoomVoiceDraftRepository): VoiceDraftRepository

    @Binds
    @Singleton
    fun imports(repository: RoomImportRepository): ImportRepository

    @Binds
    @Singleton
    fun backup(repository: RoomBackupRepository): BackupRepository
}
