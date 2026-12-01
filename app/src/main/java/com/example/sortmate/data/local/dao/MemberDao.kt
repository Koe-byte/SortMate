package com.example.sortmate.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.example.sortmate.data.local.entity.MemberEntity
import com.example.sortmate.domain.model.PresenceStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface MemberDao {

    @Query("SELECT * FROM members WHERE householdId = :householdId ORDER BY name COLLATE NOCASE")
    fun observeMembers(householdId: String): Flow<List<MemberEntity>>

    @Query("SELECT * FROM members WHERE id = :id LIMIT 1")
    fun observeMember(id: String): Flow<MemberEntity?>

    @Query("SELECT * FROM members WHERE id = :id LIMIT 1")
    suspend fun get(id: String): MemberEntity?

    @Query("SELECT * FROM members WHERE householdId = :householdId")
    suspend fun getMembers(householdId: String): List<MemberEntity>

    @Upsert
    suspend fun upsert(member: MemberEntity)

    @Transaction
    suspend fun mergeRemote(member: MemberEntity) {
        if (get(member.id)?.isSynced != false) upsert(member)
    }

    /**
     * Applies a full member snapshot. Members who left are removed from the
     * server, so drop their cached rows; an empty snapshot is treated as a
     * failed fetch rather than an empty household.
     */
    @Transaction
    suspend fun reconcileRemote(householdId: String, members: List<MemberEntity>) {
        if (members.isEmpty()) return
        deleteMissingSynced(householdId, members.map { it.id })
        members.forEach { mergeRemote(it) }
    }

    @Query(
        """
        DELETE FROM members
        WHERE householdId = :householdId
          AND isSynced = 1
          AND id NOT IN (:keepIds)
        """,
    )
    suspend fun deleteMissingSynced(householdId: String, keepIds: List<String>)

    @Upsert
    suspend fun upsertAll(members: List<MemberEntity>)

    @Query(
        """
        UPDATE members
        SET status = :status, updatedAt = :now, isSynced = 0
        WHERE id = :id
        """,
    )
    suspend fun updateStatus(id: String, status: PresenceStatus, now: Long)

    @Query(
        """
        UPDATE members
        SET fcmToken = :token, updatedAt = :now, isSynced = 0
        WHERE id = :id
        """,
    )
    suspend fun updateFcmToken(id: String, token: String, now: Long)

    @Query("UPDATE members SET isSynced = 1 WHERE id = :id AND updatedAt = :version")
    suspend fun markSynced(id: String, version: Long)

    @Query("SELECT * FROM members WHERE householdId = :householdId AND isSynced = 0")
    suspend fun getUnsynced(householdId: String): List<MemberEntity>

    @Query("DELETE FROM members")
    suspend fun clear()
}
