package com.example.feature.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.core.ai.ChatTurn
import com.example.core.ai.SecurityAssistantRepository
import com.example.core.common.LocaleHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

sealed interface AiResponseUiState {
    data object Idle : AiResponseUiState
    data object Loading : AiResponseUiState
    data class Streaming(val partialText: String) : AiResponseUiState
    data class Error(val message: String) : AiResponseUiState
}

data class AiChatScreenState(
    val messages: List<ChatTurn> = emptyList(),
    val responseState: AiResponseUiState = AiResponseUiState.Idle,
    val useHighThinking: Boolean = true
)

class AiChatViewModel(
    private val appContext: Context,
    private val aiRepository: SecurityAssistantRepository
) : ViewModel() {

    private fun localizedCtx(): Context = LocaleHelper.wrapContext(appContext)

    private val _uiState = MutableStateFlow(AiChatScreenState())
    val uiState: StateFlow<AiChatScreenState> = _uiState.asStateFlow()

    fun setHighThinking(enabled: Boolean) {
        _uiState.update { it.copy(useHighThinking = enabled) }
    }

    fun sendMessage(prompt: String) {
        val clean = prompt.trim()
        if (clean.isEmpty()) return
        if (_uiState.value.responseState is AiResponseUiState.Loading ||
            _uiState.value.responseState is AiResponseUiState.Streaming
        ) {
            return
        }

        val ctx = localizedCtx()
        val highThinking = _uiState.value.useHighThinking
        val priorHistory = _uiState.value.messages
        val userTurn = ChatTurn(
            id = UUID.randomUUID().toString(),
            role = "user",
            text = clean,
            usedHighThinking = highThinking
        )

        _uiState.update {
            it.copy(
                messages = it.messages + userTurn,
                responseState = AiResponseUiState.Loading
            )
        }

        viewModelScope.launch {
            try {
                var latestText = ""
                aiRepository.streamChatReply(
                    historyTurns = priorHistory,
                    userMessage = clean,
                    useHighThinking = highThinking
                ).collect { accumulated ->
                    latestText = accumulated
                    _uiState.update {
                        it.copy(responseState = AiResponseUiState.Streaming(accumulated))
                    }
                }

                if (latestText.isNotBlank()) {
                    val modelTurn = ChatTurn(
                        id = UUID.randomUUID().toString(),
                        role = "model",
                        text = latestText,
                        usedHighThinking = highThinking
                    )
                    _uiState.update {
                        it.copy(
                            messages = it.messages + modelTurn,
                            responseState = AiResponseUiState.Idle
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(responseState = AiResponseUiState.Error(ctx.getString(R.string.ai_empty_error)))
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI chat timed out", e)
                _uiState.update {
                    it.copy(responseState = AiResponseUiState.Error(ctx.getString(R.string.ai_timeout_error)))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI chat failed", e)
                _uiState.update {
                    it.copy(
                        responseState = AiResponseUiState.Error(
                            e.localizedMessage ?: ctx.getString(R.string.ai_generic_error)
                        )
                    )
                }
            }
        }
    }

    fun clearHistory() {
        _uiState.update {
            AiChatScreenState(useHighThinking = it.useHighThinking)
        }
    }

    fun dismissError() {
        _uiState.update { it.copy(responseState = AiResponseUiState.Idle) }
    }

    class Factory(
        private val appContext: Context,
        private val aiRepository: SecurityAssistantRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AiChatViewModel(appContext.applicationContext, aiRepository) as T
        }
    }

    companion object {
        private const val TAG = "AiChatViewModel"
    }
}
