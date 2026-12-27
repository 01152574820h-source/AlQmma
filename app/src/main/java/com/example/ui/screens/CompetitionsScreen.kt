package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.UiState
import com.example.data.Competition
import com.example.data.CompetitionRanking
import com.example.data.CompetitionStatus
import com.example.data.Grade
import com.example.data.GradeScope
import com.example.data.UserProfile
import com.example.ui.components.AlQimmaBadge
import com.example.ui.components.AlQimmaCard
import com.example.ui.components.AlQimmaEmptyState
import com.example.ui.components.AlQimmaErrorState
import com.example.ui.components.AlQimmaGradientButton
import com.example.ui.components.AlQimmaLoadingBox
import com.example.ui.theme.QimmaElectric
import com.example.ui.theme.QimmaGold
import com.example.ui.theme.QimmaPrimary
import com.example.ui.theme.QimmaPrimaryDeep
import com.example.ui.theme.StatusDangerDark
import com.example.ui.theme.StatusSuccessDark
import com.example.ui.theme.StatusWarningDark
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompetitionsScreen(
    profile: UserProfile?,
    competitionsState: UiState<List<Competition>>,
    rankingsState: UiState<List<CompetitionRanking>>,
    onSelectCompetitionForRankings: (String?) -> Unit,
    onSubmitCompetition: (Competition, String, Grade, Int, Int, Int, (CompetitionRanking?) -> Unit) -> Unit,
    onBack: () -> Unit,
) {
    var activeCompetition by remember { mutableStateOf<Competition?>(null) }
    var rankingsSheetComp by remember { mutableStateOf<Competition?>(null) }
    var selectedSubject by remember { mutableStateOf("الكل") }
    var filterMyGrade by remember { mutableStateOf(false) }

    if (activeCompetition != null) {
        val comp = activeCompetition!!
        CompetitionRunnerScreen(
            competition = comp,
            profile = profile,
            rankingsState = rankingsState,
            onBack = {
                activeCompetition = null
                onSelectCompetitionForRankings(null)
            },
            onSubmit = { score, total, timeSec, cb ->
                onSubmitCompetition(
                    comp,
                    profile?.displayName ?: "بطل القمة",
                    profile?.gradeEnum ?: Grade.THIRD,
                    score,
                    total,
                    timeSec,
                    cb,
                )
            },
        )
        return
    }

    BackHandler(onBack = onBack)

    val allComps = (competitionsState as? UiState.Success)?.data.orEmpty()
    val subjects = remember(allComps) { listOf("الكل") + allComps.map { it.subject }.distinct().sorted() }
    val userGrade = profile?.gradeEnum

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("المسابقات والتحديات", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "نافس طلاب مصر بسرعة ودقة وارفع ترتيبك!",
                        style = MaterialTheme.typography.labelSmall,
                        color = QimmaGold,
                    )
                }
            }
        }

        // Hero Banner
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Brush.horizontalGradient(listOf(QimmaPrimary, QimmaPrimaryDeep)))
                .padding(18.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(QimmaGold.copy(0.22f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = QimmaGold, modifier = Modifier.size(30.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "نظام النقاط الذكي",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        "40 نقطة لكل إجابة صحيحة + بونص السرعة + 80 نقطة للدرجة النهائية!",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(0.88f),
                    )
                }
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                FilterChip(
                    selected = filterMyGrade,
                    onClick = { filterMyGrade = !filterMyGrade },
                    label = { Text(if (filterMyGrade) "صفي فقط ✓" else "كل الصفوف") },
                    modifier = Modifier.heightIn(min = 48.dp),
                )
            }
            items(subjects) { subj ->
                FilterChip(
                    selected = selectedSubject == subj,
                    onClick = { selectedSubject = subj },
                    label = { Text(subj) },
                    modifier = Modifier.heightIn(min = 48.dp),
                )
            }
        }

        when (competitionsState) {
            is UiState.Loading -> AlQimmaLoadingBox("جاري تحميل البطولات...")
            is UiState.Error -> Box(Modifier.padding(16.dp)) { AlQimmaErrorState(competitionsState.message) }
            is UiState.Success -> {
                val filtered = allComps.filter { comp ->
                    val subjMatch = selectedSubject == "الكل" || comp.subject == selectedSubject
                    val gradeMatch = !filterMyGrade || comp.gradeScopeEnum == GradeScope.ALL ||
                        (userGrade != null && comp.grade == userGrade.name)
                    subjMatch && gradeMatch
                }
                if (filtered.isEmpty()) {
                    Box(Modifier.padding(16.dp)) {
                        AlQimmaEmptyState(
                            title = "لا توجد مسابقات مطابقة حالياً",
                            message = "جرّب إلغاء التصفية أو انتظر إطلاق بطولة جديدة من إدارة القمة.",
                            icon = Icons.Rounded.EmojiEvents,
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(filtered, key = { it.id }) { comp ->
                            val statusColor = when (comp.statusEnum) {
                                CompetitionStatus.ACTIVE -> StatusSuccessDark
                                CompetitionStatus.UPCOMING -> StatusWarningDark
                                CompetitionStatus.ENDED -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            AlQimmaCard(
                                borderColor = if (comp.statusEnum == CompetitionStatus.ACTIVE) QimmaGold.copy(0.45f)
                                else MaterialTheme.colorScheme.outlineVariant,
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        AlQimmaBadge(text = comp.subject)
                                        AlQimmaBadge(
                                            text = comp.statusEnum.labelAr,
                                            containerColor = statusColor.copy(0.18f),
                                            contentColor = statusColor,
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Icon(Icons.Rounded.Groups, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text("${comp.participantCount}", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                                Text(comp.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "الجائزة: ${comp.prizeBadge}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = QimmaGold,
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "${comp.questionCount} سؤال • ${comp.durationMinutes} دقائق • ${comp.gradeScopeEnum.labelAr}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Spacer(Modifier.height(12.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    AlQimmaGradientButton(
                                        text = if (comp.statusEnum == CompetitionStatus.ACTIVE) "ادخل التحدي" else "استعرض",
                                        icon = Icons.Rounded.Bolt,
                                        goldAccent = comp.statusEnum == CompetitionStatus.ACTIVE,
                                        enabled = comp.questions.isNotEmpty() && comp.statusEnum == CompetitionStatus.ACTIVE,
                                        onClick = {
                                            onSelectCompetitionForRankings(comp.id)
                                            activeCompetition = comp
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("start_competition_${comp.id}"),
                                    )
                                    OutlinedButton(
                                        onClick = {
                                            onSelectCompetitionForRankings(comp.id)
                                            rankingsSheetComp = comp
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.heightIn(min = 50.dp),
                                    ) {
                                        Icon(Icons.Rounded.Leaderboard, contentDescription = "الترتيب", modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("الترتيب")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (rankingsSheetComp != null) {
        ModalBottomSheet(
            onDismissRequest = { rankingsSheetComp = null },
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("ترتيب الأبطال — ${rankingsSheetComp!!.title}", style = MaterialTheme.typography.titleLarge)
                when (rankingsState) {
                    is UiState.Loading -> AlQimmaLoadingBox("جاري تحميل الترتيب...")
                    is UiState.Error -> AlQimmaErrorState(rankingsState.message)
                    is UiState.Success -> {
                        if (rankingsState.data.isEmpty()) {
                            AlQimmaEmptyState(
                                title = "كن أول بطل يسجل نتيجة!",
                                message = "ادخل التحدي الآن وتصدر القائمة.",
                                icon = Icons.Rounded.EmojiEvents,
                            )
                        } else {
                            rankingsState.data.take(15).forEachIndexed { idx, r ->
                                CompetitionRankRow(rank = idx + 1, item = r, isMe = r.userId == profile?.userId)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun CompetitionRunnerScreen(
    competition: Competition,
    profile: UserProfile?,
    rankingsState: UiState<List<CompetitionRanking>>,
    onBack: () -> Unit,
    onSubmit: (Int, Int, Int, (CompetitionRanking?) -> Unit) -> Unit,
) {
    BackHandler(onBack = onBack)
    val questions = competition.questions
    val totalDurationSec = (competition.durationMinutes.toInt() * 60).coerceAtLeast(30)
    var remainingSec by remember(competition.id) { mutableIntStateOf(totalDurationSec) }
    val selectedAnswers = remember(competition.id) { mutableStateMapOf<Int, Int>() }
    var submitted by remember(competition.id) { mutableStateOf(false) }
    var resultRanking by remember(competition.id) { mutableStateOf<CompetitionRanking?>(null) }

    fun doSubmit() {
        if (submitted) return
        submitted = true
        val score = questions.indices.count { i ->
            selectedAnswers[i] == questions[i].correctIndex.toInt()
        }
        val elapsed = (totalDurationSec - remainingSec).coerceAtLeast(1)
        onSubmit(score, questions.size, elapsed) { rank ->
            resultRanking = rank
        }
    }

    LaunchedEffect(competition.id, submitted) {
        while (!submitted && remainingSec > 0) {
            delay(1000L)
            remainingSec -= 1
        }
        if (!submitted && remainingSec <= 0) {
            doSubmit()
        }
    }

    val mins = remainingSec / 60
    val secs = remainingSec % 60
    val timerColor = when {
        remainingSec <= 30 -> StatusDangerDark
        remainingSec <= 60 -> StatusWarningDark
        else -> QimmaGold
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(competition.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        "${selectedAnswers.size} من ${questions.size} تمت الإجابة عنها",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(100.dp),
                    color = timerColor.copy(0.18f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(Icons.Rounded.Timer, contentDescription = "الوقت المتبقي", tint = timerColor, modifier = Modifier.size(16.dp))
                        Text(
                            text = "%02d:%02d".format(mins, secs),
                            style = MaterialTheme.typography.labelLarge,
                            color = timerColor,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
        LinearProgressIndicator(
            progress = { if (totalDurationSec == 0) 0f else remainingSec.toFloat() / totalDurationSec.toFloat() },
            modifier = Modifier.fillMaxWidth(),
            color = timerColor,
        )

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (submitted) {
                item {
                    val rank = resultRanking
                    AlQimmaCard(borderColor = QimmaGold.copy(0.6f)) {
                        Text("انتهى التحدي!", style = MaterialTheme.typography.titleLarge, color = QimmaGold)
                        Spacer(Modifier.height(6.dp))
                        if (rank != null) {
                            Text(
                                "نقاطك: ${rank.pointsEarned} نقطة • النتيجة: ${rank.score}/${rank.totalQuestions} (${rank.percent}%) • الزمن: ${rank.timeTakenSec} ثانية",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        } else {
                            Text("جاري حفظ ترتيبك على لوحة المسابقة...", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                val liveRankings = (rankingsState as? UiState.Success)?.data.orEmpty()
                if (liveRankings.isNotEmpty()) {
                    item {
                        Text("الترتيب المباشر للمسابقة", style = MaterialTheme.typography.titleMedium)
                    }
                    itemsIndexed(liveRankings.take(10), key = { _, r -> r.userId }) { idx, r ->
                        CompetitionRankRow(rank = idx + 1, item = r, isMe = r.userId == profile?.userId)
                    }
                }
            }

            items(questions.indices.toList()) { qIdx ->
                val q = questions[qIdx]
                val chosen = selectedAnswers[qIdx]
                AlQimmaCard {
                    Text("سؤال ${qIdx + 1}: ${q.text}", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(10.dp))
                    q.options.forEachIndexed { oIdx, option ->
                        val isChosen = chosen == oIdx
                        val isCorrect = oIdx == q.correctIndex.toInt()
                        val borderCol = when {
                            submitted && isCorrect -> StatusSuccessDark
                            submitted && isChosen && !isCorrect -> StatusDangerDark
                            isChosen -> QimmaPrimary
                            else -> MaterialTheme.colorScheme.outlineVariant
                        }
                        Surface(
                            onClick = { if (!submitted) selectedAnswers[qIdx] = oIdx },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, borderCol),
                            color = borderCol.copy(alpha = if (isChosen || (submitted && isCorrect)) 0.14f else 0f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                                .heightIn(min = 48.dp),
                        ) {
                            Text(option, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(12.dp))
                        }
                    }
                    if (submitted && q.explanation.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text("التفسير: ${q.explanation}", style = MaterialTheme.typography.bodySmall, color = QimmaElectric)
                    }
                }
            }
        }

        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 4.dp) {
            Box(Modifier.padding(16.dp)) {
                if (!submitted) {
                    AlQimmaGradientButton(
                        text = "تسليم المسابقة وحساب النقاط",
                        icon = Icons.Rounded.EmojiEvents,
                        goldAccent = true,
                        onClick = { doSubmit() },
                        enabled = selectedAnswers.isNotEmpty(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("submit_competition_button"),
                    )
                } else {
                    Button(
                        onClick = onBack,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp),
                    ) {
                        Text("العودة إلى المسابقات")
                    }
                }
            }
        }
    }
}

@Composable
private fun CompetitionRankRow(rank: Int, item: CompetitionRanking, isMe: Boolean) {
    val badgeColor = when (rank) {
        1 -> QimmaGold
        2 -> Color(0xFFCBD5E1)
        3 -> Color(0xFFCD7F32)
        else -> QimmaElectric
    }
    AlQimmaCard(
        borderColor = if (isMe) QimmaGold else MaterialTheme.colorScheme.outlineVariant,
        contentPadding = PaddingValues(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(badgeColor.copy(0.2f)),
                contentAlignment = Alignment.Center,
            ) {
                Text("#$rank", style = MaterialTheme.typography.labelLarge, color = badgeColor, fontWeight = FontWeight.Bold)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    if (isMe) "${item.displayName} (أنت)" else item.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "${item.score}/${item.totalQuestions} (${item.percent}%) • ${item.timeTakenSec} ثانية",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            AlQimmaBadge(
                text = "${item.pointsEarned} نقطة",
                containerColor = QimmaGold.copy(0.18f),
                contentColor = QimmaGold,
            )
        }
    }
}
