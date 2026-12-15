package com.driveverse.app

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import org.json.JSONObject
import androidx.test.platform.app.InstrumentationRegistry

/** Build synthetic databases from the checked-in Room schema, without altering a current database. */
object LegacyDatabaseFixture {
    fun create(context: Context, name: String, version: Int, seed: (SQLiteDatabase) -> Unit) {
        require(name.startsWith("synthetic-migration-"))
        context.deleteDatabase(name)
        val file = context.getDatabasePath(name)
        file.parentFile?.mkdirs()
        val schema = InstrumentationRegistry.getInstrumentation().context.assets.open("com.driveverse.app.core.database.DriveVerseDatabase/$version.json")
            .bufferedReader().use { JSONObject(it.readText()).getJSONObject("database") }
        SQLiteDatabase.openOrCreateDatabase(file, null).use { db ->
            val entities = schema.getJSONArray("entities")
            for (i in 0 until entities.length()) {
                val entity = entities.getJSONObject(i)
                val table = entity.getString("tableName")
                fun expand(sql: String) = sql.replace("\${TABLE_NAME}", table)
                db.execSQL(expand(entity.getString("createSql")))
                val indices = entity.optJSONArray("indices")
                if (indices != null) for (j in 0 until indices.length()) db.execSQL(expand(indices.getJSONObject(j).getString("createSql")))
            }
            seed(db)
            db.version = version
        }
    }
}
