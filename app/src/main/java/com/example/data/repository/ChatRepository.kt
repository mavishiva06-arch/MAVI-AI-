package com.example.data.repository

import com.example.data.local.ChatMessageEntity
import com.example.data.local.ConversationEntity
import com.example.data.local.MaviDao
import com.example.data.model.AppLanguage
import com.example.data.model.ChatAttachment
import com.example.data.model.ChatMessage
import com.example.data.model.Conversation
import com.example.data.model.MessageRole
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class ChatRepository(private val dao: MaviDao) {

    fun observeConversations(userId: String): Flow<List<Conversation>> =
        dao.observeConversations(userId).map { list ->
            list.map { it.toDomain() }
        }

    fun observeMessages(conversationId: String): Flow<List<ChatMessage>> =
        dao.observeMessages(conversationId).map { list ->
            list.map { it.toDomain() }
        }

    suspend fun getMessagesOnce(conversationId: String): List<ChatMessage> =
        dao.getMessagesOnce(conversationId).map { it.toDomain() }

    suspend fun createConversation(
        userId: String,
        firstPrompt: String,
        language: AppLanguage
    ): Conversation {
        val now = System.currentTimeMillis()
        val title = buildTitleFromPrompt(firstPrompt)
        val entity = ConversationEntity(
            id = UUID.randomUUID().toString(),
            userId = userId,
            title = title,
            languageCode = language.code,
            createdAt = now,
            updatedAt = now
        )
        dao.insertConversation(entity)
        return entity.toDomain()
    }

    suspend fun renameConversation(conversationId: String, newTitle: String) {
        val cleanTitle = newTitle.trim().take(80)
        if (cleanTitle.isNotEmpty()) {
            dao.renameConversation(conversationId, cleanTitle, System.currentTimeMillis())
        }
    }

    suspend fun deleteConversation(conversationId: String) {
        dao.deleteConversationById(conversationId)
    }

    suspend fun clearAllConversations(userId: String) {
        dao.deleteAllConversationsForUser(userId)
    }

    suspend fun addMessage(
        conversationId: String,
        role: MessageRole,
        content: String,
        attachments: List<ChatAttachment> = emptyList(),
        isSamplePreview: Boolean = true,
        createdAt: Long = System.currentTimeMillis()
    ): ChatMessage {
        val entity = ChatMessageEntity(
            id = UUID.randomUUID().toString(),
            conversationId = conversationId,
            role = role.raw,
            content = content,
            serializedAttachments = serializeAttachments(attachments),
            isSamplePreview = isSamplePreview,
            createdAt = createdAt
        )
        dao.insertMessage(entity)
        dao.touchConversation(conversationId, createdAt)
        return entity.toDomain()
    }

    suspend fun updateMessageContent(messageId: String, content: String, conversationId: String) {
        dao.updateMessageContent(messageId, content)
        dao.touchConversation(conversationId, System.currentTimeMillis())
    }

    suspend fun deleteMessage(messageId: String) {
        dao.deleteMessageById(messageId)
    }

    suspend fun deleteMessagesFrom(conversationId: String, fromTimestamp: Long) {
        dao.deleteMessagesFrom(conversationId, fromTimestamp)
    }

    private fun buildTitleFromPrompt(prompt: String): String {
        val cleaned = prompt.trim().replace(Regex("\\s+"), " ")
        return when {
            cleaned.isEmpty() -> "New Conversation"
            cleaned.length <= 42 -> cleaned
            else -> cleaned.take(40).trimEnd() + "..."
        }
    }

    private fun serializeAttachments(attachments: List<ChatAttachment>): String {
        if (attachments.isEmpty()) return ""
        val array = JSONArray()
        attachments.forEach { item ->
            array.put(
                JSONObject().apply {
                    put("uri", item.uriString)
                    put("name", item.displayName)
                    put("isImage", item.isImage)
                }
            )
        }
        return array.toString()
    }

    private fun deserializeAttachments(raw: String): List<ChatAttachment> {
        if (raw.isBlank()) return emptyList()
        return try {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    add(
                        ChatAttachment(
                            uriString = obj.optString("uri"),
                            displayName = obj.optString("name", "Attachment"),
                            isImage = obj.optBoolean("isImage", false)
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun ConversationEntity.toDomain(): Conversation = Conversation(
        id = id,
        userId = userId,
        title = title,
        languageCode = languageCode,
        createdAt = createdAt,
        updatedAt = updatedAt
    )

    private fun ChatMessageEntity.toDomain(): ChatMessage = ChatMessage(
        id = id,
        conversationId = conversationId,
        role = MessageRole.fromRaw(role),
        content = content,
        attachments = deserializeAttachments(serializedAttachments),
        isSamplePreview = isSamplePreview,
        createdAt = createdAt
    )
}
