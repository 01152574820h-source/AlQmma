package com.example.data

import android.content.Context
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.security.SecureRandom
import java.util.Date
import java.util.concurrent.TimeUnit

class AlQimmaRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val random = SecureRandom()

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("يجب تسجيل الدخول بحساب جوجل أولاً.")

    private fun isOwnerEmail(): Boolean {
        val user = auth.currentUser ?: return false
        return user.email.equals(OWNER_EMAIL, ignoreCase = true) && user.isEmailVerified
    }

    private fun <T> Flow<T>.logAndRethrow(op: OperationType, path: String, uid: String): Flow<T> =
        catch { error ->
            val firestoreErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreErr == null && error is CancellationException) throw error
            val ex = firestoreErr ?: (error as? Exception)
            if (ex != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(ex, op, path)
            }
            throw error
        }

    // --- USER PROFILE & BOOTSTRAP ---
    suspend fun ensureUserProfile(uid: String, defaultName: String): Result<Unit> {
        val docRef = db.collection("users").document(uid)
        return try {
            val snap = docRef.get().await()
            val ownerBootstrap = isOwnerEmail()
            val cleanName = defaultName.trim().take(60).ifBlank { "طالب القمة" }
            if (!snap.exists()) {
                val role = if (ownerBootstrap) UserRole.ADMIN.name else UserRole.STUDENT.name
                val plan = if (ownerBootstrap) PlanTier.YEARLY.name else PlanTier.FREE.name
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to cleanName,
                    "grade" to Grade.THIRD.name,
                    "track" to Track.SCIENCE.name,
                    "school" to "",
                    "role" to role,
                    "planTier" to plan,
                    "accountStatus" to "ACTIVE",
                    "xp" to 0L,
                    "streakDays" to 1L,
                    "lessonsCompleted" to 0L,
                    "examsTaken" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()

                val lbPayload = mapOf(
                    "userId" to uid,
                    "displayName" to cleanName,
                    "grade" to Grade.THIRD.name,
                    "track" to Track.SCIENCE.name,
                    "xp" to 0L,
                    "streakDays" to 1L,
                    "visibility" to "PUBLIC",
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                db.collection("leaderboard").document(uid).set(lbPayload).await()
            } else if (ownerBootstrap) {
                val existingRole = snap.getString("role")
                val existingPlan = snap.getString("planTier")
                if (existingRole != UserRole.ADMIN.name || existingPlan != PlanTier.YEARLY.name) {
                    docRef.update(
                        mapOf(
                            "role" to UserRole.ADMIN.name,
                            "planTier" to PlanTier.YEARLY.name,
                            "accountStatus" to "ACTIVE",
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                }
            }
            if (ownerBootstrap) {
                runCatching {
                    val adminDoc = db.collection("admins").document(uid)
                    if (!adminDoc.get().await().exists()) {
                        adminDoc.set(
                            mapOf(
                                "userId" to uid,
                                "displayName" to cleanName,
                                "createdAt" to FieldValue.serverTimestamp(),
                            )
                        ).await()
                    }
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    fun observeProfile(uid: String): Flow<UserProfile?> = flow {
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { it.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logAndRethrow(OperationType.GET, path, uid)
        )
    }

    suspend fun updateOwnProfile(
        displayName: String,
        grade: Grade,
        track: Track,
        school: String,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("غير مسجل"))
        val path = "users/$uid"
        return try {
            val cleanName = displayName.trim().take(80).ifBlank { "طالب القمة" }
            val cleanSchool = school.trim().take(120)
            val batch = db.batch()
            batch.update(
                db.collection("users").document(uid),
                mapOf(
                    "displayName" to cleanName,
                    "grade" to grade.name,
                    "track" to track.name,
                    "school" to cleanSchool,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.set(
                db.collection("leaderboard").document(uid),
                mapOf(
                    "userId" to uid,
                    "displayName" to cleanName,
                    "grade" to grade.name,
                    "track" to track.name,
                    "visibility" to "PUBLIC",
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
                com.google.firebase.firestore.SetOptions.merge()
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun markLessonCompleted(lesson: Lesson): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("غير مسجل"))
        val path = "users/$uid"
        return try {
            val batch = db.batch()
            batch.update(
                db.collection("users").document(uid),
                mapOf(
                    "lessonsCompleted" to FieldValue.increment(1L),
                    "xp" to FieldValue.increment(25L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.update(
                db.collection("leaderboard").document(uid),
                mapOf(
                    "xp" to FieldValue.increment(25L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- STUDENT STREAMS ---
    fun observePublishedLessons(uid: String): Flow<List<Lesson>> = flow {
        emitAll(
            db.collection("lessons")
                .whereEqualTo("visibility", "PUBLISHED")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Lesson::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.orderIndex }
                }
                .logAndRethrow(OperationType.LIST, "lessons", uid)
        )
    }

    fun observePublishedExams(uid: String): Flow<List<Exam>> = flow {
        emitAll(
            db.collection("exams")
                .whereEqualTo("visibility", "PUBLISHED")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Exam::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logAndRethrow(OperationType.LIST, "exams", uid)
        )
    }

    fun observeAttempts(uid: String): Flow<List<ExamAttempt>> = flow {
        val path = "users/$uid/attempts"
        emitAll(
            db.collection("users").document(uid).collection("attempts")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { it.toObjects(ExamAttempt::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logAndRethrow(OperationType.LIST, path, uid)
        )
    }

    suspend fun submitExamAttempt(
        exam: Exam,
        score: Int,
        totalQuestions: Int,
    ): Result<ExamAttempt> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("غير مسجل"))
        val safeTotal = totalQuestions.coerceAtLeast(1)
        val percent = ((score * 100) / safeTotal).coerceIn(0, 100)
        val passed = percent >= exam.passPercent.toInt()
        val xpGain = if (passed) 60L + (percent / 2L) else 15L
        val attemptRef = db.collection("users").document(uid).collection("attempts").document()
        return try {
            val batch = db.batch()
            batch.set(
                attemptRef,
                mapOf(
                    "examId" to exam.id.ifBlank { "custom" },
                    "examTitle" to exam.title.take(140),
                    "subject" to exam.subject.take(80),
                    "score" to score.toLong(),
                    "totalQuestions" to safeTotal.toLong(),
                    "percent" to percent.toLong(),
                    "passed" to passed,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.update(
                db.collection("users").document(uid),
                mapOf(
                    "examsTaken" to FieldValue.increment(1L),
                    "xp" to FieldValue.increment(xpGain),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.update(
                db.collection("leaderboard").document(uid),
                mapOf(
                    "xp" to FieldValue.increment(xpGain),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(
                ExamAttempt(
                    id = attemptRef.id,
                    examId = exam.id,
                    examTitle = exam.title,
                    subject = exam.subject,
                    score = score.toLong(),
                    totalQuestions = safeTotal.toLong(),
                    percent = percent.toLong(),
                    passed = passed,
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, attemptRef.path)
            Result.failure(e)
        }
    }

    fun observeStudyTasks(uid: String): Flow<List<StudyTask>> = flow {
        val path = "users/$uid/study_tasks"
        emitAll(
            db.collection("users").document(uid).collection("study_tasks")
                .snapshots()
                .map { snap ->
                    snap.toObjects(StudyTask::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.completed }
                }
                .logAndRethrow(OperationType.LIST, path, uid)
        )
    }

    suspend fun addStudyTask(
        title: String,
        subject: String,
        dueLabel: String,
        priority: TaskPriority,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("غير مسجل"))
        val ref = db.collection("users").document(uid).collection("study_tasks").document()
        return try {
            val cleanTitle = title.trim().take(140)
            require(cleanTitle.isNotEmpty()) { "أدخل عنوان المهمة أولاً" }
            ref.set(
                mapOf(
                    "title" to cleanTitle,
                    "subject" to subject.trim().take(80).ifBlank { "عام" },
                    "dueLabel" to dueLabel.trim().take(60).ifBlank { "اليوم" },
                    "priority" to priority.name,
                    "completed" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun toggleStudyTask(taskId: String, completed: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("غير مسجل"))
        val ref = db.collection("users").document(uid).collection("study_tasks").document(taskId)
        return try {
            ref.update(
                mapOf(
                    "completed" to completed,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun deleteStudyTask(taskId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("غير مسجل"))
        val ref = db.collection("users").document(uid).collection("study_tasks").document(taskId)
        return try {
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, ref.path)
            Result.failure(e)
        }
    }

    fun observeLeaderboard(uid: String): Flow<List<LeaderboardEntry>> = flow {
        emitAll(
            db.collection("leaderboard")
                .whereEqualTo("visibility", "PUBLIC")
                .snapshots()
                .map { snap ->
                    snap.toObjects(LeaderboardEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.xp }
                }
                .logAndRethrow(OperationType.LIST, "leaderboard", uid)
        )
    }

    fun observePublicAnnouncements(uid: String): Flow<List<Announcement>> = flow {
        emitAll(
            db.collection("announcements")
                .whereEqualTo("visibility", "PUBLIC")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Announcement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(OperationType.LIST, "announcements", uid)
        )
    }

    // --- COMMUNITIES (Groups & Channels) ---
    fun observePublicCommunities(uid: String): Flow<List<Community>> = flow {
        emitAll(
            db.collection("communities")
                .whereEqualTo("visibility", "PUBLIC")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Community::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.memberCount }
                }
                .logAndRethrow(OperationType.LIST, "communities", uid)
        )
    }

    /**
     * Checks in real time whether the signed-in student has a verified member record
     * under `/communities/{communityId}/members/{uid}`.
     */
    fun observeIsCommunityMember(uid: String, communityId: String): Flow<Boolean> = flow {
        val path = "communities/$communityId/members/$uid"
        emitAll(
            db.collection("communities").document(communityId)
                .collection("members").document(uid)
                .snapshots()
                .map { it.exists() }
                .logAndRethrow(OperationType.GET, path, uid)
        )
    }

    /**
     * Creates a deterministic Egypt governorate/district/school group in Firestore if it does not
     * exist yet (always starting with **memberCount = 0** per zero-trust rules).
     */
    suspend fun ensureLocalCommunityExists(community: Community): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("غير مسجل"))
        if (!community.id.matches(Regex("^loc_(gov|dist|school)_[a-zA-Z0-9_]+$"))) {
            return Result.success(Unit)
        }
        val ref = db.collection("communities").document(community.id)
        return try {
            val snap = ref.get().await()
            if (!snap.exists()) {
                val payload = mapOf<String, Any?>(
                    "name" to community.name.trim().take(100),
                    "description" to community.description.trim().take(500).ifBlank { "مجموعة طلابية في منصة القمة" },
                    "communityType" to CommunityType.GROUP.name,
                    "grade" to community.grade,
                    "subject" to community.subject.trim().take(80).ifBlank { "مدرستي" },
                    "pinnedNotice" to community.pinnedNotice.trim().take(500).ifBlank { null },
                    "accessLevel" to AccessLevel.FREE.name,
                    "visibility" to "PUBLIC",
                    "memberCount" to 0L,
                    "createdByUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    /**
     * Atomic, idempotent join: creates `/communities/{cid}/members/{uid}` and increments
     * `memberCount` by exactly +1. Enforced by Firestore rules so double-joins can NEVER inflate counts.
     */
    suspend fun joinCommunity(community: Community, displayName: String): Result<Boolean> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("غير مسجل"))
        val ref = db.collection("communities").document(community.id)
        val memberRef = ref.collection("members").document(uid)
        return try {
            ensureLocalCommunityExists(community).getOrThrow()
            val alreadyMember = memberRef.get().await().exists()
            if (alreadyMember) {
                return Result.success(false)
            }
            val batch = db.batch()
            batch.set(
                memberRef,
                mapOf(
                    "communityId" to community.id,
                    "userId" to uid,
                    "displayName" to displayName.trim().take(80).ifBlank { "طالب القمة" },
                    "joinedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.update(
                ref,
                mapOf(
                    "memberCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(true)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    /**
     * Atomic leave: removes `/communities/{cid}/members/{uid}` and decrements `memberCount` by 1.
     */
    suspend fun leaveCommunity(communityId: String): Result<Boolean> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("غير مسجل"))
        val ref = db.collection("communities").document(communityId)
        val memberRef = ref.collection("members").document(uid)
        return try {
            val commSnap = ref.get().await()
            val commType = commSnap.getString("communityType").orEmpty()
            if (commType == CommunityType.CHANNEL.name) {
                return Result.failure(IllegalStateException("لا يمكن مغادرة القنوات الرسمية لمنصة القمة"))
            }
            val exists = memberRef.get().await().exists()
            if (!exists) return Result.success(false)
            val batch = db.batch()
            batch.delete(memberRef)
            batch.update(
                ref,
                mapOf(
                    "memberCount" to FieldValue.increment(-1L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(true)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    fun observeCommunityMessages(uid: String, communityId: String): Flow<List<CommunityMessage>> = flow {
        val path = "communities/$communityId/messages"
        emitAll(
            db.collection("communities").document(communityId).collection("messages")
                .whereEqualTo("communityVisibility", "PUBLIC")
                .snapshots()
                .map { snap ->
                    snap.toObjects(CommunityMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(OperationType.LIST, path, uid)
        )
    }

    suspend fun sendCommunityMessage(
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
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("غير مسجل"))
        val ref = db.collection("communities").document(community.id).collection("messages").document()
        return try {
            ensureLocalCommunityExists(community).getOrThrow()
            val cleanBody = body.trim().take(2000)
            require(cleanBody.isNotEmpty() || attachmentUrl.isNotBlank()) { "اكتب نص الرسالة أو أرفق ملفاً" }
            val safeBody = cleanBody.ifBlank { attachmentLabel.trim().ifBlank { "مرفق" } }
            val cleanUrl = attachmentUrl.trim().take(500).takeIf { it.startsWith("http://", ignoreCase = true) || it.startsWith("https://", ignoreCase = true) }
            val cleanType = when (attachmentType.uppercase()) {
                "IMAGE" -> "IMAGE"
                "FILE" -> "FILE"
                else -> if (cleanUrl != null) "FILE" else null
            }
            val payload = mapOf<String, Any?>(
                "communityId" to community.id,
                "communityType" to community.communityType,
                "communityVisibility" to community.visibility,
                "authorUid" to uid,
                "authorName" to authorName.trim().take(80).ifBlank { "عضو القمة" },
                "authorRole" to authorRole.name,
                "body" to safeBody,
                "attachmentLabel" to attachmentLabel.trim().take(140).ifBlank { null },
                "attachmentUrl" to cleanUrl,
                "attachmentType" to cleanType,
                "replyToMessageId" to replyToMessageId.trim().take(128).ifBlank { null },
                "replyToAuthorName" to replyToAuthorName.trim().take(80).ifBlank { null },
                "replyToSnippet" to replyToSnippet.trim().take(180).ifBlank { null },
                "createdAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun deleteCommunityMessage(communityId: String, messageId: String): Result<Unit> {
        val ref = db.collection("communities").document(communityId).collection("messages").document(messageId)
        return try {
            requireUserId()
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, ref.path)
            Result.failure(e)
        }
    }

    fun observeMessageReactions(
        uid: String,
        communityId: String,
        messageId: String,
    ): Flow<List<MessageReaction>> = flow {
        val path = "communities/$communityId/messages/$messageId/reactions"
        emitAll(
            db.collection("communities").document(communityId)
                .collection("messages").document(messageId)
                .collection("reactions")
                .snapshots()
                .map { snap ->
                    snap.toObjects(MessageReaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logAndRethrow(OperationType.LIST, path, uid)
        )
    }

    suspend fun toggleMessageReaction(
        communityId: String,
        messageId: String,
        emoji: String,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("غير مسجل"))
        if (emoji !in COMMUNITY_REACTION_EMOJIS) {
            return Result.failure(IllegalArgumentException("تفاعل غير مدعوم"))
        }
        val ref = db.collection("communities").document(communityId)
            .collection("messages").document(messageId)
            .collection("reactions").document(uid)
        return try {
            val snap = ref.get().await()
            val existingEmoji = snap.getString("emoji")
            if (snap.exists() && existingEmoji == emoji) {
                ref.delete().await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "emoji" to emoji,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
            Result.failure(e)
        }
    }

    // --- STUDENT SUBSCRIPTION CODE REDEMPTION (ATOMIC BATCH) ---
    suspend fun redeemSubscriptionCode(
        rawCode: String,
        studentName: String,
    ): Result<SubscriptionCode> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("غير مسجل"))
        val code = rawCode.trim().uppercase().replace(" ", "")
        if (code.length < 4 || !Regex("^[A-Z0-9_\\-]+$").matches(code)) {
            return Result.failure(IllegalArgumentException("صيغة الكود غير صحيحة."))
        }
        val codeRef = db.collection("subscription_codes").document(code)
        val userRef = db.collection("users").document(uid)
        return try {
            val snap = codeRef.get().await()
            if (!snap.exists()) {
                return Result.failure(IllegalArgumentException("هذا الكود غير موجود. تأكد من كتابته بشكل صحيح."))
            }
            val codeObj = snap.toObject(SubscriptionCode::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalStateException("تعذر قراءة بيانات الكود."))

            when (codeObj.statusEnum) {
                CodeStatus.USED -> return Result.failure(IllegalStateException("تم استخدام هذا الكود مسبقاً."))
                CodeStatus.REVOKED -> return Result.failure(IllegalStateException("تم إلغاء هذا الكود من قبل الإدارة."))
                CodeStatus.ACTIVE -> Unit
            }

            val expiryMillis = System.currentTimeMillis() + TimeUnit.DAYS.toMillis(codeObj.durationDays.coerceAtLeast(1L))
            val expiryTs = Timestamp(Date(expiryMillis))

            val batch = db.batch()
            batch.update(
                codeRef,
                mapOf(
                    "status" to CodeStatus.USED.name,
                    "usedByUid" to uid,
                    "usedByName" to studentName.trim().take(80).ifBlank { "طالب" },
                    "usedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.update(
                userRef,
                mapOf(
                    "planTier" to codeObj.planTier,
                    "lastRedeemedCode" to code,
                    "subscriptionExpiresAt" to expiryTs,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(codeObj)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, codeRef.path)
            Result.failure(e)
        }
    }

    // --- OWNER / ADMIN STREAMS ---
    fun observeAllCodes(uid: String): Flow<List<SubscriptionCode>> = flow {
        emitAll(
            db.collection("subscription_codes")
                .snapshots()
                .map { snap ->
                    snap.toObjects(SubscriptionCode::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(OperationType.LIST, "subscription_codes", uid)
        )
    }

    fun observeAllUsers(uid: String): Flow<List<UserProfile>> = flow {
        emitAll(
            db.collection("users")
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.xp }
                }
                .logAndRethrow(OperationType.LIST, "users", uid)
        )
    }

    // --- OWNER / ADMIN MUTATIONS ---
    private fun generateSingleCode(prefix: String): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val cleanPrefix = prefix.trim().uppercase().replace(Regex("[^A-Z0-9]"), "").take(6).ifBlank { "QM" }
        val part1 = (0 until 4).map { alphabet[random.nextInt(alphabet.length)] }.joinToString("")
        val part2 = (0 until 4).map { alphabet[random.nextInt(alphabet.length)] }.joinToString("")
        return "$cleanPrefix-$part1-$part2"
    }

    suspend fun generateSubscriptionCodes(
        prefix: String,
        count: Int,
        planTier: PlanTier,
        durationDays: Int,
        gradeScope: GradeScope,
        subjectScope: String,
        batchName: String,
        note: String,
    ): Result<List<String>> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("غير مسجل"))
        val safeCount = count.coerceIn(1, 50)
        val safeDays = durationDays.coerceIn(1, 3650)
        val generated = mutableListOf<String>()
        return try {
            val batch = db.batch()
            val cleanBatch = batchName.trim().take(80).ifBlank { "دفعة جديدة" }
            val cleanSubject = subjectScope.trim().take(80).ifBlank { "ALL" }
            val cleanNote = note.trim().take(200)
            val uniqueCodes = mutableSetOf<String>()
            while (uniqueCodes.size < safeCount) {
                uniqueCodes.add(generateSingleCode(prefix))
            }
            uniqueCodes.forEach { code ->
                generated.add(code)
                val ref = db.collection("subscription_codes").document(code)
                val payload = mapOf<String, Any?>(
                    "code" to code,
                    "planTier" to planTier.name,
                    "durationDays" to safeDays.toLong(),
                    "subjectScope" to cleanSubject,
                    "gradeScope" to gradeScope.name,
                    "status" to CodeStatus.ACTIVE.name,
                    "batchName" to cleanBatch,
                    "note" to cleanNote.ifBlank { null },
                    "createdByUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                batch.set(ref, payload)
            }
            batch.commit().await()
            Result.success(generated)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "subscription_codes")
            Result.failure(e)
        }
    }

    suspend fun updateCodeStatus(code: String, status: CodeStatus): Result<Unit> {
        val ref = db.collection("subscription_codes").document(code)
        return try {
            requireUserId()
            ref.update(
                mapOf(
                    "status" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun deleteCode(code: String): Result<Unit> {
        val ref = db.collection("subscription_codes").document(code)
        return try {
            requireUserId()
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun createLesson(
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
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("غير مسجل"))
        val ref = db.collection("lessons").document()
        return try {
            val payload = mapOf<String, Any?>(
                "title" to title.trim().take(140),
                "subject" to subject.trim().take(80),
                "unitName" to unitName.trim().take(100).ifBlank { "الوحدة الأولى" },
                "teacherName" to teacherName.trim().take(80).ifBlank { "فريق القمة" },
                "grade" to grade.name,
                "track" to track.name,
                "durationMinutes" to durationMinutes.coerceIn(1, 600).toLong(),
                "videoUrl" to videoUrl.trim().take(500).ifBlank { null },
                "summary" to summary.trim().take(2000).ifBlank { null },
                "accessLevel" to accessLevel.name,
                "visibility" to "PUBLISHED",
                "orderIndex" to (System.currentTimeMillis() % 1000L),
                "createdByUid" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun deleteLesson(lessonId: String): Result<Unit> {
        val ref = db.collection("lessons").document(lessonId)
        return try {
            requireUserId()
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun createExam(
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
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("غير مسجل"))
        val ref = db.collection("exams").document()
        return try {
            require(questions.isNotEmpty()) { "أضف سؤالاً واحداً على الأقل" }
            val qMaps = questions.take(60).map { q ->
                mapOf(
                    "text" to q.text.trim().take(1000),
                    "options" to if (q.isEssay) emptyList<String>() else q.options.map { it.trim() },
                    "correctIndex" to if (q.isEssay) 0L else q.correctIndex,
                    "explanation" to q.explanation.trim().take(1000),
                    "type" to if (q.isEssay) "ESSAY" else "MCQ",
                    "modelAnswer" to q.modelAnswer.trim().take(2000),
                    "marks" to q.safeMarks.toLong().coerceIn(1L, 50L),
                )
            }
            val payload = mutableMapOf<String, Any?>(
                "title" to title.trim().take(140),
                "subject" to subject.trim().take(80),
                "grade" to grade.name,
                "track" to track.name,
                "durationMinutes" to durationMinutes.coerceIn(1, 360).toLong(),
                "passPercent" to passPercent.coerceIn(1, 100).toLong(),
                "accessLevel" to accessLevel.name,
                "visibility" to "PUBLISHED",
                "questionCount" to qMaps.size.toLong(),
                "questions" to qMaps,
                "createdByUid" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (unitName.isNotBlank()) payload["unitName"] = unitName.trim().take(100)
            if (pdfUrl.isNotBlank()) payload["pdfUrl"] = pdfUrl.trim().take(500)
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun deleteExam(examId: String): Result<Unit> {
        val ref = db.collection("exams").document(examId)
        return try {
            requireUserId()
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun createCommunity(
        name: String,
        description: String,
        type: CommunityType,
        grade: GradeScope,
        subject: String,
        pinnedNotice: String,
        accessLevel: AccessLevel,
        coverImageUrl: String = "",
        requiredForContent: Boolean = false,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("غير مسجل"))
        val ref = db.collection("communities").document()
        return try {
            val cleanCover = coverImageUrl.trim().take(500).takeIf { it.startsWith("http://", ignoreCase = true) || it.startsWith("https://", ignoreCase = true) }
            val payload = mapOf<String, Any?>(
                "name" to name.trim().take(100),
                "description" to description.trim().take(500),
                "communityType" to type.name,
                "grade" to grade.name,
                "subject" to subject.trim().take(80).ifBlank { "عام" },
                "pinnedNotice" to pinnedNotice.trim().take(500).ifBlank { null },
                "coverImageUrl" to cleanCover,
                "moderatorUids" to emptyList<String>(),
                "requiredForContent" to requiredForContent,
                "accessLevel" to accessLevel.name,
                "visibility" to "PUBLIC",
                "memberCount" to 0L,
                "createdByUid" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun updateCommunity(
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
    ): Result<Unit> {
        val ref = db.collection("communities").document(id)
        return try {
            requireUserId()
            val cleanCover = coverImageUrl.trim().take(500).takeIf { it.startsWith("http://", ignoreCase = true) || it.startsWith("https://", ignoreCase = true) }.orEmpty()
            val updates = mapOf<String, Any>(
                "name" to name.trim().take(100),
                "description" to description.trim().take(500),
                "communityType" to type.name,
                "grade" to grade.name,
                "subject" to subject.trim().take(80).ifBlank { "عام" },
                "pinnedNotice" to pinnedNotice.trim().take(500),
                "coverImageUrl" to cleanCover,
                "moderatorUids" to moderatorUids.distinct().take(20),
                "requiredForContent" to requiredForContent,
                "accessLevel" to accessLevel.name,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            ref.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun pinCommunityMessage(communityId: String, pinnedNotice: String): Result<Unit> {
        val ref = db.collection("communities").document(communityId)
        return try {
            requireUserId()
            ref.update(
                mapOf(
                    "pinnedNotice" to pinnedNotice.trim().take(500),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun listCommunityMembers(communityId: String): Result<List<CommunityMember>> {
        val path = "communities/$communityId/members"
        return try {
            requireUserId()
            val snap = db.collection("communities").document(communityId)
                .collection("members").get().await()
            Result.success(
                snap.toObjects(CommunityMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun removeCommunityMember(communityId: String, userId: String): Result<Unit> {
        val commRef = db.collection("communities").document(communityId)
        val memberRef = commRef.collection("members").document(userId)
        return try {
            requireUserId()
            db.runTransaction { tx ->
                val commSnap = tx.get(commRef)
                val memberSnap = tx.get(memberRef)
                if (memberSnap.exists()) {
                    tx.delete(memberRef)
                    val cur = commSnap.getLong("memberCount") ?: 0L
                    tx.update(
                        commRef,
                        mapOf(
                            "memberCount" to (cur - 1L).coerceAtLeast(0L),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, memberRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteCommunity(communityId: String): Result<Unit> {
        val ref = db.collection("communities").document(communityId)
        return try {
            requireUserId()
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun createAnnouncement(
        title: String,
        body: String,
        category: AnnouncementCategory,
        grade: GradeScope,
        linkUrl: String,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("غير مسجل"))
        val ref = db.collection("announcements").document()
        return try {
            val payload = mapOf<String, Any?>(
                "title" to title.trim().take(140),
                "body" to body.trim().take(1500),
                "category" to category.name,
                "grade" to grade.name,
                "linkUrl" to linkUrl.trim().take(500).ifBlank { null },
                "status" to "ACTIVE",
                "visibility" to "PUBLIC",
                "createdByUid" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun deleteAnnouncement(id: String): Result<Unit> {
        val ref = db.collection("announcements").document(id)
        return try {
            requireUserId()
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun adminUpdateUserAccess(
        targetUid: String,
        planTier: PlanTier,
        role: UserRole,
        accountStatus: String,
    ): Result<Unit> {
        val ref = db.collection("users").document(targetUid)
        return try {
            requireUserId()
            val batch = db.batch()
            val updates = mutableMapOf<String, Any>(
                "planTier" to planTier.name,
                "role" to role.name,
                "accountStatus" to accountStatus,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (planTier != PlanTier.FREE) {
                updates["subscriptionExpiresAt"] = Timestamp(
                    Date(System.currentTimeMillis() + TimeUnit.DAYS.toMillis(planTier.defaultDays.toLong().coerceAtLeast(30L)))
                )
            }
            batch.update(ref, updates)
            if (role == UserRole.ADMIN) {
                batch.set(
                    db.collection("admins").document(targetUid),
                    mapOf(
                        "userId" to targetUid,
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun seedInitialCurriculum(): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("غير مسجل"))
        return try {
            val batch = db.batch()
            CurriculumSeed.sampleLessons(uid).forEach { (id, fields) ->
                val map = fields.toMutableMap().filterValues { it != null }.toMutableMap()
                map["createdAt"] = FieldValue.serverTimestamp()
                map["updatedAt"] = FieldValue.serverTimestamp()
                batch.set(db.collection("lessons").document(id), map)
            }
            CurriculumSeed.sampleExams(uid).forEach { (id, fields) ->
                val map = fields.toMutableMap().filterValues { it != null }.toMutableMap()
                map["createdAt"] = FieldValue.serverTimestamp()
                map["updatedAt"] = FieldValue.serverTimestamp()
                batch.set(db.collection("exams").document(id), map)
            }
            CurriculumSeed.sampleCommunities(uid).forEach { (id, fields) ->
                val map = fields.toMutableMap().filterValues { it != null }.toMutableMap()
                map["createdAt"] = FieldValue.serverTimestamp()
                map["updatedAt"] = FieldValue.serverTimestamp()
                batch.set(db.collection("communities").document(id), map)
            }
            CurriculumSeed.sampleAnnouncements(uid).forEach { (id, fields) ->
                val map = fields.toMutableMap().filterValues { it != null }.toMutableMap()
                map["createdAt"] = FieldValue.serverTimestamp()
                map["updatedAt"] = FieldValue.serverTimestamp()
                batch.set(db.collection("announcements").document(id), map)
            }
            CurriculumSeed.sampleLibraryItems(uid).forEach { (id, fields) ->
                val map = fields.toMutableMap().filterValues { it != null }.toMutableMap()
                map["createdAt"] = FieldValue.serverTimestamp()
                map["updatedAt"] = FieldValue.serverTimestamp()
                batch.set(db.collection("library_items").document(id), map)
            }
            CurriculumSeed.sampleShorts(uid).forEach { (id, fields) ->
                val map = fields.toMutableMap().filterValues { it != null }.toMutableMap()
                map["createdAt"] = FieldValue.serverTimestamp()
                map["updatedAt"] = FieldValue.serverTimestamp()
                batch.set(db.collection("shorts").document(id), map)
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "seed")
            Result.failure(e)
        }
    }

    // --- EXAM UPDATE (MULTI-QUESTION EDITOR) ---
    suspend fun updateExam(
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
    ): Result<Unit> {
        val ref = db.collection("exams").document(examId)
        return try {
            requireUserId()
            require(questions.isNotEmpty()) { "أضف سؤالاً واحداً على الأقل" }
            val qMaps = questions.take(60).map { q ->
                mapOf(
                    "text" to q.text.trim().take(1000),
                    "options" to if (q.isEssay) emptyList<String>() else q.options.map { it.trim() },
                    "correctIndex" to if (q.isEssay) 0L else q.correctIndex,
                    "explanation" to q.explanation.trim().take(1000),
                    "type" to if (q.isEssay) "ESSAY" else "MCQ",
                    "modelAnswer" to q.modelAnswer.trim().take(2000),
                    "marks" to q.safeMarks.toLong().coerceIn(1L, 50L),
                )
            }
            val payload = mutableMapOf<String, Any?>(
                "title" to title.trim().take(140),
                "subject" to subject.trim().take(80),
                "grade" to grade.name,
                "track" to track.name,
                "durationMinutes" to durationMinutes.coerceIn(1, 360).toLong(),
                "passPercent" to passPercent.coerceIn(1, 100).toLong(),
                "accessLevel" to accessLevel.name,
                "questionCount" to qMaps.size.toLong(),
                "questions" to qMaps,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (unitName.isNotBlank()) payload["unitName"] = unitName.trim().take(100)
            if (pdfUrl.isNotBlank()) payload["pdfUrl"] = pdfUrl.trim().take(500)
            ref.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    // --- PDF NOTES LIBRARY ---
    fun observeLibraryItems(uid: String): Flow<List<LibraryItem>> = flow {
        emitAll(
            db.collection("library_items")
                .whereEqualTo("visibility", "PUBLISHED")
                .snapshots()
                .map { snap ->
                    snap.toObjects(LibraryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(OperationType.LIST, "library_items", uid)
        )
    }

    suspend fun createLibraryItem(
        title: String,
        subject: String,
        grade: GradeScope,
        teacherName: String,
        description: String,
        pagesCount: Int,
        pdfUrl: String,
        accessLevel: AccessLevel,
        coverImageUrl: String = "",
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("غير مسجل"))
        val ref = db.collection("library_items").document()
        return try {
            val payload = mapOf<String, Any?>(
                "title" to title.trim().take(140),
                "subject" to subject.trim().take(80),
                "grade" to grade.name,
                "teacherName" to teacherName.trim().take(80).ifBlank { "فريق القمة" },
                "description" to description.trim().take(2000).ifBlank { "ملخص منظم للمراجعة" },
                "pagesCount" to pagesCount.coerceIn(1, 2000).toLong(),
                "pdfUrl" to pdfUrl.trim().take(500).ifBlank { null },
                "coverImageUrl" to coverImageUrl.trim().take(500).ifBlank { null },
                "accessLevel" to accessLevel.name,
                "visibility" to "PUBLISHED",
                "createdByUid" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun updateLibraryItem(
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
    ): Result<Unit> {
        val ref = db.collection("library_items").document(id)
        return try {
            requireUserId()
            val payload = mutableMapOf<String, Any?>(
                "title" to title.trim().take(140),
                "subject" to subject.trim().take(80),
                "grade" to grade.name,
                "teacherName" to teacherName.trim().take(80).ifBlank { "فريق القمة" },
                "description" to description.trim().take(2000).ifBlank { "ملخص منظم للمراجعة" },
                "pagesCount" to pagesCount.coerceIn(1, 2000).toLong(),
                "pdfUrl" to pdfUrl.trim().take(500).ifBlank { FieldValue.delete() },
                "coverImageUrl" to coverImageUrl.trim().take(500).ifBlank { FieldValue.delete() },
                "accessLevel" to accessLevel.name,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            ref.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun deleteLibraryItem(id: String): Result<Unit> {
        val ref = db.collection("library_items").document(id)
        return try {
            requireUserId()
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, ref.path)
            Result.failure(e)
        }
    }

    // --- STUDY SHORTS ---
    fun observeShorts(uid: String): Flow<List<StudyShort>> = flow {
        emitAll(
            db.collection("shorts")
                .whereEqualTo("visibility", "PUBLISHED")
                .snapshots()
                .map { snap ->
                    snap.toObjects(StudyShort::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareBy<StudyShort> { if (it.orderIndex > 0L) it.orderIndex else Long.MAX_VALUE }
                                .thenByDescending { it.createdAt?.seconds ?: 0L }
                        )
                }
                .logAndRethrow(OperationType.LIST, "shorts", uid)
        )
    }

    fun observeAllShortsForAdmin(uid: String): Flow<List<StudyShort>> = flow {
        emitAll(
            db.collection("shorts")
                .snapshots()
                .map { snap ->
                    snap.toObjects(StudyShort::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareBy<StudyShort> { if (it.orderIndex > 0L) it.orderIndex else Long.MAX_VALUE }
                                .thenByDescending { it.createdAt?.seconds ?: 0L }
                        )
                }
                .logAndRethrow(OperationType.LIST, "shorts", uid)
        )
    }

    suspend fun likeShort(shortId: String): Result<Unit> {
        val ref = db.collection("shorts").document(shortId)
        return try {
            requireUserId()
            ref.update(
                mapOf(
                    "likesCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun createShort(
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
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("غير مسجل"))
        val ref = db.collection("shorts").document()
        val detectedSource = when (MediaUrlHelper.detectReelSource(youtubeUrl)) {
            ReelSourceType.YOUTUBE -> "YOUTUBE"
            ReelSourceType.TIKTOK -> "TIKTOK"
            ReelSourceType.DIRECT_VIDEO -> "DIRECT"
            ReelSourceType.UNSUPPORTED -> "TIP"
        }
        return try {
            val payload = mapOf<String, Any?>(
                "title" to title.trim().take(140),
                "subject" to subject.trim().take(80),
                "grade" to grade.name,
                "teacherName" to teacherName.trim().take(80).ifBlank { "فريق القمة" },
                "durationSec" to durationSec.coerceIn(5, 600).toLong(),
                "keyTakeaway" to keyTakeaway.trim().take(1500),
                "youtubeUrl" to youtubeUrl.trim().take(500).ifBlank { null },
                "description" to description.trim().take(1000).ifBlank { null },
                "track" to track.name,
                "bacTrack" to bacTrack.trim().take(80).ifBlank { null },
                "lessonId" to lessonId.trim().take(128).ifBlank { null },
                "sourceType" to detectedSource,
                "orderIndex" to orderIndex.coerceIn(0L, 100000L),
                "sourceChannel" to sourceChannel.trim().take(120).ifBlank { null },
                "likesCount" to 0L,
                "accessLevel" to accessLevel.name,
                "visibility" to if (published) "PUBLISHED" else "DRAFT",
                "createdByUid" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun updateShort(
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
    ): Result<Unit> {
        val ref = db.collection("shorts").document(shortId)
        val detectedSource = when (MediaUrlHelper.detectReelSource(youtubeUrl)) {
            ReelSourceType.YOUTUBE -> "YOUTUBE"
            ReelSourceType.TIKTOK -> "TIKTOK"
            ReelSourceType.DIRECT_VIDEO -> "DIRECT"
            ReelSourceType.UNSUPPORTED -> "TIP"
        }
        return try {
            requireUserId()
            val payload = mapOf<String, Any?>(
                "title" to title.trim().take(140),
                "subject" to subject.trim().take(80),
                "grade" to grade.name,
                "teacherName" to teacherName.trim().take(80).ifBlank { "فريق القمة" },
                "durationSec" to durationSec.coerceIn(5, 600).toLong(),
                "keyTakeaway" to keyTakeaway.trim().take(1500),
                "youtubeUrl" to youtubeUrl.trim().take(500).ifBlank { FieldValue.delete() },
                "description" to description.trim().take(1000).ifBlank { FieldValue.delete() },
                "track" to track.name,
                "bacTrack" to bacTrack.trim().take(80).ifBlank { FieldValue.delete() },
                "lessonId" to lessonId.trim().take(128).ifBlank { FieldValue.delete() },
                "sourceType" to detectedSource,
                "orderIndex" to orderIndex.coerceIn(0L, 100000L),
                "sourceChannel" to sourceChannel.trim().take(120).ifBlank { FieldValue.delete() },
                "accessLevel" to accessLevel.name,
                "visibility" to if (published) "PUBLISHED" else "DRAFT",
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            ref.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun setShortVisibility(shortId: String, published: Boolean): Result<Unit> {
        val ref = db.collection("shorts").document(shortId)
        return try {
            requireUserId()
            ref.update(
                mapOf(
                    "visibility" to if (published) "PUBLISHED" else "DRAFT",
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun updateShortOrder(shortId: String, orderIndex: Long): Result<Unit> {
        val ref = db.collection("shorts").document(shortId)
        return try {
            requireUserId()
            ref.update(
                mapOf(
                    "orderIndex" to orderIndex.coerceIn(0L, 100000L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun updateShortAccessLevel(shortId: String, accessLevel: AccessLevel): Result<Unit> {
        val ref = db.collection("shorts").document(shortId)
        return try {
            requireUserId()
            ref.update(
                mapOf(
                    "accessLevel" to accessLevel.name,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun deleteShort(id: String): Result<Unit> {
        val ref = db.collection("shorts").document(id)
        return try {
            requireUserId()
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, ref.path)
            Result.failure(e)
        }
    }

    // --- SHORT VIDEO REPORTS ---
    fun observeShortReports(uid: String): Flow<List<ShortReport>> = flow {
        emitAll(
            db.collection("short_reports")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ShortReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(OperationType.LIST, "short_reports", uid)
        )
    }

    suspend fun submitShortReport(
        shortId: String,
        shortTitle: String,
        reporterName: String,
        reason: String,
        details: String,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("غير مسجل"))
        val ref = db.collection("short_reports").document()
        val safeReason = reason.takeIf {
            it in setOf("INAPPROPRIATE", "BROKEN_LINK", "WRONG_GRADE", "WRONG_SUBJECT", "COPYRIGHT", "OTHER")
        } ?: "OTHER"
        return try {
            val payload = mapOf<String, Any?>(
                "shortId" to shortId.trim().take(128),
                "shortTitle" to shortTitle.trim().take(140).ifBlank { "مقطع تعليمي" },
                "reporterUid" to uid,
                "reporterName" to reporterName.trim().take(80).ifBlank { "طالب القمة" },
                "reason" to safeReason,
                "details" to details.trim().take(800).ifBlank { null },
                "status" to "OPEN",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun updateShortReportStatus(
        reportId: String,
        status: String,
        adminNote: String = "",
    ): Result<Unit> {
        val ref = db.collection("short_reports").document(reportId)
        val safeStatus = status.takeIf { it in setOf("OPEN", "REVIEWED", "DISMISSED") } ?: "REVIEWED"
        return try {
            requireUserId()
            val payload = mutableMapOf<String, Any?>(
                "status" to safeStatus,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (adminNote.isNotBlank()) payload["adminNote"] = adminNote.trim().take(500)
            ref.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    // --- APPROVED VIDEO SOURCES (YOUTUBE / TIKTOK) ---
    fun observeApprovedSources(uid: String): Flow<List<ApprovedSource>> = flow {
        emitAll(
            db.collection("approved_sources")
                .whereEqualTo("enabled", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ApprovedSource::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.name }
                }
                .logAndRethrow(OperationType.LIST, "approved_sources", uid)
        )
    }

    fun observeAllApprovedSourcesForAdmin(uid: String): Flow<List<ApprovedSource>> = flow {
        emitAll(
            db.collection("approved_sources")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ApprovedSource::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(OperationType.LIST, "approved_sources", uid)
        )
    }

    suspend fun upsertApprovedSource(
        id: String? = null,
        name: String,
        platform: String,
        channelUrl: String,
        subject: String,
        grade: GradeScope,
        enabled: Boolean = true,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("غير مسجل"))
        val ref = if (id.isNullOrBlank()) db.collection("approved_sources").document()
        else db.collection("approved_sources").document(id)
        val safePlatform = if (platform.equals("TIKTOK", ignoreCase = true)) "TIKTOK" else "YOUTUBE"
        return try {
            if (id.isNullOrBlank()) {
                ref.set(
                    mapOf(
                        "name" to name.trim().take(100),
                        "platform" to safePlatform,
                        "channelUrl" to channelUrl.trim().take(500),
                        "subject" to subject.trim().take(80),
                        "grade" to grade.name,
                        "enabled" to enabled,
                        "createdByUid" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "name" to name.trim().take(100),
                        "platform" to safePlatform,
                        "channelUrl" to channelUrl.trim().take(500),
                        "subject" to subject.trim().take(80),
                        "grade" to grade.name,
                        "enabled" to enabled,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (id.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun deleteApprovedSource(id: String): Result<Unit> {
        val ref = db.collection("approved_sources").document(id)
        return try {
            requireUserId()
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, ref.path)
            Result.failure(e)
        }
    }

    // --- CLOUD REEL COMMENTS ---
    fun observeReelComments(uid: String, shortId: String): Flow<List<ReelComment>> = flow {
        val path = "shorts/$shortId/comments"
        emitAll(
            db.collection("shorts").document(shortId).collection("comments")
                .whereEqualTo("visibility", "PUBLIC")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ReelComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .logAndRethrow(OperationType.LIST, path, uid)
        )
    }

    suspend fun postReelComment(
        shortId: String,
        authorName: String,
        authorRole: UserRole,
        body: String,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("غير مسجل"))
        val cleanBody = body.trim()
        if (cleanBody.isEmpty()) return Result.failure(IllegalArgumentException("اكتب تعليقاً أولاً"))
        val ref = db.collection("shorts").document(shortId).collection("comments").document()
        return try {
            val payload = mapOf<String, Any?>(
                "shortId" to shortId,
                "authorUid" to uid,
                "authorName" to authorName.trim().take(80).ifBlank { "طالب القمة" },
                "authorRole" to authorRole.name,
                "body" to cleanBody.take(1000),
                "visibility" to "PUBLIC",
                "createdAt" to FieldValue.serverTimestamp(),
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun deleteReelComment(shortId: String, commentId: String): Result<Unit> {
        val ref = db.collection("shorts").document(shortId).collection("comments").document(commentId)
        return try {
            requireUserId()
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, ref.path)
            Result.failure(e)
        }
    }

    // --- CLOUD CREATOR SHORT SUBMISSIONS ---
    fun observeShortSubmissions(uid: String, isAdmin: Boolean): Flow<List<CloudShortSubmission>> = flow {
        val query = if (isAdmin) {
            db.collection("short_submissions")
        } else {
            db.collection("short_submissions").whereEqualTo("creatorUid", uid)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(CloudShortSubmission::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .logAndRethrow(OperationType.LIST, "short_submissions", uid)
        )
    }

    suspend fun submitShortSubmission(
        creatorName: String,
        creatorUsername: String,
        title: String,
        subject: String,
        grade: GradeScope,
        durationSec: Int,
        keyTakeaway: String,
        videoUrl: String,
        bioNote: String,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("غير مسجل"))
        val cleanTitle = title.trim()
        val cleanTakeaway = keyTakeaway.trim()
        if (cleanTitle.length < 2) return Result.failure(IllegalArgumentException("أدخل عنواناً واضحاً للمقطع"))
        if (cleanTakeaway.length < 2) return Result.failure(IllegalArgumentException("اكتب خلاصة سريعة للمقطع"))
        val cleanUrl = videoUrl.trim()
        if (cleanUrl.isNotEmpty() && !cleanUrl.startsWith("https://", ignoreCase = true)) {
            return Result.failure(IllegalArgumentException("استخدم رابط فيديو آمن يبدأ بـ https://"))
        }
        val ref = db.collection("short_submissions").document()
        return try {
            val payload = mapOf<String, Any?>(
                "creatorUid" to uid,
                "creatorName" to creatorName.trim().take(80).ifBlank { "صانع محتوى القمة" },
                "creatorUsername" to creatorUsername.trim().take(60).ifBlank { "creator" },
                "title" to cleanTitle.take(140),
                "subject" to subject.trim().take(80),
                "grade" to grade.name,
                "durationSec" to durationSec.coerceIn(5, 600).toLong(),
                "keyTakeaway" to cleanTakeaway.take(1500),
                "videoUrl" to cleanUrl.take(500).ifBlank { null },
                "bioNote" to bioNote.trim().take(300).ifBlank { null },
                "status" to "PENDING",
                "vipOnly" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun reviewShortSubmission(
        submission: CloudShortSubmission,
        approve: Boolean,
        vipOnly: Boolean,
        ownerNote: String,
    ): Result<Unit> {
        val ref = db.collection("short_submissions").document(submission.id)
        return try {
            requireUserId()
            val updateMap = mutableMapOf<String, Any>(
                "status" to if (approve) "APPROVED" else "REJECTED",
                "vipOnly" to (approve && vipOnly),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            val cleanNote = ownerNote.trim().take(500)
            if (cleanNote.isNotEmpty()) updateMap["ownerNote"] = cleanNote
            ref.update(updateMap).await()
            if (approve) {
                createShort(
                    title = submission.title,
                    subject = submission.subject,
                    grade = submission.gradeScopeEnum,
                    teacherName = submission.creatorName.ifBlank { submission.creatorUsername },
                    durationSec = submission.durationSec.toInt(),
                    keyTakeaway = submission.keyTakeaway,
                    youtubeUrl = submission.videoUrl,
                    accessLevel = if (vipOnly) AccessLevel.PRO else AccessLevel.FREE,
                )
            } else {
                Result.success(Unit)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun deleteShortSubmission(submissionId: String): Result<Unit> {
        val ref = db.collection("short_submissions").document(submissionId)
        return try {
            requireUserId()
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, ref.path)
            Result.failure(e)
        }
    }

    // --- SUBJECT COMPETITIONS ---
    fun observeCompetitions(uid: String): Flow<List<Competition>> = flow {
        emitAll(
            db.collection("competitions")
                .whereEqualTo("visibility", "PUBLISHED")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Competition::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.participantCount }
                }
                .logAndRethrow(OperationType.LIST, "competitions", uid)
        )
    }

    fun observeCompetitionRankings(uid: String, competitionId: String): Flow<List<CompetitionRanking>> = flow {
        val path = "competitions/$competitionId/rankings"
        emitAll(
            db.collection("competitions").document(competitionId).collection("rankings")
                .whereEqualTo("visibility", "PUBLIC")
                .snapshots()
                .map { snap ->
                    snap.toObjects(CompetitionRanking::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareByDescending<CompetitionRanking> { it.pointsEarned }.thenBy { it.timeTakenSec })
                }
                .logAndRethrow(OperationType.LIST, path, uid)
        )
    }

    suspend fun submitCompetitionResult(
        competition: Competition,
        displayName: String,
        grade: Grade,
        score: Int,
        totalQuestions: Int,
        timeTakenSec: Int,
    ): Result<CompetitionRanking> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("غير مسجل"))
        val safeTotal = totalQuestions.coerceAtLeast(1)
        val safeTime = timeTakenSec.coerceIn(1, 36000)
        val percent = ((score * 100) / safeTotal).coerceIn(0, 100)
        val maxSec = (competition.durationMinutes * 60L).coerceAtLeast(60L)
        val remainingRatio = ((maxSec - safeTime).coerceAtLeast(0L).toFloat() / maxSec.toFloat())
        val speedBonus = if (percent >= 50) (remainingRatio * 100).toLong() else 0L
        val pointsEarned = (score * 40L) + speedBonus + if (percent == 100) 80L else 0L
        val xpGain = (pointsEarned / 2L).coerceIn(20L, 300L)

        val compRef = db.collection("competitions").document(competition.id)
        val rankRef = compRef.collection("rankings").document(uid)
        val userRef = db.collection("users").document(uid)
        val lbRef = db.collection("leaderboard").document(uid)

        return try {
            val existingRank = rankRef.get().await().exists()
            val batch = db.batch()
            batch.set(
                rankRef,
                mapOf(
                    "competitionId" to competition.id,
                    "userId" to uid,
                    "displayName" to displayName.trim().take(80).ifBlank { "بطل القمة" },
                    "grade" to grade.name,
                    "score" to score.toLong(),
                    "totalQuestions" to safeTotal.toLong(),
                    "percent" to percent.toLong(),
                    "timeTakenSec" to safeTime.toLong(),
                    "pointsEarned" to pointsEarned,
                    "visibility" to "PUBLIC",
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            if (!existingRank) {
                batch.update(
                    compRef,
                    mapOf(
                        "participantCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
            batch.update(
                userRef,
                mapOf(
                    "xp" to FieldValue.increment(xpGain),
                    "examsTaken" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.update(
                lbRef,
                mapOf(
                    "xp" to FieldValue.increment(xpGain),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(
                CompetitionRanking(
                    id = uid,
                    competitionId = competition.id,
                    userId = uid,
                    displayName = displayName,
                    grade = grade.name,
                    score = score.toLong(),
                    totalQuestions = safeTotal.toLong(),
                    percent = percent.toLong(),
                    timeTakenSec = safeTime.toLong(),
                    pointsEarned = pointsEarned,
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, rankRef.path)
            Result.failure(e)
        }
    }

    suspend fun createCompetition(
        title: String,
        subject: String,
        grade: GradeScope,
        track: Track,
        durationMinutes: Int,
        prizeBadge: String,
        status: CompetitionStatus,
        questions: List<ExamQuestion>,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("غير مسجل"))
        val ref = db.collection("competitions").document()
        return try {
            require(questions.isNotEmpty()) { "أضف سؤالاً واحداً على الأقل" }
            val qMaps = questions.take(30).map { q ->
                mapOf(
                    "text" to q.text.trim(),
                    "options" to q.options.map { it.trim() },
                    "correctIndex" to q.correctIndex,
                    "explanation" to q.explanation.trim(),
                )
            }
            ref.set(
                mapOf(
                    "title" to title.trim().take(140),
                    "subject" to subject.trim().take(80),
                    "grade" to grade.name,
                    "track" to track.name,
                    "durationMinutes" to durationMinutes.coerceIn(1, 180).toLong(),
                    "prizeBadge" to prizeBadge.trim().take(80).ifBlank { "وسام التفوق 🏆" },
                    "status" to status.name,
                    "participantCount" to 0L,
                    "questionCount" to qMaps.size.toLong(),
                    "questions" to qMaps,
                    "visibility" to "PUBLISHED",
                    "createdByUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun deleteCompetition(id: String): Result<Unit> {
        val ref = db.collection("competitions").document(id)
        return try {
            requireUserId()
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, ref.path)
            Result.failure(e)
        }
    }

    // --- ASK TEACHER ---
    fun observeMyTeacherQuestions(uid: String): Flow<List<TeacherQuestion>> = flow {
        emitAll(
            db.collection("teacher_questions")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(TeacherQuestion::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(OperationType.LIST, "teacher_questions", uid)
        )
    }

    fun observeAllTeacherQuestions(uid: String): Flow<List<TeacherQuestion>> = flow {
        emitAll(
            db.collection("teacher_questions")
                .snapshots()
                .map { snap ->
                    snap.toObjects(TeacherQuestion::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareBy<TeacherQuestion> { it.status == QuestionStatus.ANSWERED.name }.thenByDescending { it.createdAt?.seconds ?: 0L })
                }
                .logAndRethrow(OperationType.LIST, "teacher_questions", uid)
        )
    }

    suspend fun askTeacher(
        studentName: String,
        subject: String,
        grade: Grade,
        questionText: String,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("غير مسجل"))
        val ref = db.collection("teacher_questions").document()
        return try {
            val clean = questionText.trim().take(1500)
            require(clean.length >= 3) { "اكتب سؤالك بوضوح أولاً" }
            ref.set(
                mapOf(
                    "userId" to uid,
                    "studentName" to studentName.trim().take(80).ifBlank { "طالب القمة" },
                    "subject" to subject.trim().take(80).ifBlank { "عام" },
                    "grade" to grade.name,
                    "questionText" to clean,
                    "status" to QuestionStatus.PENDING.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun answerTeacherQuestion(
        questionId: String,
        answerText: String,
        teacherName: String,
    ): Result<Unit> {
        val ref = db.collection("teacher_questions").document(questionId)
        return try {
            requireUserId()
            ref.update(
                mapOf(
                    "answerText" to answerText.trim().take(2000),
                    "answeredByName" to teacherName.trim().take(80).ifBlank { "إدارة القمة" },
                    "status" to QuestionStatus.ANSWERED.name,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun deleteTeacherQuestion(id: String): Result<Unit> {
        val ref = db.collection("teacher_questions").document(id)
        return try {
            requireUserId()
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, ref.path)
            Result.failure(e)
        }
    }

    // --- SUPPORT TICKETS ---
    fun observeMySupportTickets(uid: String): Flow<List<SupportTicket>> = flow {
        emitAll(
            db.collection("support_tickets")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(SupportTicket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(OperationType.LIST, "support_tickets", uid)
        )
    }

    fun observeAllSupportTickets(uid: String): Flow<List<SupportTicket>> = flow {
        emitAll(
            db.collection("support_tickets")
                .snapshots()
                .map { snap ->
                    snap.toObjects(SupportTicket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareBy<SupportTicket> { it.status == TicketStatus.RESOLVED.name }.thenByDescending { it.createdAt?.seconds ?: 0L })
                }
                .logAndRethrow(OperationType.LIST, "support_tickets", uid)
        )
    }

    suspend fun submitSupportTicket(
        studentName: String,
        category: TicketCategory,
        subject: String,
        message: String,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("غير مسجل"))
        val ref = db.collection("support_tickets").document()
        return try {
            val cleanSubject = subject.trim().take(120)
            val cleanMsg = message.trim().take(2000)
            require(cleanSubject.length >= 2 && cleanMsg.length >= 4) { "أكمل عنوان ووصف التذكرة" }
            ref.set(
                mapOf(
                    "userId" to uid,
                    "studentName" to studentName.trim().take(80).ifBlank { "طالب القمة" },
                    "category" to category.name,
                    "subject" to cleanSubject,
                    "message" to cleanMsg,
                    "status" to TicketStatus.OPEN.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun replySupportTicket(ticketId: String, reply: String, resolve: Boolean): Result<Unit> {
        val ref = db.collection("support_tickets").document(ticketId)
        return try {
            requireUserId()
            ref.update(
                mapOf(
                    "adminReply" to reply.trim().take(2000),
                    "status" to if (resolve) TicketStatus.RESOLVED.name else TicketStatus.OPEN.name,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun deleteSupportTicket(id: String): Result<Unit> {
        val ref = db.collection("support_tickets").document(id)
        return try {
            requireUserId()
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun applyAiStudyPlan(tasks: List<StudyPlanSuggestion>): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("غير مسجل"))
        return try {
            val batch = db.batch()
            tasks.take(10).forEach { item ->
                val ref = db.collection("users").document(uid).collection("study_tasks").document()
                batch.set(
                    ref,
                    mapOf(
                        "title" to item.title.trim().take(140).ifBlank { "مراجعة مركزة" },
                        "subject" to item.subject.trim().take(80).ifBlank { "عام" },
                        "dueLabel" to item.dueLabel.trim().take(60).ifBlank { "اليوم" },
                        "priority" to item.priority.name,
                        "completed" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid/study_tasks")
            Result.failure(e)
        }
    }

    // --- ESSAY SUBMISSIONS (AI + ADMIN MANUAL GRADING) ---
    fun observeAllEssaySubmissions(uid: String): Flow<List<EssaySubmission>> = flow {
        emitAll(
            db.collection("essay_submissions")
                .snapshots()
                .map { snap ->
                    snap.toObjects(EssaySubmission::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareBy<EssaySubmission> { it.status != "PENDING" }
                                .thenByDescending { it.createdAt?.seconds ?: 0L }
                        )
                }
                .logAndRethrow(OperationType.LIST, "essay_submissions", uid)
        )
    }

    fun observeMyEssaySubmissions(uid: String): Flow<List<EssaySubmission>> = flow {
        emitAll(
            db.collection("essay_submissions")
                .whereEqualTo("studentUid", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(EssaySubmission::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(OperationType.LIST, "essay_submissions", uid)
        )
    }

    suspend fun submitEssaySubmission(
        exam: Exam,
        questionIndex: Int,
        question: ExamQuestion,
        studentName: String,
        studentAnswer: String,
        aiScore: Int? = null,
        aiFeedback: String = "",
    ): Result<EssaySubmission> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("غير مسجل"))
        val cleanAnswer = studentAnswer.trim()
        if (cleanAnswer.isBlank()) return Result.failure(IllegalArgumentException("اكتب إجابتك أولاً قبل الإرسال"))
        val maxMarks = question.safeMarks.coerceIn(1, 50)
        val status = if (aiScore != null) "AI_GRADED" else "PENDING"
        val score = (aiScore ?: 0).coerceIn(0, maxMarks)
        val ref = db.collection("essay_submissions").document()
        return try {
            val payload = mutableMapOf<String, Any?>(
                "examId" to exam.id.ifBlank { "custom" },
                "examTitle" to exam.title.trim().take(140).ifBlank { "امتحان" },
                "subject" to exam.subject.trim().take(80).ifBlank { "عام" },
                "questionIndex" to questionIndex.coerceIn(0, 60).toLong(),
                "questionText" to question.text.trim().take(1500),
                "modelAnswer" to question.modelAnswer.trim().take(2000),
                "studentUid" to uid,
                "studentName" to studentName.trim().take(80).ifBlank { "طالب القمة" },
                "studentAnswer" to cleanAnswer.take(4000),
                "maxMarks" to maxMarks.toLong(),
                "score" to score.toLong(),
                "status" to status,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (aiFeedback.isNotBlank()) payload["feedback"] = aiFeedback.trim().take(2000)
            if (aiScore != null) payload["gradedBy"] = "نِبراس AI"
            ref.set(payload).await()
            Result.success(
                EssaySubmission(
                    id = ref.id,
                    examId = exam.id,
                    examTitle = exam.title,
                    subject = exam.subject,
                    questionIndex = questionIndex.toLong(),
                    questionText = question.text,
                    modelAnswer = question.modelAnswer,
                    studentUid = uid,
                    studentName = studentName,
                    studentAnswer = cleanAnswer,
                    maxMarks = maxMarks.toLong(),
                    score = score.toLong(),
                    status = status,
                    feedback = aiFeedback,
                    gradedBy = if (aiScore != null) "نِبراس AI" else "",
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun gradeEssaySubmission(
        submissionId: String,
        score: Int,
        maxMarks: Int,
        feedback: String,
        gradedBy: String = "معلم القمة",
    ): Result<Unit> {
        val ref = db.collection("essay_submissions").document(submissionId)
        return try {
            requireUserId()
            val safeScore = score.coerceIn(0, maxMarks.coerceAtLeast(1)).toLong()
            val payload = mutableMapOf<String, Any?>(
                "score" to safeScore,
                "status" to "ADMIN_GRADED",
                "gradedBy" to gradedBy.trim().take(80).ifBlank { "معلم القمة" },
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (feedback.isNotBlank()) payload["feedback"] = feedback.trim().take(2000)
            ref.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    // --- REAL DAILY CHECK-IN STREAK + XP ---
    suspend fun recordDailyCheckIn(streakDays: Long, xpBonus: Long): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("غير مسجل"))
        if (xpBonus <= 0L) return Result.success(Unit)
        return try {
            val batch = db.batch()
            batch.update(
                db.collection("users").document(uid),
                mapOf(
                    "xp" to FieldValue.increment(xpBonus),
                    "streakDays" to streakDays.coerceIn(1L, 36500L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.update(
                db.collection("leaderboard").document(uid),
                mapOf(
                    "xp" to FieldValue.increment(xpBonus),
                    "streakDays" to streakDays.coerceIn(1L, 36500L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    // --- IMMUTABLE ADMIN AUDIT LOGS ---
    fun observeAdminAuditLogs(uid: String): Flow<List<AdminAuditLog>> = flow {
        emitAll(
            db.collection("admin_audit_logs")
                .snapshots()
                .map { snap ->
                    snap.toObjects(AdminAuditLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                        .take(100)
                }
                .logAndRethrow(OperationType.LIST, "admin_audit_logs", uid)
        )
    }

    suspend fun logAdminAction(
        actorName: String,
        action: String,
        targetType: String,
        targetId: String = "",
        summary: String,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("غير مسجل"))
        val ref = db.collection("admin_audit_logs").document()
        return try {
            val payload = mutableMapOf<String, Any?>(
                "actorUid" to uid,
                "actorName" to actorName.trim().take(80).ifBlank { "المالك" },
                "action" to action.trim().take(64).ifBlank { "ACTION" },
                "targetType" to targetType.trim().take(64).ifBlank { "SYSTEM" },
                "summary" to summary.trim().take(300).ifBlank { "عملية إدارية" },
                "createdAt" to FieldValue.serverTimestamp(),
            )
            if (targetId.isNotBlank()) payload["targetId"] = targetId.trim().take(128)
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    // --- ALQIMMA AI AGENT PERSISTENCE & TELEMETRY ---
    fun observeAiSessions(uid: String): Flow<List<AiSession>> = flow {
        emitAll(
            db.collection("users").document(uid).collection("ai_sessions")
                .snapshots()
                .map { snap ->
                    snap.toObjects(AiSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                        .take(30)
                }
                .logAndRethrow(OperationType.LIST, "users/$uid/ai_sessions", uid)
        )
    }

    suspend fun saveAiSession(
        sessionId: String,
        title: String,
        mode: String,
        grade: Grade,
        messageCount: Int,
        messagesJson: String,
        isNew: Boolean,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("غير مسجل"))
        val safeId = sessionId.filter { it.isLetterOrDigit() || it == '_' || it == '-' }.take(120)
            .ifBlank { "sess_${System.currentTimeMillis()}" }
        val ref = db.collection("users").document(uid).collection("ai_sessions").document(safeId)
        val safeMode = if (mode in setOf("CHAT", "AGENT", "PDF")) mode else "AGENT"
        return try {
            val payload = mutableMapOf<String, Any?>(
                "title" to title.trim().take(140).ifBlank { "محادثة نِبراس" },
                "mode" to safeMode,
                "grade" to grade.name,
                "messageCount" to messageCount.coerceIn(0, 500),
                "messagesJson" to messagesJson.take(115_000).ifBlank { "[]" },
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (isNew) {
                payload["userId"] = uid
                payload["createdAt"] = FieldValue.serverTimestamp()
                ref.set(payload).await()
            } else {
                val snap = ref.get().await()
                if (snap.exists()) {
                    ref.update(payload).await()
                } else {
                    payload["userId"] = uid
                    payload["createdAt"] = FieldValue.serverTimestamp()
                    ref.set(payload).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun deleteAiSession(sessionId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("غير مسجل"))
        val ref = db.collection("users").document(uid).collection("ai_sessions").document(sessionId)
        return try {
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, ref.path)
            Result.failure(e)
        }
    }

    fun observeAiTasks(uid: String): Flow<List<AiAgentTask>> = flow {
        emitAll(
            db.collection("users").document(uid).collection("ai_tasks")
                .snapshots()
                .map { snap ->
                    snap.toObjects(AiAgentTask::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                        .take(25)
                }
                .logAndRethrow(OperationType.LIST, "users/$uid/ai_tasks", uid)
        )
    }

    suspend fun saveAiTask(
        taskId: String,
        sessionId: String,
        goal: String,
        status: String,
        planJson: String,
        summary: String,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("غير مسجل"))
        val safeId = taskId.filter { it.isLetterOrDigit() || it == '_' || it == '-' }.take(120)
            .ifBlank { "task_${System.currentTimeMillis()}" }
        val ref = db.collection("users").document(uid).collection("ai_tasks").document(safeId)
        val safeStatus = if (status in setOf("PENDING", "RUNNING", "WAITING_APPROVAL", "COMPLETED", "FAILED", "CANCELLED")) {
            status
        } else {
            "PENDING"
        }
        return try {
            val payload = mutableMapOf<String, Any?>(
                "sessionId" to sessionId.take(128),
                "goal" to goal.trim().take(500).ifBlank { "مهمة ذكية" },
                "status" to safeStatus,
                "planJson" to planJson.take(75_000).ifBlank { "[]" },
                "summary" to summary.trim().take(2000),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            val snap = ref.get().await()
            if (snap.exists()) {
                ref.update(payload).await()
            } else {
                payload["userId"] = uid
                payload["createdAt"] = FieldValue.serverTimestamp()
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun deleteAiTask(taskId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("غير مسجل"))
        val ref = db.collection("users").document(uid).collection("ai_tasks").document(taskId)
        return try {
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun logAiUsage(
        feature: String,
        modelName: String,
        status: String,
        latencyMs: Long,
        errorCode: String,
        grade: Grade,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("غير مسجل"))
        val ref = db.collection("ai_usage_logs").document()
        val safeStatus = if (status in setOf("SUCCESS", "ERROR", "TIMEOUT", "CANCELLED")) status else "ERROR"
        return try {
            val payload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "feature" to feature.trim().take(64).ifBlank { "CHAT" },
                "modelName" to modelName.trim().take(80).ifBlank { "gemini-4-hydrogen" },
                "status" to safeStatus,
                "latencyMs" to latencyMs.coerceIn(0L, 300_000L),
                "grade" to grade.name,
                "createdAt" to FieldValue.serverTimestamp(),
            )
            if (errorCode.isNotBlank()) payload["errorCode"] = errorCode.trim().take(80)
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    fun observeAiUsageLogs(uid: String): Flow<List<AiUsageLog>> = flow {
        emitAll(
            db.collection("ai_usage_logs")
                .snapshots()
                .map { snap ->
                    snap.toObjects(AiUsageLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                        .take(250)
                }
                .logAndRethrow(OperationType.LIST, "ai_usage_logs", uid)
        )
    }

    // --- FRIEND REQUESTS & PRIVATE DIRECT CHATS ---
    fun observeIncomingFriendRequests(uid: String): Flow<List<FriendRequest>> = flow {
        emitAll(
            db.collection("friend_requests")
                .whereEqualTo("toUid", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(FriendRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(OperationType.LIST, "friend_requests", uid)
        )
    }

    fun observeOutgoingFriendRequests(uid: String): Flow<List<FriendRequest>> = flow {
        emitAll(
            db.collection("friend_requests")
                .whereEqualTo("fromUid", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(FriendRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(OperationType.LIST, "friend_requests", uid)
        )
    }

    suspend fun sendFriendRequest(
        fromName: String,
        toUid: String,
        toName: String,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("غير مسجل"))
        val target = toUid.trim()
        if (target.isBlank() || target == uid) {
            return Result.failure(IllegalArgumentException("لا يمكن إرسال طلب صداقة لنفسك"))
        }
        val reqId = canonicalPairId(uid, target)
        val ref = db.collection("friend_requests").document(reqId)
        return try {
            val snap = ref.get().await()
            if (snap.exists()) {
                val status = snap.getString("status").orEmpty()
                if (status == "ACCEPTED") {
                    return Result.failure(IllegalStateException("أنتما أصدقاء بالفعل"))
                }
                if (status == "PENDING") {
                    return Result.failure(IllegalStateException("يوجد طلب صداقة معلق بالفعل"))
                }
                // Re-send after REJECTED
                ref.update(
                    mapOf(
                        "fromUid" to uid,
                        "fromName" to fromName.trim().take(80).ifBlank { "طالب القمة" },
                        "toUid" to target,
                        "toName" to toName.trim().take(80).ifBlank { "طالب" },
                        "status" to "PENDING",
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "fromUid" to uid,
                        "fromName" to fromName.trim().take(80).ifBlank { "طالب القمة" },
                        "toUid" to target,
                        "toName" to toName.trim().take(80).ifBlank { "طالب" },
                        "status" to "PENDING",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun respondFriendRequest(
        request: FriendRequest,
        accept: Boolean,
    ): Result<String?> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("غير مسجل"))
        if (request.toUid != uid) {
            return Result.failure(IllegalStateException("غير مصرح بالرد على هذا الطلب"))
        }
        val reqId = request.id.ifBlank { canonicalPairId(request.fromUid, request.toUid) }
        val ref = db.collection("friend_requests").document(reqId)
        return try {
            ref.update(
                mapOf(
                    "status" to if (accept) "ACCEPTED" else "REJECTED",
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            if (accept) {
                ensureDirectChat(
                    otherUid = request.fromUid,
                    otherName = request.fromName,
                    myName = request.toName,
                ).getOrNull()
                Result.success(reqId)
            } else {
                Result.success(null)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    fun observeDirectChats(uid: String): Flow<List<DirectChat>> = flow {
        emitAll(
            db.collection("direct_chats")
                .whereArrayContains("participantIds", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(DirectChat::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(OperationType.LIST, "direct_chats", uid)
        )
    }

    suspend fun ensureDirectChat(
        otherUid: String,
        otherName: String,
        myName: String,
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("غير مسجل"))
        val chatId = canonicalPairId(uid, otherUid)
        val ref = db.collection("direct_chats").document(chatId)
        return try {
            val snap = ref.get().await()
            if (!snap.exists()) {
                val sortedIds = listOf(uid, otherUid.trim()).sorted()
                ref.set(
                    mapOf(
                        "participantIds" to sortedIds,
                        "participantNames" to mapOf(
                            uid to myName.trim().take(80).ifBlank { "طالب القمة" },
                            otherUid.trim() to otherName.trim().take(80).ifBlank { "صديق" },
                        ),
                        "lastMessage" to "",
                        "lastSenderUid" to "",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(chatId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    fun observeDirectMessages(uid: String, chatId: String): Flow<List<DirectMessage>> = flow {
        emitAll(
            db.collection("direct_chats").document(chatId).collection("messages")
                .snapshots()
                .map { snap ->
                    snap.toObjects(DirectMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(OperationType.LIST, "direct_chats/$chatId/messages", uid)
        )
    }

    suspend fun sendDirectMessage(
        chatId: String,
        senderName: String,
        body: String,
        replyToSnippet: String = "",
        attachmentLabel: String = "",
        attachmentUrl: String = "",
        attachmentType: String = "",
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("غير مسجل"))
        val cleanUrl = attachmentUrl.trim().take(500).takeIf { it.startsWith("http://", ignoreCase = true) || it.startsWith("https://", ignoreCase = true) }
        val cleanBody = body.trim().take(2000).ifBlank { attachmentLabel.trim().ifBlank { if (cleanUrl != null) "مرفق" else "" } }
        if (cleanBody.isBlank()) return Result.failure(IllegalArgumentException("الرسالة فارغة"))
        val cleanType = when (attachmentType.uppercase()) {
            "IMAGE" -> "IMAGE"
            "FILE" -> "FILE"
            else -> if (cleanUrl != null) "FILE" else null
        }
        val chatRef = db.collection("direct_chats").document(chatId)
        val msgRef = chatRef.collection("messages").document()
        return try {
            val payload = mutableMapOf<String, Any?>(
                "chatId" to chatId,
                "senderUid" to uid,
                "senderName" to senderName.trim().take(80).ifBlank { "طالب القمة" },
                "body" to cleanBody,
                "createdAt" to FieldValue.serverTimestamp(),
            )
            if (replyToSnippet.isNotBlank()) payload["replyToSnippet"] = replyToSnippet.trim().take(180)
            if (attachmentLabel.isNotBlank()) payload["attachmentLabel"] = attachmentLabel.trim().take(140)
            if (cleanUrl != null) payload["attachmentUrl"] = cleanUrl
            if (cleanType != null) payload["attachmentType"] = cleanType
            val batch = db.batch()
            batch.set(msgRef, payload)
            batch.update(
                chatRef,
                mapOf(
                    "lastMessage" to cleanBody.take(180),
                    "lastSenderUid" to uid,
                    "lastMessageAt" to FieldValue.serverTimestamp(),
                    "lastReadAt.$uid" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, msgRef.path)
            Result.failure(e)
        }
    }

    suspend fun markDirectChatRead(chatId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("غير مسجل"))
        val chatRef = db.collection("direct_chats").document(chatId)
        return try {
            chatRef.update(
                mapOf(
                    "lastReadAt.$uid" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, chatRef.path)
            Result.failure(e)
        }
    }

    suspend fun removeFriend(otherUid: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("غير مسجل"))
        val pairId = canonicalPairId(uid, otherUid)
        val ref = db.collection("friend_requests").document(pairId)
        return try {
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, ref.path)
            Result.failure(e)
        }
    }

    fun observeBlockedUsers(uid: String): Flow<List<BlockedUser>> = flow {
        emitAll(
            db.collection("users").document(uid).collection("blocked_users")
                .snapshots()
                .map { snap ->
                    snap.toObjects(BlockedUser::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(OperationType.LIST, "users/$uid/blocked_users", uid)
        )
    }

    suspend fun blockUser(blockedUid: String, blockedName: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("غير مسجل"))
        val cleanTarget = blockedUid.trim()
        if (cleanTarget.isBlank() || cleanTarget == uid) {
            return Result.failure(IllegalArgumentException("مستخدم غير صالح"))
        }
        val ref = db.collection("users").document(uid).collection("blocked_users").document(cleanTarget)
        val reqRef = db.collection("friend_requests").document(canonicalPairId(uid, cleanTarget))
        return try {
            ref.set(
                mapOf(
                    "blockedUid" to cleanTarget,
                    "blockedName" to blockedName.trim().take(80).ifBlank { "طالب" },
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            runCatching { reqRef.delete().await() }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun unblockUser(blockedUid: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("غير مسجل"))
        val ref = db.collection("users").document(uid).collection("blocked_users").document(blockedUid.trim())
        return try {
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun updateCompetition(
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
    ): Result<Unit> {
        val ref = db.collection("competitions").document(id)
        return try {
            requireUserId()
            require(questions.isNotEmpty()) { "أضف سؤالاً واحداً على الأقل" }
            val qMaps = questions.take(30).map { q ->
                mapOf(
                    "text" to q.text.trim(),
                    "options" to q.options.map { it.trim() },
                    "correctIndex" to q.correctIndex,
                    "explanation" to q.explanation.trim(),
                )
            }
            ref.update(
                mapOf(
                    "title" to title.trim().take(140),
                    "subject" to subject.trim().take(80),
                    "grade" to grade.name,
                    "track" to track.name,
                    "durationMinutes" to durationMinutes.coerceIn(1, 180).toLong(),
                    "prizeBadge" to prizeBadge.trim().take(80).ifBlank { "وسام التفوق" },
                    "status" to status.name,
                    "visibility" to if (visibility == "DRAFT") "DRAFT" else "PUBLISHED",
                    "questionCount" to qMaps.size.toLong(),
                    "questions" to qMaps,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }
}
