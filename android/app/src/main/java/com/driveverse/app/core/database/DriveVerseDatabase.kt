package com.driveverse.app.core.database

import androidx.room.Database
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.RoomDatabase

/** Reserved app-level metadata table; business entities remain owned by later feature phases. */
@Entity(tableName = "foundation_metadata")
data class FoundationMetadataEntity(
    @PrimaryKey val key: String,
    val value: String,
)

/** Empty Room foundation; business entities belong to their authorized feature phases. */
@Database(entities = [FoundationMetadataEntity::class], version = 1, exportSchema = true)
abstract class DriveVerseDatabase : RoomDatabase()
