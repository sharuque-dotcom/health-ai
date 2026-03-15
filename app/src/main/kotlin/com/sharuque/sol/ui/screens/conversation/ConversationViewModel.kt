package com.sharuque.sol.ui.screens.conversation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sharuque.sol.agents.AgentOrchestrator
import com.sharuque.sol.agents.OrchestratorEvent
import com.sharuque.sol.domain.models.AgentActivity
import com.sharuque.sol.domain.models.ConversationMessage
import com.sharuque.sol.domain.models.MessageRole
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class ConversationViewModel @Inject constructor(
    private val orchestrator: AgentOrchestrator
) : ViewModel() {

    private val _messages = MutableStateFlow<List<ConversationMessage>>(emptyList())
    val messages: StateFlow<List<ConversationMessage>> = _messages.asStateFlow()

    private val _isThinking = MutableStateFlow(false)
    val isThinking: StateFlow<Boolean> = _isThinking.asStateFlow()

    val agentActivities: StateFlow<List<AgentActivity>> = orchestrator.agentActivities

    private val _inputText = MutableStateFlow("")
    val inputText: StateFlow<String> = _inputText.asStateFlow()

    private var streamingMessageId: String? = null

    fun onInputChanged(text: String) {
        _inputText.value = text
    }

    fun sendMessage() {
        val text = _inputText.value.trim()
        if (text.isBlank() || _isThinking.value) return

        _inputText.value = ""

        // Add user message
        val userMessage = ConversationMessage(
            id = UUID.randomUUID().toString(),
            role = MessageRole.USER,
            content = text
        )
        _messages.update { it + userMessage }

        viewModelScope.launch {
            _isThinking.value = true

            // Add placeholder assistant message for streaming
            val assistantMessageId = UUID.randomUUID().toString()
            streamingMessageId = assistantMessageId
            val assistantMessage = ConversationMessage(
                id = assistantMessageId,
                role = MessageRole.ASSISTANT,
                content = ""
            )
            _messages.update { it + assistantMessage }

            // Stream response
            orchestrator.chat(text).collect { event ->
                when (event) {
                    is OrchestratorEvent.TextToken -> {
                        // Append token to streaming message
                        _messages.update { messages ->
                            messages.map { msg ->
                                if (msg.id == assistantMessageId) {
                                    msg.copy(content = msg.content + event.text)
                                } else msg
                            }
                        }
                    }
                    is OrchestratorEvent.AgentsActive -> { /* observed from agentActivities flow */ }
                    is OrchestratorEvent.AgentUpdate -> { /* observed from agentActivities flow */ }
                    is OrchestratorEvent.Complete -> {
                        _isThinking.value = false
                        streamingMessageId = null
                    }
                    is OrchestratorEvent.Error -> {
                        _isThinking.value = false
                        _messages.update { messages ->
                            messages.map { msg ->
                                if (msg.id == assistantMessageId) {
                                    msg.copy(content = "I encountered an error. Please try again.")
                                } else msg
                            }
                        }
                    }
                }
            }
        }
    }

    fun clearConversation() {
        orchestrator.clearHistory()
        _messages.value = emptyList()
    }
}
