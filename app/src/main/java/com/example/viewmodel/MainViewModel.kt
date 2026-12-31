package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.UiState
import com.example.core.friendlyArabicMessage
import com.example.data.AccessLevel
import com.example.data.AdminAuditLog
import com.example.data.AlQimmaRepository
import com.example.data.Announcement
import com.example.data.AnnouncementCategory
import com.example.data.ApprovedSource
import com.example.data.CloudShortSubmission
import com.example.data.CodeStatus
import com.example.data.Community
import com.example.data.CommunityMessage
import com.example.data.CommunityType
import com.example.data.Competition
import com.example.data.CompetitionRanking
import com.example.data.CompetitionStatus
import com.example.data.ReelComment
import com.example.data.EssaySubmission
import com.example.data.Exam
import com.example.data.ExamAttempt
import com.example.data.ExamQuestion
import com.example.data.Grade
import com.example.data.GradeScope
import com.example.data.LeaderboardEntry
import com.example.data.Lesson
import com.example.data.LibraryItem
import com.example.data.MessageReaction
import com.example.data.OWNER_EMAIL
import com.example.data.PlanTier
import com.example.data.ShortReport
import com.example.data.StudyPlanSuggestion
import com.example.data.StudyShort
import com.example.data.StudyTask
import com.example.data.SubscriptionCode
import com.example.data.SupportTicket
import com.example.data.TaskPriority
import com.example.data.TeacherQuestion
import com.example.data.TicketCategory
import com.example.data.Track
import com.example.data.UserProfile
import com.example.data.UserRole
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(
    private val uid: String,
    private val defaultDisplayName: String,
    private val repository: AlQimmaRepository,
) : ViewModel() {

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _previewAsStudent = MutableStateFlow(false)
    val previewAsStudent: StateFlow<Boolean> = _previewAsStudent.asStateFlow()

    private val _lastGeneratedCodes = MutableStateFlow<List<String>>(emptyList())
    val lastGeneratedCodes: StateFlow<List<String>> = _lastGeneratedCodes.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _selectedCommunityId = MutableStateFlow<String?>(null)
    private val _selectedCompetitionId = MutableStateFlow<String?>(null)
    private val _selectedShortId = MutableStateFlow<String?>(null)

    private fun <T> Flow<T>.toUiState(defaultError: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                emit(UiState.Error((fsErr ?: error).friendlyArabicMessage().ifBlank { defaultError }))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading,
            )

    val profileState: StateFlow<UiState<UserProfile?>> =
        repository.observeProfile(uid).toUiState("تعذر تحميل الملف الشخصي")

    val lessonsState: StateFlow<UiState<List<Lesson>>> =
        repository.observePublishedLessons(uid).toUiState("تعذر تحميل الدروس")

    val examsState: StateFlow<UiState<List<Exam>>> =
        repository.observePublishedExams(uid).toUiState("تعذر تحميل الامتحانات")

    val attemptsState: StateFlow<UiState<List<ExamAttempt>>> =
        repository.observeAttempts(uid).toUiState("تعذر تحميل نتائج الامتحانات")

    val studyTasksState: StateFlow<UiState<List<StudyTask>>> =
        repository.observeStudyTasks(uid).toUiState("تعذر تحميل خطة المذاكرة")

    val communitiesState: StateFlow<UiState<List<Community>>> =
        repository.observePublicCommunities(uid).toUiState("تعذر تحميل المجموعات والقنوات")

    val announcementsState: StateFlow<UiState<List<Announcement>>> =
        repository.observePublicAnnouncements(uid).toUiState("تعذر تحميل الإعلانات")

    val leaderboardState: StateFlow<UiState<List<LeaderboardEntry>>> =
        repository.observeLeaderboard(uid).toUiState("تعذر تحميل لوحة المتصدرين")

    val libraryState: StateFlow<UiState<List<LibraryItem>>> =
        repository.observeLibraryItems(uid).toUiState("تعذر تحميل المكتبة")

    val shortsState: StateFlow<UiState<List<StudyShort>>> =
        repository.observeShorts(uid).toUiState("تعذر تحميل المقاطع السريعة")

    val competitionsState: StateFlow<UiState<List<Competition>>> =
        repository.observeCompetitions(uid).toUiState("تعذر تحميل المسابقات")

    val myTeacherQuestionsState: StateFlow<UiState<List<TeacherQuestion>>> =
        repository.observeMyTeacherQuestions(uid).toUiState("تعذر تحميل أسئلتك")

    val mySupportTicketsState: StateFlow<UiState<List<SupportTicket>>> =
        repository.observeMySupportTickets(uid).toUiState("تعذر تحميل تذاكر الدعم")

    val isOwnerVerified: Boolean
        get() {
            val u = runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull()
            return u != null && u.email.equals(OWNER_EMAIL, ignoreCase = true) && u.isEmailVerified
        }

    val isAdminState: StateFlow<Boolean> = profileState.map { state ->
        isOwnerVerified || (state is UiState.Success && state.data?.roleEnum == UserRole.ADMIN)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), isOwnerVerified)

    val allCodesState: StateFlow<UiState<List<SubscriptionCode>>> =
        isAdminState.flatMapLatest { admin ->
            if (!admin) flowOf(emptyList()) else repository.observeAllCodes(uid)
        }.toUiState("تعذر تحميل أكواد الاشتراكات")

    val allUsersState: StateFlow<UiState<List<UserProfile>>> =
        isAdminState.flatMapLatest { admin ->
            if (!admin) flowOf(emptyList()) else repository.observeAllUsers(uid)
        }.toUiState("تعذر تحميل قائمة الطلاب")

    val allTeacherQuestionsState: StateFlow<UiState<List<TeacherQuestion>>> =
        isAdminState.flatMapLatest { admin ->
            if (!admin) flowOf(emptyList()) else repository.observeAllTeacherQuestions(uid)
        }.toUiState("تعذر تحميل أسئلة الطلاب")

    val allSupportTicketsState: StateFlow<UiState<List<SupportTicket>>> =
        isAdminState.flatMapLatest { admin ->
            if (!admin) flowOf(emptyList()) else repository.observeAllSupportTickets(uid)
        }.toUiState("تعذر تحميل تذاكر الدعم")

    val adminShortsState: StateFlow<UiState<List<StudyShort>>> =
        isAdminState.flatMapLatest { admin ->
            if (!admin) repository.observeShorts(uid) else repository.observeAllShortsForAdmin(uid)
        }.toUiState("تعذر تحميل جميع الريلز")

    val shortReportsState: StateFlow<UiState<List<ShortReport>>> =
        isAdminState.flatMapLatest { admin ->
            if (!admin) flowOf(emptyList()) else repository.observeShortReports(uid)
        }.toUiState("تعذر تحميل بلاغات الريلز")

    val approvedSourcesState: StateFlow<UiState<List<ApprovedSource>>> =
        isAdminState.flatMapLatest { admin ->
            if (!admin) repository.observeApprovedSources(uid) else repository.observeAllApprovedSourcesForAdmin(uid)
        }.toUiState("تعذر تحميل المصادر المعتمدة")

    val adminAuditLogsState: StateFlow<UiState<List<AdminAuditLog>>> =
        isAdminState.flatMapLatest { admin ->
            if (!admin) flowOf(emptyList()) else repository.observeAdminAuditLogs(uid)
        }.toUiState("تعذر تحميل سجل العمليات الإدارية")

    val aiSessionsState: StateFlow<UiState<List<com.example.data.AiSession>>> =
        repository.observeAiSessions(uid).toUiState("تعذر تحميل جلسات نِبراس")

    val aiTasksState: StateFlow<UiState<List<com.example.data.AiAgentTask>>> =
        repository.observeAiTasks(uid).toUiState("تعذر تحميل مهام نِبراس")

    val aiUsageLogsState: StateFlow<UiState<List<com.example.data.AiUsageLog>>> =
        isAdminState.flatMapLatest { admin ->
            if (!admin) flowOf(emptyList()) else repository.observeAiUsageLogs(uid)
        }.toUiState("تعذر تحميل إحصائيات الذكاء الاصطناعي")

    private val _selectedDirectChatId = MutableStateFlow<String?>(null)

    val incomingFriendRequestsState: StateFlow<UiState<List<com.example.data.FriendRequest>>> =
        repository.observeIncomingFriendRequests(uid).toUiState("تعذر تحميل طلبات الصداقة الواردة")

    val outgoingFriendRequestsState: StateFlow<UiState<List<com.example.data.FriendRequest>>> =
        repository.observeOutgoingFriendRequests(uid).toUiState("تعذر تحميل طلبات الصداقة المرسلة")

    val directChatsState: StateFlow<UiState<List<com.example.data.DirectChat>>> =
        repository.observeDirectChats(uid).toUiState("تعذر تحميل المحادثات الخاصة")

    val activeDirectMessagesState: StateFlow<UiState<List<com.example.data.DirectMessage>>> =
        _selectedDirectChatId.flatMapLatest { chatId ->
            if (chatId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeDirectMessages(uid, chatId)
        }.toUiState("تعذر تحميل الرسائل الخاصة")

    val blockedUsersState: StateFlow<UiState<List<com.example.data.BlockedUser>>> =
        repository.observeBlockedUsers(uid).toUiState("تعذر تحميل قائمة المحظورين")

    val allEssaySubmissionsState: StateFlow<UiState<List<EssaySubmission>>> =
        isAdminState.flatMapLatest { admin ->
            if (!admin) flowOf(emptyList()) else repository.observeAllEssaySubmissions(uid)
        }.toUiState("تعذر تحميل إجابات المقالي")

    val myEssaySubmissionsState: StateFlow<UiState<List<EssaySubmission>>> =
        repository.observeMyEssaySubmissions(uid).toUiState("تعذر تحميل إجاباتك المقالية")

    val activeMessagesState: StateFlow<UiState<List<CommunityMessage>>> =
        _selectedCommunityId.flatMapLatest { id ->
            if (id.isNullOrBlank()) flowOf(emptyList()) else repository.observeCommunityMessages(uid, id)
        }.toUiState("تعذر تحميل الرسائل")

    val activeCommunityIsMember: StateFlow<Boolean> =
        _selectedCommunityId.flatMapLatest { id ->
            if (id.isNullOrBlank()) flowOf(false)
            else repository.observeIsCommunityMember(uid, id).catch { emit(false) }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), false)

    val activeCommunityReactionsState: StateFlow<Map<String, List<MessageReaction>>> =
        combine(_selectedCommunityId, activeMessagesState) { commId, msgState ->
            val ids = if (msgState is UiState.Success) {
                msgState.data.takeLast(40).map { it.id }.filter { it.isNotBlank() }
            } else {
                emptyList()
            }
            commId to ids
        }.flatMapLatest { (commId, messageIds) ->
            if (commId.isNullOrBlank() || messageIds.isEmpty()) {
                flowOf(emptyMap())
            } else {
                val perMessageFlows = messageIds.map { msgId ->
                    repository.observeMessageReactions(uid, commId, msgId)
                        .catch { err ->
                            val fsErr = generateSequence(err) { it.cause }
                                .filterIsInstance<FirebaseFirestoreException>()
                                .firstOrNull()
                            if (fsErr == null && err is CancellationException) throw err
                            emit(emptyList())
                        }
                        .map { list -> msgId to list }
                }
                combine(perMessageFlows) { pairs -> pairs.toMap() }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyMap())

    val activeRankingsState: StateFlow<UiState<List<CompetitionRanking>>> =
        _selectedCompetitionId.flatMapLatest { id ->
            if (id.isNullOrBlank()) flowOf(emptyList()) else repository.observeCompetitionRankings(uid, id)
        }.toUiState("تعذر تحميل ترتيب المسابقة")

    val shortSubmissionsState: StateFlow<UiState<List<CloudShortSubmission>>> =
        isAdminState.flatMapLatest { admin ->
            repository.observeShortSubmissions(uid, isAdmin = admin)
        }.toUiState("تعذر تحميل طلبات صُنّاع المحتوى")

    val activeReelCommentsState: StateFlow<UiState<List<ReelComment>>> =
        _selectedShortId.flatMapLatest { shortId ->
            if (shortId.isNullOrBlank()) flowOf(emptyList()) else repository.observeReelComments(uid, shortId)
        }.toUiState("تعذر تحميل تعليقات الريل")

    init {
        viewModelScope.launch {
            val res = repository.ensureUserProfile(uid, defaultDisplayName)
            res.onFailure { _toastMessage.value = it.friendlyArabicMessage() }
        }
    }

    fun selectCommunity(communityId: String?) {
        _selectedCommunityId.value = communityId
    }

    fun selectCompetition(competitionId: String?) {
        _selectedCompetitionId.value = competitionId
    }

    fun togglePreviewAsStudent(enabled: Boolean) {
        _previewAsStudent.value = enabled
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun clearLastGeneratedCodes() {
        _lastGeneratedCodes.value = emptyList()
    }

    private fun runMutation(successMessage: String? = null, block: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val res = block()
                res.onSuccess {
                    if (successMessage != null) _toastMessage.value = successMessage
                }.onFailure {
                    _toastMessage.value = it.friendlyArabicMessage()
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun updateOwnProfile(displayName: String, grade: Grade, track: Track, school: String) {
        runMutation("تم تحديث بياناتك بنجاح") {
            repository.updateOwnProfile(displayName, grade, track, school)
        }
    }

    fun markLessonDone(lesson: Lesson) {
        runMutation("أحسنت! تم إتمام الدرس وإضافة +25 نقطة XP") {
            repository.markLessonCompleted(lesson)
        }
    }

    fun submitExam(exam: Exam, score: Int, totalQuestions: Int, onDone: (ExamAttempt?) -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val res = repository.submitExamAttempt(exam, score, totalQuestions)
                res.onSuccess { attempt ->
                    _toastMessage.value = if (attempt.passed) {
                        "مبروك! نجحت بنسبة ${attempt.percent}%"
                    } else {
                        "انتهى الاختبار بنسبة ${attempt.percent}%. راجع الشرح وحاول مجدداً!"
                    }
                    onDone(attempt)
                }.onFailure {
                    _toastMessage.value = it.friendlyArabicMessage()
                    onDone(null)
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun redeemCode(code: String, studentName: String, onSuccess: (SubscriptionCode) -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val res = repository.redeemSubscriptionCode(code, studentName)
                res.onSuccess { redeemed ->
                    _toastMessage.value = "تم تفعيل اشتراك ${redeemed.planEnum.labelAr} بنجاح!"
                    onSuccess(redeemed)
                }.onFailure {
                    _toastMessage.value = it.friendlyArabicMessage()
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun addStudyTask(title: String, subject: String, dueLabel: String, priority: TaskPriority) {
        runMutation("تمت إضافة المهمة إلى خطتك") {
            repository.addStudyTask(title, subject, dueLabel, priority)
        }
    }

    fun toggleStudyTask(taskId: String, completed: Boolean) {
        runMutation(null) { repository.toggleStudyTask(taskId, completed) }
    }

    fun deleteStudyTask(taskId: String) {
        runMutation("تم حذف المهمة") { repository.deleteStudyTask(taskId) }
    }

    fun joinCommunity(community: Community, displayName: String) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                repository.joinCommunity(community, displayName)
                    .onFailure { _toastMessage.value = it.friendlyArabicMessage() }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun leaveCommunity(communityId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                repository.leaveCommunity(communityId)
                    .onSuccess { left ->
                        if (left) _toastMessage.value = "تمت المغادرة من المجموعة"
                    }
                    .onFailure { _toastMessage.value = it.friendlyArabicMessage() }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun sendCommunityMessage(
        community: Community,
        authorName: String,
        authorRole: UserRole,
        body: String,
        attachmentLabel: String = "",
        attachmentUrl: String = "",
        attachmentType: String = "",
        replyToMessageId: String = "",
        replyToAuthorName: String = "",
        replyToSnippet: String = "",
    ) {
        runMutation(null) {
            repository.sendCommunityMessage(
                community = community,
                authorName = authorName,
                authorRole = authorRole,
                body = body,
                attachmentLabel = attachmentLabel,
                attachmentUrl = attachmentUrl,
                attachmentType = attachmentType,
                replyToMessageId = replyToMessageId,
                replyToAuthorName = replyToAuthorName,
                replyToSnippet = replyToSnippet,
            )
        }
    }

    fun deleteCommunityMessage(communityId: String, messageId: String) {
        runMutation("تم حذف الرسالة") {
            repository.deleteCommunityMessage(communityId, messageId)
        }
    }

    fun toggleMessageReaction(communityId: String, messageId: String, emoji: String) {
        viewModelScope.launch {
            repository.toggleMessageReaction(communityId, messageId, emoji)
                .onFailure { _toastMessage.value = it.friendlyArabicMessage() }
        }
    }

    // --- OWNER / ADMIN ACTIONS ---
    fun generateCodes(
        prefix: String,
        count: Int,
        planTier: PlanTier,
        durationDays: Int,
        gradeScope: GradeScope,
        subjectScope: String,
        batchName: String,
        note: String,
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val res = repository.generateSubscriptionCodes(
                    prefix, count, planTier, durationDays, gradeScope, subjectScope, batchName, note
                )
                res.onSuccess { list ->
                    _lastGeneratedCodes.value = list
                    _toastMessage.value = "تم توليد ${list.size} كود بنجاح!"
                }.onFailure {
                    _toastMessage.value = it.friendlyArabicMessage()
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun setCodeStatus(code: String, status: CodeStatus) {
        runMutation("تم تحديث حالة الكود") { repository.updateCodeStatus(code, status) }
    }

    fun deleteCode(code: String) {
        runMutation("تم حذف الكود") { repository.deleteCode(code) }
    }

    fun createLesson(
        title: String,
        subject: String,
        unitName: String,
        teacherName: String,
        grade: Grade,
        track: Track,
        durationMinutes: Int,
        videoUrl: String,
        summary: String,
        accessLevel: AccessLevel,
    ) {
        runMutation("تم نشر الدرس بنجاح") {
            repository.createLesson(
                title, subject, unitName, teacherName, grade, track,
                durationMinutes, videoUrl, summary, accessLevel
            )
        }
    }

    fun deleteLesson(lessonId: String) {
        runMutation("تم حذف الدرس") { repository.deleteLesson(lessonId) }
    }

    fun createExam(
        title: String,
        subject: String,
        grade: Grade,
        track: Track,
        durationMinutes: Int,
        accessLevel: AccessLevel,
        questions: List<ExamQuestion>,
        unitName: String = "",
        pdfUrl: String = "",
        passPercent: Int = 60,
    ) {
        runMutation("تم نشر الاختبار بنجاح") {
            repository.createExam(
                title, subject, grade, track, durationMinutes, accessLevel, questions,
                unitName = unitName, pdfUrl = pdfUrl, passPercent = passPercent,
            )
        }
    }

    fun deleteExam(examId: String) {
        runMutation("تم حذف الاختبار") { repository.deleteExam(examId) }
    }

    fun createCommunity(
        name: String,
        description: String,
        type: CommunityType,
        grade: GradeScope,
        subject: String,
        pinnedNotice: String,
        accessLevel: AccessLevel,
        coverImageUrl: String = "",
        requiredForContent: Boolean = false,
    ) {
        runMutation("تم إنشاء ${type.labelAr} بنجاح") {
            repository.createCommunity(name, description, type, grade, subject, pinnedNotice, accessLevel, coverImageUrl, requiredForContent)
        }
    }

    fun updateCommunity(
        id: String,
        name: String,
        description: String,
        type: CommunityType,
        grade: GradeScope,
        subject: String,
        pinnedNotice: String,
        accessLevel: AccessLevel,
        coverImageUrl: String = "",
        moderatorUids: List<String> = emptyList(),
        requiredForContent: Boolean = false,
    ) {
        runMutation("تم تحديث إعدادات ${type.labelAr} ✓") {
            repository.updateCommunity(id, name, description, type, grade, subject, pinnedNotice, accessLevel, coverImageUrl, moderatorUids, requiredForContent)
        }
    }

    fun pinCommunityMessage(communityId: String, pinnedNotice: String) {
        runMutation(if (pinnedNotice.isBlank()) "تم إلغاء تثبيت الرسالة" else "تم تثبيت الرسالة أعلى المحادثة 📌") {
            repository.pinCommunityMessage(communityId, pinnedNotice)
        }
    }

    fun loadCommunityMembers(communityId: String, onLoaded: (List<com.example.data.CommunityMember>) -> Unit) {
        viewModelScope.launch {
            repository.listCommunityMembers(communityId)
                .onSuccess { onLoaded(it) }
                .onFailure { _toastMessage.value = it.friendlyArabicMessage() }
        }
    }

    fun removeCommunityMember(communityId: String, userId: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.removeCommunityMember(communityId, userId)
                .onSuccess {
                    _toastMessage.value = "تم إزالة العضو"
                    onDone()
                }
                .onFailure { _toastMessage.value = it.friendlyArabicMessage() }
        }
    }

    fun deleteCommunity(id: String) {
        runMutation("تم الحذف") { repository.deleteCommunity(id) }
    }

    fun createAnnouncement(
        title: String,
        body: String,
        category: AnnouncementCategory,
        grade: GradeScope,
        linkUrl: String,
    ) {
        runMutation("تم نشر الإعلان") {
            repository.createAnnouncement(title, body, category, grade, linkUrl)
        }
    }

    fun deleteAnnouncement(id: String) {
        runMutation("تم حذف الإعلان") { repository.deleteAnnouncement(id) }
    }

    fun adminUpdateUser(targetUid: String, planTier: PlanTier, role: UserRole, status: String) {
        runMutation("تم تحديث صلاحيات الطالب") {
            repository.adminUpdateUserAccess(targetUid, planTier, role, status)
        }
    }

    fun seedCurriculum() {
        runMutation("تم تجهيز المنهج المصري الكامل مع المسابقات والمكتبة!") {
            repository.seedInitialCurriculum()
        }
    }

    fun updateExam(
        examId: String,
        title: String,
        subject: String,
        grade: Grade,
        track: Track,
        durationMinutes: Int,
        accessLevel: AccessLevel,
        questions: List<ExamQuestion>,
        unitName: String = "",
        pdfUrl: String = "",
        passPercent: Int = 60,
    ) {
        runMutation("تم تحديث الاختبار بنجاح") {
            repository.updateExam(
                examId, title, subject, grade, track, durationMinutes, accessLevel, questions,
                unitName = unitName, pdfUrl = pdfUrl, passPercent = passPercent,
            )
        }
    }

    fun submitEssaySubmission(
        exam: Exam,
        questionIndex: Int,
        question: ExamQuestion,
        studentName: String,
        studentAnswer: String,
        aiScore: Int? = null,
        aiFeedback: String = "",
        onDone: (EssaySubmission?) -> Unit = {},
    ) {
        viewModelScope.launch {
            val res = repository.submitEssaySubmission(
                exam = exam,
                questionIndex = questionIndex,
                question = question,
                studentName = studentName,
                studentAnswer = studentAnswer,
                aiScore = aiScore,
                aiFeedback = aiFeedback,
            )
            res.onSuccess { sub ->
                _toastMessage.value = if (aiScore != null) {
                    "تم تصحيح وحفظ إجابتك بنجاح ✓"
                } else {
                    "تم إرسال إجابتك المقالية للمعلم للمراجعة ✓"
                }
                onDone(sub)
            }.onFailure {
                _toastMessage.value = it.friendlyArabicMessage()
                onDone(null)
            }
        }
    }

    fun gradeEssaySubmission(
        submissionId: String,
        score: Int,
        maxMarks: Int,
        feedback: String,
        gradedBy: String = "معلم القمة",
    ) {
        runMutation("تم اعتماد درجة السؤال المقالي ✓") {
            repository.gradeEssaySubmission(submissionId, score, maxMarks, feedback, gradedBy)
        }
    }

    fun recordDailyCheckIn(streakDays: Long, xpBonus: Long) {
        viewModelScope.launch {
            repository.recordDailyCheckIn(streakDays, xpBonus)
        }
    }

    fun applyAiStudyPlan(tasks: List<StudyPlanSuggestion>, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val res = repository.applyAiStudyPlan(tasks)
                res.onSuccess {
                    _toastMessage.value = "تمت إضافة ${tasks.size} مهام إلى خطتك الذكية!"
                    onDone()
                }.onFailure { _toastMessage.value = it.friendlyArabicMessage() }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun selectReelForComments(shortId: String?) {
        _selectedShortId.value = shortId
    }

    fun likeShort(shortId: String) {
        runMutation(null) { repository.likeShort(shortId) }
    }

    fun createShort(
        title: String,
        subject: String,
        grade: GradeScope,
        teacherName: String,
        durationSec: Int,
        keyTakeaway: String,
        youtubeUrl: String,
        accessLevel: AccessLevel = AccessLevel.FREE,
        description: String = "",
        track: Track = Track.GENERAL,
        bacTrack: String = "",
        lessonId: String = "",
        orderIndex: Long = 0L,
        sourceChannel: String = "",
        published: Boolean = true,
    ) {
        runMutation(if (published) "تم نشر المقطع السريع ✓" else "تم حفظ المقطع كمسودة") {
            repository.createShort(
                title = title,
                subject = subject,
                grade = grade,
                teacherName = teacherName,
                durationSec = durationSec,
                keyTakeaway = keyTakeaway,
                youtubeUrl = youtubeUrl,
                accessLevel = accessLevel,
                description = description,
                track = track,
                bacTrack = bacTrack,
                lessonId = lessonId,
                orderIndex = orderIndex,
                sourceChannel = sourceChannel,
                published = published,
            )
        }
    }

    fun updateShort(
        shortId: String,
        title: String,
        subject: String,
        grade: GradeScope,
        teacherName: String,
        durationSec: Int,
        keyTakeaway: String,
        youtubeUrl: String,
        accessLevel: AccessLevel = AccessLevel.FREE,
        description: String = "",
        track: Track = Track.GENERAL,
        bacTrack: String = "",
        lessonId: String = "",
        orderIndex: Long = 0L,
        sourceChannel: String = "",
        published: Boolean = true,
    ) {
        runMutation("تم تحديث المقطع السريع ✓") {
            repository.updateShort(
                shortId = shortId,
                title = title,
                subject = subject,
                grade = grade,
                teacherName = teacherName,
                durationSec = durationSec,
                keyTakeaway = keyTakeaway,
                youtubeUrl = youtubeUrl,
                accessLevel = accessLevel,
                description = description,
                track = track,
                bacTrack = bacTrack,
                lessonId = lessonId,
                orderIndex = orderIndex,
                sourceChannel = sourceChannel,
                published = published,
            )
        }
    }

    fun setShortVisibility(shortId: String, published: Boolean) {
        runMutation(if (published) "تم إظهار المقطع للطلاب ✓" else "تم إخفاء المقطع مؤقتاً ✓") {
            repository.setShortVisibility(shortId, published)
        }
    }

    fun updateShortOrder(shortId: String, orderIndex: Long) {
        runMutation(null) {
            repository.updateShortOrder(shortId, orderIndex)
        }
    }

    fun toggleShortAccessLevel(shortId: String, makeVip: Boolean) {
        runMutation(if (makeVip) "تم تحويل الريل إلى VIP ✓" else "تم فتح الريل مجاناً للجميع ✓") {
            repository.updateShortAccessLevel(shortId, if (makeVip) AccessLevel.PRO else AccessLevel.FREE)
        }
    }

    fun submitShortReport(
        shortId: String,
        shortTitle: String,
        reporterName: String,
        reason: String,
        details: String,
    ) {
        runMutation("تم إرسال البلاغ لمراجعة الإدارة ✓") {
            repository.submitShortReport(shortId, shortTitle, reporterName, reason, details)
        }
    }

    fun updateShortReportStatus(reportId: String, status: String, adminNote: String = "") {
        runMutation("تم تحديث حالة البلاغ ✓") {
            repository.updateShortReportStatus(reportId, status, adminNote)
        }
    }

    fun upsertApprovedSource(
        id: String? = null,
        name: String,
        platform: String,
        channelUrl: String,
        subject: String,
        grade: GradeScope,
        enabled: Boolean = true,
    ) {
        runMutation(if (id == null) "تم إضافة المصدر المعتمد ✓" else "تم تحديث المصدر ✓") {
            repository.upsertApprovedSource(id, name, platform, channelUrl, subject, grade, enabled)
        }
    }

    fun deleteApprovedSource(id: String) {
        runMutation("تم حذف المصدر") {
            repository.deleteApprovedSource(id)
        }
    }

    fun submitShortSubmission(
        creatorName: String,
        creatorUsername: String,
        title: String,
        subject: String,
        grade: GradeScope,
        durationSec: Int,
        keyTakeaway: String,
        videoUrl: String,
        bioNote: String,
        onDone: (Boolean) -> Unit = {},
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val res = repository.submitShortSubmission(
                    creatorName = creatorName,
                    creatorUsername = creatorUsername,
                    title = title,
                    subject = subject,
                    grade = grade,
                    durationSec = durationSec,
                    keyTakeaway = keyTakeaway,
                    videoUrl = videoUrl,
                    bioNote = bioNote,
                )
                res.onSuccess {
                    _toastMessage.value = "تم رفع طلبك سحابياً وسيظهر للمراجعة فوراً ✓"
                    onDone(true)
                }.onFailure {
                    _toastMessage.value = it.friendlyArabicMessage()
                    onDone(false)
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun reviewShortSubmission(
        submission: CloudShortSubmission,
        approve: Boolean,
        vipOnly: Boolean,
        ownerNote: String,
    ) {
        runMutation(if (approve) "تم قبول ونشر الريل للجميع سحابياً ✓" else "تم رفض الطلب وحفظ الملاحظة") {
            repository.reviewShortSubmission(submission, approve, vipOnly, ownerNote)
        }
    }

    fun postReelComment(shortId: String, authorName: String, authorRole: UserRole, body: String) {
        runMutation(null) {
            repository.postReelComment(shortId, authorName, authorRole, body)
        }
    }

    fun deleteReelComment(shortId: String, commentId: String) {
        runMutation("تم حذف التعليق") {
            repository.deleteReelComment(shortId, commentId)
        }
    }

    fun deleteShort(id: String) {
        runMutation("تم حذف المقطع") { repository.deleteShort(id) }
    }

    fun createLibraryItem(
        title: String,
        subject: String,
        grade: GradeScope,
        teacherName: String,
        description: String,
        pagesCount: Int,
        pdfUrl: String,
        accessLevel: AccessLevel,
        coverImageUrl: String = "",
    ) {
        runMutation("تمت إضافة المذكرة إلى المكتبة ✓") {
            repository.createLibraryItem(title, subject, grade, teacherName, description, pagesCount, pdfUrl, accessLevel, coverImageUrl)
        }
    }

    fun updateLibraryItem(
        id: String,
        title: String,
        subject: String,
        grade: GradeScope,
        teacherName: String,
        description: String,
        pagesCount: Int,
        pdfUrl: String,
        accessLevel: AccessLevel,
        coverImageUrl: String = "",
    ) {
        runMutation("تم تحديث بيانات المذكرة ✓") {
            repository.updateLibraryItem(id, title, subject, grade, teacherName, description, pagesCount, pdfUrl, accessLevel, coverImageUrl)
        }
    }

    fun deleteLibraryItem(id: String) {
        runMutation("تم حذف المذكرة") { repository.deleteLibraryItem(id) }
    }

    fun submitCompetition(
        competition: Competition,
        displayName: String,
        grade: Grade,
        score: Int,
        totalQuestions: Int,
        timeTakenSec: Int,
        onDone: (CompetitionRanking?) -> Unit,
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val res = repository.submitCompetitionResult(competition, displayName, grade, score, totalQuestions, timeTakenSec)
                res.onSuccess { ranking ->
                    _toastMessage.value = "أحسنت! حققت ${ranking.pointsEarned} نقطة في المسابقة!"
                    onDone(ranking)
                }.onFailure {
                    _toastMessage.value = it.friendlyArabicMessage()
                    onDone(null)
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun createCompetition(
        title: String,
        subject: String,
        grade: GradeScope,
        track: Track,
        durationMinutes: Int,
        prizeBadge: String,
        status: CompetitionStatus,
        questions: List<ExamQuestion>,
    ) {
        runMutation("تم إطلاق المسابقة بنجاح!") {
            repository.createCompetition(title, subject, grade, track, durationMinutes, prizeBadge, status, questions)
        }
    }

    fun updateCompetition(
        id: String,
        title: String,
        subject: String,
        grade: GradeScope,
        track: Track,
        durationMinutes: Int,
        prizeBadge: String,
        status: CompetitionStatus,
        visibility: String,
        questions: List<ExamQuestion>,
    ) {
        runMutation("تم تحديث المسابقة ✓") {
            repository.updateCompetition(id, title, subject, grade, track, durationMinutes, prizeBadge, status, visibility, questions)
        }
    }

    fun deleteCompetition(id: String) {
        runMutation("تم حذف المسابقة") { repository.deleteCompetition(id) }
    }

    fun askTeacher(studentName: String, subject: String, grade: Grade, questionText: String) {
        runMutation("تم إرسال سؤالك للمعلم!") {
            repository.askTeacher(studentName, subject, grade, questionText)
        }
    }

    fun answerTeacherQuestion(questionId: String, answerText: String, teacherName: String) {
        runMutation("تم إرسال الرد للطالب") {
            repository.answerTeacherQuestion(questionId, answerText, teacherName)
        }
    }

    fun deleteTeacherQuestion(id: String) {
        runMutation("تم حذف السؤال") { repository.deleteTeacherQuestion(id) }
    }

    fun submitSupportTicket(studentName: String, category: TicketCategory, subject: String, message: String) {
        runMutation("تم فتح تذكرة الدعم بنجاح") {
            repository.submitSupportTicket(studentName, category, subject, message)
        }
    }

    fun replySupportTicket(ticketId: String, reply: String, resolve: Boolean) {
        runMutation("تم تحديث التذكرة والرد على الطالب") {
            repository.replySupportTicket(ticketId, reply, resolve)
        }
    }

    fun deleteSupportTicket(id: String) {
        runMutation("تم حذف التذكرة") { repository.deleteSupportTicket(id) }
    }

    fun logAdminAction(
        actorName: String,
        action: String,
        targetType: String,
        targetId: String = "",
        summary: String,
    ) {
        viewModelScope.launch {
            if (!isAdminState.value) return@launch
            runCatching {
                repository.logAdminAction(
                    actorName = actorName,
                    action = action,
                    targetType = targetType,
                    targetId = targetId,
                    summary = summary,
                )
            }
        }
    }

    fun saveAiSession(
        sessionId: String,
        title: String,
        mode: String,
        grade: Grade,
        messageCount: Int,
        messagesJson: String,
        isNew: Boolean,
    ) {
        viewModelScope.launch {
            runCatching {
                repository.saveAiSession(
                    sessionId = sessionId,
                    title = title,
                    mode = mode,
                    grade = grade,
                    messageCount = messageCount,
                    messagesJson = messagesJson,
                    isNew = isNew,
                )
            }
        }
    }

    fun deleteAiSession(sessionId: String) {
        viewModelScope.launch {
            runCatching { repository.deleteAiSession(sessionId) }
        }
    }

    fun saveAiTask(
        taskId: String,
        sessionId: String,
        goal: String,
        status: String,
        planJson: String,
        summary: String,
    ) {
        viewModelScope.launch {
            runCatching {
                repository.saveAiTask(
                    taskId = taskId,
                    sessionId = sessionId,
                    goal = goal,
                    status = status,
                    planJson = planJson,
                    summary = summary,
                )
            }
        }
    }

    fun deleteAiTask(taskId: String) {
        viewModelScope.launch {
            runCatching { repository.deleteAiTask(taskId) }
        }
    }

    fun logAiUsage(
        feature: String,
        modelName: String,
        status: String,
        latencyMs: Long,
        errorCode: String,
        grade: Grade,
    ) {
        viewModelScope.launch {
            runCatching {
                repository.logAiUsage(
                    feature = feature,
                    modelName = modelName,
                    status = status,
                    latencyMs = latencyMs,
                    errorCode = errorCode,
                    grade = grade,
                )
            }
        }
    }

    fun selectDirectChat(chatId: String?) {
        _selectedDirectChatId.value = chatId
    }

    fun sendFriendRequest(fromName: String, toUid: String, toName: String) {
        runMutation("تم إرسال طلب الصداقة ✓") {
            repository.sendFriendRequest(fromName, toUid, toName)
        }
    }

    fun respondFriendRequest(request: com.example.data.FriendRequest, accept: Boolean) {
        viewModelScope.launch {
            val res = repository.respondFriendRequest(request, accept)
            res.onSuccess { chatId ->
                if (accept && !chatId.isNullOrBlank()) {
                    _toastMessage.value = "تم قبول الصداقة! يمكنك المراسلة الخاصة الآن ✓"
                } else {
                    _toastMessage.value = "تم رفض طلب الصداقة"
                }
            }.onFailure { err ->
                _toastMessage.value = err.message ?: "تعذر تحديث طلب الصداقة"
            }
        }
    }

    fun openOrCreateDirectChat(otherUid: String, otherName: String, myName: String, onReady: (String) -> Unit = {}) {
        viewModelScope.launch {
            val res = repository.ensureDirectChat(otherUid, otherName, myName)
            res.onSuccess { chatId ->
                _selectedDirectChatId.value = chatId
                onReady(chatId)
            }.onFailure { err ->
                _toastMessage.value = err.message ?: "يجب قبول طلب الصداقة أولاً لفتح المحادثة الخاصة"
            }
        }
    }

    fun sendDirectMessage(
        chatId: String,
        senderName: String,
        body: String,
        replyToSnippet: String = "",
        attachmentLabel: String = "",
        attachmentUrl: String = "",
        attachmentType: String = "",
    ) {
        viewModelScope.launch {
            val res = repository.sendDirectMessage(
                chatId = chatId,
                senderName = senderName,
                body = body,
                replyToSnippet = replyToSnippet,
                attachmentLabel = attachmentLabel,
                attachmentUrl = attachmentUrl,
                attachmentType = attachmentType,
            )
            res.onFailure { err ->
                _toastMessage.value = err.message ?: "تعذر إرسال الرسالة الخاصة — تحقق من الاتصال بالإنترنت"
            }
        }
    }

    fun markDirectChatRead(chatId: String) {
        viewModelScope.launch {
            repository.markDirectChatRead(chatId)
        }
    }

    fun removeFriend(otherUid: String) {
        runMutation("تم حذف الصديق") {
            repository.removeFriend(otherUid)
        }
    }

    fun blockUser(blockedUid: String, blockedName: String) {
        runMutation("تم حظر المستخدم") {
            repository.blockUser(blockedUid, blockedName)
        }
    }

    fun unblockUser(blockedUid: String) {
        runMutation("تم إلغاء الحظر ✓") {
            repository.unblockUser(blockedUid)
        }
    }
}
