package com.smartearedfox.data.local

import androidx.room.AutoMigration
import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/** A change of the tables needs a new version, a migration and a test for it. Never use destructive migrations. */
@Database(
    entities = [PageEntity::class, NoteEntity::class, VoiceDraftEntity::class],
    version = 2,
    // Version 2: what the user has written over the dictated text.
    autoMigrations = [AutoMigration(from = 1, to = 2)],
)
abstract class NotebookDatabase : RoomDatabase() {
    abstract fun pages(): PageDao
    abstract fun notes(): NoteDao
    abstract fun trash(): TrashDao
    abstract fun drafts(): VoiceDraftDao
    abstract fun imports(): ImportDao
    abstract fun backup(): BackupDao
}

@Entity(tableName = "pages")
data class PageEntity(
    @PrimaryKey val id: String,
    val title: String,
    val color: String,
    val position: Int,
    val isPinned: Boolean,
    val createdAtMs: Long,
    val updatedAtMs: Long,
    val deletedAtMs: Long?,
)

@Entity(
    tableName = "notes",
    foreignKeys = [
        ForeignKey(
            entity = PageEntity::class,
            parentColumns = ["id"],
            childColumns = ["pageId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("pageId")],
)
data class NoteEntity(
    @PrimaryKey val id: String,
    val pageId: String,
    val title: String,
    val body: String,
    val transcript: String?,
    val speechLang: String?,
    val createdAtMs: Long,
    val updatedAtMs: Long,
    val deletedAtMs: Long?,
)

/** Has no foreign key: the text must stay even if its page is erased. */
@Entity(tableName = "voice_drafts")
data class VoiceDraftEntity(
    @PrimaryKey val id: String,
    val pageId: String?,
    val text: String,
    val speechLang: String,
    val startedAtMs: Long,
    @ColumnInfo(defaultValue = "") val title: String,
    val body: String?,
)

@Dao
interface PageDao {
    @Query("SELECT * FROM pages WHERE deletedAtMs IS NULL ORDER BY isPinned DESC, position, createdAtMs")
    fun observe(): Flow<List<PageEntity>>

    @Query("SELECT id FROM pages ORDER BY position, createdAtMs")
    suspend fun orderedIds(): List<String>

    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM pages")
    suspend fun nextPosition(): Int

    @Insert
    suspend fun insert(page: PageEntity)

    @Query("SELECT COUNT(*) FROM pages")
    suspend fun count(): Int

    @Transaction
    suspend fun insertFirst(page: PageEntity) {
        if (count() == 0) insert(page)
    }

    @Transaction
    suspend fun insertLast(page: PageEntity) = insert(page.copy(position = nextPosition()))

    @Query("UPDATE pages SET title = :title, color = :color, updatedAtMs = :nowMs WHERE id = :id")
    suspend fun edit(id: String, title: String, color: String, nowMs: Long)

    @Query("UPDATE pages SET isPinned = :isPinned, updatedAtMs = :nowMs WHERE id = :id")
    suspend fun setPinned(id: String, isPinned: Boolean, nowMs: Long)

    @Query("UPDATE pages SET position = :position WHERE id = :id")
    suspend fun setPosition(id: String, position: Int)

    @Transaction
    suspend fun reorder(ids: List<String>) {
        (ids + orderedIds()).distinct().forEachIndexed { position, id -> setPosition(id, position) }
    }
}

@Dao
interface ImportDao {
    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM pages")
    suspend fun nextPosition(): Int

    @Insert
    suspend fun insertPage(page: PageEntity)

    @Insert
    suspend fun insertNotes(notes: List<NoteEntity>)

    @Transaction
    suspend fun insertWithPage(page: PageEntity, notes: List<NoteEntity>) {
        insertPage(page.copy(position = nextPosition()))
        insertNotes(notes)
    }
}

/** Pages and notes, also the deleted ones, in the order of the screen. */
class NotebookRows(val pages: List<PageEntity>, val notes: List<NoteEntity>)

@Dao
interface BackupDao {
    @Query(
        "SELECT MAX(notes.updatedAtMs) FROM notes JOIN pages ON pages.id = notes.pageId " +
            "WHERE notes.deletedAtMs IS NULL AND pages.deletedAtMs IS NULL",
    )
    fun observeLastChange(): Flow<Long?>

    @Query("SELECT * FROM pages ORDER BY isPinned DESC, position, createdAtMs")
    suspend fun pages(): List<PageEntity>

    @Query("SELECT * FROM notes ORDER BY createdAtMs DESC, rowid DESC")
    suspend fun notes(): List<NoteEntity>

    @Upsert
    suspend fun savePages(pages: List<PageEntity>)

    @Upsert
    suspend fun saveNotes(notes: List<NoteEntity>)

    @Query("DELETE FROM pages WHERE id = :id")
    suspend fun deletePage(id: String)

    /** One transaction, so the pages and the notes belong together. */
    @Transaction
    suspend fun read() = NotebookRows(pages(), notes())

    /** Everything or nothing. */
    @Transaction
    suspend fun change(toPlan: (NotebookRows) -> RestorePlan): RestorePlan {
        val plan = toPlan(read())
        plan.extraPageId?.let { deletePage(it) }
        savePages(plan.pages)
        saveNotes(plan.notes)
        return plan
    }
}

@Dao
interface NoteDao {
    @Query(
        "SELECT notes.* FROM notes JOIN pages ON pages.id = notes.pageId " +
            "WHERE notes.pageId = :pageId AND notes.deletedAtMs IS NULL AND pages.deletedAtMs IS NULL " +
            "ORDER BY notes.createdAtMs DESC, notes.rowid DESC",
    )
    fun observe(pageId: String): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE id = :id")
    suspend fun find(id: String): NoteEntity?

    @Insert
    suspend fun insert(note: NoteEntity)

    @Query("UPDATE notes SET title = :title, body = :body, updatedAtMs = :nowMs WHERE id = :id")
    suspend fun edit(id: String, title: String, body: String, nowMs: Long)

    /** Works with the saved text, so quick changes one after another do not undo each other. */
    @Transaction
    suspend fun changeBody(id: String, nowMs: Long, change: (String) -> String?) {
        val note = find(id) ?: return
        change(note.body)?.let { edit(id, note.title, it, nowMs) }
    }

    @Query("UPDATE notes SET pageId = :pageId, updatedAtMs = :nowMs WHERE id = :id")
    suspend fun move(id: String, pageId: String, nowMs: Long)
}

/** The date of the first deletion is kept: a repeated one does not prolong the term. */
@Dao
interface TrashDao {
    @Query("SELECT * FROM pages WHERE deletedAtMs IS NOT NULL ORDER BY deletedAtMs DESC")
    fun observePages(): Flow<List<PageEntity>>

    @Query("SELECT * FROM notes WHERE deletedAtMs IS NOT NULL ORDER BY deletedAtMs DESC")
    fun observeNotes(): Flow<List<NoteEntity>>

    @Query("UPDATE pages SET deletedAtMs = :nowMs WHERE id = :id AND deletedAtMs IS NULL")
    suspend fun deletePage(id: String, nowMs: Long)

    @Query("UPDATE pages SET deletedAtMs = NULL WHERE id = :id")
    suspend fun restorePage(id: String)

    @Query("UPDATE notes SET deletedAtMs = :nowMs WHERE id = :id AND deletedAtMs IS NULL")
    suspend fun deleteNote(id: String, nowMs: Long)

    @Query("UPDATE notes SET deletedAtMs = NULL, pageId = :pageId WHERE id = :id")
    suspend fun restoreNote(id: String, pageId: String)

    @Query("DELETE FROM notes WHERE deletedAtMs < :beforeMs")
    suspend fun eraseNotes(beforeMs: Long)

    /** Erases the notes of these pages as well. */
    @Query("DELETE FROM pages WHERE deletedAtMs < :beforeMs")
    suspend fun erasePages(beforeMs: Long)
}

@Dao
interface VoiceDraftDao {
    @Query("SELECT * FROM voice_drafts ORDER BY startedAtMs DESC")
    fun observe(): Flow<List<VoiceDraftEntity>>

    @Query("SELECT * FROM voice_drafts WHERE id = :id")
    suspend fun find(id: String): VoiceDraftEntity?

    @Upsert
    suspend fun save(draft: VoiceDraftEntity)

    @Query("DELETE FROM voice_drafts WHERE id = :id")
    suspend fun delete(id: String)

    @Insert
    suspend fun insert(note: NoteEntity)

    /** Builds a note from the draft, saves it and removes the draft: both or nothing. */
    @Transaction
    suspend fun confirm(id: String, toNote: (VoiceDraftEntity) -> NoteEntity): NoteEntity? {
        val note = toNote(find(id) ?: return null)
        insert(note)
        delete(id)
        return note
    }

    @Query(
        "UPDATE notes SET transcript = COALESCE(transcript || char(10), '') || :text, " +
            "speechLang = COALESCE(speechLang, :speechLang) WHERE id = :noteId",
    )
    suspend fun addTranscript(noteId: String, text: String, speechLang: String): Int

    @Transaction
    suspend fun addToNote(id: String, noteId: String) {
        val draft = find(id) ?: return
        if (addTranscript(noteId, draft.text, draft.speechLang) > 0) delete(id)
    }
}
