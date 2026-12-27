package com.safarigroup.mtwara.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface PlaceDao {
    @Query("SELECT * FROM places ORDER BY name")
    fun observeAll(): Flow<List<PlaceEntity>>

    @Query("SELECT * FROM places WHERE id = :id")
    suspend fun get(id: String): PlaceEntity?

    @Upsert
    suspend fun upsertAll(places: List<PlaceEntity>)

    @Query("DELETE FROM places WHERE id NOT IN (:keepIds)")
    suspend fun deleteOthers(keepIds: List<String>)

    @Transaction
    suspend fun replaceAll(places: List<PlaceEntity>) {
        upsertAll(places)
        deleteOthers(places.map { it.id })
    }
}

@Dao
interface MessageDao {
    @Query("SELECT * FROM messages WHERE groupId = :groupId ORDER BY createdAt ASC")
    fun observeGroup(groupId: String): Flow<List<MessageEntity>>

    @Query(
        """SELECT * FROM messages
           WHERE groupId = :groupId AND deleted = 0
             AND (text LIKE '%' || :query || '%' OR placeName LIKE '%' || :query || '%' OR senderName LIKE '%' || :query || '%')
           ORDER BY createdAt DESC"""
    )
    fun search(groupId: String, query: String): Flow<List<MessageEntity>>

    @Upsert
    suspend fun upsertAll(messages: List<MessageEntity>)

    @Query("DELETE FROM messages WHERE groupId = :groupId AND id NOT IN (:keepIds)")
    suspend fun deleteMissing(groupId: String, keepIds: List<String>)

    @Transaction
    suspend fun sync(groupId: String, messages: List<MessageEntity>) {
        upsertAll(messages)
        deleteMissing(groupId, messages.map { it.id })
    }
}
