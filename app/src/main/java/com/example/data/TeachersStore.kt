package com.example.data

import android.content.Context

data class TeacherSummary(
    val name: String,
    val subjects: List<String>,
    val lessons: List<Lesson>,
    val libraryItems: List<LibraryItem>,
    val shorts: List<StudyShort>,
) {
    val primarySubject: String get() = subjects.firstOrNull().orEmpty().ifBlank { "متعدد المواد" }
    val totalItems: Int get() = lessons.size + libraryItems.size + shorts.size
}

object TeachersAggregator {
    /**
     * Dynamically builds verified teacher profiles ONLY from real Firestore lessons, library items, and shorts.
     * Never invents fake teacher bios, photos, or follower counts.
     */
    fun buildTeachers(
        lessons: List<Lesson>,
        library: List<LibraryItem>,
        shorts: List<StudyShort>,
        onlyStudentScope: Boolean = true,
        system: EducationSystem = EducationSystem.THANAWEya,
        grade: Grade? = null,
        track: Track? = null,
        bacTrack: BaccalaureateTrack = BaccalaureateTrack.MEDICINE_LIFE,
        selectedBacElective: String = "",
    ): List<TeacherSummary> {
        val scopedLessons = if (onlyStudentScope && grade != null && track != null) {
            lessons.filter { CurriculumFilter.matchesLesson(it, system, grade, track, bacTrack, selectedBacElective) }
        } else lessons

        val scopedLibrary = if (onlyStudentScope && grade != null && track != null) {
            library.filter { CurriculumFilter.matchesLibraryItem(it, system, grade, track, bacTrack, selectedBacElective) }
        } else library

        val scopedShorts = if (onlyStudentScope && grade != null && track != null) {
            shorts.filter { CurriculumFilter.matchesShort(it, system, grade, track, bacTrack, selectedBacElective) }
        } else shorts

        val byName = LinkedHashMap<String, Triple<MutableList<Lesson>, MutableList<LibraryItem>, MutableList<StudyShort>>>()
        fun bucket(rawName: String): Triple<MutableList<Lesson>, MutableList<LibraryItem>, MutableList<StudyShort>>? {
            val clean = rawName.trim()
            if (clean.length < 2) return null
            return byName.getOrPut(clean) { Triple(mutableListOf(), mutableListOf(), mutableListOf()) }
        }

        scopedLessons.forEach { bucket(it.teacherName)?.first?.add(it) }
        scopedLibrary.forEach { bucket(it.teacherName)?.second?.add(it) }
        scopedShorts.forEach { bucket(it.teacherName)?.third?.add(it) }

        return byName.entries.map { (name, triple) ->
            val subjects = buildSet {
                triple.first.forEach { if (it.subject.isNotBlank()) add(it.subject.trim()) }
                triple.second.forEach { if (it.subject.isNotBlank()) add(it.subject.trim()) }
                triple.third.forEach { if (it.subject.isNotBlank()) add(it.subject.trim()) }
            }.sorted()
            TeacherSummary(
                name = name,
                subjects = subjects,
                lessons = triple.first,
                libraryItems = triple.second,
                shorts = triple.third,
            )
        }.sortedByDescending { it.totalItems }
    }
}

object TeachersStore {
    private const val PREFS = "alqimma_teachers_follow_prefs"
    private fun key(accountKey: String) = "followed_${accountKey.ifBlank { "anon" }}"

    fun getFollowedTeachers(context: Context, accountKey: String): Set<String> =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getStringSet(key(accountKey), emptySet())
            ?.toSet().orEmpty()

    fun toggleFollow(context: Context, accountKey: String, teacherName: String): Boolean {
        val clean = teacherName.trim()
        if (clean.isBlank()) return false
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val next = (prefs.getStringSet(key(accountKey), emptySet()) ?: emptySet()).toMutableSet()
        val nowFollowing = if (clean in next) {
            next.remove(clean)
            false
        } else {
            next.add(clean)
            true
        }
        prefs.edit().putStringSet(key(accountKey), next).apply()
        return nowFollowing
    }
}
