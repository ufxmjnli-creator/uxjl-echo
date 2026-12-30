package top.uxjl.echo.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [NotificationEntity::class, NotificationFtsEntity::class, MutedAppEntity::class, FilterRuleEntity::class],
    version = 10,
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

        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE INDEX IF NOT EXISTS index_notifications_timestamp ON notifications(timestamp)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_notifications_packageName ON notifications(packageName)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_notifications_isClipboard ON notifications(isClipboard)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_notifications_category ON notifications(category)")
            }
        }

        private val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE INDEX IF NOT EXISTS index_notifications_timestamp_id ON notifications(timestamp, id)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_notifications_isStarred_timestamp ON notifications(isStarred, timestamp)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_notifications_wasFiltered_timestamp ON notifications(wasFiltered, timestamp)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_notifications_billAmountCents_timestamp ON notifications(billAmountCents, timestamp)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_notifications_sourceDevice ON notifications(sourceDevice)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_notifications_otpCode ON notifications(otpCode)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_notifications_pickupCode ON notifications(pickupCode)")
                db.execSQL(
                    "CREATE VIRTUAL TABLE IF NOT EXISTS `notifications_fts` USING FTS4(" +
                        "`title` TEXT NOT NULL, `content` TEXT NOT NULL, `appName` TEXT NOT NULL, " +
                        "`otpCode` TEXT, `pickupCode` TEXT, content=`notifications`)"
                )
                db.execSQL(
                    "CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_notifications_fts_BEFORE_UPDATE " +
                        "BEFORE UPDATE ON `notifications` BEGIN " +
                        "DELETE FROM `notifications_fts` WHERE `docid`=OLD.`rowid`; END"
                )
                db.execSQL(
                    "CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_notifications_fts_BEFORE_DELETE " +
                        "BEFORE DELETE ON `notifications` BEGIN " +
                        "DELETE FROM `notifications_fts` WHERE `docid`=OLD.`rowid`; END"
                )
                db.execSQL(
                    "CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_notifications_fts_AFTER_UPDATE " +
                        "AFTER UPDATE ON `notifications` BEGIN " +
                        "INSERT INTO `notifications_fts`(`docid`, `title`, `content`, `appName`, `otpCode`, `pickupCode`) " +
                        "VALUES (NEW.`rowid`, NEW.`title`, NEW.`content`, NEW.`appName`, NEW.`otpCode`, NEW.`pickupCode`); END"
                )
                db.execSQL(
                    "CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_notifications_fts_AFTER_INSERT " +
                        "AFTER INSERT ON `notifications` BEGIN " +
                        "INSERT INTO `notifications_fts`(`docid`, `title`, `content`, `appName`, `otpCode`, `pickupCode`) " +
                        "VALUES (NEW.`rowid`, NEW.`title`, NEW.`content`, NEW.`appName`, NEW.`otpCode`, NEW.`pickupCode`); END"
                )
                db.execSQL("INSERT INTO notifications_fts(notifications_fts) VALUES('rebuild')")
            }
        }

        private val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP INDEX IF EXISTS index_notifications_timestamp")
            }
        }

        fun getInstance(context: Context): NotiDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    NotiDatabase::class.java,
                    "uxjl_echo.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
