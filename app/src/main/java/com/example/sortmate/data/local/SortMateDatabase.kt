package com.example.sortmate.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.sortmate.data.local.dao.BillDao
import com.example.sortmate.data.local.dao.ChoreDao
import com.example.sortmate.data.local.dao.HouseholdDao
import com.example.sortmate.data.local.dao.MemberDao
import com.example.sortmate.data.local.entity.BillEntity
import com.example.sortmate.data.local.entity.ChoreEntity
import com.example.sortmate.data.local.entity.HouseholdEntity
import com.example.sortmate.data.local.entity.MemberEntity
import com.example.sortmate.ocr.ReceiptImageStore
import java.io.File

@Database(
    entities = [
        HouseholdEntity::class,
        MemberEntity::class,
        BillEntity::class,
        ChoreEntity::class,
    ],
    version = 4,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class SortMateDatabase : RoomDatabase() {

    abstract fun householdDao(): HouseholdDao
    abstract fun memberDao(): MemberDao
    abstract fun billDao(): BillDao
    abstract fun choreDao(): ChoreDao

    companion object {
        private const val DATABASE_NAME = "sortmate.db"

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "ALTER TABLE households ADD COLUMN campusLatitude REAL",
                )
                database.execSQL(
                    "ALTER TABLE households ADD COLUMN campusLongitude REAL",
                )
                database.execSQL(
                    "ALTER TABLE households ADD COLUMN campusRadiusMeters REAL NOT NULL DEFAULT 100",
                )
            }
        }

        private fun migrateReceipts(filesDir: File) = object : Migration(2, 3) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE bills ADD COLUMN receiptObjectPath TEXT")
                database.execSQL("ALTER TABLE bills ADD COLUMN receiptUploadPending INTEGER NOT NULL DEFAULT 0")
                // Older clients synced absolute file paths, including paths from other phones.
                val missingPaths = database.query("SELECT DISTINCT receiptUri FROM bills WHERE receiptUri IS NOT NULL").use { rows ->
                    buildList {
                        while (rows.moveToNext()) {
                            val path = rows.getString(0)
                            if (ReceiptImageStore.findLocalFile(filesDir, path) == null) add(path)
                        }
                    }
                }
                missingPaths.forEach { path ->
                    database.execSQL("UPDATE bills SET receiptUri = NULL WHERE receiptUri = ?", arrayOf(path))
                }
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE bills ADD COLUMN createdByMemberId TEXT")
                // Before this column existed the payer is the closest record of
                // who added the bill, so keep their settle/reopen control.
                database.execSQL(
                    "UPDATE bills SET createdByMemberId = paidByMemberId WHERE createdByMemberId IS NULL",
                )
                database.execSQL("ALTER TABLE members ADD COLUMN leftAt INTEGER")
            }
        }

        fun build(context: Context): SortMateDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                SortMateDatabase::class.java,
                DATABASE_NAME,
            )
                .addMigrations(MIGRATION_1_2, migrateReceipts(context.filesDir), MIGRATION_3_4)
                // Room is a cache of the household data. If a build changes the
                // schema without a matching migration, rebuilding the file is
                // far better than crashing on launch and forcing a reinstall;
                // the cloud sync repopulates it on the next start.
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
    }
}
