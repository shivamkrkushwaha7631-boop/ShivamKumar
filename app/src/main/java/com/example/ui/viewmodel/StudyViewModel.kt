package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.api.Content
import com.example.data.api.Part
import com.example.data.local.AppDatabase
import com.example.data.model.Note
import com.example.data.model.SavedRoadmap
import com.example.data.model.Target
import com.example.data.repository.StudyRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ChatMessage(val text: String, val isUser: Boolean, val timestamp: Long = System.currentTimeMillis())

class StudyViewModel(
    application: Application,
    private val repository: StudyRepository
) : AndroidViewModel(application) {

    // --- State Streams from Database ---
    val targets: StateFlow<List<Target>> = repository.allTargets
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val notes: StateFlow<List<Note>> = repository.allNotes
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val roadmaps: StateFlow<List<SavedRoadmap>> = repository.allRoadmaps
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // --- AI Roadmap Planner States ---
    private val _roadmapResult = MutableStateFlow<String?>(null)
    val roadmapResult: StateFlow<String?> = _roadmapResult.asStateFlow()

    private val _isGeneratingRoadmap = MutableStateFlow(false)
    val isGeneratingRoadmap: StateFlow<Boolean> = _isGeneratingRoadmap.asStateFlow()

    // --- Smart Study Chat States ---
    private val _chatMessages = MutableStateFlow<List<ChatMessage>>(
        listOf(
            ChatMessage(
                text = "Hello! I am your Smartstud AI study companion. Founded by King Shivam Maurya to help you study smartly! How can I help you learn today?",
                isUser = false
            )
        )
    )
    val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages.asStateFlow()

    private val _isGeneratingChat = MutableStateFlow(false)
    val isGeneratingChat: StateFlow<Boolean> = _isGeneratingChat.asStateFlow()

    // --- Important Questions States ---
    private val _importantQuestionsResult = MutableStateFlow<String?>(null)
    val importantQuestionsResult: StateFlow<String?> = _importantQuestionsResult.asStateFlow()

    private val _isGeneratingImpQuestions = MutableStateFlow(false)
    val isGeneratingImpQuestions: StateFlow<Boolean> = _isGeneratingImpQuestions.asStateFlow()

    // --- PYQ Explanation States ---
    private val _pyqExplanationResult = MutableStateFlow<String?>(null)
    val pyqExplanationResult: StateFlow<String?> = _pyqExplanationResult.asStateFlow()

    private val _isGeneratingPyq = MutableStateFlow(false)
    val isGeneratingPyq: StateFlow<Boolean> = _isGeneratingPyq.asStateFlow()

    // --- Targets Database Actions ---
    fun addTarget(title: String, timeline: String, category: String, priority: String) {
        viewModelScope.launch {
            repository.insertTarget(
                Target(
                    title = title,
                    timeline = timeline,
                    category = category,
                    priority = priority
                )
            )
        }
    }

    fun toggleTargetCompletion(target: Target) {
        viewModelScope.launch {
            repository.updateTarget(target.copy(isCompleted = !target.isCompleted))
        }
    }

    fun deleteTarget(id: Int) {
        viewModelScope.launch {
            repository.deleteTargetById(id)
        }
    }

    // --- Notes Database Actions ---
    fun addNote(title: String, content: String, subject: String, colorHex: String) {
        viewModelScope.launch {
            repository.insertNote(
                Note(
                    title = title,
                    content = content,
                    subject = subject,
                    colorHex = colorHex
                )
            )
        }
    }

    fun updateNote(note: Note) {
        viewModelScope.launch {
            repository.updateNote(note)
        }
    }

    fun deleteNote(id: Int) {
        viewModelScope.launch {
            repository.deleteNoteById(id)
        }
    }

    // --- Roadmaps Database Actions ---
    fun deleteSavedRoadmap(id: Int) {
        viewModelScope.launch {
            repository.deleteRoadmapById(id)
        }
    }

    // --- AI Roadmap Generator Actions ---
    fun generateRoadmap(topic: String, exam: String) {
        if (topic.isBlank() || exam.isBlank()) return
        _isGeneratingRoadmap.value = true
        _roadmapResult.value = null
        viewModelScope.launch {
            val result = repository.generateStudyRoadmap(topic, exam)
            _roadmapResult.value = result
            _isGeneratingRoadmap.value = false

            // Save this generated roadmap to local history if success
            if (!result.startsWith("Failed") && !result.startsWith("API Key")) {
                repository.insertRoadmap(
                    SavedRoadmap(
                        topic = topic,
                        targetClassOrExam = exam,
                        roadmapJson = result
                    )
                )
            }
        }
    }

    fun setLoadedRoadmap(content: String) {
        _roadmapResult.value = content
    }

    fun clearRoadmapResult() {
        _roadmapResult.value = null
    }

    // --- Smart Study Chat Actions ---
    fun sendChatMessage(text: String) {
        if (text.isBlank()) return
        val userMsg = ChatMessage(text = text, isUser = true)
        _chatMessages.value = _chatMessages.value + userMsg
        _isGeneratingChat.value = true

        viewModelScope.launch {
            // Map our chat messages list to Gemini API Contents representation
            val apiHistory = _chatMessages.value.dropLast(1).map { msg ->
                Content(parts = listOf(Part(text = msg.text)))
            }

            val response = repository.askSmartStudyHelp(apiHistory, text)
            val assistantMsg = ChatMessage(text = response, isUser = false)
            _chatMessages.value = _chatMessages.value + assistantMsg
            _isGeneratingChat.value = false
        }
    }

    fun clearChat() {
        _chatMessages.value = listOf(
            ChatMessage(
                text = "Chat cleared! How can I help you study smartly next?",
                isUser = false
            )
        )
    }

    // --- AI Most Important Questions Actions ---
    fun generateImportantQuestions(syllabusText: String) {
        if (syllabusText.isBlank()) return
        _isGeneratingImpQuestions.value = true
        _importantQuestionsResult.value = null
        viewModelScope.launch {
            val response = repository.getMostImportantQuestions(syllabusText)
            _importantQuestionsResult.value = response
            _isGeneratingImpQuestions.value = false
        }
    }

    fun clearImpQuestions() {
        _importantQuestionsResult.value = null
    }

    // --- AI PYQ Solver Actions ---
    fun explainPYQ(subject: String, question: String) {
        if (question.isBlank() || subject.isBlank()) return
        _isGeneratingPyq.value = true
        _pyqExplanationResult.value = null
        viewModelScope.launch {
            val response = repository.getPYQExplanation(subject, question)
            _pyqExplanationResult.value = response
            _isGeneratingPyq.value = false
        }
    }

    fun clearPyqExplanation() {
        _pyqExplanationResult.value = null
    }

    // --- ViewModel Factory ---
    class Factory(private val application: Application) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(StudyViewModel::class.java)) {
                val db = AppDatabase.getDatabase(application)
                val repository = StudyRepository(db.targetDao(), db.noteDao(), db.roadmapDao())
                return StudyViewModel(application, repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
