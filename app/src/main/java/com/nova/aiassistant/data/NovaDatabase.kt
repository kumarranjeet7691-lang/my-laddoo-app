package com.nova.aiassistant.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class NovaDatabase(context: Context) :
    SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE_MESSAGES (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                role TEXT NOT NULL,
                text TEXT NOT NULL,
                timestamp INTEGER NOT NULL,
                badge_label TEXT,
                badge_detail TEXT,
                badge_success INTEGER,
                source_name TEXT,
                source_url TEXT,
                ai_mode TEXT
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE $TABLE_NOTES (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                title TEXT NOT NULL,
                content TEXT NOT NULL,
                is_done INTEGER NOT NULL DEFAULT 0,
                created_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE $TABLE_MEMORY (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                fact TEXT NOT NULL,
                created_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
    }

    /**
     * Non-destructive migration: preserves ALL existing user chats, notes, and memories.
     */
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            runCatching { db.execSQL("ALTER TABLE $TABLE_MESSAGES ADD COLUMN source_name TEXT") }
            runCatching { db.execSQL("ALTER TABLE $TABLE_MESSAGES ADD COLUMN source_url TEXT") }
            runCatching { db.execSQL("ALTER TABLE $TABLE_MESSAGES ADD COLUMN ai_mode TEXT") }
        }
    }

    // ---- Messages ----
    fun getAllMessages(): List<ChatMessage> {
        val list = mutableListOf<ChatMessage>()
        val db = readableDatabase
        db.rawQuery(
            "SELECT id, role, text, timestamp, badge_label, badge_detail, badge_success, source_name, source_url, ai_mode FROM $TABLE_MESSAGES ORDER BY timestamp ASC, id ASC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                val badgeLabel = c.getString(4)
                val badge = if (!badgeLabel.isNullOrBlank()) {
                    ActionResultBadge(
                        label = badgeLabel,
                        detail = c.getString(5) ?: "",
                        success = c.getInt(6) == 1
                    )
                } else null
                list.add(
                    ChatMessage(
                        id = c.getLong(0),
                        role = MessageRole.fromValue(c.getString(1)),
                        text = c.getString(2),
                        timestamp = c.getLong(3),
                        actionBadge = badge,
                        sourceName = c.getString(7),
                        sourceUrl = c.getString(8),
                        aiMode = c.getString(9)
                    )
                )
            }
        }
        return list
    }

    fun searchMessages(query: String): List<ChatMessage> {
        val q = "%${query.trim()}%"
        val list = mutableListOf<ChatMessage>()
        readableDatabase.rawQuery(
            "SELECT id, role, text, timestamp, badge_label, badge_detail, badge_success, source_name, source_url, ai_mode FROM $TABLE_MESSAGES WHERE text LIKE ? ORDER BY timestamp DESC",
            arrayOf(q)
        ).use { c ->
            while (c.moveToNext()) {
                val badgeLabel = c.getString(4)
                val badge = if (!badgeLabel.isNullOrBlank()) {
                    ActionResultBadge(
                        label = badgeLabel,
                        detail = c.getString(5) ?: "",
                        success = c.getInt(6) == 1
                    )
                } else null
                list.add(
                    ChatMessage(
                        id = c.getLong(0),
                        role = MessageRole.fromValue(c.getString(1)),
                        text = c.getString(2),
                        timestamp = c.getLong(3),
                        actionBadge = badge,
                        sourceName = c.getString(7),
                        sourceUrl = c.getString(8),
                        aiMode = c.getString(9)
                    )
                )
            }
        }
        return list
    }

    fun insertMessage(message: ChatMessage): Long {
        val values = ContentValues().apply {
            put("role", message.role.value)
            put("text", message.text)
            put("timestamp", message.timestamp)
            put("badge_label", message.actionBadge?.label)
            put("badge_detail", message.actionBadge?.detail)
            put("badge_success", if (message.actionBadge?.success == true) 1 else 0)
            put("source_name", message.sourceName)
            put("source_url", message.sourceUrl)
            put("ai_mode", message.aiMode)
        }
        return writableDatabase.insert(TABLE_MESSAGES, null, values)
    }

    fun deleteMessage(id: Long) {
        writableDatabase.delete(TABLE_MESSAGES, "id = ?", arrayOf(id.toString()))
    }

    fun clearMessages() {
        writableDatabase.delete(TABLE_MESSAGES, null, null)
    }

    // ---- Notes ----
    fun getAllNotes(): List<NovaNote> {
        val list = mutableListOf<NovaNote>()
        readableDatabase.rawQuery(
            "SELECT id, title, content, is_done, created_at FROM $TABLE_NOTES ORDER BY is_done ASC, created_at DESC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                list.add(
                    NovaNote(
                        id = c.getLong(0),
                        title = c.getString(1),
                        content = c.getString(2),
                        isDone = c.getInt(3) == 1,
                        createdAt = c.getLong(4)
                    )
                )
            }
        }
        return list
    }

    fun insertNote(title: String, content: String): Long {
        val values = ContentValues().apply {
            put("title", title.trim())
            put("content", content.trim())
            put("is_done", 0)
            put("created_at", System.currentTimeMillis())
        }
        return writableDatabase.insert(TABLE_NOTES, null, values)
    }

    fun toggleNoteDone(id: Long, done: Boolean) {
        val values = ContentValues().apply { put("is_done", if (done) 1 else 0) }
        writableDatabase.update(TABLE_NOTES, values, "id = ?", arrayOf(id.toString()))
    }

    fun deleteNote(id: Long) {
        writableDatabase.delete(TABLE_NOTES, "id = ?", arrayOf(id.toString()))
    }

    // ---- Memory Facts ----
    fun getAllMemories(): List<MemoryFact> {
        val list = mutableListOf<MemoryFact>()
        readableDatabase.rawQuery(
            "SELECT id, fact, created_at FROM $TABLE_MEMORY ORDER BY created_at DESC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                list.add(
                    MemoryFact(
                        id = c.getLong(0),
                        fact = c.getString(1),
                        createdAt = c.getLong(2)
                    )
                )
            }
        }
        return list
    }

    fun insertMemory(fact: String): Long {
        val values = ContentValues().apply {
            put("fact", fact.trim())
            put("created_at", System.currentTimeMillis())
        }
        return writableDatabase.insert(TABLE_MEMORY, null, values)
    }

    fun deleteMemory(id: Long) {
        writableDatabase.delete(TABLE_MEMORY, "id = ?", arrayOf(id.toString()))
    }

    companion object {
        private const val DB_NAME = "nova_ai.db"
        private const val DB_VERSION = 2
        private const val TABLE_MESSAGES = "messages"
        private const val TABLE_NOTES = "notes"
        private const val TABLE_MEMORY = "memory"
    }
}
