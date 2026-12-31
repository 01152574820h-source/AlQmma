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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.BaccalaureateTrack
import com.example.data.EducationSystem
import com.example.data.Grade
import com.example.data.Lesson
import com.example.data.LibraryItem
import com.example.data.StudyShort
import com.example.data.TeacherSummary
import com.example.data.TeachersAggregator
import com.example.data.TeachersStore
import com.example.data.Track
import com.example.ui.components.AlQimmaBadge
import com.example.ui.components.AlQimmaCard
import com.example.ui.components.AlQimmaEmptyState
import com.example.ui.components.AlQimmaSearchBar
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentRose
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.QimmaElectric
import com.example.ui.theme.QimmaGold
import com.example.ui.theme.QimmaPrimary
import com.example.ui.theme.QimmaPrimaryDeep

@Composable
fun TeachersDirectoryScreen(
    lessons: List<Lesson>,
    library: List<LibraryItem>,
    shorts: List<StudyShort>,
    accountKey: String,
    system: EducationSystem,
    grade: Grade?,
    track: Track?,
    bacTrack: BaccalaureateTrack,
    selectedBacElective: String,
    initialTeacherName: String? = null,
    onOpenLesson: (Lesson) -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenShorts: () -> Unit,
    onBack: () -> Unit,
    onNotify: (String) -> Unit,
) {
    val context = LocalContext.current
    var search by remember { mutableStateOf("") }
    var onlyMyScope by remember { mutableStateOf(true) }
    var followedSet by remember(accountKey) { mutableStateOf(TeachersStore.getFollowedTeachers(context, accountKey)) }
    var onlyFollowed by remember { mutableStateOf(false) }

    val teachers = remember(lessons, library, shorts, onlyMyScope, system, grade, track, bacTrack, selectedBacElective) {
        TeachersAggregator.buildTeachers(
            lessons = lessons,
            library = library,
            shorts = shorts,
            onlyStudentScope = onlyMyScope,
            system = system,
            grade = grade,
            track = track,
            bacTrack = bacTrack,
            selectedBacElective = selectedBacElective,
        )
    }

    var selectedTeacherName by remember(initialTeacherName) { mutableStateOf(initialTeacherName) }
    val activeTeacher = remember(teachers, selectedTeacherName) {
        selectedTeacherName?.let { name -> teachers.firstOrNull { it.name.equals(name, ignoreCase = true) } }
    }

    if (activeTeacher != null) {
        TeacherDetailView(
            teacher = activeTeacher,
            isFollowed = activeTeacher.name in followedSet,
            onToggleFollow = {
                val nowFollowing = TeachersStore.toggleFollow(context, accountKey, activeTeacher.name)
                followedSet = TeachersStore.getFollowedTeachers(context, accountKey)
                onNotify(if (nowFollowing) "تمت متابعة ${activeTeacher.name} ✓" else "تم إلغاء متابعة ${activeTeacher.name}")
            },
            onOpenLesson = onOpenLesson,
            onOpenLibrary = onOpenLibrary,
            onOpenShorts = onOpenShorts,
            onBack = {
                if (initialTeacherName != null && activeTeacher.name.equals(initialTeacherName, ignoreCase = true)) {
                    onBack()
                } else {
                    selectedTeacherName = null
                }
            },
        )
        return
    }

    BackHandler(onBack = onBack)

    val filtered = remember(teachers, search, onlyFollowed, followedSet) {
        val q = search.trim()
        teachers.filter { t ->
            val okFollow = !onlyFollowed || t.name in followedSet
            val okQuery = q.isBlank() ||
                t.name.contains(q, ignoreCase = true) ||
                t.subjects.any { it.contains(q, ignoreCase = true) }
            okFollow && okQuery
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(
            color = Color.Transparent,
            shadowElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(QimmaPrimaryDeep, NavyDeep)
                    )
                ),
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("teachers_back_button")) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "رجوع",
                            tint = Color.White,
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "المدرسون",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                        )
                        Text(
                            text = "مدرّسون موثّقون من محتوى المنصة الفعلي فقط",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.78f),
                        )
                    }
                    AlQimmaBadge(
                        text = "${teachers.size}",
                        containerColor = QimmaGold,
                        contentColor = NavyDeep,
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.5.dp)
                        .background(QimmaGold.copy(alpha = 0.32f)),
                )
            }
        }

        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AlQimmaSearchBar(
                query = search,
                onQueryChange = { search = it },
                placeholder = "ابحث باسم المدرس أو المادة...",
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = onlyMyScope,
                        onClick = { onlyMyScope = !onlyMyScope },
                        label = { Text(if (onlyMyScope) "مدرّسو صفي ✓" else "كل المدرسين") },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
                item {
                    FilterChip(
                        selected = onlyFollowed,
                        onClick = { onlyFollowed = !onlyFollowed },
                        label = { Text("أتابعهم (${followedSet.size})") },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                AlQimmaEmptyState(
                    title = "لا يوجد مدرسون مطابقون",
                    message = "تظهر قائمة المدرسين تلقائياً بناءً على المحاضرات والمذكرات والريلز المضافة فعلياً لصفك.",
                    icon = Icons.Rounded.School,
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(filtered, key = { it.name }) { teacher ->
                    val isFollowed = teacher.name in followedSet
                    val initial = teacher.name.trim().take(1)
                    Surface(
                        onClick = { selectedTeacherName = teacher.name },
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(
                            1.2.dp,
                            if (isFollowed) QimmaGold.copy(0.65f) else QimmaPrimary.copy(0.24f),
                        ),
                        shadowElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth().testTag("teacher_card_${teacher.name}"),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.linearGradient(listOf(QimmaPrimary, NavyDeep))
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(50.dp)
                                            .clip(CircleShape)
                                            .background(QimmaGold.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = initial,
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Black,
                                            color = QimmaGold,
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = teacher.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (isFollowed) {
                                            Icon(Icons.Rounded.CheckCircle, contentDescription = "متابَع", tint = QimmaGold, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                    Text(
                                        text = teacher.subjects.joinToString(" • ").ifBlank { "مادة غير محددة" },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = QimmaGold,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Surface(
                                    onClick = {
                                        val nowFollowing = TeachersStore.toggleFollow(context, accountKey, teacher.name)
                                        followedSet = TeachersStore.getFollowedTeachers(context, accountKey)
                                        onNotify(if (nowFollowing) "تمت متابعة ${teacher.name} ✓" else "تم إلغاء متابعة ${teacher.name}")
                                    },
                                    shape = RoundedCornerShape(100.dp),
                                    color = if (isFollowed) QimmaGold else QimmaPrimary,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("follow_teacher_${teacher.name}"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Icon(
                                            imageVector = if (isFollowed) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                            contentDescription = if (isFollowed) "إلغاء المتابعة" else "متابعة المدرس",
                                            tint = if (isFollowed) NavyDeep else Color.White,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = if (isFollowed) "تتابعه" else "متابعة",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (isFollowed) NavyDeep else Color.White,
                                        )
                                    }
                                }
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                AlQimmaBadge(
                                    text = "${teacher.lessons.size} محاضرة",
                                    containerColor = QimmaPrimary.copy(0.14f),
                                    contentColor = QimmaElectric,
                                    icon = Icons.Rounded.PlayCircle,
                                )
                                if (teacher.libraryItems.isNotEmpty()) {
                                    AlQimmaBadge(
                                        text = "${teacher.libraryItems.size} ملف",
                                        containerColor = QimmaGold.copy(0.14f),
                                        contentColor = QimmaGold,
                                        icon = Icons.Rounded.PictureAsPdf,
                                    )
                                }
                                if (teacher.shorts.isNotEmpty()) {
                                    AlQimmaBadge(
                                        text = "${teacher.shorts.size} ريل",
                                        containerColor = AccentRose.copy(0.14f),
                                        contentColor = AccentRose,
                                        icon = Icons.Rounded.VideoLibrary,
                                    )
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
private fun TeacherDetailView(
    teacher: TeacherSummary,
    isFollowed: Boolean,
    onToggleFollow: () -> Unit,
    onOpenLesson: (Lesson) -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenShorts: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Surface(
                color = Color.Transparent,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(QimmaPrimaryDeep, NavyDeep))),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع", tint = Color.White)
                        }
                        Surface(
                            onClick = onToggleFollow,
                            shape = RoundedCornerShape(100.dp),
                            color = if (isFollowed) QimmaGold else Color.White.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, if (isFollowed) QimmaGold else Color.White.copy(alpha = 0.35f)),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("teacher_detail_follow_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = if (isFollowed) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                    contentDescription = null,
                                    tint = if (isFollowed) NavyDeep else Color.White,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = if (isFollowed) "تتابعه ✓" else "متابعة المدرس",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (isFollowed) NavyDeep else Color.White,
                                )
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Box(
                            modifier = Modifier
                                .size(66.dp)
                                .clip(CircleShape)
                                .background(QimmaGold.copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = teacher.name.trim().take(1),
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = QimmaGold,
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(teacher.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, color = Color.White)
                            Text(
                                text = teacher.subjects.joinToString(" • "),
                                style = MaterialTheme.typography.bodySmall,
                                color = QimmaGold,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "محتوى معتمد داخل منصة القمة",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(0.75f),
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        TeacherStatChip("المحاضرات", "${teacher.lessons.size}", AccentCyan, Modifier.weight(1f))
                        TeacherStatChip("الملفات", "${teacher.libraryItems.size}", QimmaGold, Modifier.weight(1f))
                        TeacherStatChip("الريلز", "${teacher.shorts.size}", AccentRose, Modifier.weight(1f))
                    }
                }
            }
        }

        if (teacher.lessons.isNotEmpty()) {
            item {
                Text(
                    "المحاضرات (${teacher.lessons.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
            items(teacher.lessons, key = { "tl_${it.id}" }) { lesson ->
                AlQimmaCard(
                    onClick = { onOpenLesson(lesson) },
                    modifier = Modifier.padding(horizontal = 16.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(QimmaPrimary.copy(0.16f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = QimmaElectric)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(lesson.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 2)
                            Text("${lesson.subject} • ${lesson.durationMinutes} د • ${lesson.gradeEnum.labelAr}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        if (teacher.libraryItems.isNotEmpty()) {
            item {
                Text(
                    "المذكرات والملفات (${teacher.libraryItems.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
            items(teacher.libraryItems, key = { "tp_${it.id}" }) { pdf ->
                AlQimmaCard(
                    onClick = onOpenLibrary,
                    modifier = Modifier.padding(horizontal = 16.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = QimmaGold, modifier = Modifier.size(32.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(pdf.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("${pdf.subject} • ${pdf.pagesCount} صفحة", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        if (teacher.shorts.isNotEmpty()) {
            item {
                Text(
                    "الفيديوهات القصيرة (${teacher.shorts.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
            items(teacher.shorts, key = { "ts_${it.id}" }) { short ->
                AlQimmaCard(
                    onClick = onOpenShorts,
                    borderColor = AccentRose.copy(0.35f),
                    modifier = Modifier.padding(horizontal = 16.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(Icons.Rounded.VideoLibrary, contentDescription = null, tint = AccentRose, modifier = Modifier.size(28.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(short.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 2)
                            Text("${short.subject} • ${short.durationSec} ث", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TeacherStatChip(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, accent.copy(0.35f)),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = accent)
            Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(0.75f))
        }
    }
}
