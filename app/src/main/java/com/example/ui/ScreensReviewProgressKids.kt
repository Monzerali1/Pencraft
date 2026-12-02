package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.curriculum.CurriculumCatalog
import com.example.data.firebase.UserUiSettings
import com.example.data.model.AppLanguage
import com.example.data.model.CefrLevel
import com.example.data.model.ChildProfile
import com.example.data.model.ReviewCard
import com.example.data.model.UserProfile
import com.example.domain.ReviewGrade
import com.example.domain.SpacedRepetitionEngine
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassTintedCard
import com.example.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.delay

@Composable
fun SpacedReviewScreen(
    language: AppLanguage,
    cards: List<ReviewCard>,
    onGradeCard: (ReviewCard, ReviewGrade) -> Unit
) {
    val isAr = language == AppLanguage.AR
    val context = LocalContext.current
    val speech = rememberSpeechHelper(context)
    val dueCards = remember(cards) { cards.filter { SpacedRepetitionEngine.isDue(it) } }
    var recallInput by remember { mutableStateOf("") }
    var revealed by remember { mutableStateOf(false) }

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
                text = if (isAr) "المراجعة المتباعدة (FSRS) والقاموس الشخصي" else "FSRS Review & Weak Words Dictionary",
                style = MaterialTheme.typography.headlineSmall
            )

            if (dueCards.isEmpty()) {
                GlassCard {
                    Text(
                        text = if (isAr) "أنجزت جميع بطاقات المراجعة المستحقة الآن!" else "All due FSRS cards completed for now!",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (isAr) "أكمل تدريبات الإملاء أو التلازمات أو اكتب بالمدرب الذكي لإضافة كلمات جديدة تلقائيًا."
                        else "Practice Dictation, Collocations, or AI Coach to automatically sync tricky words here.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            } else {
                val current = dueCards.first()
                GlassCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        AssistChip(onClick = {}, label = { Text("${current.sourceSkill} • ${current.cefrLevel}") })
                        Text(
                            text = if (isAr) "المتبقي: ${dueCards.size}" else "Due: ${dueCards.size}",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = if (isAr) "استدعاء نشط (Active Recall): استمع واكتب الكلمة" else "Active Recall: Listen and spell the term",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${if (isAr) "المعنى:" else "Meaning:"} ${current.meaningAr}",
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = { speech.speak(current.term, slow = false) },
                        modifier = Modifier.testTag("fsrs_listen_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (isAr) "تشغيل النطق" else "Play Audio")
                    }
                    Spacer(Modifier.height(10.dp))

                    OutlinedTextField(
                        value = recallInput,
                        onValueChange = { if (!revealed) recallInput = it },
                        label = { Text(if (isAr) "اكتب الكلمة من ذاكرتك" else "Type from memory") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("fsrs_recall_input")
                    )
                    Spacer(Modifier.height(10.dp))

                    if (!revealed) {
                        Button(
                            onClick = { revealed = true },
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("fsrs_reveal_button")
                        ) {
                            Text(if (isAr) "إظهار الإجابة والتحقق" else "Reveal & Check")
                        }
                    } else {
                        val exactMatch = recallInput.trim().equals(current.term.trim(), ignoreCase = true)
                        GlassTintedCard(
                            containerColor = if (exactMatch) MaterialTheme.colorScheme.tertiaryContainer
                            else MaterialTheme.colorScheme.primaryContainer,
                            alpha = 0.72f
                        ) {
                            if (recallInput.isNotBlank()) {
                                Text(
                                    text = if (exactMatch) {
                                        if (isAr) "تطابق تام! استدعاء ممتاز." else "Exact match! Strong recall."
                                    } else {
                                        if (isAr) "كتابتك: ${recallInput.trim()}" else "Your attempt: ${recallInput.trim()}"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (exactMatch) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error
                                )
                            }
                            Text(current.term, style = MaterialTheme.typography.headlineSmall, fontFamily = JetBrainsMonoFamily)
                            Text(current.phoneticBreakdown, style = MaterialTheme.typography.bodyMedium)
                            if (current.exampleSentence.isNotBlank()) {
                                Text(current.exampleSentence, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = if (isAr) "قيّم مدى تذكرك لتحديد الموعد القادم:" else "Rate recall to schedule next interval:",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            ReviewGrade.entries.forEach { grade ->
                                OutlinedButton(
                                    onClick = {
                                        onGradeCard(current, grade)
                                        recallInput = ""
                                        revealed = false
                                    },
                                    modifier = Modifier.weight(1f).testTag("fsrs_grade_${grade.name}")
                                ) {
                                    Text(if (isAr) grade.labelAr else grade.labelEn, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }

            Text(
                text = if (isAr) "قاموس الكلمات الضعيفة (${cards.count { it.weak }})" else "Weak Words Dictionary (${cards.count { it.weak }})",
                style = MaterialTheme.typography.titleLarge
            )
            cards.take(20).forEach { card ->
                GlassCard(cornerRadius = 18.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(card.term, style = MaterialTheme.typography.titleMedium, fontFamily = JetBrainsMonoFamily)
                            Text("${card.meaningAr} • ${card.phoneticBreakdown}", style = MaterialTheme.typography.bodySmall)
                        }
                        AssistChip(
                            onClick = {},
                            label = {
                                Text(
                                    if (card.weak) (if (isAr) "يحتاج تدريب" else "Weak")
                                    else "${card.intervalDays}d"
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun KidsModeScreen(
    language: AppLanguage,
    childProfiles: List<ChildProfile>,
    onEnsureDefaultChild: () -> Unit,
    onRewardLetter: (ChildProfile, String) -> Unit,
    onExitKidsMode: () -> Unit
) {
    val isAr = language == AppLanguage.AR
    val context = LocalContext.current
    val speech = rememberSpeechHelper(context)
    val deck = CurriculumCatalog.kidsPhonicsDeck
    var cardIdx by remember { mutableIntStateOf(0) }
    val card = deck[cardIdx]
    val activeChild = childProfiles.firstOrNull()
    val sessionMinutes = activeChild?.sessionLimitMinutes?.toInt() ?: 8
    var secondsLeft by remember { mutableIntStateOf(sessionMinutes * 60) }
    var localSessionStars by remember { mutableIntStateOf(0) }

    LaunchedEffect(activeChild == null) {
        if (activeChild == null) {
            onEnsureDefaultChild()
        }
    }

    val strokes = remember(cardIdx) { mutableStateListOf<List<Offset>>() }
    var activeStroke by remember(cardIdx) { mutableStateOf<List<Offset>>(emptyList()) }
    var miniWordGuess by remember(cardIdx) { mutableStateOf("") }
    var miniWordWon by remember(cardIdx) { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (secondsLeft > 0) {
            delay(1000L)
            secondsLeft--
        }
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                AssistChip(
                    onClick = {},
                    leadingIcon = { Icon(Icons.Default.Star, contentDescription = null, tint = MaterialTheme.colorScheme.secondary) },
                    label = { Text("${activeChild?.stars ?: localSessionStars} ⭐ ${activeChild?.nickname ?: (if (isAr) "بطل PenCraft" else "Hero")}") }
                )
                AssistChip(
                    onClick = {},
                    leadingIcon = { Icon(Icons.Default.Timer, contentDescription = null) },
                    label = { Text("${secondsLeft / 60}:${String.format("%02d", secondsLeft % 60)}") }
                )
                OutlinedButton(onClick = onExitKidsMode, modifier = Modifier.testTag("exit_kids_mode_button")) {
                    Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isAr) "للأهل" else "Parents")
                }
            }

            GlassCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_kids_mascot),
                        contentDescription = if (isAr) "البومة قلوم صديقة الأطفال" else "Friendly owl mascot",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(84.dp).clip(RoundedCornerShape(20.dp))
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = if (isAr) "هيا نرسم حرف ${card.letter}! (${cardIdx + 1}/26)" else "Let's trace letter ${card.letter}! (${cardIdx + 1}/26)",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "${card.soundCue} • ${card.word} (${card.wordMeaningAr})",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            GlassCard {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${card.letter}  ${card.lowerCase}",
                        fontSize = 110.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                    )
                    val traceColor = MaterialTheme.colorScheme.primary
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(cardIdx) {
                                detectDragGestures(
                                    onDragStart = { offset -> activeStroke = listOf(offset) },
                                    onDrag = { change, _ ->
                                        change.consume()
                                        activeStroke = activeStroke + change.position
                                    },
                                    onDragEnd = {
                                        if (activeStroke.isNotEmpty()) strokes.add(activeStroke)
                                        activeStroke = emptyList()
                                    }
                                )
                            }
                    ) {
                        (strokes + listOf(activeStroke)).forEach { pts ->
                            if (pts.size > 1) {
                                val p = Path().apply {
                                    moveTo(pts.first().x, pts.first().y)
                                    for (i in 1 until pts.size) lineTo(pts[i].x, pts[i].y)
                                }
                                drawPath(
                                    path = p,
                                    color = traceColor,
                                    style = Stroke(width = 18f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { speech.speak("${card.letter}. ${card.word}. ${card.storyLineEn}", slow = true) },
                        modifier = Modifier.weight(1f).testTag("kids_play_phonics")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (isAr) "اسمع الصوت" else "Hear Sound")
                    }
                    OutlinedButton(onClick = { strokes.clear() }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.CleaningServices, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (isAr) "مسح الرسم" else "Clear")
                    }
                }
            }

            GlassTintedCard(containerColor = MaterialTheme.colorScheme.secondaryContainer, alpha = 0.72f) {
                Text(if (isAr) "قصة قصيرة + لعبة الكلمة:" else "Mini Story + Word Builder:", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text("${card.storyLineEn}\n${card.storyLineAr}", style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = miniWordGuess,
                    onValueChange = {
                        miniWordGuess = it
                        miniWordWon = it.trim().equals(card.word, ignoreCase = true)
                    },
                    label = { Text(if (isAr) "اكتب الكلمة: ${card.word}" else "Type the word: ${card.word}") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("kids_word_input")
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        if (strokes.isNotEmpty() || miniWordWon) {
                            localSessionStars += 3
                            if (activeChild != null) {
                                onRewardLetter(activeChild, card.letter.toString())
                            }
                        }
                        cardIdx = (cardIdx + 1) % deck.size
                    },
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("kids_next_card")
                ) {
                    Text(if (isAr) "اجمع النجوم وانتقل للحرف التالي ⭐" else "Collect Stars & Next Letter ⭐")
                }
            }
        }
    }
}

@Composable
fun ProgressAndSettingsScreen(
    language: AppLanguage,
    settings: UserUiSettings,
    profile: UserProfile,
    childProfiles: List<ChildProfile>,
    isCloudSynced: Boolean,
    onToggleLanguage: (AppLanguage) -> Unit,
    onToggleDarkTheme: (Boolean) -> Unit,
    onToggleDyslexiaFont: (Boolean) -> Unit,
    onToggleHighContrast: (Boolean) -> Unit,
    onAddChildProfile: (nickname: String, age: Int, limitMinutes: Int) -> Unit,
    onOpenKidsMode: () -> Unit,
    onOpenAccountCenter: () -> Unit,
    onConnectGoogleAccount: () -> Unit,
    onSignOut: () -> Unit
) {
    val isAr = language == AppLanguage.AR
    var newChildName by remember { mutableStateOf("") }
    var newChildAge by remember { mutableIntStateOf(6) }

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
                text = if (isAr) "التقدم، الإتاحة، والحساب" else "Progress, Accessibility & Account",
                style = MaterialTheme.typography.headlineSmall
            )

            GlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(profile.displayName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(
                            text = "${if (isAr) "المستوى الحالي:" else "Current CEFR:"} ${CefrLevel.fromRaw(profile.cefrLevel).code} • ${profile.xp} XP",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "${if (isAr) "الوحدات المتقنة:" else "Mastered Units:"} ${profile.completedLessonIds.size}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    OutlinedButton(
                        onClick = onOpenAccountCenter,
                        modifier = Modifier.testTag("settings_account_center_btn")
                    ) {
                        Icon(Icons.Default.AccountCircle, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (isAr) "تبديل / تسجيل" else "Switch / Register")
                    }
                }
            }

            // Accessibility & Display Settings
            GlassCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.AccessibilityNew, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(if (isAr) "اللغة وإمكانية الوصول" else "Language & Accessibility", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(8.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Language, contentDescription = null)
                        Text(if (isAr) "واجهة عربية (RTL)" else "Arabic RTL Interface")
                    }
                    Switch(
                        checked = settings.language == AppLanguage.AR,
                        onCheckedChange = { onToggleLanguage(if (it) AppLanguage.AR else AppLanguage.EN) },
                        modifier = Modifier.testTag("setting_language_switch")
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.DarkMode, contentDescription = null)
                        Text(if (isAr) "الوضع الداكن الزجاجي" else "Glass Dark Theme")
                    }
                    Switch(
                        checked = settings.darkTheme,
                        onCheckedChange = onToggleDarkTheme,
                        modifier = Modifier.testTag("setting_dark_switch")
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(if (isAr) "خط مريح لعسر القراءة (Lexend)" else "Dyslexia-Friendly Font (Lexend)")
                    Switch(
                        checked = settings.useDyslexiaFont,
                        onCheckedChange = onToggleDyslexiaFont,
                        modifier = Modifier.testTag("setting_dyslexia_switch")
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(if (isAr) "تباين عالٍ (High Contrast)" else "High Contrast Mode")
                    Switch(
                        checked = settings.highContrast,
                        onCheckedChange = onToggleHighContrast,
                        modifier = Modifier.testTag("setting_contrast_switch")
                    )
                }
            }

            // COPPA/GDPR-K Parental Dashboard
            GlassCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.ChildCare, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                    Text(if (isAr) "لوحة تحكم الأهل (COPPA/GDPR-K)" else "Parental Control Dashboard", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    childProfiles.forEach { child ->
                        GlassTintedCard(containerColor = MaterialTheme.colorScheme.surfaceVariant, alpha = 0.72f) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("${child.nickname} (${child.ageYears} ${if (isAr) "سنوات" else "yrs"})", fontWeight = FontWeight.Bold)
                                    Text("⭐ ${child.stars} • ${child.masteredLetters.size} ${if (isAr) "حروف" else "letters"} • ${child.sessionLimitMinutes}m")
                                }
                                Button(onClick = onOpenKidsMode) {
                                    Text(if (isAr) "تشغيل" else "Launch")
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = newChildName,
                    onValueChange = { newChildName = it },
                    label = { Text(if (isAr) "اسم الطفل (٣–٩ سنوات)" else "Child nickname (ages 3–9)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(4, 6, 8).forEach { age ->
                        FilterChip(
                            selected = newChildAge == age,
                            onClick = { newChildAge = age },
                            label = { Text("$age ${if (isAr) "سنوات" else "yrs"}") }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        if (newChildName.isNotBlank()) {
                            onAddChildProfile(newChildName, newChildAge, 10)
                            newChildName = ""
                        }
                    },
                    enabled = newChildName.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(if (isAr) "إضافة ملف طفل آمن" else "Add Safe Child Profile")
                }
            }

            // Optional Cloud Sync Card
            GlassCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        imageVector = if (isCloudSynced) Icons.Default.CloudDone else Icons.Default.CloudSync,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = if (isAr) "الحفظ والمزامنة السحابية (اختياري)" else "Storage & Cloud Sync (Optional)",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (isCloudSynced) {
                        if (isAr) "تم ربط حسابك بالمزامنة السحابية لحفظ تقدمك عبر الأجهزة."
                        else "Your account is connected to Cloud Sync across devices."
                    } else {
                        if (isAr) "حسابك وتقدمك محفوظان محليًا بقاعدة البيانات بدون أي تحقق أو تسجيل إلزامي."
                        else "Your account and progress are stored in the local database with zero forced verification."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                if (isCloudSynced) {
                    OutlinedButton(
                        onClick = onSignOut,
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("sign_out_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (isAr) "فصل المزامنة والعودة للوضع المحلي" else "Disconnect to Local Mode")
                    }
                } else {
                    OutlinedButton(
                        onClick = onConnectGoogleAccount,
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("connect_google_button")
                    ) {
                        Icon(Icons.Default.CloudSync, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (isAr) "ربط حساب Google للمزامنة (اختياري)" else "Connect Google for Cloud Sync (Optional)")
                    }
                }
            }
        }
    }
}
