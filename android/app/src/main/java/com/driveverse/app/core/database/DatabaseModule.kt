package com.driveverse.app.core.database

import android.content.Context
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): DriveVerseDatabase =
        Room.databaseBuilder(context, DriveVerseDatabase::class.java, "driveverse.db")
            .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
            .build()

    @Provides
    fun provideUserAccountDao(database: DriveVerseDatabase): UserAccountDao = database.userAccountDao()

    @Provides
    fun provideVehicleDao(database: DriveVerseDatabase): VehicleDao = database.vehicleDao()

    @Provides
    fun provideVehicleM2Dao(database: DriveVerseDatabase): VehicleM2Dao = database.vehicleM2Dao()

    val MIGRATION_3_4 = object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("""CREATE TABLE vehicle_deletion_jobs (
                owner_uid TEXT NOT NULL, vehicle_id TEXT NOT NULL, PRIMARY KEY(owner_uid, vehicle_id),
                FOREIGN KEY(owner_uid, vehicle_id) REFERENCES vehicles(owner_uid, vehicle_id) ON DELETE CASCADE
            )""")
            db.execSQL("""CREATE TABLE odometer_readings_new (
                reading_id TEXT NOT NULL PRIMARY KEY, owner_uid TEXT NOT NULL, vehicle_id TEXT NOT NULL,
                reading_tenths_km INTEGER NOT NULL CHECK(reading_tenths_km BETWEEN 0 AND 99999999),
                recorded_at_ms INTEGER NOT NULL, source TEXT NOT NULL CHECK(source IN ('INITIAL', 'STANDALONE', 'FUEL')),
                FOREIGN KEY(owner_uid, vehicle_id) REFERENCES vehicles(owner_uid, vehicle_id) ON DELETE CASCADE
            )""")
            db.execSQL("""INSERT INTO odometer_readings_new
                (reading_id, owner_uid, vehicle_id, reading_tenths_km, recorded_at_ms, source)
                SELECT reading_id, owner_uid, vehicle_id, reading_tenths_km, recorded_at_ms, source FROM odometer_readings""")
            db.execSQL("DROP TABLE odometer_readings")
            db.execSQL("ALTER TABLE odometer_readings_new RENAME TO odometer_readings")
            db.execSQL("CREATE UNIQUE INDEX index_odometer_readings_owner_uid_vehicle_id_recorded_at_ms ON odometer_readings(owner_uid, vehicle_id, recorded_at_ms)")
            db.execSQL("CREATE UNIQUE INDEX index_odometer_readings_owner_uid_vehicle_id_reading_id ON odometer_readings(owner_uid, vehicle_id, reading_id)")
            db.execSQL("""CREATE TABLE vehicle_documents (
                document_id TEXT NOT NULL PRIMARY KEY, owner_uid TEXT NOT NULL, vehicle_id TEXT NOT NULL,
                category TEXT NOT NULL, display_name TEXT NOT NULL, mime_type TEXT NOT NULL,
                size_bytes INTEGER NOT NULL CHECK(size_bytes BETWEEN 1 AND 10000000),
                state TEXT NOT NULL CHECK(state IN ('READY', 'DELETING')), created_at_ms INTEGER NOT NULL,
                FOREIGN KEY(owner_uid, vehicle_id) REFERENCES vehicles(owner_uid, vehicle_id) ON DELETE CASCADE
            )""")
            db.execSQL("CREATE INDEX index_vehicle_documents_owner_uid_vehicle_id_created_at_ms ON vehicle_documents(owner_uid, vehicle_id, created_at_ms)")
            db.execSQL("""CREATE TABLE fuel_logs (
                log_id TEXT NOT NULL PRIMARY KEY, owner_uid TEXT NOT NULL, vehicle_id TEXT NOT NULL,
                refuelled_at_ms INTEGER NOT NULL, fuel_type TEXT NOT NULL, unit TEXT NOT NULL,
                quantity_milli INTEGER NOT NULL CHECK(quantity_milli > 0),
                cost_minor INTEGER NOT NULL CHECK(cost_minor >= 0), currency TEXT NOT NULL,
                full_tank INTEGER NOT NULL CHECK(full_tank IN (0, 1)), reading_id TEXT, station TEXT, notes TEXT,
                FOREIGN KEY(owner_uid, vehicle_id) REFERENCES vehicles(owner_uid, vehicle_id) ON DELETE CASCADE,
                FOREIGN KEY(owner_uid, vehicle_id, reading_id)
                    REFERENCES odometer_readings(owner_uid, vehicle_id, reading_id)
            )""")
            db.execSQL("CREATE UNIQUE INDEX index_fuel_logs_owner_uid_vehicle_id_refuelled_at_ms ON fuel_logs(owner_uid, vehicle_id, refuelled_at_ms)")
            db.execSQL("CREATE UNIQUE INDEX index_fuel_logs_owner_uid_vehicle_id_reading_id ON fuel_logs(owner_uid, vehicle_id, reading_id)")
        }
    }

    val MIGRATION_2_3 = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """CREATE TABLE IF NOT EXISTS vehicles (
                    vehicle_id TEXT NOT NULL PRIMARY KEY,
                    owner_uid TEXT NOT NULL,
                    vehicle_type TEXT NOT NULL CHECK(vehicle_type IN ('CAR', 'MOTORCYCLE')),
                    nickname TEXT NOT NULL CHECK(length(trim(nickname)) BETWEEN 1 AND 60),
                    manufacturer TEXT CHECK(manufacturer IS NULL OR length(manufacturer) BETWEEN 1 AND 80),
                    model TEXT CHECK(model IS NULL OR length(model) BETWEEN 1 AND 80),
                    variant TEXT CHECK(variant IS NULL OR length(variant) BETWEEN 1 AND 80),
                    manufacturing_year INTEGER CHECK(manufacturing_year IS NULL OR manufacturing_year >= 1885),
                    registration_number TEXT CHECK(registration_number IS NULL OR length(registration_number) <= 32),
                    fuel_type TEXT CHECK(fuel_type IS NULL OR fuel_type IN ('PETROL', 'DIESEL', 'LPG', 'CNG', 'HYBRID', 'ELECTRIC', 'OTHER')),
                    engine_capacity_cc INTEGER CHECK(engine_capacity_cc IS NULL OR engine_capacity_cc BETWEEN 1 AND 20000),
                    fuel_capacity_milliunits INTEGER CHECK(fuel_capacity_milliunits IS NULL OR fuel_capacity_milliunits BETWEEN 1 AND 500000),
                    purchase_date TEXT,
                    colour TEXT CHECK(colour IS NULL OR length(colour) BETWEEN 1 AND 40),
                    transmission_type TEXT CHECK(transmission_type IS NULL OR transmission_type IN ('MANUAL', 'AUTOMATIC', 'CVT', 'DCT', 'OTHER')),
                    registration_date TEXT,
                    registration_expiry_date TEXT,
                    insurance_provider TEXT CHECK(insurance_provider IS NULL OR length(insurance_provider) BETWEEN 1 AND 100),
                    insurance_policy_number TEXT CHECK(insurance_policy_number IS NULL OR length(insurance_policy_number) <= 64),
                    insurance_start_date TEXT,
                    insurance_expiry_date TEXT,
                    created_at_ms INTEGER NOT NULL,
                    updated_at_ms INTEGER NOT NULL CHECK(updated_at_ms >= created_at_ms),
                    CHECK(vehicle_type = 'CAR' OR transmission_type IS NULL),
                    CHECK(fuel_type != 'ELECTRIC' OR (engine_capacity_cc IS NULL AND fuel_capacity_milliunits IS NULL)),
                    CHECK(registration_date IS NULL OR registration_expiry_date IS NULL OR registration_date <= registration_expiry_date),
                    CHECK(insurance_start_date IS NULL OR insurance_expiry_date IS NULL OR insurance_start_date <= insurance_expiry_date),
                    FOREIGN KEY(owner_uid) REFERENCES user_profiles(owner_uid) ON DELETE CASCADE
                )""".trimIndent(),
            )
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_vehicles_owner_uid_vehicle_id ON vehicles(owner_uid, vehicle_id)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_vehicles_owner_uid_updated_at_ms ON vehicles(owner_uid, updated_at_ms)")
            db.execSQL(
                """CREATE TABLE IF NOT EXISTS odometer_readings (
                    reading_id TEXT NOT NULL PRIMARY KEY,
                    owner_uid TEXT NOT NULL,
                    vehicle_id TEXT NOT NULL,
                    reading_tenths_km INTEGER NOT NULL CHECK(reading_tenths_km BETWEEN 0 AND 99999999),
                    recorded_at_ms INTEGER NOT NULL,
                    source TEXT NOT NULL CHECK(source IN ('INITIAL')),
                    FOREIGN KEY(owner_uid, vehicle_id) REFERENCES vehicles(owner_uid, vehicle_id) ON DELETE CASCADE
                )""".trimIndent(),
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS index_odometer_readings_owner_uid_vehicle_id_recorded_at_ms ON odometer_readings(owner_uid, vehicle_id, recorded_at_ms)")
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_odometer_readings_owner_uid_vehicle_id_source ON odometer_readings(owner_uid, vehicle_id, source)")
        }
    }

    val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """CREATE TABLE IF NOT EXISTS user_profiles (
                    owner_uid TEXT NOT NULL PRIMARY KEY CHECK(length(owner_uid) BETWEEN 1 AND 128),
                    display_name TEXT NOT NULL CHECK(length(display_name) BETWEEN 1 AND 60),
                    profile_photo_path TEXT CHECK(profile_photo_path IS NULL OR length(profile_photo_path) <= 512),
                    created_at_ms INTEGER NOT NULL,
                    updated_at_ms INTEGER NOT NULL CHECK(updated_at_ms >= created_at_ms)
                )""".trimIndent(),
            )
            db.execSQL(
                """CREATE TABLE IF NOT EXISTS notification_preferences (
                    owner_uid TEXT NOT NULL,
                    category TEXT NOT NULL CHECK(category IN (
                        'CONVOY_INVITATION', 'LEADER_ANNOUNCEMENT', 'MILESTONE', 'PIT_STOP',
                        'VEHICLE_SEPARATION', 'EMERGENCY', 'GROUP_COMMUNICATION', 'VEHICLE_MAINTENANCE'
                    )),
                    enabled INTEGER NOT NULL DEFAULT 0 CHECK(enabled IN (0, 1)),
                    updated_at_ms INTEGER NOT NULL,
                    PRIMARY KEY(owner_uid, category),
                    FOREIGN KEY(owner_uid) REFERENCES user_profiles(owner_uid) ON DELETE CASCADE
                )""".trimIndent(),
            )
            db.execSQL(
                """CREATE TABLE IF NOT EXISTS privacy_preferences (
                    owner_uid TEXT NOT NULL PRIMARY KEY,
                    share_profile_in_trips INTEGER NOT NULL DEFAULT 0 CHECK(share_profile_in_trips IN (0, 1)),
                    location_sharing_default INTEGER NOT NULL DEFAULT 0 CHECK(location_sharing_default IN (0, 1)),
                    updated_at_ms INTEGER NOT NULL,
                    FOREIGN KEY(owner_uid) REFERENCES user_profiles(owner_uid) ON DELETE CASCADE
                )""".trimIndent(),
            )
            db.execSQL(
                """CREATE TABLE IF NOT EXISTS emergency_contacts (
                    owner_uid TEXT NOT NULL,
                    contact_id TEXT NOT NULL CHECK(length(contact_id) BETWEEN 1 AND 64),
                    display_name TEXT NOT NULL CHECK(length(display_name) BETWEEN 1 AND 60),
                    phone_number TEXT NOT NULL CHECK(length(phone_number) BETWEEN 7 AND 16),
                    relationship TEXT CHECK(relationship IS NULL OR length(relationship) <= 40),
                    position INTEGER NOT NULL CHECK(position BETWEEN 0 AND 4),
                    created_at_ms INTEGER NOT NULL,
                    updated_at_ms INTEGER NOT NULL CHECK(updated_at_ms >= created_at_ms),
                    PRIMARY KEY(owner_uid, contact_id),
                    FOREIGN KEY(owner_uid) REFERENCES user_profiles(owner_uid) ON DELETE CASCADE
                )""".trimIndent(),
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS index_emergency_contacts_owner_uid_position " +
                    "ON emergency_contacts(owner_uid, position)",
            )
            db.execSQL(
                """CREATE TABLE IF NOT EXISTS account_deletion_jobs (
                    owner_uid TEXT NOT NULL PRIMARY KEY CHECK(length(owner_uid) BETWEEN 1 AND 128),
                    photo_object_path TEXT CHECK(photo_object_path IS NULL OR length(photo_object_path) <= 512),
                    phase TEXT NOT NULL CHECK(phase IN ('CLEANUP_PENDING', 'AUTH_DELETE_PENDING', 'IDENTITY_DELETED')),
                    requested_at_ms INTEGER NOT NULL
                )""".trimIndent(),
            )
        }
    }
}
