package com.smartearedfox.data.local

import com.smartearedfox.domain.model.Backup
import com.smartearedfox.domain.model.BackupPage
import com.smartearedfox.domain.model.RestoredCount
import com.smartearedfox.domain.repository.BackupRepository
import com.smartearedfox.domain.repository.NotebookTitleRepository
import java.time.Instant
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoomBackupRepository @Inject constructor(
    private val dao: BackupDao,
    private val titleRepository: NotebookTitleRepository,
) : BackupRepository {
    override val lastChangeAt: Flow<Instant?> = dao.observeLastChange().map { it?.let(Instant::ofEpochMilli) }

    override suspend fun read(): Backup {
        val all = dao.read()
        val notes = all.notes.filter { it.deletedAtMs == null }.groupBy(NoteEntity::pageId)
        val pages = all.pages.filter { it.deletedAtMs == null }
        return Backup(
            title = titleRepository.title.value,
            pages = pages.map { BackupPage(it.toPage(), notes[it.id].orEmpty().map(NoteEntity::toNote)) },
        )
    }

    override suspend fun count(backup: Backup): RestoredCount =
        dao.read().let { backup.toPlan(it.pages, it.notes) }.count

    override suspend fun restore(backup: Backup): RestoredCount {
        val plan = dao.change { backup.toPlan(it.pages, it.notes) }
        // A title chosen on this phone stays.
        if (titleRepository.title.value == null) backup.title?.let(titleRepository::setTitle)
        return plan.count
    }
}
