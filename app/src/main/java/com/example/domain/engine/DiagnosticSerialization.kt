package com.example.domain.engine

import com.example.data.local.AiGeneratedQuizEntity
import com.example.data.local.AdaptiveTaskPromptEntity
import com.example.domain.model.C1QuizItem
import com.example.domain.model.C1SkillDomain
import org.json.JSONObject
import java.security.MessageDigest
import java.util.Locale

internal fun normalizePromptText(value: String): String =
    value.lowercase(Locale.ROOT).replace(Regex("\\s+"), " ").trim()

internal fun quizTemplateVersion(item: C1QuizItem, skill: C1SkillDomain?): String {
    val canonical = listOf(
        normalizePromptText(item.promptDe),
        normalizePromptText(item.contextSnippet),
        normalizePromptText(item.options[item.correctIndex]),
        item.options.map(::normalizePromptText).sorted().joinToString("\n")
    ).joinToString("\n---\n")
    val fingerprint = MessageDigest.getInstance("SHA-256")
        .digest(canonical.toByteArray(Charsets.UTF_8))
        .joinToString("") { byte -> "%02x".format(byte) }
    return "quiz-${skill?.id?.lowercase(Locale.ROOT) ?: "general"}-v1#template=$fingerprint"
}

internal fun AiGeneratedQuizEntity.toVersionPayload(): String = JSONObject().apply {
    put("id", id)
    put("pillarId", pillarId)
    put("difficulty", difficulty)
    put("archetypeId", archetypeId)
    put("promptDe", promptDe)
    put("contextSnippet", contextSnippet)
    put("option0", option0)
    put("option1", option1)
    put("option2", option2)
    put("option3", option3)
    put("correctIndex", correctIndex)
    put("explanationDe", explanationDe)
    put("explanationEn", explanationEn)
    put("trapNote", trapNote)
    put("createdAt", createdAt)
    put("remediationTaskId", remediationTaskId)
    put("remediationStage", remediationStage)
    put("remediationCycle", remediationCycle)
    put("assessedSkillId", assessedSkillId)
    put("sourceResourceTitle", sourceResourceTitle)
    put("sourceResourceUrl", sourceResourceUrl)
    put("generatedContentKey", generatedContentKey)
    put("sourceResourceAccessNote", sourceResourceAccessNote)
}.toString()

internal fun String.toAiGeneratedQuizEntity(): AiGeneratedQuizEntity {
    val json = JSONObject(this)
    fun nullableString(key: String): String? =
        if (!json.has(key) || json.isNull(key)) null else json.getString(key)
    return AiGeneratedQuizEntity(
        id = json.getString("id"),
        pillarId = json.getString("pillarId"),
        difficulty = json.getInt("difficulty"),
        archetypeId = json.getString("archetypeId"),
        promptDe = json.getString("promptDe"),
        contextSnippet = json.getString("contextSnippet"),
        option0 = json.getString("option0"),
        option1 = json.getString("option1"),
        option2 = json.getString("option2"),
        option3 = json.getString("option3"),
        correctIndex = json.getInt("correctIndex"),
        explanationDe = json.getString("explanationDe"),
        explanationEn = json.getString("explanationEn"),
        trapNote = json.getString("trapNote"),
        createdAt = json.getLong("createdAt"),
        remediationTaskId = nullableString("remediationTaskId"),
        remediationStage = nullableString("remediationStage"),
        remediationCycle = if (json.isNull("remediationCycle")) null else json.getInt("remediationCycle"),
        assessedSkillId = nullableString("assessedSkillId"),
        sourceResourceTitle = nullableString("sourceResourceTitle"),
        sourceResourceUrl = nullableString("sourceResourceUrl"),
        generatedContentKey = nullableString("generatedContentKey"),
        sourceResourceAccessNote = nullableString("sourceResourceAccessNote")
    )
}

internal fun AdaptiveTaskPromptEntity.toVersionPayload(): String = JSONObject()
    .put("taskId", taskId)
    .put("stage", stage)
    .put("cycleNumber", cycleNumber)
    .put("promptIndex", promptIndex)
    .put("promptId", promptId)
    .put("skillId", skillId)
    .put("titleDe", titleDe)
    .put("contextDe", contextDe)
    .put("instructionDe", instructionDe)
    .put("targetObjectiveDe", targetObjectiveDe)
    .put("sourceResourceTitle", sourceResourceTitle)
    .put("sourceResourceUrl", sourceResourceUrl)
    .put("sourceResourceAccessNote", sourceResourceAccessNote)
    .put("createdAt", createdAt)
    .toString()

internal fun String.toAdaptiveTaskPromptEntity(): AdaptiveTaskPromptEntity {
    val json = JSONObject(this)
    fun nullableString(key: String): String? =
        if (!json.has(key) || json.isNull(key)) null else json.getString(key)
    return AdaptiveTaskPromptEntity(
        taskId = json.getString("taskId"),
        stage = json.getString("stage"),
        cycleNumber = json.getInt("cycleNumber"),
        promptIndex = json.getInt("promptIndex"),
        promptId = json.getString("promptId"),
        skillId = json.getString("skillId"),
        titleDe = json.getString("titleDe"),
        contextDe = json.getString("contextDe"),
        instructionDe = json.getString("instructionDe"),
        targetObjectiveDe = json.getString("targetObjectiveDe"),
        sourceResourceTitle = nullableString("sourceResourceTitle"),
        sourceResourceUrl = nullableString("sourceResourceUrl"),
        sourceResourceAccessNote = nullableString("sourceResourceAccessNote"),
        createdAt = json.getLong("createdAt")
    )
}
