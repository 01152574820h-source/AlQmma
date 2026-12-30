package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.BaccalaureateTrack
import com.example.data.CurriculumFilter
import com.example.data.EducationSystem
import com.example.data.Exam
import com.example.data.Grade
import com.example.data.Lesson
import com.example.data.LibraryItem
import com.example.data.StudyShort
import com.example.data.Track
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentRose
import com.example.ui.theme.QimmaElectric
import com.example.ui.theme.QimmaGold

enum class SearchResultType(val labelAr: String) {
    SUBJECT("مواد"),
    TEACHER("مدرسون"),
    LESSON("دروس"),
    EXAM("امتحانات"),
    LIBRARY("مذكرات"),
    SHORT("ريلز"),
}

data class UnifiedSearchHit(
    val id: String,
    val type: SearchResultType,
    val title: String,
    val subtitle: String,
    val matchesStudentScope: Boolean,
)

object UnifiedSearchEngine {
    fun search(
        query: String,
        lessons: List<Lesson>,
        exams: List<Exam>,
        library: List<LibraryItem>,
        shorts: List<StudyShort>,
        system: EducationSystem,
        grade: Grade,
        track: Track,
        bacTrack: BaccalaureateTrack,
        selectedBacElective: String = "",
        categoryFilter: SearchResultType? = null,
    ): List<UnifiedSearchHit> {
        val q = query.trim().lowercase()
        val hits = mutableListOf<UnifiedSearchHit>()

        fun hitMatches(vararg fields: String): Boolean =
            q.isEmpty() || fields.any { it.lowercase().contains(q) }

        val allowedSubjects = CurriculumFilter.allowedSubjects(system, grade, track, bacTrack, selectedBacElective)

        if (categoryFilter == null || categoryFilter == SearchResultType.SUBJECT) {
            allowedSubjects.filter { hitMatches(it) }.forEach { subj ->
                hits += UnifiedSearchHit(
                    id = "subj_$subj",
                    type = SearchResultType.SUBJECT,
                    title = subj,
                    subtitle = "مادة دراسية مقررة • ${grade.labelAr}",
                    matchesStudentScope = true,
                )
            }
        }

        if (categoryFilter == null || categoryFilter == SearchResultType.TEACHER) {
            val teachers = (lessons.map { it.teacherName to it.subject } +
                library.map { it.teacherName to it.subject } +
                shorts.map { it.teacherName to it.subject })
                .filter { it.first.isNotBlank() }
                .distinctBy { it.first }
            teachers.filter { (t, s) -> hitMatches(t, s) }.forEach { (teacher, subj) ->
                hits += UnifiedSearchHit(
                    id = "teacher_$teacher",
                    type = SearchResultType.TEACHER,
                    title = teacher,
                    subtitle = "مدرس $subj",
                    matchesStudentScope = subj in allowedSubjects,
                )
            }
        }

        if (categoryFilter == null || categoryFilter == SearchResultType.LESSON) {
            lessons.forEach { lesson ->
                if (hitMatches(lesson.title, lesson.subject, lesson.unitName, lesson.teacherName, lesson.summary)) {
                    val inScope = CurriculumFilter.matchesLesson(lesson, system, grade, track, bacTrack, selectedBacElective)
                    hits += UnifiedSearchHit(
                        id = lesson.id,
                        type = SearchResultType.LESSON,
                        title = lesson.title,
                        subtitle = "${lesson.subject} • ${lesson.unitName.ifBlank { "درس" }} • ${lesson.teacherName}",
                        matchesStudentScope = inScope,
                    )
                }
            }
        }

        if (categoryFilter == null || categoryFilter == SearchResultType.EXAM) {
            exams.forEach { exam ->
                if (hitMatches(exam.title, exam.subject, exam.unitName)) {
                    val inScope = CurriculumFilter.matchesExam(exam, system, grade, track, bacTrack, selectedBacElective)
                    hits += UnifiedSearchHit(
                        id = exam.id,
                        type = SearchResultType.EXAM,
                        title = exam.title,
                        subtitle = "${exam.subject} • ${exam.questionCount} سؤال • ${exam.durationMinutes} د",
                        matchesStudentScope = inScope,
                    )
                }
            }
        }

        if (categoryFilter == null || categoryFilter == SearchResultType.LIBRARY) {
            library.forEach { item ->
                if (hitMatches(item.title, item.subject, item.teacherName, item.description)) {
                    val inScope = CurriculumFilter.matchesLibraryItem(item, system, grade, track, bacTrack, selectedBacElective)
                    hits += UnifiedSearchHit(
                        id = item.id,
                        type = SearchResultType.LIBRARY,
                        title = item.title,
                        subtitle = "${item.subject} • ${item.pagesCount} صفحة • ${item.teacherName}",
                        matchesStudentScope = inScope,
                    )
                }
            }
        }

        if (categoryFilter == null || categoryFilter == SearchResultType.SHORT) {
            shorts.forEach { short ->
                if (hitMatches(short.title, short.subject, short.teacherName, short.keyTakeaway, short.description)) {
                    val inScope = CurriculumFilter.matchesShort(short, system, grade, track, bacTrack, selectedBacElective)
                    hits += UnifiedSearchHit(
                        id = short.id,
                        type = SearchResultType.SHORT,
                        title = short.title,
                        subtitle = "${short.subject} • ${short.teacherName} • ${short.durationSec} ث",
                        matchesStudentScope = inScope,
                    )
                }
            }
        }

        // Prioritize results matching the student's grade & track first!
        return hits.sortedByDescending { it.matchesStudentScope }.take(60)
    }
}

@Composable
fun UnifiedSearchDialog(
    lessons: List<Lesson>,
    exams: List<Exam>,
    library: List<LibraryItem>,
    shorts: List<StudyShort>,
    system: EducationSystem,
    grade: Grade,
    track: Track,
    bacTrack: BaccalaureateTrack,
    selectedBacElective: String = "",
    onDismiss: () -> Unit,
    onOpenLearnTab: () -> Unit,
    onOpenExamsTab: () -> Unit,
    onOpenLibraryTab: () -> Unit,
    onOpenShortsTab: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf<SearchResultType?>(null) }
    var onlyMyGrade by remember { mutableStateOf(true) }

    val rawResults = remember(
        query, lessons, exams, library, shorts, system, grade, track, bacTrack, selectedBacElective, selectedType,
    ) {
        UnifiedSearchEngine.search(
            query = query,
            lessons = lessons,
            exams = exams,
            library = library,
            shorts = shorts,
            system = system,
            grade = grade,
            track = track,
            bacTrack = bacTrack,
            selectedBacElective = selectedBacElective,
            categoryFilter = selectedType,
        )
    }

    val results = remember(rawResults, onlyMyGrade) {
        if (onlyMyGrade) rawResults.filter { it.matchesStudentScope } else rawResults
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .statusBarsPadding(),
        ) {
            Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 3.dp) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        IconButton(onClick = onDismiss, modifier = Modifier.testTag("unified_search_back")) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "إغلاق البحث")
                        }
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            placeholder = { Text("ابحث في الدروس، الامتحانات، المذكرات، الريلز، المدرسين...") },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            trailingIcon = {
                                if (query.isNotEmpty()) {
                                    IconButton(onClick = { query = "" }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "مسح")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1f).testTag("unified_search_input"),
                        )
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item {
                            FilterChip(
                                selected = onlyMyGrade,
                                onClick = { onlyMyGrade = !onlyMyGrade },
                                label = { Text("صفي ومساري فقط") },
                                modifier = Modifier.heightIn(min = 48.dp).testTag("search_scope_toggle"),
                            )
                        }
                        item {
                            FilterChip(
                                selected = selectedType == null,
                                onClick = { selectedType = null },
                                label = { Text("الكل (${rawResults.size})") },
                                modifier = Modifier.heightIn(min = 48.dp),
                            )
                        }
                        items(SearchResultType.entries) { type ->
                            FilterChip(
                                selected = selectedType == type,
                                onClick = { selectedType = if (selectedType == type) null else type },
                                label = { Text(type.labelAr) },
                                modifier = Modifier.heightIn(min = 48.dp),
                            )
                        }
                    }
                }
            }

            if (results.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    AlQimmaEmptyState(
                        title = "لا توجد نتائج مطابقة",
                        message = if (onlyMyGrade) "جرّب إيقاف فلتر «صفي ومساري فقط» أو اكتب كلمة أخرى." else "اكتب اسم مادة أو درس أو مدرس أو امتحان.",
                        icon = Icons.Rounded.Search,
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(results, key = { "${it.type.name}_${it.id}" }) { hit ->
                        val (icon, tint) = searchTypeVisual(hit.type)
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(
                                1.dp,
                                if (hit.matchesStudentScope) tint.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outlineVariant,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onDismiss()
                                    when (hit.type) {
                                        SearchResultType.SUBJECT, SearchResultType.TEACHER, SearchResultType.LESSON -> onOpenLearnTab()
                                        SearchResultType.EXAM -> onOpenExamsTab()
                                        SearchResultType.LIBRARY -> onOpenLibraryTab()
                                        SearchResultType.SHORT -> onOpenShortsTab()
                                    }
                                }
                                .testTag("search_hit_${hit.type.name}_${hit.id}"),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier.size(44.dp).background(tint.copy(alpha = 0.16f), RoundedCornerShape(12.dp)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(icon, contentDescription = null, tint = tint)
                                }
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(hit.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(hit.subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                AlQimmaBadge(text = hit.type.labelAr, containerColor = tint.copy(0.16f), contentColor = tint)
                            }
                        }
                    }
                    item { Spacer(Modifier.height(24.dp)) }
                }
            }
        }
    }
}

private fun searchTypeVisual(type: SearchResultType): Pair<ImageVector, Color> = when (type) {
    SearchResultType.SUBJECT -> Icons.AutoMirrored.Rounded.MenuBook to QimmaElectric
    SearchResultType.TEACHER -> Icons.Rounded.Person to QimmaGold
    SearchResultType.LESSON -> Icons.AutoMirrored.Rounded.MenuBook to AccentEmerald
    SearchResultType.EXAM -> Icons.Rounded.Quiz to AccentRose
    SearchResultType.LIBRARY -> Icons.Rounded.PictureAsPdf to AccentCyan
    SearchResultType.SHORT -> Icons.Rounded.VideoLibrary to QimmaGold
}
