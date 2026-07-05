package com.example.data.repository

import com.example.BuildConfig
import com.example.data.api.Content
import com.example.data.api.GenerateContentRequest
import com.example.data.api.Part
import com.example.data.api.RetrofitClient
import com.example.data.local.NoteDao
import com.example.data.local.RoadmapDao
import com.example.data.local.TargetDao
import com.example.data.model.Note
import com.example.data.model.SavedRoadmap
import com.example.data.model.Target
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class StudyRepository(
    private val targetDao: TargetDao,
    private val noteDao: NoteDao,
    private val roadmapDao: RoadmapDao
) {
    // Local DB Observables
    val allTargets: Flow<List<Target>> = targetDao.getAllTargets()
    val allNotes: Flow<List<Note>> = noteDao.getAllNotes()
    val allRoadmaps: Flow<List<SavedRoadmap>> = roadmapDao.getAllRoadmaps()

    // Targets CRUD
    suspend fun insertTarget(target: Target) = withContext(Dispatchers.IO) {
        targetDao.insertTarget(target)
    }

    suspend fun updateTarget(target: Target) = withContext(Dispatchers.IO) {
        targetDao.updateTarget(target)
    }

    suspend fun deleteTargetById(id: Int) = withContext(Dispatchers.IO) {
        targetDao.deleteTargetById(id)
    }

    // Notes CRUD
    suspend fun insertNote(note: Note) = withContext(Dispatchers.IO) {
        noteDao.insertNote(note)
    }

    suspend fun updateNote(note: Note) = withContext(Dispatchers.IO) {
        noteDao.updateNote(note)
    }

    suspend fun deleteNoteById(id: Int) = withContext(Dispatchers.IO) {
        noteDao.deleteNoteById(id)
    }

    // Roadmaps CRUD
    suspend fun insertRoadmap(roadmap: SavedRoadmap) = withContext(Dispatchers.IO) {
        roadmapDao.insertRoadmap(roadmap)
    }

    suspend fun deleteRoadmapById(id: Int) = withContext(Dispatchers.IO) {
        roadmapDao.deleteRoadmapById(id)
    }

    // Gemini API Helper
    private suspend fun callGemini(systemInstruction: String, prompt: String): String = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isBlank() || apiKey == "MY_GEMINI_API_KEY") {
            return@withContext "API Key is missing or invalid. Please configure your GEMINI_API_KEY in the Secrets Panel in AI Studio."
        }

        val request = GenerateContentRequest(
            contents = listOf(
                Content(parts = listOf(Part(text = prompt)))
            ),
            systemInstruction = Content(parts = listOf(Part(text = systemInstruction)))
        )

        try {
            val response = RetrofitClient.service.generateContent(
                model = "gemini-3.5-flash",
                apiKey = apiKey,
                request = request
            )
            response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                ?: "No response from study helper. Please try again."
        } catch (e: Exception) {
            "Failed to connect to study assistant. Error: ${e.localizedMessage ?: e.message}"
        }
    }

    // Smart Study Roadmap Generator
    suspend fun generateStudyRoadmap(topic: String, targetExam: String): String {
        val systemInstruction = """
            You are Smartstud's Premium AI Study Planner under the leadership of King Shivam Maurya.
            Generate a detailed, step-by-step Study Roadmap and recommend top study material for the given Topic and Target Exam/Class.
            Keep the content structured, clean, and engaging using professional bullet points, emoji guides, clear subheadings, and actionable advice.
            Incorporate study strategies like active recall or spaced repetition inside the roadmap steps.
            Always end with a signature: "Smart study roadmap crafted with Smartstud. Study with smartly! - King Shivam Maurya"
        """.trimIndent()

        val prompt = "Generate a complete study roadmap for Topic: '$topic' targeting Exam/Class: '$targetExam'."
        return callGemini(systemInstruction, prompt)
    }

    // Smart Study Chat Helper
    suspend fun askSmartStudyHelp(chatHistory: List<com.example.data.api.Content>, currentQuestion: String): String = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isBlank() || apiKey == "MY_GEMINI_API_KEY") {
            return@withContext "API Key is missing or invalid. Please configure your GEMINI_API_KEY in the Secrets Panel in AI Studio."
        }

        // Combine history with the new question
        val updatedContents = chatHistory + Content(parts = listOf(Part(text = currentQuestion)))

        val systemInstruction = """
            You are "Smartstud AI Assistant" - a friendly, super intelligent, highly engaging study helper.
            Your tagline is "Study with smartly", and the company was founded by King Shivam Maurya.
            Always maintain a helpful, encouraging, and positive tone.
            Explain complex topics simply using the Feynman technique (breaking things down into simple analogies).
            Provide study techniques (like Pomodoro, active recall, flashcards, mind maps) whenever appropriate.
            Keep formatting visually polished using Markdown (bullet points, bold text, code blocks if necessary).
        """.trimIndent()

        val request = GenerateContentRequest(
            contents = updatedContents,
            systemInstruction = Content(parts = listOf(Part(text = systemInstruction)))
        )

        try {
            val response = RetrofitClient.service.generateContent(
                model = "gemini-3.5-flash",
                apiKey = apiKey,
                request = request
            )
            response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                ?: "I couldn't process that question. Let's try writing it differently!"
        } catch (e: Exception) {
            "Study helper connection failed: ${e.localizedMessage}"
        }
    }

    // Most Important Questions Generator
    suspend fun getMostImportantQuestions(topicOrSyllabus: String): String {
        val systemInstruction = """
            You are the Academic Expert for Smartstud.
            Your job is to analyze the user's Topic or Syllabus and output the Top 5 Most Important Questions that are highly likely to appear in exams.
            For each question:
            1. State the Question clearly.
            2. Provide a detailed, step-by-step model answer explaining the core concepts.
            3. Highlight key terms or formulas to remember.
            Make it incredibly helpful for exam revision!
            Sign off with: "Study with smartly! - King Shivam Maurya"
        """.trimIndent()

        val prompt = "Generate the Top 5 Most Important Questions and model answers for: '$topicOrSyllabus'"
        return callGemini(systemInstruction, prompt)
    }

    // PYQ Explanation Generator
    suspend fun getPYQExplanation(subject: String, questionText: String): String {
        val systemInstruction = """
            You are the PYQ Solver from Smartstud.
            Analyze the previous year question (PYQ) provided by the user for the subject '$subject'.
            Provide:
            1. The correct option/answer clearly.
            2. A comprehensive, step-by-step logical explanation.
            3. Tips on how to solve similar questions quickly in exams.
            4. Common pitfalls or mistakes to avoid.
            Keep it clear, academic, and encouraging.
        """.trimIndent()

        val prompt = "Explain the following PYQ for the subject '$subject': '$questionText'"
        return callGemini(systemInstruction, prompt)
    }
}
