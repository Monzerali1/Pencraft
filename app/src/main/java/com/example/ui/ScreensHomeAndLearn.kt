package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.SlowMotionVideo
import androidx.compose.material.icons.filled.Spellcheck
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.curriculum.CollocationUnit
import com.example.data.curriculum.CurriculumCatalog
import com.example.data.curriculum.SpellingItem
import com.example.data.model.AgeTrack
import com.example.data.model.AppLanguage
import com.example.data.model.CefrLevel
import com.example.data.model.UserProfile
import com.example.data.model.WritingEntry
import com.example.domain.SpacedRepetitionEngine
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassTintedCard
import com.example.ui.theme.JetBrainsMonoFamily

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeDashboardScreen(
    language: AppLanguage,
    profile: UserProfile,
    dueCardsCount: Int,
    recentEntries: List<WritingEntry>,
    onNavigateToPractice: (Int) -> Unit,
    onNavigateToWriting: (Boolean) -> Unit,
    onNavigateToReview: () -> Unit,
    onOpenKidsMode: () -> Unit,
    onOpenPlacement: () -> Unit,
    onOpenAccountCenter: () -> Unit,
    onToggleLanguage: () -> Unit
) {
    val isAr = language == AppLanguage.AR
    val cefr = CefrLevel.fromRaw(profile.cefrLevel)
    val track = AgeTrack.fromRaw(profile.ageTrack)

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top Glass Control Row: Fast Account Switch + Language Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                AssistChip(
                    onClick = onOpenAccountCenter,
                    leadingIcon = { Icon(Icons.Default.AccountCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                    label = { Text("${profile.displayName} • ${if (isAr) "الحساب" else "Account"}") },
                    modifier = Modifier.testTag("home_account_chip")
                )
                AssistChip(
                    onClick = onToggleLanguage,
                    leadingIcon = { Icon(Icons.Default.Language, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    label = { Text(if (isAr) "EN" else "العربية") },
                    modifier = Modifier.testTag("home_language_chip")
                )
            }

            // Glassmorphic Hero Card
            GlassCard(cornerRadius = 28.dp) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .clip(RoundedCornerShape(20.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_writing),
                        contentDescription = if (isAr) "بانر PenCraft التعليمي" else "PenCraft learning hero banner",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color.Transparent,
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.72f)
                                    )
                                )
                            )
                    )
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AssistChip(
                            onClick = onOpenPlacement,
                            label = {
                                Text(
                                    "${cefr.code} • ${if (isAr) cefr.labelAr else cefr.labelEn}",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        )
                        AssistChip(
                            onClick = {},
                            leadingIcon = {
                                Icon(
                                    Icons.Default.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                            },
                            label = { Text("${profile.streakDays}d • ${profile.xp} XP") }
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = if (isAr) "مرحبًا ${profile.displayName}!" else "Welcome back, ${profile.displayName}!",
                    style = MaterialTheme.typography.headlineSmall
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${if (isAr) "المسار:" else "Track:"} ${if (isAr) track.labelAr else track.labelEn} • ${cefr.ieltsRange}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isAr) "بوابة الإتقان للانتقال (≥85%)" else "Unit Mastery Gate (≥85%)",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Text(
                        text = "${profile.masteryScore}%",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.tertiary,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { (profile.masteryScore.toFloat() / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(8.dp)),
                    color = MaterialTheme.colorScheme.tertiary
                )
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onOpenPlacement,
                    modifier = Modifier.fillMaxWidth().testTag("home_optional_placement_btn")
                ) {
                    Text(
                        if (!profile.placementCompleted) {
                            if (isAr) "اختبار تحديد المستوى التكيفي (Pre-A1 → C2)" else "Adaptive CEFR Placement Test (Pre-A1 → C2)"
                        } else {
                            if (isAr) "إعادة قياس مستواك (الحالي: ${cefr.code})" else "Re-assess CEFR Level (Current: ${cefr.code})"
                        }
                    )
                }
            }

            // Knowledge Graph Glass Card
            GlassTintedCard(containerColor = MaterialTheme.colorScheme.primaryContainer, alpha = 0.62f) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Psychology, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        text = if (isAr) "المخطط المعرفي المترابط (Knowledge Graph)" else "Unified Knowledge Graph",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (isAr) {
                        "منهج متكامل من الصفر للاحتراف: كل خطأ إملائي أو نحوي يتحول تلقائيًا لبطاقة مراجعة متباعدة (FSRS) وتدريب مخصص."
                    } else {
                        "Zero-to-mastery pipeline: every spelling or grammar slip feeds directly into your FSRS review deck and targeted drills."
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AssistChip(onClick = { onNavigateToPractice(0) }, label = { Text(if (isAr) "١. إملاء (٢٨)" else "1. Spelling (28)") })
                    AssistChip(onClick = { onNavigateToPractice(1) }, label = { Text(if (isAr) "٢. صياغة (١٦)" else "2. Grammar (16)") })
                    AssistChip(onClick = { onNavigateToPractice(2) }, label = { Text(if (isAr) "٣. تلازمات (١٢)" else "3. Chunks (12)") })
                    AssistChip(onClick = { onNavigateToWriting(false) }, label = { Text(if (isAr) "٤. مدرب AI" else "4. AI Coach") })
                    AssistChip(onClick = onNavigateToReview, label = { Text(if (isAr) "٥. مراجعة ($dueCardsCount)" else "5. FSRS ($dueCardsCount)") })
                }
            }

            // Quick Action Grid
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ActionTile(
                    title = if (isAr) "الإملاء والصوتيات" else "Phonics & AWL",
                    subtitle = if (isAr) "٢٨ وحدة + استماع" else "28 Units + Audio",
                    icon = Icons.Default.Spellcheck,
                    modifier = Modifier.weight(1f).testTag("home_spelling_tile"),
                    onClick = { onNavigateToPractice(0) }
                )
                ActionTile(
                    title = if (isAr) "هندسة الجمل" else "Sentence Craft",
                    subtitle = if (isAr) "من Pre-A1 إلى C2" else "Pre-A1 to C2",
                    icon = Icons.Default.EditNote,
                    modifier = Modifier.weight(1f).testTag("home_grammar_tile"),
                    onClick = { onNavigateToPractice(1) }
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ActionTile(
                    title = if (isAr) "محاكاة IELTS/TOEFL" else "IELTS & TOEFL",
                    subtitle = if (isAr) "مؤقت + تقييم فوري" else "Timed Band Prep",
                    icon = Icons.Default.Quiz,
                    modifier = Modifier.weight(1f).testTag("home_exam_tile"),
                    onClick = { onNavigateToWriting(true) }
                )
                ActionTile(
                    title = if (isAr) "عالم الأطفال (٣–٩)" else "Kids Studio (3–9)",
                    subtitle = if (isAr) "٢٦ حرفًا + تتبع وقصص" else "A–Z Trace & Stories",
                    icon = Icons.Default.ChildCare,
                    modifier = Modifier.weight(1f).testTag("home_kids_tile"),
                    onClick = onOpenKidsMode
                )
            }

            // Due Review CTA
            GlassTintedCard(containerColor = MaterialTheme.colorScheme.secondaryContainer, alpha = 0.72f) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isAr) "المراجعة المتباعدة اليومية (FSRS)" else "Daily Spaced Review (FSRS)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isAr) "$dueCardsCount بطاقة مستحقة للاستدعاء النشط" else "$dueCardsCount cards due for active recall",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    Button(onClick = onNavigateToReview, modifier = Modifier.testTag("home_review_cta")) {
                        Text(if (isAr) "راجع الآن" else "Review")
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                }
            }

            if (recentEntries.isNotEmpty()) {
                Text(
                    text = if (isAr) "آخر كتاباتك المحفوظة" else "Recent Writing Journal",
                    style = MaterialTheme.typography.titleLarge
                )
                recentEntries.take(2).forEach { entry ->
                    GlassCard {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(entry.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            if (entry.estimatedBand.isNotBlank()) {
                                AssistChip(onClick = {}, label = { Text(entry.estimatedBand) })
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = entry.draftText.take(120) + if (entry.draftText.length > 120) "..." else "",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionTile(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    GlassCard(onClick = onClick, modifier = modifier, cornerRadius = 22.dp) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
        Spacer(Modifier.height(8.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(subtitle, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PracticeLabScreen(
    language: AppLanguage,
    initialSubTab: Int,
    onSpellingMistake: (SpellingItem) -> Unit,
    onAddCollocationToFsrs: (CollocationUnit) -> Unit,
    onMasteryAchieved: (lessonId: String, score: Int, xp: Long) -> Unit
) {
    val isAr = language == AppLanguage.AR
    var subTab by remember(initialSubTab) { mutableIntStateOf(initialSubTab.coerceIn(0, 3)) }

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
                text = if (isAr) "مختبر الإملاء والصياغة والتلازمات" else "Spelling, Grammar & Chunks Lab",
                style = MaterialTheme.typography.headlineSmall
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = subTab == 0,
                    onClick = { subTab = 0 },
                    label = { Text(if (isAr) "الإملاء (٢٨)" else "Spelling (28)") },
                    modifier = Modifier.testTag("tab_spelling")
                )
                FilterChip(
                    selected = subTab == 1,
                    onClick = { subTab = 1 },
                    label = { Text(if (isAr) "الصياغة (١٦)" else "Grammar (16)") },
                    modifier = Modifier.testTag("tab_grammar")
                )
                FilterChip(
                    selected = subTab == 2,
                    onClick = { subTab = 2 },
                    label = { Text(if (isAr) "التلازمات (١٢)" else "Collocations (12)") },
                    modifier = Modifier.testTag("tab_collocations")
                )
                FilterChip(
                    selected = subTab == 3,
                    onClick = { subTab = 3 },
                    label = { Text(if (isAr) "نماذج Band 5 vs 8" else "Band 5 vs 8 (6)") },
                    modifier = Modifier.testTag("tab_models")
                )
            }

            when (subTab) {
                0 -> SpellingDictationSection(isAr, onSpellingMistake, onMasteryAchieved)
                1 -> GrammarBuilderSection(isAr, onMasteryAchieved)
                2 -> CollocationsSection(isAr, onAddCollocationToFsrs, onMasteryAchieved)
                else -> ModelComparisonSection(isAr)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SpellingDictationSection(
    isAr: Boolean,
    onSpellingMistake: (SpellingItem) -> Unit,
    onMasteryAchieved: (String, Int, Long) -> Unit
) {
    val context = LocalContext.current
    val speech = rememberSpeechHelper(context)
    var levelBand by remember { mutableIntStateOf(0) } // 0=All, 1=Pre-A1..A1, 2=A2..B1, 3=B2..C2
    val units = remember(levelBand) {
        when (levelBand) {
            1 -> CurriculumCatalog.spellingUnits.filter { it.cefrLevel in listOf(CefrLevel.PRE_A1, CefrLevel.A1) }
            2 -> CurriculumCatalog.spellingUnits.filter { it.cefrLevel in listOf(CefrLevel.A2, CefrLevel.B1) }
            3 -> CurriculumCatalog.spellingUnits.filter { it.cefrLevel in listOf(CefrLevel.B2, CefrLevel.C1, CefrLevel.C2) }
            else -> CurriculumCatalog.spellingUnits
        }
    }
    var idx by remember(levelBand) { mutableIntStateOf(0) }
    var userInput by remember(levelBand) { mutableStateOf("") }
    var checked by remember(levelBand) { mutableStateOf(false) }
    var isCorrect by remember(levelBand) { mutableStateOf(false) }
    var correctCount by remember { mutableIntStateOf(0) }
    var attemptsCount by remember { mutableIntStateOf(0) }

    val item = units[idx.coerceIn(0, units.lastIndex)]
    val masteryPct = if (attemptsCount == 0) 0 else ((correctCount * 100) / attemptsCount).coerceIn(0, 100)

    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(
            0 to (if (isAr) "الكل (٢٨)" else "All (28)"),
            1 to "Pre-A1 / A1",
            2 to "A2 / B1",
            3 to "B2 / C1 / C2"
        ).forEach { (bandId, title) ->
            FilterChip(selected = levelBand == bandId, onClick = { levelBand = bandId }, label = { Text(title) })
        }
    }

    GlassCard {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            AssistChip(onClick = {}, label = { Text("${item.cefrLevel.code} • ${idx + 1}/${units.size}") })
            Text(
                text = if (isAr) "الإتقان: $masteryPct% (الهدف ≥85%)" else "Mastery: $masteryPct% (Goal ≥85%)",
                style = MaterialTheme.typography.labelLarge,
                color = if (SpacedRepetitionEngine.meetsMasteryThreshold(masteryPct)) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.secondary
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(text = if (isAr) item.ruleTitleAr else item.ruleTitleEn, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(4.dp))
        Text(
            text = if (isAr) item.ruleNoteAr else item.ruleNoteEn,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(10.dp))

        GlassTintedCard(containerColor = MaterialTheme.colorScheme.surfaceVariant, alpha = 0.72f) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (isAr) "المعنى: ${item.meaningAr}" else "Meaning: ${item.meaningAr}",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Text(
                        text = if (checked) item.phoneticBreakdown else "••• (${item.word.length} ${if (isAr) "حروف" else "letters"})",
                        fontFamily = JetBrainsMonoFamily,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Icon(Icons.Default.GraphicEq, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
        }
        Spacer(Modifier.height(10.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = { speech.speak(item.word, slow = false) },
                modifier = Modifier.weight(1f).testTag("dictation_play_normal")
            ) {
                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(if (isAr) "استمع للكلمة" else "Listen")
            }
            OutlinedButton(
                onClick = { speech.speak(item.word, slow = true) },
                modifier = Modifier.weight(1f).testTag("dictation_play_slow")
            ) {
                Icon(Icons.Default.SlowMotionVideo, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(if (isAr) "نطق بطيء" else "Slow")
            }
        }
        Spacer(Modifier.height(10.dp))

        OutlinedTextField(
            value = userInput,
            onValueChange = { if (!checked) userInput = it },
            label = { Text(if (isAr) "اكتب الكلمة إملائيًا بالإنجليزية" else "Type the English word you hear") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("dictation_input")
        )

        AnimatedVisibility(visible = checked) {
            Column {
                Spacer(Modifier.height(10.dp))
                GlassTintedCard(
                    containerColor = if (isCorrect) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.error,
                    alpha = if (isCorrect) 0.78f else 0.16f
                ) {
                    Text(
                        text = if (isCorrect) {
                            if (isAr) "ممتاز! إملاء دقيق: ${item.word}" else "Exact match: ${item.word}"
                        } else {
                            if (isAr) "الصواب هو: ${item.word} — أُضيفت الكلمة تلقائيًا لقاموس المراجعة (FSRS)."
                            else "Correct spelling: ${item.word} — Added to your FSRS Weak Words deck."
                        },
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(text = item.exampleSentence, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        Button(
            onClick = {
                if (!checked) {
                    attemptsCount++
                    isCorrect = userInput.trim().equals(item.word, ignoreCase = true)
                    if (isCorrect) {
                        correctCount++
                        val newPct = ((correctCount * 100) / attemptsCount).coerceIn(0, 100)
                        onMasteryAchieved(item.id, newPct, 15L)
                    } else {
                        onSpellingMistake(item)
                    }
                    checked = true
                } else {
                    idx = (idx + 1) % units.size
                    userInput = ""
                    checked = false
                }
            },
            enabled = checked || userInput.isNotBlank(),
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("dictation_submit_button")
        ) {
            Text(
                if (!checked) (if (isAr) "تحقق من الإملاء" else "Check Spelling")
                else (if (isAr) "الكلمة التالية" else "Next Word")
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GrammarBuilderSection(
    isAr: Boolean,
    onMasteryAchieved: (String, Int, Long) -> Unit
) {
    var levelBand by remember { mutableIntStateOf(0) }
    val lessons = remember(levelBand) {
        when (levelBand) {
            1 -> CurriculumCatalog.grammarUnits.filter { it.cefrLevel in listOf(CefrLevel.PRE_A1, CefrLevel.A1, CefrLevel.A2) }
            2 -> CurriculumCatalog.grammarUnits.filter { it.cefrLevel in listOf(CefrLevel.B1, CefrLevel.B2) }
            3 -> CurriculumCatalog.grammarUnits.filter { it.cefrLevel in listOf(CefrLevel.C1, CefrLevel.C2) }
            else -> CurriculumCatalog.grammarUnits
        }
    }
    var idx by remember(levelBand) { mutableIntStateOf(0) }
    var selectedOpt by remember(levelBand) { mutableIntStateOf(-1) }
    var drillChecked by remember(levelBand) { mutableStateOf(false) }
    var miniWrite by remember(levelBand) { mutableStateOf("") }
    var writeFeedback by remember(levelBand) { mutableStateOf<String?>(null) }

    val lesson = lessons[idx.coerceIn(0, lessons.lastIndex)]

    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(
            0 to (if (isAr) "الكل (١٦)" else "All (16)"),
            1 to "A1 – A2",
            2 to "B1 – B2",
            3 to "C1 – C2"
        ).forEach { (bandId, title) ->
            FilterChip(selected = levelBand == bandId, onClick = { levelBand = bandId }, label = { Text(title) })
        }
    }

    GlassCard {
        AssistChip(onClick = {}, label = { Text("${lesson.cefrLevel.code} • ${idx + 1}/${lessons.size}") })
        Spacer(Modifier.height(6.dp))
        Text(if (isAr) lesson.titleAr else lesson.titleEn, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(4.dp))
        Text(if (isAr) lesson.ruleAr else lesson.ruleEn, style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(10.dp))

        GlassTintedCard(containerColor = MaterialTheme.colorScheme.primaryContainer, alpha = 0.55f) {
            Text(if (isAr) "نموذج تطبيقي:" else "Model Example:", style = MaterialTheme.typography.labelLarge)
            Text(lesson.exampleEn, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(12.dp))

        Text(if (isAr) lesson.drillPromptAr else lesson.drillPromptEn, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            lesson.drillOptions.forEachIndexed { optIdx, text ->
                Card(
                    onClick = { if (!drillChecked) selectedOpt = optIdx },
                    colors = CardDefaults.cardColors(
                        containerColor = when {
                            drillChecked && optIdx == lesson.correctOption -> MaterialTheme.colorScheme.tertiaryContainer
                            drillChecked && selectedOpt == optIdx -> MaterialTheme.colorScheme.error.copy(alpha = 0.16f)
                            selectedOpt == optIdx -> MaterialTheme.colorScheme.primaryContainer
                            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.58f)
                        }
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = selectedOpt == optIdx, onClick = { if (!drillChecked) selectedOpt = optIdx })
                        Spacer(Modifier.width(6.dp))
                        Text(text, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Button(
            onClick = {
                drillChecked = true
                if (selectedOpt == lesson.correctOption) {
                    onMasteryAchieved(lesson.id, 90, 20L)
                }
            },
            enabled = selectedOpt >= 0 && !drillChecked,
            modifier = Modifier.fillMaxWidth().testTag("grammar_check_drill")
        ) {
            Text(if (isAr) "تحقق من التدريب" else "Check Drill")
        }
        Spacer(Modifier.height(12.dp))

        Text(if (isAr) lesson.writingPromptAr else lesson.writingPromptEn, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(
            value = miniWrite,
            onValueChange = { miniWrite = it },
            label = { Text(if (isAr) "تطبيق كتابي فوري" else "Instant Sentence Application") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth().testTag("grammar_mini_write")
        )

        if (writeFeedback != null) {
            Spacer(Modifier.height(8.dp))
            GlassTintedCard(containerColor = MaterialTheme.colorScheme.tertiaryContainer) {
                Text(writeFeedback.orEmpty(), style = MaterialTheme.typography.bodyMedium)
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = {
                    val trimmed = miniWrite.trim()
                    val hasCapital = trimmed.firstOrNull()?.isUpperCase() == true
                    val hasEndPunct = trimmed.endsWith(".") || trimmed.endsWith("!") || trimmed.endsWith("?")
                    val wordCount = trimmed.split(Regex("\\s+")).count { it.isNotBlank() }
                    writeFeedback = if (wordCount >= 4 && hasCapital && hasEndPunct) {
                        onMasteryAchieved("${lesson.id}_write", 95, 25L)
                        if (isAr) "أحسنت! جملة سليمة تبدأ بحرف كبير وتنتهي بعلامة ترقيم صحيحة."
                        else "Great craft! Proper capitalization, punctuation, and clause structure."
                    } else {
                        if (isAr) "تأكد من كتابة 4 كلمات على الأقل والبدء بحرف كبير والانتهاء بنقطة."
                        else "Make sure you write at least 4 words, start with a capital letter, and end with punctuation."
                    }
                },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (isAr) "فحص الصياغة" else "Check Craft")
            }
            Button(
                onClick = {
                    idx = (idx + 1) % lessons.size
                    selectedOpt = -1
                    drillChecked = false
                    miniWrite = ""
                    writeFeedback = null
                },
                modifier = Modifier.weight(1f)
            ) {
                Text(if (isAr) "المرحلة التالية" else "Next Stage")
            }
        }
    }
}

@Composable
private fun CollocationsSection(
    isAr: Boolean,
    onAddCollocationToFsrs: (CollocationUnit) -> Unit,
    onMasteryAchieved: (String, Int, Long) -> Unit
) {
    val units = CurriculumCatalog.collocationUnits
    var idx by remember { mutableIntStateOf(0) }
    var selectedOpt by remember { mutableIntStateOf(-1) }
    var checked by remember { mutableStateOf(false) }
    var addedToFsrs by remember { mutableStateOf(false) }
    val unit = units[idx]

    GlassCard {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            AssistChip(onClick = {}, label = { Text("${unit.cefrLevel.code} • ${idx + 1}/${units.size}") })
            OutlinedButton(
                onClick = {
                    onAddCollocationToFsrs(unit)
                    addedToFsrs = true
                },
                enabled = !addedToFsrs
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(
                    if (addedToFsrs) (if (isAr) "أُضيف للبطاقات" else "Added to FSRS")
                    else (if (isAr) "أضف لـ FSRS" else "Add to FSRS")
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(unit.phrase, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        Text(unit.meaningAr, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(4.dp))
        Text(
            text = if (isAr) unit.registerNoteAr else unit.registerNoteEn,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))
        GlassTintedCard(containerColor = MaterialTheme.colorScheme.primaryContainer, alpha = 0.5f) {
            Text(unit.exampleSentence, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
        }
        Spacer(Modifier.height(10.dp))
        Text(unit.quizPromptEn, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            unit.quizOptions.forEachIndexed { optIdx, opt ->
                Card(
                    onClick = { if (!checked) selectedOpt = optIdx },
                    colors = CardDefaults.cardColors(
                        containerColor = when {
                            checked && optIdx == unit.correctOption -> MaterialTheme.colorScheme.tertiaryContainer
                            checked && selectedOpt == optIdx -> MaterialTheme.colorScheme.error.copy(alpha = 0.16f)
                            selectedOpt == optIdx -> MaterialTheme.colorScheme.primaryContainer
                            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.58f)
                        }
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = selectedOpt == optIdx, onClick = { if (!checked) selectedOpt = optIdx })
                        Spacer(Modifier.width(6.dp))
                        Text(opt, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Button(
            onClick = {
                if (!checked) {
                    checked = true
                    if (selectedOpt == unit.correctOption) {
                        onMasteryAchieved(unit.id, 90, 20L)
                    } else {
                        onAddCollocationToFsrs(unit)
                    }
                } else {
                    idx = (idx + 1) % units.size
                    selectedOpt = -1
                    checked = false
                    addedToFsrs = false
                }
            },
            enabled = checked || selectedOpt >= 0,
            modifier = Modifier.fillMaxWidth().height(50.dp)
        ) {
            Text(
                if (!checked) (if (isAr) "تحقق من الاختيار" else "Check Collocation")
                else (if (isAr) "التلازم التالي" else "Next Chunk")
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ModelComparisonSection(isAr: Boolean) {
    val samples = CurriculumCatalog.modelComparisons
    var idx by remember { mutableIntStateOf(0) }
    val sample = samples[idx]

    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        samples.forEachIndexed { i, item ->
            FilterChip(
                selected = idx == i,
                onClick = { idx = i },
                label = { Text("${i + 1}. ${if (isAr) item.titleAr.substringBefore(":") else item.titleEn.substringBefore(":")}") }
            )
        }
    }

    GlassCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(if (isAr) sample.titleAr else sample.titleEn, style = MaterialTheme.typography.titleLarge)
        }
        Spacer(Modifier.height(6.dp))
        Text(sample.promptEn, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(10.dp))

        GlassTintedCard(containerColor = MaterialTheme.colorScheme.surfaceVariant, alpha = 0.72f) {
            Text("Band 5.0 / Weak Draft", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.error)
            Spacer(Modifier.height(4.dp))
            Text(sample.band5Text, style = MaterialTheme.typography.bodyMedium)
        }
        Spacer(Modifier.height(10.dp))

        GlassTintedCard(containerColor = MaterialTheme.colorScheme.tertiaryContainer, alpha = 0.72f) {
            Text("Band 8.0+ / Master Model", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.tertiary)
            Spacer(Modifier.height(4.dp))
            Text(sample.band8Text, style = MaterialTheme.typography.bodyMedium)
        }
        Spacer(Modifier.height(12.dp))

        Text(
            text = if (isAr) "لماذا تفوّق النموذج المتقدم؟" else "Why the Master Model Scores Higher:",
            style = MaterialTheme.typography.titleMedium
        )
        Spacer(Modifier.height(6.dp))
        (if (isAr) sample.analysisPointsAr else sample.analysisPointsEn).forEach { point ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 3.dp)) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                Text(point, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
