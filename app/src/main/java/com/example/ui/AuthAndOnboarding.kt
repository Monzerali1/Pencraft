package com.example.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.example.data.curriculum.CurriculumCatalog
import com.example.data.local.LocalAccountEntity
import com.example.data.model.AgeTrack
import com.example.data.model.AppLanguage
import com.example.data.model.CefrLevel
import com.example.domain.SpacedRepetitionEngine
import com.example.ui.components.GlassBackdrop
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassTintedCard
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {}
) {
    val clientId = try {
        val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
        if (resId != 0 && FirebaseApp.getApps(context).isNotEmpty()) {
            context.getString(resId)
        } else {
            ""
        }
    } catch (_: Exception) {
        ""
    }
    if (clientId.isBlank()) {
        onAuthError("Google Sign-In is not configured in this standalone build.")
        return
    }
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()
    scope.launch {
        try {
            val hostContext: Context = context.findActivity() ?: context
            val cred = credentialManager.getCredential(hostContext, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onAuthError("Unexpected credential type returned.")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            onAuthCancelled()
        } catch (e: NoCredentialException) {
            Log.w("Auth", "No Google account available on device: ${e.message}", e)
            onAuthError("No Google account found on this device.")
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            onAuthError(e.localizedMessage ?: "Sign in failed. Please try again.")
        }
    }
}

fun signOutUser(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state: ${e.message}")
            } finally {
                try {
                    Firebase.auth.signOut()
                } catch (e: Exception) {
                    Log.w("Auth", "Firebase signOut skipped: ${e.message}")
                }
                onSignOutComplete()
            }
        }
    }
}

/**
 * Simple 3-step account registration & instant DB login (zero CAPTCHA, zero phone/identity verification).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AccountCenterScreen(
    language: AppLanguage,
    activeAccountId: String,
    accounts: List<LocalAccountEntity>,
    onBack: () -> Unit,
    onLoginWithUsername: suspend (String) -> Result<LocalAccountEntity>,
    onSelectExistingAccount: (LocalAccountEntity) -> Unit,
    onRegisterNewAccount: suspend (
        username: String,
        displayName: String,
        ageTrack: AgeTrack,
        cefrLevel: CefrLevel,
        dailyGoalMinutes: Int
    ) -> Result<LocalAccountEntity>
) {
    val isAr = language == AppLanguage.AR
    val scope = rememberCoroutineScope()
    var modeTab by remember { mutableIntStateOf(0) } // 0 = Fast Login, 1 = 3-Step Register
    var step by remember { mutableIntStateOf(1) } // 1..3 for Register

    var loginUsername by remember { mutableStateOf("") }
    var regUsername by remember { mutableStateOf("") }
    var regDisplayName by remember { mutableStateOf("") }
    var regAgeTrack by remember { mutableStateOf(AgeTrack.ADULT_PRO) }
    var regCefrLevel by remember { mutableStateOf(CefrLevel.A1) }
    var regGoalMinutes by remember { mutableIntStateOf(15) }
    var feedbackMsg by remember { mutableStateOf<String?>(null) }

    GlassBackdrop(
        modifier = Modifier
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .align(Alignment.TopCenter)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("account_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = if (isAr) "رجوع" else "Back")
                }
                Text(
                    text = if (isAr) "إدارة وتسجيل الحساب السريع" else "Fast Account & Sign-In",
                    style = MaterialTheme.typography.headlineSmall
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = modeTab == 0,
                    onClick = { modeTab = 0; feedbackMsg = null },
                    leadingIcon = { Icon(Icons.AutoMirrored.Filled.Login, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    label = { Text(if (isAr) "دخول مسجّل (فوري)" else "Registered Login") },
                    modifier = Modifier.testTag("account_tab_login")
                )
                FilterChip(
                    selected = modeTab == 1,
                    onClick = { modeTab = 1; step = 1; feedbackMsg = null },
                    leadingIcon = { Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    label = { Text(if (isAr) "تسجيل جديد (٣ خطوات)" else "Register (3 Steps)") },
                    modifier = Modifier.testTag("account_tab_register")
                )
            }

            if (feedbackMsg != null) {
                GlassTintedCard(containerColor = MaterialTheme.colorScheme.error, alpha = 0.16f) {
                    Text(feedbackMsg.orEmpty(), color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.SemiBold)
                }
            }

            if (modeTab == 0) {
                GlassCard {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = if (isAr) "دخول مباشر من قاعدة البيانات" else "Direct Database Sign-In",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = if (isAr) "أدخل اسم المستخدم المسجّل للدخول مباشرة دون أي تحقق هاتف أو صور."
                            else "Enter your registered username to sign in immediately—no CAPTCHA or phone verification.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = loginUsername,
                            onValueChange = { loginUsername = it; feedbackMsg = null },
                            label = { Text(if (isAr) "اسم المستخدم المسجّل" else "Registered Username") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("login_username_input")
                        )
                        Button(
                            onClick = {
                                scope.launch {
                                    val res = onLoginWithUsername(loginUsername)
                                    res.onFailure {
                                        feedbackMsg = if (isAr) "الحساب غير موجود في قاعدة البيانات. يمكنك تسجيله في ٣ خطوات."
                                        else "Account not found in database. Switch to Register (3 steps)."
                                    }
                                }
                            },
                            enabled = loginUsername.trim().length >= 2,
                            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("login_submit_button")
                        ) {
                            Text(if (isAr) "دخول فوري" else "Instant Sign-In")
                        }
                    }
                }

                if (accounts.isNotEmpty()) {
                    Text(
                        text = if (isAr) "الحسابات المسجّلة في قاعدة البيانات (${accounts.size})" else "Registered Accounts (${accounts.size})",
                        style = MaterialTheme.typography.titleMedium
                    )
                    accounts.forEach { acc ->
                        val isActive = acc.accountId == activeAccountId
                        GlassCard(onClick = { onSelectExistingAccount(acc) }) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(acc.displayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "@${acc.username} • ${CefrLevel.fromRaw(acc.cefrLevel).code}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                AssistChip(
                                    onClick = { onSelectExistingAccount(acc) },
                                    label = { Text(if (isActive) (if (isAr) "نشط" else "Active") else (if (isAr) "تبديل" else "Switch")) }
                                )
                            }
                        }
                    }
                }
            } else {
                // 3-step registration wizard
                GlassCard {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        LinearProgressIndicator(
                            progress = { step / 3f },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(8.dp))
                        )
                        Text(
                            text = if (isAr) "الخطوة $step من ٣" else "Step $step of 3",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )

                        when (step) {
                            1 -> {
                                Text(
                                    text = if (isAr) "١. الاسم واسم المستخدم" else "1. Name & Username",
                                    style = MaterialTheme.typography.titleLarge
                                )
                                OutlinedTextField(
                                    value = regDisplayName,
                                    onValueChange = { regDisplayName = it },
                                    label = { Text(if (isAr) "الاسم الكامل" else "Display Name") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("reg_name_input")
                                )
                                OutlinedTextField(
                                    value = regUsername,
                                    onValueChange = { regUsername = it },
                                    label = { Text(if (isAr) "اسم المستخدم (حرفان فأكثر)" else "Username (2+ chars)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("reg_username_input")
                                )
                                Button(
                                    onClick = { step = 2 },
                                    enabled = regUsername.trim().length >= 2,
                                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("reg_next_1")
                                ) {
                                    Text(if (isAr) "التالي" else "Next")
                                }
                            }
                            2 -> {
                                Text(
                                    text = if (isAr) "٢. اختر المسار العمري المناسب" else "2. Choose Your Age Track",
                                    style = MaterialTheme.typography.titleLarge
                                )
                                AgeTrack.entries.forEach { track ->
                                    GlassTintedCard(
                                        containerColor = if (regAgeTrack == track) MaterialTheme.colorScheme.primaryContainer
                                        else MaterialTheme.colorScheme.surfaceVariant,
                                        onClick = { regAgeTrack = track }
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            RadioButton(selected = regAgeTrack == track, onClick = { regAgeTrack = track })
                                            Spacer(Modifier.width(8.dp))
                                            Text(if (isAr) track.labelAr else track.labelEn, style = MaterialTheme.typography.bodyLarge)
                                        }
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedButton(onClick = { step = 1 }, modifier = Modifier.weight(1f)) {
                                        Text(if (isAr) "السابق" else "Back")
                                    }
                                    Button(
                                        onClick = { step = 3 },
                                        modifier = Modifier.weight(1f).testTag("reg_next_2")
                                    ) {
                                        Text(if (isAr) "التالي" else "Next")
                                    }
                                }
                            }
                            else -> {
                                Text(
                                    text = if (isAr) "٣. مستواك الحالي والهدف اليومي" else "3. Starting Level & Daily Goal",
                                    style = MaterialTheme.typography.titleLarge
                                )
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    CefrLevel.entries.forEach { lvl ->
                                        FilterChip(
                                            selected = regCefrLevel == lvl,
                                            onClick = { regCefrLevel = lvl },
                                            label = { Text(lvl.code) }
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(10, 15, 30).forEach { mins ->
                                        FilterChip(
                                            selected = regGoalMinutes == mins,
                                            onClick = { regGoalMinutes = mins },
                                            label = { Text("$mins ${if (isAr) "د/يوم" else "m/day"}") }
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedButton(onClick = { step = 2 }, modifier = Modifier.weight(1f)) {
                                        Text(if (isAr) "السابق" else "Back")
                                    }
                                    Button(
                                        onClick = {
                                            scope.launch {
                                                val res = onRegisterNewAccount(
                                                    regUsername,
                                                    regDisplayName,
                                                    regAgeTrack,
                                                    regCefrLevel,
                                                    regGoalMinutes
                                                )
                                                res.onFailure {
                                                    feedbackMsg = it.localizedMessage ?: "Registration failed"
                                                }
                                            }
                                        },
                                        modifier = Modifier.weight(1f).testTag("reg_finish_button")
                                    ) {
                                        Text(if (isAr) "حفظ والدخول" else "Save & Enter")
                                    }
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
fun PlacementQuizScreen(
    language: AppLanguage,
    onBack: () -> Unit,
    onCompleted: (CefrLevel) -> Unit
) {
    val isAr = language == AppLanguage.AR
    var qIndex by remember { mutableIntStateOf(0) }
    var earnedPoints by remember { mutableIntStateOf(0) }
    var selectedOption by remember { mutableIntStateOf(-1) }
    var showFeedback by remember { mutableStateOf(false) }
    var finished by remember { mutableStateOf(false) }

    val questions = CurriculumCatalog.placementQuestions
    val maxPoints = questions.size * 10

    GlassBackdrop(
        modifier = Modifier
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .align(Alignment.TopCenter)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("placement_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = if (isAr) "رجوع" else "Back")
                }
                Text(
                    text = if (isAr) "اختبار تحديد المستوى التكيفي" else "Adaptive CEFR Placement",
                    style = MaterialTheme.typography.headlineSmall
                )
            }

            if (!finished) {
                val q = questions[qIndex]
                GlassCard {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        LinearProgressIndicator(
                            progress = { (qIndex + 1).toFloat() / questions.size.toFloat() },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(8.dp))
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            FilterChip(
                                selected = true,
                                onClick = {},
                                label = { Text("${q.cefrLevel.code} • ${if (isAr) q.skillTagAr else q.skillTagEn}") }
                            )
                            Text("${qIndex + 1} / ${questions.size}", style = MaterialTheme.typography.labelLarge)
                        }
                        Text(
                            text = if (isAr) q.promptAr else q.promptEn,
                            style = MaterialTheme.typography.titleLarge
                        )

                        q.options.forEachIndexed { idx, opt ->
                            val isSelected = selectedOption == idx
                            Card(
                                onClick = { if (!showFeedback) selectedOption = idx },
                                modifier = Modifier.fillMaxWidth().testTag("placement_opt_$idx"),
                                colors = CardDefaults.cardColors(
                                    containerColor = when {
                                        showFeedback && idx == q.correctIndex -> MaterialTheme.colorScheme.tertiaryContainer
                                        showFeedback && isSelected && idx != q.correctIndex -> MaterialTheme.colorScheme.error.copy(alpha = 0.16f)
                                        isSelected -> MaterialTheme.colorScheme.primaryContainer
                                        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                    }
                                )
                            ) {
                                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                    RadioButton(selected = isSelected, onClick = { if (!showFeedback) selectedOption = idx })
                                    Spacer(Modifier.width(8.dp))
                                    Text(opt, style = MaterialTheme.typography.bodyLarge)
                                }
                            }
                        }

                        if (showFeedback) {
                            GlassTintedCard(containerColor = MaterialTheme.colorScheme.secondaryContainer) {
                                Text(
                                    text = if (isAr) q.explanationAr else q.explanationEn,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }

                        Button(
                            onClick = {
                                if (!showFeedback) {
                                    if (selectedOption == q.correctIndex) earnedPoints += 10
                                    showFeedback = true
                                } else if (qIndex < questions.lastIndex) {
                                    qIndex++
                                    selectedOption = -1
                                    showFeedback = false
                                } else {
                                    finished = true
                                }
                            },
                            enabled = selectedOption >= 0,
                            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("placement_next_button")
                        ) {
                            Text(
                                if (!showFeedback) (if (isAr) "تحقق" else "Check")
                                else if (qIndex < questions.lastIndex) (if (isAr) "التالي" else "Next")
                                else (if (isAr) "عرض النتيجة" else "See Result")
                            )
                        }
                    }
                }
            } else {
                val weightedPct = ((earnedPoints * 100) / maxPoints.coerceAtLeast(1)).coerceIn(0, 100)
                val estimated = SpacedRepetitionEngine.estimateCefrLevel(weightedPct)
                GlassCard {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Default.VerifiedUser, contentDescription = null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = "${estimated.code} — ${if (isAr) estimated.labelAr else estimated.labelEn}",
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(estimated.ieltsRange, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = if (isAr) "النتيجة: $weightedPct% — مسارك الشخصي جاهز من ${estimated.code} حتى C2."
                            else "Score: $weightedPct% — Your mastery path is calibrated from ${estimated.code} to C2.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
                Button(
                    onClick = { onCompleted(estimated) },
                    modifier = Modifier.fillMaxWidth().height(54.dp).testTag("finish_placement_button")
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (isAr) "اعتماد المستوى والمتابعة" else "Save Level & Continue")
                }
            }
        }
    }
}
