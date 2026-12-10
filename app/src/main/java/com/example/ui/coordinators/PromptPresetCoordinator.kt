package com.example.ui.coordinators

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.data.ExamSetPreferences
import com.example.model.FlashcardPromptConfig
import com.example.model.KnowledgePromptConfig
import com.example.model.PromptPreset
import com.example.model.PromptPresetMode
import com.example.model.QuestionPromptConfig
import com.example.model.VocabularyPromptConfig
import com.example.ui.screens.FlashcardPromptState
import com.example.ui.screens.KnowledgePromptState
import com.example.ui.screens.PromptBuilderMode
import com.example.ui.screens.QuestionPromptState
import com.example.ui.screens.VocabularyPromptState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

/**
 * Manages AI Prompt Builder draft states and user-saved prompt presets across all 4 generator modes.
 */
class PromptPresetCoordinator(
    private val appPreferences: ExamSetPreferences
) {
    var promptBuilderMode by mutableStateOf(PromptBuilderMode.QUESTION_SET)

    private val _promptPresets = MutableStateFlow(appPreferences.getPromptPresets())
    val promptPresets: StateFlow<List<PromptPreset>> = _promptPresets.asStateFlow()

    var activeQuestionPresetId by mutableStateOf<String?>(
        appPreferences.getActivePromptPresetId(PromptPresetMode.QUESTION_SET)?.takeIf { savedId ->
            _promptPresets.value.any { it.id == savedId && it.mode == PromptPresetMode.QUESTION_SET }
        }
    )
    var activeKnowledgePresetId by mutableStateOf<String?>(
        appPreferences.getActivePromptPresetId(PromptPresetMode.KNOWLEDGE_SET)?.takeIf { savedId ->
            _promptPresets.value.any { it.id == savedId && it.mode == PromptPresetMode.KNOWLEDGE_SET }
        }
    )
    var activeFlashcardPresetId by mutableStateOf<String?>(
        appPreferences.getActivePromptPresetId(PromptPresetMode.FLASHCARD_SET)?.takeIf { savedId ->
            _promptPresets.value.any { it.id == savedId && it.mode == PromptPresetMode.FLASHCARD_SET }
        }
    )
    var activeVocabularyPresetId by mutableStateOf<String?>(
        appPreferences.getActivePromptPresetId(PromptPresetMode.VOCABULARY)?.takeIf { savedId ->
            _promptPresets.value.any { it.id == savedId && it.mode == PromptPresetMode.VOCABULARY }
        }
    )

    val questionPromptState = QuestionPromptState().apply {
        appPreferences.getQuestionPromptDraft()?.let { applyConfig(it, preserveTopic = false) }
    }
    val knowledgePromptState = KnowledgePromptState().apply {
        appPreferences.getKnowledgePromptDraft()?.let { applyConfig(it, preserveTopic = false) }
    }
    val flashcardPromptState = FlashcardPromptState().apply {
        appPreferences.getFlashcardPromptDraft()?.let { applyConfig(it, preserveTopic = false) }
    }
    val vocabularyPromptState = VocabularyPromptState().apply {
        val draft = appPreferences.getVocabularyPromptDraft()
        if (draft != null) {
            applyConfig(draft, preserveTopic = false)
        } else {
            languageVariant = appPreferences.getPreferredEnglishVariant()
        }
    }

    fun reloadFromPreferences() {
        val freshPresets = appPreferences.getPromptPresets()
        _promptPresets.value = freshPresets
        activeQuestionPresetId = appPreferences.getActivePromptPresetId(PromptPresetMode.QUESTION_SET)?.takeIf { savedId ->
            freshPresets.any { it.id == savedId && it.mode == PromptPresetMode.QUESTION_SET }
        }
        activeKnowledgePresetId = appPreferences.getActivePromptPresetId(PromptPresetMode.KNOWLEDGE_SET)?.takeIf { savedId ->
            freshPresets.any { it.id == savedId && it.mode == PromptPresetMode.KNOWLEDGE_SET }
        }
        activeFlashcardPresetId = appPreferences.getActivePromptPresetId(PromptPresetMode.FLASHCARD_SET)?.takeIf { savedId ->
            freshPresets.any { it.id == savedId && it.mode == PromptPresetMode.FLASHCARD_SET }
        }
        activeVocabularyPresetId = appPreferences.getActivePromptPresetId(PromptPresetMode.VOCABULARY)?.takeIf { savedId ->
            freshPresets.any { it.id == savedId && it.mode == PromptPresetMode.VOCABULARY }
        }
    }

    fun applyDraftsFromPreferences() {
        appPreferences.getQuestionPromptDraft()?.let { questionPromptState.applyConfig(it, preserveTopic = false) }
        appPreferences.getKnowledgePromptDraft()?.let { knowledgePromptState.applyConfig(it, preserveTopic = false) }
        appPreferences.getFlashcardPromptDraft()?.let { flashcardPromptState.applyConfig(it, preserveTopic = false) }
        appPreferences.getVocabularyPromptDraft()?.let { vocabularyPromptState.applyConfig(it, preserveTopic = false) }
    }

    fun getActivePromptPreset(mode: PromptPresetMode): PromptPreset? {
        val id = when (mode) {
            PromptPresetMode.QUESTION_SET -> activeQuestionPresetId
            PromptPresetMode.KNOWLEDGE_SET -> activeKnowledgePresetId
            PromptPresetMode.FLASHCARD_SET -> activeFlashcardPresetId
            PromptPresetMode.VOCABULARY -> activeVocabularyPresetId
        } ?: return null
        return _promptPresets.value.firstOrNull { it.id == id && it.mode == mode }
    }

    fun setActivePromptPresetId(mode: PromptPresetMode, presetId: String?) {
        when (mode) {
            PromptPresetMode.QUESTION_SET -> activeQuestionPresetId = presetId
            PromptPresetMode.KNOWLEDGE_SET -> activeKnowledgePresetId = presetId
            PromptPresetMode.FLASHCARD_SET -> activeFlashcardPresetId = presetId
            PromptPresetMode.VOCABULARY -> activeVocabularyPresetId = presetId
        }
        appPreferences.setActivePromptPresetId(mode, presetId)
    }

    fun persistPromptDraft(mode: PromptPresetMode) {
        when (mode) {
            PromptPresetMode.QUESTION_SET -> appPreferences.saveQuestionPromptDraft(questionPromptState.toConfig())
            PromptPresetMode.KNOWLEDGE_SET -> appPreferences.saveKnowledgePromptDraft(knowledgePromptState.toConfig())
            PromptPresetMode.FLASHCARD_SET -> appPreferences.saveFlashcardPromptDraft(flashcardPromptState.toConfig())
            PromptPresetMode.VOCABULARY -> appPreferences.saveVocabularyPromptDraft(vocabularyPromptState.toConfig())
        }
    }

    fun selectPromptPreset(preset: PromptPreset, applyToMainBuilder: Boolean = true) {
        val now = System.currentTimeMillis()
        val updatedList = _promptPresets.value.map {
            if (it.id == preset.id) it.copy(lastUsedAt = now) else it
        }
        _promptPresets.value = updatedList
        appPreferences.savePromptPresets(updatedList)
        setActivePromptPresetId(preset.mode, preset.id)
        if (applyToMainBuilder) {
            when (preset.mode) {
                PromptPresetMode.QUESTION_SET -> preset.questionConfig?.let {
                    questionPromptState.applyConfig(it, preserveTopic = true)
                    appPreferences.saveQuestionPromptDraft(questionPromptState.toConfig())
                }
                PromptPresetMode.KNOWLEDGE_SET -> preset.knowledgeConfig?.let {
                    knowledgePromptState.applyConfig(it, preserveTopic = true)
                    appPreferences.saveKnowledgePromptDraft(knowledgePromptState.toConfig())
                }
                PromptPresetMode.FLASHCARD_SET -> preset.flashcardConfig?.let {
                    flashcardPromptState.applyConfig(it, preserveTopic = true)
                    appPreferences.saveFlashcardPromptDraft(flashcardPromptState.toConfig())
                }
                PromptPresetMode.VOCABULARY -> preset.vocabularyConfig?.let {
                    vocabularyPromptState.applyConfig(it, preserveTopic = true)
                    appPreferences.saveVocabularyPromptDraft(vocabularyPromptState.toConfig())
                }
            }
        }
    }

    fun saveNewPromptPreset(
        mode: PromptPresetMode,
        rawName: String,
        questionConfig: QuestionPromptConfig? = null,
        knowledgeConfig: KnowledgePromptConfig? = null,
        flashcardConfig: FlashcardPromptConfig? = null,
        vocabularyConfig: VocabularyPromptConfig? = null
    ): PromptPreset {
        val existingNames = _promptPresets.value.filter { it.mode == mode }.map { it.name }
        val resolvedName = PromptPreset.uniqueName(rawName, existingNames)
        val now = System.currentTimeMillis()
        val newPreset = PromptPreset(
            name = resolvedName,
            mode = mode,
            createdAt = now,
            updatedAt = now,
            lastUsedAt = now,
            questionConfig = if (mode == PromptPresetMode.QUESTION_SET) {
                (questionConfig ?: questionPromptState.toConfig()).normalized()
            } else null,
            knowledgeConfig = if (mode == PromptPresetMode.KNOWLEDGE_SET) {
                (knowledgeConfig ?: knowledgePromptState.toConfig()).normalized()
            } else null,
            flashcardConfig = if (mode == PromptPresetMode.FLASHCARD_SET) {
                (flashcardConfig ?: flashcardPromptState.toConfig()).normalized()
            } else null,
            vocabularyConfig = if (mode == PromptPresetMode.VOCABULARY) {
                (vocabularyConfig ?: vocabularyPromptState.toConfig()).normalized()
            } else null
        )
        val updated = _promptPresets.value + newPreset
        _promptPresets.value = updated
        appPreferences.savePromptPresets(updated)
        setActivePromptPresetId(mode, newPreset.id)
        return newPreset
    }

    fun updatePromptPreset(
        presetId: String,
        newName: String? = null,
        questionConfig: QuestionPromptConfig? = null,
        knowledgeConfig: KnowledgePromptConfig? = null,
        flashcardConfig: FlashcardPromptConfig? = null,
        vocabularyConfig: VocabularyPromptConfig? = null
    ) {
        val now = System.currentTimeMillis()
        var targetMode: PromptPresetMode? = null
        val updated = _promptPresets.value.map { existing ->
            if (existing.id != presetId) {
                existing
            } else {
                targetMode = existing.mode
                existing.copy(
                    name = newName?.trim()?.takeIf { it.isNotBlank() } ?: existing.name,
                    updatedAt = now,
                    lastUsedAt = now,
                    questionConfig = if (existing.mode == PromptPresetMode.QUESTION_SET) {
                        (questionConfig ?: existing.questionConfig ?: questionPromptState.toConfig()).normalized()
                    } else existing.questionConfig,
                    knowledgeConfig = if (existing.mode == PromptPresetMode.KNOWLEDGE_SET) {
                        (knowledgeConfig ?: existing.knowledgeConfig ?: knowledgePromptState.toConfig()).normalized()
                    } else existing.knowledgeConfig,
                    flashcardConfig = if (existing.mode == PromptPresetMode.FLASHCARD_SET) {
                        (flashcardConfig ?: existing.flashcardConfig ?: flashcardPromptState.toConfig()).normalized()
                    } else existing.flashcardConfig,
                    vocabularyConfig = if (existing.mode == PromptPresetMode.VOCABULARY) {
                        (vocabularyConfig ?: existing.vocabularyConfig ?: vocabularyPromptState.toConfig()).normalized()
                    } else existing.vocabularyConfig
                )
            }
        }
        _promptPresets.value = updated
        appPreferences.savePromptPresets(updated)
        targetMode?.let { setActivePromptPresetId(it, presetId) }
    }

    fun renamePromptPreset(presetId: String, newName: String) {
        val clean = newName.trim()
        if (clean.isBlank()) return
        val now = System.currentTimeMillis()
        val updated = _promptPresets.value.map { preset ->
            if (preset.id == presetId) preset.copy(name = clean, updatedAt = now) else preset
        }
        _promptPresets.value = updated
        appPreferences.savePromptPresets(updated)
    }

    fun duplicatePromptPreset(presetId: String): PromptPreset? {
        val source = _promptPresets.value.firstOrNull { it.id == presetId } ?: return null
        val existingNames = _promptPresets.value.filter { it.mode == source.mode }.map { it.name }
        val copyName = PromptPreset.uniqueName(source.name, existingNames, suffixWord = "Copy")
        val now = System.currentTimeMillis()
        val duplicated = source.copy(
            id = UUID.randomUUID().toString(),
            name = copyName,
            isPinned = false,
            createdAt = now,
            updatedAt = now,
            lastUsedAt = now
        )
        val updated = _promptPresets.value + duplicated
        _promptPresets.value = updated
        appPreferences.savePromptPresets(updated)
        return duplicated
    }

    fun togglePinPromptPreset(presetId: String) {
        val updated = _promptPresets.value.map { preset ->
            if (preset.id == presetId) preset.copy(isPinned = !preset.isPinned) else preset
        }
        _promptPresets.value = updated
        appPreferences.savePromptPresets(updated)
    }

    fun deletePromptPreset(presetId: String) {
        val target = _promptPresets.value.firstOrNull { it.id == presetId } ?: return
        val updated = _promptPresets.value.filterNot { it.id == presetId }
        _promptPresets.value = updated
        appPreferences.savePromptPresets(updated)
        if (getActivePromptPreset(target.mode) == null) {
            setActivePromptPresetId(target.mode, null)
        }
    }

    fun clearPromptModeState(mode: PromptPresetMode) {
        setActivePromptPresetId(mode, null)
        when (mode) {
            PromptPresetMode.QUESTION_SET -> {
                questionPromptState.reset()
                appPreferences.clearQuestionPromptDraft()
            }
            PromptPresetMode.KNOWLEDGE_SET -> {
                knowledgePromptState.reset()
                appPreferences.clearKnowledgePromptDraft()
            }
            PromptPresetMode.FLASHCARD_SET -> {
                flashcardPromptState.reset()
                appPreferences.clearFlashcardPromptDraft()
            }
            PromptPresetMode.VOCABULARY -> {
                vocabularyPromptState.reset()
                appPreferences.clearVocabularyPromptDraft()
            }
        }
    }
}
