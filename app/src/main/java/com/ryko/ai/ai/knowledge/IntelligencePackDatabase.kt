package com.ryko.ai.ai.knowledge

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import org.json.JSONObject

data class PackSearchResult(
    val packId: String,
    val title: String,
    val content: String,
    val sourceName: String,
    val sourceUrl: String
)

class IntelligencePackDatabase(context: Context) :
    SQLiteOpenHelper(context.applicationContext, "ryko_intelligence.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE VIRTUAL TABLE pack_documents USING fts4(
                pack_id UNINDEXED, entry_id UNINDEXED, title, content, tags,
                source_name UNINDEXED, source_url UNINDEXED, tokenize=unicode61
            )""".trimIndent()
        )
        db.execSQL(
            """CREATE TABLE installed_packs(
                pack_id TEXT PRIMARY KEY, title TEXT NOT NULL,
                version INTEGER NOT NULL, entry_count INTEGER NOT NULL,
                installed_at INTEGER NOT NULL
            )""".trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    fun installPack(jsonText: String, expectedPackId: String): Int {
        val root = JSONObject(jsonText)
        require(root.optInt("schemaVersion") == 1) { "Unsupported intelligence pack format." }
        require(root.optString("id") == expectedPackId) { "Pack identity did not match the catalogue." }
        val entries = root.optJSONArray("entries") ?: error("Pack has no entries.")
        require(entries.length() in 1..5000) { "Pack entry count is outside the supported range." }
        val title = root.optString("title").take(100)
        val version = root.optInt("version", 1)
        require(title.isNotBlank() && version > 0) { "Pack metadata is invalid." }

        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete("pack_documents", "pack_id = ?", arrayOf(expectedPackId))
            for (index in 0 until entries.length()) {
                val entry = entries.getJSONObject(index)
                val entryId = entry.optString("id").take(100)
                val entryTitle = entry.optString("title").take(240)
                val content = entry.optString("content").take(12000)
                require(entryId.isNotBlank() && entryTitle.isNotBlank() && content.isNotBlank()) {
                    "Pack contains an incomplete entry."
                }
                val values = ContentValues().apply {
                    put("pack_id", expectedPackId)
                    put("entry_id", entryId)
                    put("title", entryTitle)
                    put("content", content)
                    put("tags", entry.optString("tags").take(500))
                    put("source_name", entry.optString("sourceName").take(160))
                    put("source_url", entry.optString("sourceUrl").take(1000))
                }
                db.insertOrThrow("pack_documents", null, values)
            }
            val metadata = ContentValues().apply {
                put("pack_id", expectedPackId)
                put("title", title)
                put("version", version)
                put("entry_count", entries.length())
                put("installed_at", System.currentTimeMillis())
            }
            db.insertWithOnConflict("installed_packs", null, metadata, SQLiteDatabase.CONFLICT_REPLACE)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        return entries.length()
    }

    fun search(query: String, limit: Int = 8): List<PackSearchResult> {
        val terms = query.lowercase().split(Regex("[^\\p{L}\\p{N}]+"))
            .filter { it.length >= 2 }
            .distinct()
            .take(8)
        if (terms.isEmpty()) return emptyList()
        val match = terms.joinToString(" OR ") { "\"${it.replace("\"", "")}\"" }
        val results = mutableListOf<PackSearchResult>()
        readableDatabase.rawQuery(
            """SELECT pack_id, title, content, source_name, source_url
               FROM pack_documents WHERE pack_documents MATCH ? LIMIT ?""",
            arrayOf(match, limit.coerceIn(1, 20).toString())
        ).use { cursor ->
            while (cursor.moveToNext()) {
                results += PackSearchResult(
                    packId = cursor.getString(0),
                    title = cursor.getString(1),
                    content = cursor.getString(2),
                    sourceName = cursor.getString(3),
                    sourceUrl = cursor.getString(4)
                )
            }
        }
        return results
    }

    fun installedPacks(): List<Pair<String, String>> {
        val result = mutableListOf<Pair<String, String>>()
        readableDatabase.rawQuery("SELECT pack_id, title FROM installed_packs ORDER BY title", null)
            .use { cursor ->
                while (cursor.moveToNext()) result += cursor.getString(0) to cursor.getString(1)
            }
        return result
    }

    fun removePack(packId: String) {
        writableDatabase.delete("pack_documents", "pack_id = ?", arrayOf(packId))
        writableDatabase.delete("installed_packs", "pack_id = ?", arrayOf(packId))
    }
}
