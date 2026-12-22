package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AiCapabilityMode
import com.example.data.model.AppLanguage
import com.example.data.model.ChatAttachment
import com.example.data.model.ChatMessage
import com.example.data.model.Conversation
import com.example.data.model.MessageRole
import com.example.data.repository.AiRepository
import com.example.data.repository.AiStreamEvent
import com.example.data.repository.ChatRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ChatViewModel(
    private val userId: String,
    private val chatRepository: ChatRepository,
    private val aiRepository: AiRepository
) : ViewModel() {

    val isLiveAiConnected: Boolean = aiRepository.isLiveAiConnected

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _activeConversationId = MutableStateFlow<String?>(null)
    val activeConversationId: StateFlow<String?> = _activeConversationId.asStateFlow()

    private val _selectedCapability = MutableStateFlow(AiCapabilityMode.GENERAL)
    val selectedCapability: StateFlow<AiCapabilityMode> = _selectedCapability.asStateFlow()

    private val _pendingAttachments = MutableStateFlow<List<ChatAttachment>>(emptyList())
    val pendingAttachments: StateFlow<List<ChatAttachment>> = _pendingAttachments.asStateFlow()

    private val _streamingText = MutableStateFlow<String?>(null)
    val streamingText: StateFlow<String?> = _streamingText.asStateFlow()

    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    val conversations: StateFlow<List<Conversation>> = chatRepository.observeConversations(userId)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    val filteredConversations: StateFlow<List<Conversation>> = combine(
        conversations,
        _searchQuery
    ) { list, query ->
        val trimmed = query.trim()
        if (trimmed.isEmpty()) list
        else list.filter { it.title.contains(trimmed, ignoreCase = true) }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = emptyList()
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    val messages: StateFlow<List<ChatMessage>> = _activeConversationId
        .flatMapLatest { convId ->
            if (convId == null) flowOf(emptyList())
            else chatRepository.observeMessages(convId)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    private var activeStreamJob: Job? = null

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectCapability(mode: AiCapabilityMode) {
        _selectedCapability.value = mode
    }

    fun addAttachment(attachment: ChatAttachment) {
        val current = _pendingAttachments.value
        if (current.none { it.uriString == attachment.uriString }) {
            _pendingAttachments.value = current + attachment
        }
    }

    fun removeAttachment(uriString: String) {
        _pendingAttachments.value = _pendingAttachments.value.filterNot { it.uriString == uriString }
    }

    fun clearError() {
        _errorMessage.value = null
    }

    fun startNewChat() {
        activeStreamJob?.cancel()
        _isGenerating.value = false
        _streamingText.value = null
        _activeConversationId.value = null
        _pendingAttachments.value = emptyList()
    }

    fun selectConversation(conversationId: String) {
        if (_activeConversationId.value == conversationId) return
        activeStreamJob?.cancel()
        _isGenerating.value = false
        _streamingText.value = null
        _activeConversationId.value = conversationId
    }

    fun renameConversation(conversationId: String, newTitle: String) {
        viewModelScope.launch {
            chatRepository.renameConversation(conversationId, newTitle)
        }
    }

    fun deleteConversation(conversationId: String) {
        viewModelScope.launch {
            if (_activeConversationId.value == conversationId) {
                startNewChat()
            }
            chatRepository.deleteConversation(conversationId)
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            startNewChat()
            chatRepository.clearAllConversations(userId)
        }
    }

    fun deleteMessage(messageId: String) {
        viewModelScope.launch {
            chatRepository.deleteMessage(messageId)
        }
    }

    fun stopGenerating() {
        val partial = _streamingText.value
        val convId = _activeConversationId.value
        activeStreamJob?.cancel()
        activeStreamJob = null
        _isGenerating.value = false
        _streamingText.value = null
        if (!partial.isNullOrBlank() && convId != null) {
            viewModelScope.launch {
                chatRepository.addMessage(
                    conversationId = convId,
                    role = MessageRole.ASSISTANT,
                    content = "$partial\n\n*(Generation stopped)*",
                    isSamplePreview = !isLiveAiConnected
                )
            }
        }
    }

    fun sendMessage(promptText: String, language: AppLanguage) {
        val trimmed = promptText.trim()
        val attachments = _pendingAttachments.value
        if (trimmed.isEmpty() && attachments.isEmpty()) return
        if (_isGenerating.value) return

        val effectivePrompt = trimmed.ifEmpty {
            "Analyze attached ${attachments.joinToString(", ") { it.displayName }}"
        }

        _pendingAttachments.value = emptyList()
        _errorMessage.value = null

        activeStreamJob = viewModelScope.launch {
            try {
                val convId = _activeConversationId.value ?: chatRepository.createConversation(
                    userId = userId,
                    firstPrompt = effectivePrompt,
                    language = language
                ).id.also { _activeConversationId.value = it }

                val historySnapshot = chatRepository.getMessagesOnce(convId)

                chatRepository.addMessage(
                    conversationId = convId,
                    role = MessageRole.USER,
                    content = effectivePrompt,
                    attachments = attachments,
                    isSamplePreview = false
                )

                streamAssistantReply(
                    conversationId = convId,
                    prompt = effectivePrompt,
                    history = historySnapshot,
                    language = language,
                    capability = _selectedCapability.value,
                    attachments = attachments
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _isGenerating.value = false
                _streamingText.value = null
                _errorMessage.value = e.localizedMessage ?: "Failed to generate response."
            }
        }
    }

    fun regenerateMessage(assistantMessage: ChatMessage, language: AppLanguage) {
        if (_isGenerating.value) return
        val convId = assistantMessage.conversationId

        activeStreamJob = viewModelScope.launch {
            try {
                val currentMessages = chatRepository.getMessagesOnce(convId)
                val targetIndex = currentMessages.indexOfFirst { it.id == assistantMessage.id }
                if (targetIndex == -1) return@launch

                val precedingUserMsg = currentMessages
                    .take(targetIndex)
                    .lastOrNull { it.role == MessageRole.USER }
                    ?: return@launch

                chatRepository.deleteMessage(assistantMessage.id)
                val historyBeforePrompt = currentMessages.take(
                    currentMessages.indexOfFirst { it.id == precedingUserMsg.id }.coerceAtLeast(0)
                )

                streamAssistantReply(
                    conversationId = convId,
                    prompt = precedingUserMsg.content,
                    history = historyBeforePrompt,
                    language = language,
                    capability = _selectedCapability.value,
                    attachments = precedingUserMsg.attachments
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _isGenerating.value = false
                _streamingText.value = null
                _errorMessage.value = e.localizedMessage ?: "Failed to regenerate response."
            }
        }
    }

    private suspend fun streamAssistantReply(
        conversationId: String,
        prompt: String,
        history: List<ChatMessage>,
        language: AppLanguage,
        capability: AiCapabilityMode,
        attachments: List<ChatAttachment>
    ) {
        _isGenerating.value = true
        _streamingText.value = ""
        var finalContent = ""
        var isPreview = !isLiveAiConnected

        aiRepository.streamResponse(
            prompt = prompt,
            history = history,
            language = language,
            capability = capability,
            attachments = attachments
        ).collect { event ->
            when (event) {
                is AiStreamEvent.Token -> {
                    _streamingText.value = event.accumulatedText
                    finalContent = event.accumulatedText
                }
                is AiStreamEvent.Completed -> {
                    finalContent = event.fullText
                    isPreview = event.isSamplePreview
                }
            }
        }

        _streamingText.value = null
        _isGenerating.value = false

        if (finalContent.isNotBlank()) {
            chatRepository.addMessage(
                conversationId = conversationId,
                role = MessageRole.ASSISTANT,
                content = finalContent,
                isSamplePreview = isPreview
            )
        }
    }
}
