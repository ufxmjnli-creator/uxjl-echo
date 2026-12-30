package top.uxjl.echo.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [NotificationEntity::class, MutedAppEntity::class, FilterRuleEntity::class],
    version = 7,
    exportSchema = false
)
abstract class NotiDatabase : RoomDatabase() {
    abstract fun notificationDao(): NotificationDao

    companion object {
        @Volatile
        private var INSTANCE: NotiDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE notifications ADD COLUMN category TEXT NOT NULL DEFAULT 'OTHER'")
                db.execSQL("ALTER TABLE notifications ADD COLUMN imagePath TEXT")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_notifications_timestamp ON notifications (timestamp)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_notifications_packageName ON notifications (packageName)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_notifications_isClipboard ON notifications (isClipboard)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_notifications_category ON notifications (category)")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS muted_apps (" +
                        "packageName TEXT NOT NULL PRIMARY KEY, " +
                        "appName TEXT NOT NULL, " +
                        "createdAt INTEGER NOT NULL)"
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE notifications ADD COLUMN wasFiltered INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE notifications ADD COLUMN matchedRuleName TEXT")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS filter_rules (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "name TEXT NOT NULL, " +
                        "enabled INTEGER NOT NULL, " +
                        "packageFilter TEXT NOT NULL, " +
                        "pattern TEXT NOT NULL, " +
                        "isRegex INTEGER NOT NULL, " +
                        "action TEXT NOT NULL, " +
                        "cooldownSec INTEGER NOT NULL, " +
                        "isPreset INTEGER NOT NULL)"
                )
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE filter_rules ADD COLUMN activeTimeRange TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE notifications ADD COLUMN pickupCode TEXT")
                db.execSQL("ALTER TABLE notifications ADD COLUMN isPickedUp INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE notifications ADD COLUMN billAmountCents INTEGER")
                db.execSQL("ALTER TABLE notifications ADD COLUMN billType TEXT")
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE notifications ADD COLUMN isCloneApp INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun getInstance(context: Context): NotiDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    NotiDatabase::class.java,
                    "uxjl_echo.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
