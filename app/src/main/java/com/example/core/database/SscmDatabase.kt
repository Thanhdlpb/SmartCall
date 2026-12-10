package com.example.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.core.database.dao.AppSettingsDao
import com.example.core.database.dao.BlocklistDao
import com.example.core.database.dao.CallScreeningEventDao
import com.example.core.database.dao.CategoryDao
import com.example.core.database.dao.CommunityReportDao
import com.example.core.database.dao.DatabaseSyncDao
import com.example.core.database.dao.NumberReputationDao
import com.example.core.database.dao.PhoneNumberDao
import com.example.core.database.dao.SpamReportDao
import com.example.core.database.dao.UserRuleDao
import com.example.core.database.dao.WhitelistDao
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
import com.example.core.domain.model.BlockingMode
import com.example.core.domain.model.CallerCategory
import com.example.core.domain.model.IdentitySourceType
import com.example.core.domain.model.RuleAction
import com.example.core.domain.model.ScreeningAction
import com.example.core.domain.model.UserRuleType
import com.example.core.domain.model.WhitelistTrustType

class SscmTypeConverters {
    @TypeConverter fun fromCallerCategory(value: CallerCategory): String = value.name
    @TypeConverter fun toCallerCategory(value: String): CallerCategory =
        runCatching { CallerCategory.valueOf(value) }.getOrDefault(CallerCategory.UNKNOWN)

    @TypeConverter fun fromIdentitySource(value: IdentitySourceType): String = value.name
    @TypeConverter fun toIdentitySource(value: String): IdentitySourceType =
        runCatching { IdentitySourceType.valueOf(value) }.getOrDefault(IdentitySourceType.UNKNOWN)

    @TypeConverter fun fromBlockingMode(value: BlockingMode): String = value.name
    @TypeConverter fun toBlockingMode(value: String): BlockingMode =
        runCatching { BlockingMode.valueOf(value) }.getOrDefault(BlockingMode.AUTOMATIC)

    @TypeConverter fun fromScreeningAction(value: ScreeningAction): String = value.name
    @TypeConverter fun toScreeningAction(value: String): ScreeningAction =
        runCatching { ScreeningAction.valueOf(value) }.getOrDefault(ScreeningAction.ALLOWED)

    @TypeConverter fun fromWhitelistTrustType(value: WhitelistTrustType): String = value.name
    @TypeConverter fun toWhitelistTrustType(value: String): WhitelistTrustType =
        runCatching { WhitelistTrustType.valueOf(value) }.getOrDefault(WhitelistTrustType.CUSTOM)

    @TypeConverter fun fromUserRuleType(value: UserRuleType): String = value.name
    @TypeConverter fun toUserRuleType(value: String): UserRuleType =
        runCatching { UserRuleType.valueOf(value) }.getOrDefault(UserRuleType.PREFIX)

    @TypeConverter fun fromRuleAction(value: RuleAction): String = value.name
    @TypeConverter fun toRuleAction(value: String): RuleAction =
        runCatching { RuleAction.valueOf(value) }.getOrDefault(RuleAction.WARN)
}

@Database(
    entities = [
        PhoneNumberEntity::class,
        SpamReportEntity::class,
        NumberReputationEntity::class,
        BlocklistEntity::class,
        WhitelistEntity::class,
        CallScreeningEventEntity::class,
        UserRuleEntity::class,
        CategoryEntity::class,
        CommunityReportEntity::class,
        DatabaseSyncEntity::class,
        AppSettingsEntity::class
    ],
    version = 1,
    exportSchema = true
)
@TypeConverters(SscmTypeConverters::class)
abstract class SscmDatabase : RoomDatabase() {
    abstract fun phoneNumberDao(): PhoneNumberDao
    abstract fun spamReportDao(): SpamReportDao
    abstract fun numberReputationDao(): NumberReputationDao
    abstract fun blocklistDao(): BlocklistDao
    abstract fun whitelistDao(): WhitelistDao
    abstract fun callScreeningEventDao(): CallScreeningEventDao
    abstract fun userRuleDao(): UserRuleDao
    abstract fun categoryDao(): CategoryDao
    abstract fun communityReportDao(): CommunityReportDao
    abstract fun databaseSyncDao(): DatabaseSyncDao
    abstract fun appSettingsDao(): AppSettingsDao

    fun verifyDatabaseIntegrity(): Boolean {
        return try {
            val cursor = openHelper.readableDatabase.query("PRAGMA quick_check")
            cursor.use {
                it.moveToFirst() && it.getString(0).equals("ok", ignoreCase = true)
            }
        } catch (_: Exception) {
            false
        }
    }

    companion object {
        const val DB_NAME = "sscm_call_manager.db"

        /**
         * Versioned migration scaffolding for future schema evolution.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Reserved for v2 schema evolution
            }
        }

        fun create(context: Context): SscmDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                SscmDatabase::class.java,
                DB_NAME
            ).build()
        }
    }
}
