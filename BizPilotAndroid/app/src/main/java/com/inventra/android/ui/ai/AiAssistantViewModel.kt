package com.inventra.android.ui.ai

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.inventra.android.core.SessionPreferences
import com.inventra.android.core.UserSessionPrefs
import com.inventra.android.data.local.InventraDatabase
import com.inventra.android.data.local.entity.AiMessageEntity
import com.inventra.android.domain.ai.InventraAiEngine
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class AiAssistantViewModel @Inject constructor(
    private val db: InventraDatabase,
    private val aiEngine: InventraAiEngine,
    sessionPreferences: SessionPreferences
) : ViewModel() {

    private var currentPrefs = UserSessionPrefs()

    val messages: StateFlow<List<AiMessageEntity>> = sessionPreferences.prefs
        .flatMapLatest { p ->
            currentPrefs = p
            db.aiDao().getMessages(p.activeOrgId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _isThinking = MutableStateFlow(false)
    val isThinking: StateFlow<Boolean> = _isThinking.asStateFlow()

    fun ask(question: String) {
        val trimmed = question.trim()
        if (trimmed.isBlank()) return
        viewModelScope.launch {
            val orgId = currentPrefs.activeOrgId
            db.aiDao().insertMessage(
                AiMessageEntity(
                    organizationId = orgId,
                    role = "user",
                    content = trimmed
                )
            )
            _isThinking.value = true
            try {
                val reply = aiEngine.analyzeQuestion(orgId, trimmed)
                db.aiDao().insertMessage(
                    AiMessageEntity(
                        organizationId = orgId,
                        role = "assistant",
                        insightTitle = reply.title,
                        content = reply.body
                    )
                )
            } finally {
                _isThinking.value = false
            }
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            db.aiDao().clearMessages(currentPrefs.activeOrgId)
        }
    }
}
