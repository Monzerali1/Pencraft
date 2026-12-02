package com.example.data.firebase

import android.util.Log
import com.example.data.model.AiWritingAnalysis
import com.example.data.model.AppLanguage
import com.example.data.model.CefrLevel
import com.example.data.model.SuggestedWeakWord
import com.example.data.model.WritingIssue
import com.example.data.model.WritingMode
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

class AiCoachRepository {
    private val analysisSchema = Schema.obj(
        properties = mapOf(
            "overallScore" to Schema.integer(description = "Overall writing score from 0 to 100"),
            "estimatedBand" to Schema.string(description = "Estimated CEFR & IELTS/TOEFL band, e.g. 'Band 6.5 (B2)'"),
            "spellingScore" to Schema.integer(description = "Spelling accuracy score 0-100"),
            "grammarScore" to Schema.integer(description = "Grammar accuracy and range score 0-100"),
            "cohesionScore" to Schema.integer(description = "Cohesion, coherence, and structure score 0-100"),
            "summary" to Schema.string(description = "Constructive feedback summary explaining strengths and areas to improve without rewriting the essay"),
            "nextFocusTip" to Schema.string(description = "Actionable next lesson or skill focus"),
            "issues" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "category" to Schema.enumeration(listOf("SPELLING", "GRAMMAR", "STYLE", "COHESION")),
                        "originalSnippet" to Schema.string(description = "Exact problematic phrase from learner text"),
                        "explanation" to Schema.string(description = "Why this is an issue"),
                        "suggestion" to Schema.string(description = "Suggested fix or alternative without rewriting the whole piece")
                    )
                ),
                description = "Detailed list of specific issues found"
            ),
            "suggestedWeakWords" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "term" to Schema.string(description = "Target English word or phrase to practice"),
                        "phoneticBreakdown" to Schema.string(description = "Syllable or morphological breakdown, e.g. en + vi + ron + ment"),
                        "meaningAr" to Schema.string(description = "Concise Arabic meaning"),
                        "exampleSentence" to Schema.string(description = "Clear English example sentence"),
                        "sourceSkill" to Schema.enumeration(listOf("SPELLING", "GRAMMAR", "WRITING", "VOCAB"))
                    )
                ),
                description = "Words or grammar patterns to add into FSRS spaced repetition"
            )
        )
    )

    private val model by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = analysisSchema
            }
        )
    }

    suspend fun analyzeWriting(
        text: String,
        mode: WritingMode,
        targetCefr: CefrLevel,
        language: AppLanguage,
        planNotes: String
    ): Result<AiWritingAnalysis> {
        return try {
            val firebaseReady = try {
                FirebaseApp.getInstance()
                true
            } catch (_: Exception) {
                false
            }
            if (!firebaseReady) {
                val msg = if (language == AppLanguage.AR) {
                    "المدرب الذكي السحابي غير مفعّل في نسخة APK المستقلة؛ يمكنك متابعة التخطيط والكتابة وقائمة المراجعة الذاتية محليًا."
                } else {
                    "Cloud AI Coach is unavailable in this standalone APK build; continue planning, drafting, and self-editing locally."
                }
                return Result.failure(Exception(msg))
            }
            val feedbackLang = if (language == AppLanguage.AR) {
                "Write explanations, summary, and nextFocusTip in clear Arabic (keeping English examples/terms in English)."
            } else {
                "Write explanations, summary, and nextFocusTip in clear English."
            }
            val prompt = """
                You are PenCraft's expert Applied Linguistics & IELTS/TOEFL Writing Coach.
                Evaluate the learner's English writing below.
                CRITICAL PEDAGOGICAL RULE: Explain each spelling, grammar, style, or cohesion error clearly and suggest specific targeted alternatives, WITHOUT rewriting the entire essay for the learner.
                Also extract 1 to 4 weak words or patterns to add to the learner's Spaced Repetition (FSRS) dictionary.
                $feedbackLang

                Task Mode: ${mode.labelEn} (Target: ${mode.targetWords} words)
                Learner Current CEFR Level: ${targetCefr.code}
                Learner Plan / Outline: ${planNotes.ifBlank { "(none)" }}

                Learner Draft:
                $text
            """.trimIndent()

            val response = withTimeout(60_000L) {
                model.generateContent(prompt)
            }
            val rawJson = response.text ?: throw IllegalStateException("AI Coach returned an empty response.")
            val json = JSONObject(rawJson)

            val issuesArray = json.optJSONArray("issues")
            val issues = buildList {
                if (issuesArray != null) {
                    for (i in 0 until issuesArray.length()) {
                        val item = issuesArray.getJSONObject(i)
                        add(
                            WritingIssue(
                                category = item.optString("category", "GRAMMAR"),
                                originalSnippet = item.optString("originalSnippet", ""),
                                explanation = item.optString("explanation", ""),
                                suggestion = item.optString("suggestion", "")
                            )
                        )
                    }
                }
            }

            val weakArray = json.optJSONArray("suggestedWeakWords")
            val weakWords = buildList {
                if (weakArray != null) {
                    for (i in 0 until weakArray.length()) {
                        val item = weakArray.getJSONObject(i)
                        val term = item.optString("term", "").trim()
                        if (term.isNotEmpty()) {
                            add(
                                SuggestedWeakWord(
                                    term = term,
                                    phoneticBreakdown = item.optString("phoneticBreakdown", term),
                                    meaningAr = item.optString("meaningAr", ""),
                                    exampleSentence = item.optString("exampleSentence", ""),
                                    sourceSkill = item.optString("sourceSkill", "SPELLING")
                                )
                            )
                        }
                    }
                }
            }

            Result.success(
                AiWritingAnalysis(
                    overallScore = json.optInt("overallScore", 70).coerceIn(0, 100),
                    estimatedBand = json.optString("estimatedBand", "Band 6.0 (B2)"),
                    spellingScore = json.optInt("spellingScore", 75).coerceIn(0, 100),
                    grammarScore = json.optInt("grammarScore", 70).coerceIn(0, 100),
                    cohesionScore = json.optInt("cohesionScore", 70).coerceIn(0, 100),
                    summary = json.optString("summary", ""),
                    nextFocusTip = json.optString("nextFocusTip", ""),
                    issues = issues,
                    suggestedWeakWords = weakWords
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI Coach timed out", e)
            Result.failure(Exception("AI Writing Coach timed out after 60 seconds. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI Coach analysis failed", e)
            Result.failure(e)
        }
    }

    private companion object {
        const val TAG = "AiCoachRepository"
    }
}
