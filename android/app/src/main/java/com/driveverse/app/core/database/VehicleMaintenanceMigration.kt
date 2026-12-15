package com.driveverse.app.core.database

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/** Rebuild the two linked odometer tables to extend the source constraint without losing fuel rows. */
val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        fun sql(statement: String) = db.execSQL(statement.trimIndent())
        sql("ALTER TABLE vehicles ADD COLUMN puc_number TEXT")
        sql("ALTER TABLE vehicles ADD COLUMN puc_issue_date TEXT")
        sql("ALTER TABLE vehicles ADD COLUMN puc_expiry_date TEXT")
        sql("""CREATE TABLE odometer_readings_new (
            reading_id TEXT NOT NULL PRIMARY KEY, owner_uid TEXT NOT NULL, vehicle_id TEXT NOT NULL,
            reading_tenths_km INTEGER NOT NULL CHECK(reading_tenths_km BETWEEN 0 AND 99999999),
            recorded_at_ms INTEGER NOT NULL, source TEXT NOT NULL CHECK(source IN ('INITIAL','STANDALONE','FUEL','SERVICE')),
            FOREIGN KEY(owner_uid,vehicle_id) REFERENCES vehicles(owner_uid,vehicle_id) ON DELETE CASCADE)""")
        sql("INSERT INTO odometer_readings_new SELECT * FROM odometer_readings")
        // Android SQLite can leave references to a renamed parent unchanged during an upgrade.
        // Stage the child rows without foreign keys and recreate the child against the final name.
        sql("CREATE TABLE fuel_logs_backup AS SELECT * FROM fuel_logs")
        sql("DROP TABLE fuel_logs")
        sql("DROP TABLE odometer_readings")
        sql("ALTER TABLE odometer_readings_new RENAME TO odometer_readings")
        sql("CREATE UNIQUE INDEX index_odometer_readings_owner_uid_vehicle_id_reading_id ON odometer_readings(owner_uid,vehicle_id,reading_id)")
        sql("""CREATE TABLE fuel_logs (
            log_id TEXT NOT NULL PRIMARY KEY, owner_uid TEXT NOT NULL, vehicle_id TEXT NOT NULL,
            refuelled_at_ms INTEGER NOT NULL, fuel_type TEXT NOT NULL, unit TEXT NOT NULL,
            quantity_milli INTEGER NOT NULL CHECK(quantity_milli > 0), cost_minor INTEGER NOT NULL CHECK(cost_minor >= 0),
            currency TEXT NOT NULL, full_tank INTEGER NOT NULL CHECK(full_tank IN (0,1)), reading_id TEXT, station TEXT, notes TEXT,
            FOREIGN KEY(owner_uid,vehicle_id) REFERENCES vehicles(owner_uid,vehicle_id) ON DELETE CASCADE,
            FOREIGN KEY(owner_uid,vehicle_id,reading_id) REFERENCES odometer_readings(owner_uid,vehicle_id,reading_id))""")
        sql("INSERT INTO fuel_logs SELECT * FROM fuel_logs_backup")
        sql("DROP TABLE fuel_logs_backup")
        sql("CREATE UNIQUE INDEX index_odometer_readings_owner_uid_vehicle_id_recorded_at_ms ON odometer_readings(owner_uid,vehicle_id,recorded_at_ms)")
        sql("CREATE UNIQUE INDEX index_fuel_logs_owner_uid_vehicle_id_refuelled_at_ms ON fuel_logs(owner_uid,vehicle_id,refuelled_at_ms)")
        sql("CREATE UNIQUE INDEX index_fuel_logs_owner_uid_vehicle_id_reading_id ON fuel_logs(owner_uid,vehicle_id,reading_id)")
        sql("""CREATE TABLE service_records (
            service_id TEXT NOT NULL PRIMARY KEY, owner_uid TEXT NOT NULL, vehicle_id TEXT NOT NULL,
            service_date TEXT NOT NULL, category TEXT NOT NULL, description TEXT, centre TEXT, reading_id TEXT,
            next_date TEXT, next_tenths_km INTEGER, notes TEXT, created_at_ms INTEGER NOT NULL,
            FOREIGN KEY(owner_uid,vehicle_id) REFERENCES vehicles(owner_uid,vehicle_id) ON DELETE CASCADE,
            FOREIGN KEY(owner_uid,vehicle_id,reading_id) REFERENCES odometer_readings(owner_uid,vehicle_id,reading_id))""")
        sql("CREATE UNIQUE INDEX index_service_records_owner_uid_vehicle_id_service_id ON service_records(owner_uid,vehicle_id,service_id)")
        sql("CREATE INDEX index_service_records_owner_uid_vehicle_id_service_date ON service_records(owner_uid,vehicle_id,service_date)")
        sql("CREATE INDEX index_service_records_owner_uid_vehicle_id_reading_id ON service_records(owner_uid,vehicle_id,reading_id)")
        sql("""CREATE TABLE maintenance_expenses (
            expense_id TEXT NOT NULL PRIMARY KEY, owner_uid TEXT NOT NULL, vehicle_id TEXT NOT NULL,
            expense_date TEXT NOT NULL, category TEXT NOT NULL, description TEXT NOT NULL,
            amount_minor INTEGER NOT NULL CHECK(amount_minor > 0), currency TEXT NOT NULL, service_id TEXT, notes TEXT,
            FOREIGN KEY(owner_uid,vehicle_id) REFERENCES vehicles(owner_uid,vehicle_id) ON DELETE CASCADE,
            FOREIGN KEY(owner_uid,vehicle_id,service_id) REFERENCES service_records(owner_uid,vehicle_id,service_id))""")
        sql("CREATE INDEX index_maintenance_expenses_owner_uid_vehicle_id_expense_date ON maintenance_expenses(owner_uid,vehicle_id,expense_date)")
        sql("CREATE UNIQUE INDEX index_maintenance_expenses_owner_uid_vehicle_id_service_id ON maintenance_expenses(owner_uid,vehicle_id,service_id)")
        sql("""CREATE TABLE vehicle_reminders (
            reminder_id TEXT NOT NULL PRIMARY KEY, owner_uid TEXT NOT NULL, vehicle_id TEXT NOT NULL,
            kind TEXT NOT NULL, schedule_key TEXT NOT NULL, due_date TEXT, due_tenths_km INTEGER,
            status TEXT NOT NULL, revision INTEGER NOT NULL, source_service_id TEXT,
            FOREIGN KEY(owner_uid,vehicle_id) REFERENCES vehicles(owner_uid,vehicle_id) ON DELETE CASCADE,
            FOREIGN KEY(owner_uid,vehicle_id,source_service_id) REFERENCES service_records(owner_uid,vehicle_id,service_id))""")
        sql("CREATE UNIQUE INDEX index_vehicle_reminders_owner_uid_vehicle_id_reminder_id ON vehicle_reminders(owner_uid,vehicle_id,reminder_id)")
        sql("CREATE UNIQUE INDEX index_vehicle_reminders_owner_uid_vehicle_id_kind_schedule_key ON vehicle_reminders(owner_uid,vehicle_id,kind,schedule_key)")
        sql("CREATE INDEX index_vehicle_reminders_owner_uid_vehicle_id_source_service_id ON vehicle_reminders(owner_uid,vehicle_id,source_service_id)")
        sql("""CREATE TABLE reminder_deliveries (
            owner_uid TEXT NOT NULL, vehicle_id TEXT NOT NULL, reminder_id TEXT NOT NULL, revision INTEGER NOT NULL,
            offset_key TEXT NOT NULL, delivered_at_ms INTEGER NOT NULL,
            PRIMARY KEY(owner_uid,vehicle_id,reminder_id,revision,offset_key),
            FOREIGN KEY(owner_uid,vehicle_id,reminder_id) REFERENCES vehicle_reminders(owner_uid,vehicle_id,reminder_id) ON DELETE CASCADE)""")
        sql("""INSERT INTO vehicle_reminders (reminder_id,owner_uid,vehicle_id,kind,schedule_key,due_date,due_tenths_km,status,revision,source_service_id)
            SELECT 'insurance:' || vehicle_id,owner_uid,vehicle_id,'INSURANCE','INSURANCE',insurance_expiry_date,NULL,'ACTIVE',1,NULL
            FROM vehicles WHERE insurance_expiry_date IS NOT NULL""")
    }
}
