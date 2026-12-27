package com.example.data

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

const val TELEGRAM_SUPPORT_URL = "https://t.me/Students_support_team"
const val OWNER_USERNAME = "Hamo"

enum class EducationSystem(val labelAr: String) {
    THANAWEya("الثانوية العامة"),
    BACCALAUREATE("البكالوريا المصرية"),
    ;

    companion object {
        fun safeParse(raw: String?): EducationSystem =
            entries.firstOrNull { it.name == raw } ?: THANAWEya
    }
}

enum class BaccalaureateTrack(val labelAr: String, val grade2Choices: String, val grade3Subjects: String) {
    MEDICINE_LIFE(
        "الطب وعلوم الحياة",
        "عربي + إنجليزي + تاريخ + (أحياء/رياضيات/فيزياء)",
        "أحياء (مستوى متقدم) + كيمياء (مستوى متقدم) + تربية دينية",
    ),
    ENGINEERING_CS(
        "الهندسة وعلوم الحاسب",
        "عربي + إنجليزي + تاريخ + (كيمياء/برمجة وذكاء اصطناعي)",
        "رياضيات (مستوى متقدم) + فيزياء (مستوى متقدم) + تربية دينية",
    ),
    BUSINESS(
        "الأعمال",
        "عربي + إنجليزي + تاريخ + (محاسبة/إدارة أعمال)",
        "اقتصاد (مستوى متقدم) + رياضيات + تربية دينية",
    ),
    ARTS_HUMANITIES(
        "الآداب والفنون",
        "عربي + إنجليزي + تاريخ + (علم نفس/لغة ثانية)",
        "جغرافيا (مستوى متقدم) + إحصاء + تربية دينية",
    ),
    ;

    companion object {
        fun safeParse(raw: String?): BaccalaureateTrack =
            entries.firstOrNull { it.name == raw } ?: MEDICINE_LIFE
    }
}

enum class VerificationStatus(val labelAr: String) {
    NONE("غير موثّق"),
    PENDING("قيد المراجعة"),
    VERIFIED("حساب موثّق"),
    ;

    companion object {
        fun safeParse(raw: String?): VerificationStatus =
            entries.firstOrNull { it.name == raw } ?: NONE
    }
}

data class SubscriptionPlanOffer(
    val tier: PlanTier,
    val title: String,
    val priceLabel: String,
    val durationLabel: String,
    val badge: String? = null,
    val perks: List<String>,
)

val SUBSCRIPTION_PLAN_OFFERS: List<SubscriptionPlanOffer> = listOf(
    SubscriptionPlanOffer(
        tier = PlanTier.FREE,
        title = "الباقة المجانية",
        priceLabel = "0 ج.م",
        durationLabel = "مدى الحياة",
        perks = listOf(
            "دروس YouTube المجانية المنظمة",
            "امتحانات تجريبية محددة",
            "مؤقت بومودورو وعدّاد الثانوية",
            "التعليقات وحفظ الدروس للمراجعة",
        ),
    ),
    SubscriptionPlanOffer(
        tier = PlanTier.SUBJECT,
        title = "باقة مادة واحدة",
        priceLabel = "59 ج.م",
        durationLabel = "لمدة شهرين",
        perks = listOf(
            "كل محاضرات المادة مرتبة بالفصول",
            "مذكرات PDF وملخصات شاملة",
            "بنك أسئلة المادة بالتصحيح الفوري",
            "دعم مباشر عبر تليجرام",
        ),
    ),
    SubscriptionPlanOffer(
        tier = PlanTier.MONTHLY,
        title = "الباقة الشهرية",
        priceLabel = "99 ج.م",
        durationLabel = "30 يوم كاملة",
        badge = "الأكثر مرونة",
        perks = listOf(
            "فتح جميع المواد والمدرسين (VIP)",
            "مسابقات حية ولوحة متصدرين",
            "وصول كامل للمساعد الذكي نِبراس",
            "إلغاء إعلانات الترقية داخل التطبيق",
        ),
    ),
    SubscriptionPlanOffer(
        tier = PlanTier.TERM,
        title = "باقة الترم الكامل",
        priceLabel = "299 ج.م",
        durationLabel = "4 شهور",
        badge = "وفّر 25%",
        perks = listOf(
            "كل مميزات VIP طوال الترم كامل",
            "مراجعات نهائية وورش حل مكثفة",
            "تقارير متابعة لولي الأمر",
            "أولوية الرد من فريق الدعم",
        ),
    ),
    SubscriptionPlanOffer(
        tier = PlanTier.YEARLY,
        title = "باقة العام الكامل VIP",
        priceLabel = "549 ج.م",
        durationLabel = "سنة كاملة",
        badge = "الأفضل قيمة",
        perks = listOf(
            "كل مواد الثانوية العامة والبكالوريا",
            "مراجعات ليلة الامتحان طوال السنة",
            "شارة VIP الذهبية وتوثيق أسرع",
            "دعم فني وأكاديمي مخصص 24/7",
        ),
    ),
)

data class GuestProfile(
    val displayName: String,
    val username: String,
    val system: EducationSystem,
    val grade: Grade,
    val track: Track,
    val baccalaureateTrack: BaccalaureateTrack,
    val school: String = "",
    val xp: Long = 0L,
    val lessonsCompleted: Long = 0L,
    val examsTaken: Long = 0L,
) {
    val gradeTitleAr: String
        get() = when (system) {
            EducationSystem.THANAWEya -> "${grade.labelAr} • ${track.labelAr}"
            EducationSystem.BACCALAUREATE -> when (grade) {
                Grade.FIRST -> "أولى بكالوريا (التمهيدي)"
                Grade.SECOND -> "ثانية بكالوريا • ${baccalaureateTrack.labelAr}"
                Grade.THIRD -> "ثالثة بكالوريا • ${baccalaureateTrack.labelAr}"
            }
        }

    fun toUserProfile(): UserProfile = UserProfile(
        id = "guest_local",
        userId = "guest_local",
        displayName = displayName,
        grade = grade.name,
        track = track.name,
        school = school,
        role = UserRole.STUDENT.name,
        planTier = PlanTier.FREE.name,
        xp = xp,
        streakDays = 1L,
        lessonsCompleted = lessonsCompleted,
        examsTaken = examsTaken,
    )
}

data class VideoComment(
    val id: String,
    val targetId: String,
    val authorName: String,
    val authorUsername: String,
    val authorVerified: Boolean,
    val body: String,
    val likes: Int = 0,
    val likedByMe: Boolean = false,
    val createdLabel: String = "",
)

data class LocalAccountMeta(
    val username: String = "",
    val system: EducationSystem = EducationSystem.THANAWEya,
    val baccalaureateTrack: BaccalaureateTrack = BaccalaureateTrack.MEDICINE_LIFE,
    val verificationStatus: VerificationStatus = VerificationStatus.NONE,
    val verificationNote: String = "",
)

object LocalSocialStore {
    private const val PREFS_GUEST = "alqimma_guest_profile"
    private const val PREFS_META = "alqimma_account_meta"
    private const val PREFS_COMMENTS = "alqimma_comments_store"

    fun sanitizeUsername(raw: String): String {
        val cleaned = raw.trim().removePrefix("@").replace(Regex("[^a-zA-Z0-9_.]"), "")
        return cleaned.take(24)
    }

    // --- Guest Profile ---
    fun loadGuestProfile(context: Context): GuestProfile? {
        val prefs = context.getSharedPreferences(PREFS_GUEST, Context.MODE_PRIVATE)
        val name = prefs.getString("display_name", null)?.takeIf { it.isNotBlank() } ?: return null
        return GuestProfile(
            displayName = name,
            username = prefs.getString("username", "student") ?: "student",
            system = EducationSystem.safeParse(prefs.getString("system", null)),
            grade = Grade.safeParse(prefs.getString("grade", null)),
            track = Track.safeParse(prefs.getString("track", null)),
            baccalaureateTrack = BaccalaureateTrack.safeParse(prefs.getString("bac_track", null)),
            school = prefs.getString("school", "") ?: "",
            xp = prefs.getLong("xp", 0L),
            lessonsCompleted = prefs.getLong("lessons_done", 0L),
            examsTaken = prefs.getLong("exams_taken", 0L),
        )
    }

    fun saveGuestProfile(context: Context, profile: GuestProfile) {
        context.getSharedPreferences(PREFS_GUEST, Context.MODE_PRIVATE).edit()
            .putString("display_name", profile.displayName.trim())
            .putString("username", sanitizeUsername(profile.username).ifBlank { "student" })
            .putString("system", profile.system.name)
            .putString("grade", profile.grade.name)
            .putString("track", profile.track.name)
            .putString("bac_track", profile.baccalaureateTrack.name)
            .putString("school", profile.school.trim())
            .putLong("xp", profile.xp)
            .putLong("lessons_done", profile.lessonsCompleted)
            .putLong("exams_taken", profile.examsTaken)
            .apply()
    }

    fun clearGuestProfile(context: Context) {
        context.getSharedPreferences(PREFS_GUEST, Context.MODE_PRIVATE).edit().clear().apply()
    }

    // --- Account Metadata (@username, Baccalaureate, Verification) ---
    fun loadAccountMeta(context: Context, uid: String, isOwner: Boolean): LocalAccountMeta {
        val prefs = context.getSharedPreferences(PREFS_META, Context.MODE_PRIVATE)
        val prefix = "${uid}_"
        val defaultUsername = if (isOwner) OWNER_USERNAME else ""
        val defaultVer = if (isOwner) VerificationStatus.VERIFIED else VerificationStatus.NONE
        val savedUser = prefs.getString("${prefix}username", null).orEmpty()
        val savedVer = prefs.getString("${prefix}verification", null)
        return LocalAccountMeta(
            username = if (isOwner) OWNER_USERNAME else savedUser.ifBlank { defaultUsername },
            system = EducationSystem.safeParse(prefs.getString("${prefix}system", null)),
            baccalaureateTrack = BaccalaureateTrack.safeParse(prefs.getString("${prefix}bac_track", null)),
            verificationStatus = if (isOwner) VerificationStatus.VERIFIED else {
                if (savedVer == null) defaultVer else VerificationStatus.safeParse(savedVer)
            },
            verificationNote = prefs.getString("${prefix}ver_note", "").orEmpty(),
        )
    }

    fun saveAccountMeta(context: Context, uid: String, meta: LocalAccountMeta) {
        val prefix = "${uid}_"
        context.getSharedPreferences(PREFS_META, Context.MODE_PRIVATE).edit()
            .putString("${prefix}username", sanitizeUsername(meta.username))
            .putString("${prefix}system", meta.system.name)
            .putString("${prefix}bac_track", meta.baccalaureateTrack.name)
            .putString("${prefix}verification", meta.verificationStatus.name)
            .putString("${prefix}ver_note", meta.verificationNote.trim())
            .apply()
    }

    // --- Video & Shorts Comments ---
    fun loadComments(context: Context, targetId: String): List<VideoComment> {
        val prefs = context.getSharedPreferences(PREFS_COMMENTS, Context.MODE_PRIVATE)
        val raw = prefs.getString("c_$targetId", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        VideoComment(
                            id = o.optString("id"),
                            targetId = targetId,
                            authorName = o.optString("authorName"),
                            authorUsername = o.optString("authorUsername"),
                            authorVerified = o.optBoolean("authorVerified", false),
                            body = o.optString("body"),
                            likes = o.optInt("likes", 0),
                            likedByMe = o.optBoolean("likedByMe", false),
                            createdLabel = o.optString("createdLabel"),
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun commentCount(context: Context, targetId: String): Int =
        loadComments(context, targetId).size

    private fun persistComments(context: Context, targetId: String, list: List<VideoComment>) {
        val arr = JSONArray()
        list.forEach { c ->
            arr.put(
                JSONObject().apply {
                    put("id", c.id)
                    put("authorName", c.authorName)
                    put("authorUsername", c.authorUsername)
                    put("authorVerified", c.authorVerified)
                    put("body", c.body)
                    put("likes", c.likes)
                    put("likedByMe", c.likedByMe)
                    put("createdLabel", c.createdLabel)
                }
            )
        }
        context.getSharedPreferences(PREFS_COMMENTS, Context.MODE_PRIVATE)
            .edit()
            .putString("c_$targetId", arr.toString())
            .apply()
    }

    fun addComment(
        context: Context,
        targetId: String,
        authorName: String,
        authorUsername: String,
        authorVerified: Boolean,
        body: String,
    ): List<VideoComment> {
        val clean = body.trim()
        if (clean.isEmpty()) return loadComments(context, targetId)
        val nowLabel = runCatching {
            SimpleDateFormat("d MMM • HH:mm", Locale.forLanguageTag("ar")).format(Date())
        }.getOrDefault("الآن")
        val updated = listOf(
            VideoComment(
                id = UUID.randomUUID().toString(),
                targetId = targetId,
                authorName = authorName.ifBlank { "طالب القمة" },
                authorUsername = sanitizeUsername(authorUsername).ifBlank { "student" },
                authorVerified = authorVerified,
                body = clean,
                likes = 0,
                likedByMe = false,
                createdLabel = nowLabel,
            )
        ) + loadComments(context, targetId)
        persistComments(context, targetId, updated)
        return updated
    }

    fun toggleCommentLike(context: Context, targetId: String, commentId: String): List<VideoComment> {
        val updated = loadComments(context, targetId).map { c ->
            if (c.id == commentId) {
                val nowLiked = !c.likedByMe
                c.copy(
                    likedByMe = nowLiked,
                    likes = (c.likes + if (nowLiked) 1 else -1).coerceAtLeast(0),
                )
            } else c
        }
        persistComments(context, targetId, updated)
        return updated
    }
}

fun openTelegramSupport(context: Context, prefillMessage: String? = null) {
    if (!prefillMessage.isNullOrBlank()) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText("AlQimmaSupport", prefillMessage))
    }
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(TELEGRAM_SUPPORT_URL)))
    }
}
