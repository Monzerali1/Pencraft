package com.example.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.curriculum.CurriculumCatalog
import com.example.data.model.AppLanguage
import com.example.data.model.CefrLevel
import com.example.data.model.WritingEntry
import com.example.data.model.WritingMode
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassTintedCard
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WritingStudioScreen(
    language: AppLanguage,
    cefrLevel: CefrLevel,
    initialExamMode: Boolean,
    aiCoachState: AiCoachUiState,
    savedEntries: List<WritingEntry>,
    onAnalyzeAndSave: (
        title: String,
        mode: WritingMode,
        planNotes: String,
        draftText: String
    ) -> Unit,
    onResetAiState: () -> Unit
) {
    val isAr = language == AppLanguage.AR
    var sectionTab by remember(initialExamMode) { mutableIntStateOf(if (initialExamMode) 1 else 0) }
    val compositionModes = remember {
        listOf(
            WritingMode.JOURNAL,
            WritingMode.FORMAL_EMAIL,
            WritingMode.DESCRIPTIVE_ESSAY,
            WritingMode.ACADEMIC_ESSAY,
            WritingMode.REPORT_CV,
            WritingMode.ACADEMIC_RESEARCH,
            WritingMode.CREATIVE_STORY
        )
    }
    val examModes = remember {
        listOf(
            WritingMode.IELTS_TASK1,
            WritingMode.IELTS_TASK2,
            WritingMode.TOEFL_INTEGRATED,
            WritingMode.TOEFL_DISCUSSION
        )
    }

    var selectedMode by remember(initialExamMode) {
        mutableStateOf(if (initialExamMode) WritingMode.IELTS_TASK2 else WritingMode.JOURNAL)
    }
    var processStep by remember { mutableIntStateOf(0) } // 0=Plan, 1=Draft, 2=Self-Edit, 3=AI Coach
    var titleText by remember { mutableStateOf("") }
    var planNotes by remember { mutableStateOf("") }
    var draftText by remember { mutableStateOf("") }

    var chkThesis by remember { mutableStateOf(false) }
    var chkSpelling by remember { mutableStateOf(false) }
    var chkCohesion by remember { mutableStateOf(false) }

    var timerRunning by remember { mutableStateOf(false) }
    var secondsLeft by remember(selectedMode) { mutableIntStateOf(selectedMode.timerMinutes * 60) }

    LaunchedEffect(timerRunning, secondsLeft) {
        if (timerRunning && secondsLeft > 0) {
            delay(1000L)
            secondsLeft--
        } else if (secondsLeft == 0) {
            timerRunning = false
        }
    }

    val wordCount = remember(draftText) {
        draftText.trim().split(Regex("\\s+")).count { it.isNotBlank() }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = if (isAr) "استوديو الكتابة والمدرب الذكي" else "Writing Studio & AI Coach",
                style = MaterialTheme.typography.headlineSmall
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                FilterChip(
                    selected = sectionTab == 0,
                    onClick = {
                        sectionTab = 0
                        if (selectedMode !in compositionModes) selectedMode = WritingMode.JOURNAL
                        timerRunning = false
                    },
                    label = { Text(if (isAr) "الإنشاء (٧ أنواع)" else "Compose (7)") },
                    modifier = Modifier.testTag("writing_tab_compose")
                )
                FilterChip(
                    selected = sectionTab == 1,
                    onClick = {
                        sectionTab = 1
                        if (selectedMode !in examModes) selectedMode = WritingMode.IELTS_TASK2
                    },
                    label = { Text("IELTS / TOEFL") },
                    modifier = Modifier.testTag("writing_tab_exams")
                )
                FilterChip(
                    selected = sectionTab == 2,
                    onClick = { sectionTab = 2 },
                    label = { Text(if (isAr) "السجل (${savedEntries.size})" else "Saved (${savedEntries.size})") },
                    modifier = Modifier.testTag("writing_tab_history")
                )
            }

            if (sectionTab == 2) {
                if (savedEntries.isEmpty()) {
                    GlassCard {
                        Text(
                            text = if (isAr) "لا توجد كتابات محفوظة بعد. ابدأ مسودتك الأولى وحللها بالمدرب الذكي!" else "No saved drafts yet. Start writing and analyze with AI Coach!",
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                } else {
                    savedEntries.forEach { entry ->
                        GlassCard {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(entry.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                AssistChip(onClick = {}, label = { Text(entry.estimatedBand.ifBlank { entry.mode }) })
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "${entry.wordCount} ${if (isAr) "كلمة" else "words"} • S:${entry.spellingScore}% G:${entry.grammarScore}% C:${entry.cohesionScore}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(entry.draftText, style = MaterialTheme.typography.bodyMedium)
                            if (entry.aiSummary.isNotBlank()) {
                                Spacer(Modifier.height(8.dp))
                                GlassTintedCard(containerColor = MaterialTheme.colorScheme.surfaceVariant, alpha = 0.72f) {
                                    Text(entry.aiSummary, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
                return@Column
            }

            val activeList = if (sectionTab == 1) examModes else compositionModes
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                activeList.forEach { mode ->
                    FilterChip(
                        selected = selectedMode == mode,
                        onClick = {
                            selectedMode = mode
                            timerRunning = false
                            onResetAiState()
                        },
                        label = { Text(if (isAr) mode.labelAr else mode.labelEn) }
                    )
                }
            }

            if (sectionTab == 1) {
                val mins = secondsLeft / 60
                val secs = secondsLeft % 60
                GlassTintedCard(containerColor = MaterialTheme.colorScheme.secondaryContainer, alpha = 0.72f) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.Timer, contentDescription = null)
                            Text(
                                text = String.format("%02d:%02d", mins, secs),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        OutlinedButton(onClick = { timerRunning = !timerRunning }, modifier = Modifier.testTag("exam_timer_toggle")) {
                            Icon(if (timerRunning) Icons.Default.Stop else Icons.Default.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text(if (timerRunning) (if (isAr) "إيقاف" else "Pause") else (if (isAr) "ابدأ المؤقت" else "Start Timer"))
                        }
                    }
                }
            }

            val promptPair = CurriculumCatalog.writingPromptsByMode[selectedMode]
            GlassTintedCard(containerColor = MaterialTheme.colorScheme.primaryContainer, alpha = 0.58f) {
                Text(
                    text = if (isAr) "المطلوب (${selectedMode.targetWords} كلمة تقريبًا):" else "Task Prompt (~${selectedMode.targetWords} words):",
                    style = MaterialTheme.typography.labelLarge
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (isAr) (promptPair?.first ?: "") else (promptPair?.second ?: ""),
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            // 4-Step Process Writing Stepper
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val steps = if (isAr) listOf("١. التخطيط", "٢. المسودة", "٣. المراجعة الذاتية", "٤. المدرب الذكي")
                else listOf("1. Plan", "2. Draft", "3. Self-Edit", "4. AI Coach")
                steps.forEachIndexed { idx, label ->
                    FilterChip(
                        selected = processStep == idx,
                        onClick = { processStep = idx },
                        label = { Text(label) }
                    )
                }
            }

            GlassCard {
                when (processStep) {
                    0 -> {
                        OutlinedTextField(
                            value = titleText,
                            onValueChange = { titleText = it },
                            label = { Text(if (isAr) "عنوان النص" else "Title") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("writing_title_input")
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = planNotes,
                            onValueChange = { planNotes = it },
                            label = { Text(if (isAr) "مخطط الأفكار (Thesis + 2 Arguments)" else "Outline (Thesis + Key Points)") },
                            minLines = 4,
                            modifier = Modifier.fillMaxWidth().testTag("writing_plan_input")
                        )
                        Spacer(Modifier.height(12.dp))
                        Button(onClick = { processStep = 1 }, modifier = Modifier.fillMaxWidth().height(50.dp)) {
                            Text(if (isAr) "الانتقال لكتابة المسودة" else "Proceed to Draft")
                        }
                    }

                    1 -> {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                text = if (isAr) "عدد الكلمات: $wordCount / ${selectedMode.targetWords}" else "Word count: $wordCount / ${selectedMode.targetWords}",
                                style = MaterialTheme.typography.labelLarge
                            )
                            Text(cefrLevel.code, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = draftText,
                            onValueChange = { draftText = it },
                            label = { Text(if (isAr) "اكتب مسودتك بالإنجليزية هنا..." else "Write your English draft here...") },
                            minLines = 7,
                            modifier = Modifier.fillMaxWidth().testTag("writing_draft_input")
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(onClick = { processStep = 2 }, modifier = Modifier.weight(1f).height(50.dp)) {
                                Text(if (isAr) "قائمة التدقيق الذاتي" else "Self-Edit")
                            }
                            Button(
                                onClick = {
                                    processStep = 3
                                    onAnalyzeAndSave(titleText, selectedMode, planNotes, draftText)
                                },
                                modifier = Modifier.weight(1.4f).height(50.dp).testTag("analyze_writing_button")
                            ) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(if (isAr) "تحليل AI وحفظ" else "AI Analyze & Save")
                            }
                        }
                    }

                    2 -> {
                        Text(
                            text = if (isAr) "مرحلة المراجعة والتحرير الذاتي قبل التحكيم:" else "Self-Revision & Editing Checklist:",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = chkThesis, onCheckedChange = { chkThesis = it })
                            Text(if (isAr) "فكرة رئيسية واضحة + جمل داعمة متسلسلة" else "Clear thesis/purpose + logical supporting ideas")
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = chkSpelling, onCheckedChange = { chkSpelling = it })
                            Text(if (isAr) "مراجعة الحروف الكبيرة وعلامات الترقيم وتضعيف الحروف" else "Checked capitalization, punctuation, and tricky spelling")
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = chkCohesion, onCheckedChange = { chkCohesion = it })
                            Text(if (isAr) "توظيف روابط أكاديمية (Moreover, Conversely, Although)" else "Included cohesive transitions and varied clause types")
                        }
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = {
                                processStep = 3
                                onAnalyzeAndSave(titleText, selectedMode, planNotes, draftText)
                            },
                            modifier = Modifier.fillMaxWidth().height(52.dp)
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(if (isAr) "إرسال للمدرب الذكي وحفظ النتيجة" else "Submit to AI Writing Coach")
                        }
                    }

                    else -> {
                        when (aiCoachState) {
                            AiCoachUiState.Idle -> {
                                Button(
                                    onClick = { onAnalyzeAndSave(titleText, selectedMode, planNotes, draftText) },
                                    modifier = Modifier.fillMaxWidth().height(50.dp)
                                ) {
                                    Text(if (isAr) "تشغيل المدرب الذكي" else "Run AI Writing Coach")
                                }
                            }
                            AiCoachUiState.Analyzing -> {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CircularProgressIndicator()
                                    Text(
                                        text = if (isAr) "يحلل المدرب الذكي الإملاء والنحو والترابط ومعايير التقييم..." else "AI Writing Coach is analyzing spelling, grammar, cohesion, and band criteria...",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            }
                            is AiCoachUiState.Error -> {
                                GlassTintedCard(containerColor = MaterialTheme.colorScheme.error, alpha = 0.16f) {
                                    Text(aiCoachState.message, color = MaterialTheme.colorScheme.error)
                                    Spacer(Modifier.height(8.dp))
                                    OutlinedButton(onClick = { processStep = 1 }) {
                                        Text(if (isAr) "العودة للمسودة" else "Back to Draft")
                                    }
                                }
                            }
                            is AiCoachUiState.ResultReady -> {
                                val analysis = aiCoachState.analysis
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(
                                        text = if (isAr) "تقييم المدرب الذكي" else "AI Coach Evaluation",
                                        style = MaterialTheme.typography.titleLarge
                                    )
                                    AssistChip(onClick = {}, label = { Text(analysis.estimatedBand, fontWeight = FontWeight.Bold) })
                                }
                                Spacer(Modifier.height(10.dp))
                                ScoreMeter(if (isAr) "الإملاء" else "Spelling", analysis.spellingScore)
                                Spacer(Modifier.height(6.dp))
                                ScoreMeter(if (isAr) "النحو والصياغة" else "Grammar", analysis.grammarScore)
                                Spacer(Modifier.height(6.dp))
                                ScoreMeter(if (isAr) "الترابط والأسلوب" else "Cohesion", analysis.cohesionScore)
                                Spacer(Modifier.height(10.dp))

                                Text(analysis.summary, style = MaterialTheme.typography.bodyMedium)

                                if (analysis.issues.isNotEmpty()) {
                                    Spacer(Modifier.height(10.dp))
                                    Text(
                                        text = if (isAr) "ملاحظات تفصيلية (دون كتابة النص عنك):" else "Targeted Feedback (Without Rewriting For You):",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        analysis.issues.forEach { issue ->
                                            GlassTintedCard(containerColor = MaterialTheme.colorScheme.surfaceVariant, alpha = 0.7f) {
                                                Text("${issue.category}: \"${issue.originalSnippet}\"", fontWeight = FontWeight.Bold)
                                                Text(issue.explanation, style = MaterialTheme.typography.bodySmall)
                                                Text(
                                                    text = "→ ${issue.suggestion}",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.tertiary,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                    }
                                }

                                if (analysis.suggestedWeakWords.isNotEmpty()) {
                                    Spacer(Modifier.height(10.dp))
                                    GlassTintedCard(containerColor = MaterialTheme.colorScheme.tertiaryContainer, alpha = 0.78f) {
                                        Text(
                                            text = if (isAr) "تمت مزامنة ${analysis.suggestedWeakWords.size} كلمات ضعيفة تلقائيًا إلى المراجعة المتباعدة (FSRS):"
                                            else "Synced ${analysis.suggestedWeakWords.size} weak words directly to FSRS review:",
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                        Text(
                                            text = analysis.suggestedWeakWords.joinToString(" • ") { it.term },
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    }
                                }

                                Spacer(Modifier.height(10.dp))
                                OutlinedButton(onClick = { processStep = 1 }, modifier = Modifier.fillMaxWidth()) {
                                    Text(if (isAr) "تعديل المسودة وإعادة التحليل (Process Writing)" else "Revise Draft & Re-Check")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScoreMeter(label: String, score: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelMedium)
            Text("$score%", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        }
        LinearProgressIndicator(
            progress = { (score / 100f).coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(6.dp))
        )
    }
}
