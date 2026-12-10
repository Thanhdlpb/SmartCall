package com.example.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.core.database.entity.AppSettingsEntity
import com.example.core.database.entity.BlocklistEntity
import com.example.core.database.entity.CallScreeningEventEntity
import com.example.core.database.entity.CategoryEntity
import com.example.core.database.entity.CommunityReportEntity
import com.example.core.database.entity.DatabaseSyncEntity
import com.example.core.database.entity.NumberReputationEntity
import com.example.core.database.entity.PhoneNumberEntity
import com.example.core.database.entity.SpamReportEntity
import com.example.core.database.entity.UserRuleEntity
import com.example.core.database.entity.WhitelistEntity
import com.example.core.domain.model.CallerCategory
import com.example.core.domain.model.ScreeningAction
import kotlinx.coroutines.flow.Flow

@Dao
interface PhoneNumberDao {
    @Query("SELECT * FROM phone_numbers WHERE normalizedNumber = :number LIMIT 1")
    suspend fun getByNumber(number: String): PhoneNumberEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: PhoneNumberEntity)

    @Query("SELECT COUNT(*) FROM phone_numbers")
    fun observeCount(): Flow<Int>

    @Query("DELETE FROM phone_numbers")
    suspend fun deleteAll()
}

@Dao
interface SpamReportDao {
    @Query("SELECT * FROM spam_reports WHERE normalizedNumber = :number ORDER BY createdAt DESC")
    fun observeReportsForNumber(number: String): Flow<List<SpamReportEntity>>

    @Query("SELECT * FROM spam_reports WHERE normalizedNumber = :number ORDER BY createdAt DESC LIMIT 1")
    suspend fun getLatestReportForNumber(number: String): SpamReportEntity?

    @Query("SELECT COUNT(*) FROM spam_reports WHERE normalizedNumber = :number AND createdAt >= :sinceEpochMs")
    suspend fun countRecentReports(number: String, sinceEpochMs: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(report: SpamReportEntity): Long

    @Query("DELETE FROM spam_reports")
    suspend fun deleteAll()
}

@Dao
interface NumberReputationDao {
    @Query("SELECT * FROM number_reputations WHERE normalizedNumber = :number LIMIT 1")
    suspend fun getByNumber(number: String): NumberReputationEntity?

    @Query("SELECT * FROM number_reputations ORDER BY lastVerifiedAt DESC")
    fun observeAll(): Flow<List<NumberReputationEntity>>

    @Query("SELECT COUNT(*) FROM number_reputations")
    fun observeCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(reputation: NumberReputationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(reputations: List<NumberReputationEntity>)

    @Query("DELETE FROM number_reputations")
    suspend fun deleteAll()
}

@Dao
interface BlocklistDao {
    @Query("SELECT * FROM blocklist ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<BlocklistEntity>>

    @Query("SELECT * FROM blocklist WHERE isActive = 1")
    suspend fun getActiveEntries(): List<BlocklistEntity>

    @Query("SELECT * FROM blocklist WHERE normalizedNumberOrPrefix = :number AND isActive = 1 LIMIT 1")
    suspend fun findExactActive(number: String): BlocklistEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: BlocklistEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entries: List<BlocklistEntity>)

    @Query("DELETE FROM blocklist WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM blocklist WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>)

    @Query("DELETE FROM blocklist WHERE normalizedNumberOrPrefix = :number")
    suspend fun deleteByNumber(number: String)

    @Query("DELETE FROM blocklist WHERE expiresAt IS NOT NULL AND expiresAt < :nowMs")
    suspend fun purgeExpired(nowMs: Long)

    @Query("DELETE FROM blocklist")
    suspend fun deleteAll()
}

@Dao
interface WhitelistDao {
    @Query("SELECT * FROM whitelist ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<WhitelistEntity>>

    @Query("SELECT COUNT(*) FROM whitelist")
    fun observeCount(): Flow<Int>

    @Query("SELECT * FROM whitelist WHERE normalizedNumber = :number LIMIT 1")
    suspend fun findByNumber(number: String): WhitelistEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: WhitelistEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entries: List<WhitelistEntity>)

    @Query("DELETE FROM whitelist WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM whitelist WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>)

    @Query("DELETE FROM whitelist WHERE normalizedNumber = :number")
    suspend fun deleteByNumber(number: String)

    @Query("DELETE FROM whitelist")
    suspend fun deleteAll()
}

@Dao
interface CallScreeningEventDao {
    @Query("SELECT * FROM call_screening_events ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<CallScreeningEventEntity>>

    @Query("SELECT * FROM call_screening_events ORDER BY timestamp DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<CallScreeningEventEntity>>

    @Query("SELECT COUNT(*) FROM call_screening_events")
    fun observeTotalCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM call_screening_events WHERE screeningAction IN (:actions)")
    fun observeCountByActions(actions: List<ScreeningAction>): Flow<Int>

    @Query("SELECT COUNT(*) FROM call_screening_events WHERE classificationCategory IN (:categories)")
    fun observeCountByCategories(categories: List<CallerCategory>): Flow<Int>

    @Query("SELECT COUNT(*) FROM call_screening_events WHERE normalizedNumber = :number AND timestamp >= :sinceMs")
    suspend fun countRecentCallsFromNumber(number: String, sinceMs: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(event: CallScreeningEventEntity): Long

    @Query("UPDATE call_screening_events SET isFalsePositiveReported = 1 WHERE id = :eventId")
    suspend fun markFalsePositive(eventId: Long)

    @Query("DELETE FROM call_screening_events WHERE id = :eventId")
    suspend fun deleteById(eventId: Long)

    @Query("DELETE FROM call_screening_events")
    suspend fun deleteAll()
}

@Dao
interface UserRuleDao {
    @Query("SELECT * FROM user_rules ORDER BY priority ASC, createdAt DESC")
    fun observeAll(): Flow<List<UserRuleEntity>>

    @Query("SELECT * FROM user_rules WHERE isEnabled = 1 ORDER BY priority ASC")
    suspend fun getEnabledRules(): List<UserRuleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(rule: UserRuleEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(rules: List<UserRuleEntity>)

    @Query("UPDATE user_rules SET isEnabled = :enabled WHERE id = :id")
    suspend fun setEnabled(id: Long, enabled: Boolean)

    @Query("DELETE FROM user_rules WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM user_rules")
    suspend fun deleteAll()
}

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY riskWeight DESC")
    fun observeAll(): Flow<List<CategoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(categories: List<CategoryEntity>)
}

@Dao
interface CommunityReportDao {
    @Query("SELECT * FROM community_reports ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<CommunityReportEntity>>

    @Query("SELECT COUNT(*) FROM community_reports WHERE normalizedNumber = :number AND createdAt >= :sinceMs")
    suspend fun countRecentDuplicate(number: String, sinceMs: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(report: CommunityReportEntity): Long

    @Query("DELETE FROM community_reports")
    suspend fun deleteAll()
}

@Dao
interface DatabaseSyncDao {
    @Query("SELECT * FROM database_sync ORDER BY lastSyncAt DESC")
    fun observeAll(): Flow<List<DatabaseSyncEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(sync: DatabaseSyncEntity)

    @Query("DELETE FROM database_sync")
    suspend fun deleteAll()
}

@Dao
interface AppSettingsDao {
    @Query("SELECT * FROM app_settings WHERE id = 1")
    fun observeSettings(): Flow<AppSettingsEntity?>

    @Query("SELECT * FROM app_settings WHERE id = 1")
    suspend fun getSettings(): AppSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(settings: AppSettingsEntity)

    @Update
    suspend fun update(settings: AppSettingsEntity)
}
