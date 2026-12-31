package com.example.data

import android.content.Context

enum class AppNotificationCategory(val labelAr: String) {
    LECTURE("المحاضرات"),
    PDF("الملفات والمذكرات"),
    EXAM("الامتحانات"),
    ADMIN("إعلانات الإدارة"),
    APP_UPDATE("تحديثات التطبيق"),
    STUDY_REMINDER("تذكيرات الدراسة"),
    FRIENDS("طلبات الصداقة"),
}

data class AppNotificationItem(
    val id: String,
    val category: AppNotificationCategory,
    val title: String,
    val body: String,
    val timestampMs: Long = 0L,
    val targetLessonId: String? = null,
    val targetExamId: String? = null,
    val targetLibraryId: String? = null,
    val targetFriendsTab: Boolean = false,
    val isRead: Boolean = false,
)

data class NotificationPreferences(
    val lecturesEnabled: Boolean = true,
    val pdfsEnabled: Boolean = true,
    val examsEnabled: Boolean = true,
    val adminEnabled: Boolean = true,
    val appUpdatesEnabled: Boolean = true,
    val studyRemindersEnabled: Boolean = false,
    val friendsEnabled: Boolean = true,
) {
    fun allows(category: AppNotificationCategory): Boolean = when (category) {
        AppNotificationCategory.LECTURE -> lecturesEnabled
        AppNotificationCategory.PDF -> pdfsEnabled
        AppNotificationCategory.EXAM -> examsEnabled
        AppNotificationCategory.ADMIN -> adminEnabled
        AppNotificationCategory.APP_UPDATE -> appUpdatesEnabled
        AppNotificationCategory.STUDY_REMINDER -> studyRemindersEnabled
        AppNotificationCategory.FRIENDS -> friendsEnabled
    }
}

object NotificationCenterEngine {
    /**
     * Pure, deduplicated notification aggregation from REAL Firestore records only.
     * Never fabricates fake alerts or unverified counts.
     */
    fun buildNotifications(
        announcements: List<Announcement>,
        lessons: List<Lesson>,
        library: List<LibraryItem>,
        exams: List<Exam>,
        tickets: List<SupportTicket>,
        questions: List<TeacherQuestion>,
        preferences: NotificationPreferences,
        readIds: Set<String>,
        dismissedIds: Set<String>,
        pendingFriendRequests: List<FriendRequest> = emptyList(),
    ): List<AppNotificationItem> {
        val out = LinkedHashMap<String, AppNotificationItem>()

        announcements.forEach { ann ->
            val id = "ann_${ann.id}"
            if (id in dismissedIds || !preferences.allows(AppNotificationCategory.ADMIN)) return@forEach
            val cat = if (ann.categoryEnum == AnnouncementCategory.ANNOUNCEMENT && ann.title.contains("تحديث")) {
                AppNotificationCategory.APP_UPDATE
            } else {
                AppNotificationCategory.ADMIN
            }
            if (!preferences.allows(cat)) return@forEach
            out[id] = AppNotificationItem(
                id = id,
                category = cat,
                title = ann.title,
                body = ann.body,
                timestampMs = ann.createdAt?.toDate()?.time ?: 0L,
                isRead = id in readIds,
            )
        }

        if (preferences.allows(AppNotificationCategory.LECTURE)) {
            lessons.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }.take(8).forEach { lesson ->
                val id = "les_${lesson.id}"
                if (id in dismissedIds) return@forEach
                out[id] = AppNotificationItem(
                    id = id,
                    category = AppNotificationCategory.LECTURE,
                    title = "محاضرة: ${lesson.title}",
                    body = "${lesson.subject} • ${lesson.teacherName} • ${lesson.durationMinutes} د",
                    timestampMs = lesson.createdAt?.toDate()?.time ?: 0L,
                    targetLessonId = lesson.id,
                    isRead = id in readIds,
                )
            }
        }

        if (preferences.allows(AppNotificationCategory.PDF)) {
            library.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }.take(6).forEach { item ->
                val id = "pdf_${item.id}"
                if (id in dismissedIds) return@forEach
                out[id] = AppNotificationItem(
                    id = id,
                    category = AppNotificationCategory.PDF,
                    title = "مذكرة: ${item.title}",
                    body = "${item.subject} • ${item.teacherName} • ${item.pagesCount} صفحة",
                    timestampMs = item.createdAt?.toDate()?.time ?: 0L,
                    targetLibraryId = item.id,
                    isRead = id in readIds,
                )
            }
        }

        if (preferences.allows(AppNotificationCategory.EXAM)) {
            exams.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }.take(6).forEach { exam ->
                val id = "ex_${exam.id}"
                if (id in dismissedIds) return@forEach
                out[id] = AppNotificationItem(
                    id = id,
                    category = AppNotificationCategory.EXAM,
                    title = "امتحان متاح: ${exam.title}",
                    body = "${exam.subject} • ${exam.questionCount} سؤال • ${exam.durationMinutes} دقيقة",
                    timestampMs = exam.createdAt?.toDate()?.time ?: 0L,
                    targetExamId = exam.id,
                    isRead = id in readIds,
                )
            }
        }

        if (preferences.allows(AppNotificationCategory.ADMIN)) {
            tickets.filter { it.adminReply.isNotBlank() }.forEach { t ->
                val id = "tkt_${t.id}"
                if (id in dismissedIds) return@forEach
                out[id] = AppNotificationItem(
                    id = id,
                    category = AppNotificationCategory.ADMIN,
                    title = "رد الدعم الفني: ${t.subject}",
                    body = t.adminReply,
                    timestampMs = t.updatedAt?.toDate()?.time ?: t.createdAt?.toDate()?.time ?: 0L,
                    isRead = id in readIds,
                )
            }
            questions.filter { it.answerText.isNotBlank() }.forEach { q ->
                val id = "tq_${q.id}"
                if (id in dismissedIds) return@forEach
                out[id] = AppNotificationItem(
                    id = id,
                    category = AppNotificationCategory.STUDY_REMINDER,
                    title = "إجابة معلم (${q.subject})",
                    body = q.answerText,
                    timestampMs = q.updatedAt?.toDate()?.time ?: q.createdAt?.toDate()?.time ?: 0L,
                    isRead = id in readIds,
                )
            }
        }

        if (preferences.allows(AppNotificationCategory.FRIENDS)) {
            pendingFriendRequests.filter { it.status == "PENDING" }.forEach { req ->
                val id = "fr_${req.id}"
                if (id in dismissedIds) return@forEach
                out[id] = AppNotificationItem(
                    id = id,
                    category = AppNotificationCategory.FRIENDS,
                    title = "طلب صداقة جديد من ${req.fromName.ifBlank { "طالب القمة" }}",
                    body = "افتح قسم الأصدقاء والخاص لقبول الطلب أو رفضه وبدء المحادثة الخاصة.",
                    timestampMs = req.createdAt?.toDate()?.time ?: 0L,
                    targetFriendsTab = true,
                    isRead = id in readIds,
                )
            }
        }

        return out.values.sortedByDescending { it.timestampMs }
    }
}

object NotificationCenterStore {
    private const val PREFS = "alqimma_notifications_prefs"

    private fun readKey(accountKey: String) = "read_${accountKey.ifBlank { "anon" }}"
    private fun dismissedKey(accountKey: String) = "dismissed_${accountKey.ifBlank { "anon" }}"
    private fun prefKey(accountKey: String, name: String) = "pref_${accountKey.ifBlank { "anon" }}_$name"

    fun getReadIds(context: Context, accountKey: String): Set<String> =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getStringSet(readKey(accountKey), emptySet())
            ?.toSet().orEmpty()

    fun markRead(context: Context, accountKey: String, id: String) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val next = (prefs.getStringSet(readKey(accountKey), emptySet()) ?: emptySet()).toMutableSet()
        next.add(id)
        prefs.edit().putStringSet(readKey(accountKey), next).apply()
    }

    fun markAllRead(context: Context, accountKey: String, ids: Collection<String>) {
        if (ids.isEmpty()) return
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val next = (prefs.getStringSet(readKey(accountKey), emptySet()) ?: emptySet()).toMutableSet()
        next.addAll(ids)
        prefs.edit().putStringSet(readKey(accountKey), next).apply()
    }

    fun getDismissedIds(context: Context, accountKey: String): Set<String> =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getStringSet(dismissedKey(accountKey), emptySet())
            ?.toSet().orEmpty()

    fun dismiss(context: Context, accountKey: String, id: String) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val next = (prefs.getStringSet(dismissedKey(accountKey), emptySet()) ?: emptySet()).toMutableSet()
        next.add(id)
        prefs.edit().putStringSet(dismissedKey(accountKey), next).apply()
    }

    fun loadPreferences(context: Context, accountKey: String): NotificationPreferences {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return NotificationPreferences(
            lecturesEnabled = prefs.getBoolean(prefKey(accountKey, "lectures"), true),
            pdfsEnabled = prefs.getBoolean(prefKey(accountKey, "pdfs"), true),
            examsEnabled = prefs.getBoolean(prefKey(accountKey, "exams"), true),
            adminEnabled = prefs.getBoolean(prefKey(accountKey, "admin"), true),
            appUpdatesEnabled = prefs.getBoolean(prefKey(accountKey, "updates"), true),
            studyRemindersEnabled = prefs.getBoolean(prefKey(accountKey, "reminders"), false),
            friendsEnabled = prefs.getBoolean(prefKey(accountKey, "friends"), true),
        )
    }

    fun savePreferences(context: Context, accountKey: String, value: NotificationPreferences) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean(prefKey(accountKey, "lectures"), value.lecturesEnabled)
            .putBoolean(prefKey(accountKey, "pdfs"), value.pdfsEnabled)
            .putBoolean(prefKey(accountKey, "exams"), value.examsEnabled)
            .putBoolean(prefKey(accountKey, "admin"), value.adminEnabled)
            .putBoolean(prefKey(accountKey, "updates"), value.appUpdatesEnabled)
            .putBoolean(prefKey(accountKey, "reminders"), value.studyRemindersEnabled)
            .putBoolean(prefKey(accountKey, "friends"), value.friendsEnabled)
            .apply()
    }
}
