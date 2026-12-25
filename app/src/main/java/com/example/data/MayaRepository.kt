package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject

class MayaRepository(private val database: MayaDatabase) {

    private val chatDao = database.chatMessageDao()
    private val memoryDao = database.memoryDao()
    private val taskDao = database.taskRecordDao()
    private val routineDao = database.routineDao()

    fun getMessagesForSession(sessionId: String): Flow<List<ChatMessageEntity>> =
        chatDao.getMessagesForSession(sessionId)

    val allMessages: Flow<List<ChatMessageEntity>> = chatDao.getAllMessagesDesc()

    val sessionIds: Flow<List<String>> = chatDao.getSessionIds()

    val allMemories: Flow<List<MemoryEntity>> = memoryDao.getAllMemories()

    fun searchMemories(query: String): Flow<List<MemoryEntity>> =
        if (query.isBlank()) memoryDao.getAllMemories() else memoryDao.searchMemories(query)

    val allTasks: Flow<List<TaskRecordEntity>> = taskDao.getAllTasks()

    val allRoutines: Flow<List<RoutineEntity>> = routineDao.getAllRoutines()

    suspend fun insertMessage(message: ChatMessageEntity): Long = chatDao.insertMessage(message)

    suspend fun updateMessage(id: Long, content: String, emotion: String) =
        chatDao.updateMessageContent(id, content, emotion)

    suspend fun deleteSession(sessionId: String) = chatDao.deleteSession(sessionId)

    suspend fun clearAllChats() = chatDao.clearAll()

    suspend fun saveMemory(memory: MemoryEntity): Long = memoryDao.insertMemory(memory)

    suspend fun updateMemory(memory: MemoryEntity) = memoryDao.updateMemory(memory)

    suspend fun deleteMemory(id: Long) = memoryDao.deleteMemoryById(id)

    suspend fun clearAllMemories() = memoryDao.clearAll()

    suspend fun logTask(task: TaskRecordEntity): Long = taskDao.insertTask(task)

    suspend fun updateTaskStatus(id: Long, status: String, summary: String) =
        taskDao.updateTaskStatus(id, status, summary)

    suspend fun deleteTask(id: Long) = taskDao.deleteTaskById(id)

    suspend fun clearAllTasks() = taskDao.clearAll()

    suspend fun saveRoutine(routine: RoutineEntity): Long = routineDao.insertRoutine(routine)

    suspend fun updateRoutine(routine: RoutineEntity) = routineDao.updateRoutine(routine)

    suspend fun deleteRoutine(id: Long) = routineDao.deleteRoutineById(id)

    suspend fun exportMemoryAsJson(): String {
        val memories = allMemories.first()
        val chats = allMessages.first()
        val tasks = allTasks.first()

        val root = JSONObject()
        root.put("app", "Maya AI")
        root.put("exportedAt", System.currentTimeMillis())

        val memArray = JSONArray()
        memories.forEach { m ->
            memArray.put(JSONObject().apply {
                put("category", m.category)
                put("title", m.title)
                put("content", m.content)
                put("pinned", m.isPinned)
                put("updatedAt", m.updatedAt)
            })
        }
        root.put("memories", memArray)

        val chatArray = JSONArray()
        chats.take(100).forEach { c ->
            chatArray.put(JSONObject().apply {
                put("sessionId", c.sessionId)
                put("role", c.role)
                put("content", c.content)
                put("emotion", c.emotion)
                put("timestamp", c.timestamp)
            })
        }
        root.put("recentConversations", chatArray)

        val taskArray = JSONArray()
        tasks.forEach { t ->
            taskArray.put(JSONObject().apply {
                put("title", t.title)
                put("toolName", t.toolName)
                put("status", t.status)
                put("resultSummary", t.resultSummary)
                put("timestamp", t.timestamp)
            })
        }
        root.put("taskHistory", taskArray)

        return root.toString(2)
    }
}
