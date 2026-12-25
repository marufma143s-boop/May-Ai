package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Room
import androidx.room.RoomDatabase

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: String = "default",
    val role: String,             // "user", "model", "tool"
    val content: String,
    val language: String = "auto",
    val emotion: String = "neutral",
    val modelUsed: String = "",
    val hasAttachment: Boolean = false,
    val attachmentLabel: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "memories")
data class MemoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val category: String,         // "Note", "Preference", "Command", "Routine"
    val title: String,
    val content: String,
    val isPinned: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "task_records")
data class TaskRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val toolName: String,
    val status: String,           // "PLANNED", "RUNNING", "SUCCESS", "FAILED", "CANCELLED"
    val resultSummary: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "routines")
data class RoutineEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val instruction: String,
    val scheduleLabel: String,    // "Manual", "One-time BG", "Daily reminder"
    val isEnabled: Boolean = true,
    val lastRunAt: Long = 0L,
    val createdAt: Long = System.currentTimeMillis()
)

@Database(
    entities = [
        ChatMessageEntity::class,
        MemoryEntity::class,
        TaskRecordEntity::class,
        RoutineEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class MayaDatabase : RoomDatabase() {
    abstract fun chatMessageDao(): ChatMessageDao
    abstract fun memoryDao(): MemoryDao
    abstract fun taskRecordDao(): TaskRecordDao
    abstract fun routineDao(): RoutineDao

    companion object {
        @Volatile
        private var INSTANCE: MayaDatabase? = null

        fun getInstance(context: Context): MayaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MayaDatabase::class.java,
                    "maya_ai_memory.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
