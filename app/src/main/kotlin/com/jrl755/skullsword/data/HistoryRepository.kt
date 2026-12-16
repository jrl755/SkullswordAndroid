package com.jrl755.skullsword.data

import kotlinx.coroutines.flow.Flow

/**
 * Thin wrapper over [HistoryDao]. Exists as a seam for unit testing
 * the ViewModel with a fake DAO without bringing up Room runtime.
 */
class HistoryRepository(private val dao: HistoryDao) {

    fun observeAll(): Flow<List<HistoryEntity>> = dao.observeAll()

    suspend fun save(
        kind: String,
        text: String,
        generatedAt: Long = System.currentTimeMillis(),
        note: String = "",
    ): Long = dao.insert(
        HistoryEntity(kind = kind, text = text, generatedAt = generatedAt, note = note),
    )

    suspend fun updateNote(id: Long, note: String) = dao.updateNote(id, note)

    suspend fun delete(id: Long) = dao.delete(id)

    suspend fun clearAll() = dao.clearAll()
}
