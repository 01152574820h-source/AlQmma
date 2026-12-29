package com.example.data

import android.content.Context
import org.json.JSONObject

/**
 * Complete directory of ALL 27 Egyptian Governorates and their major centers/districts
 * (المراكز والأقسام الإدارية) — including الواسطى in بني سويف and centers nationwide.
 *
 * Powers cascading location selection (محافظة ← مركز/قسم ← مدرسة) and automatically
 * connects every student to their Governorate, District, and School study groups.
 */
data class EgyptianGovernorate(
    val id: String,
    val nameAr: String,
    val districts: List<String>,
)

data class StudentLocation(
    val governorate: String = "",
    val district: String = "",
    val schoolName: String = "",
) {
    val isComplete: Boolean
        get() = governorate.isNotBlank() && district.isNotBlank()

    val displaySummary: String
        get() = buildList {
            if (schoolName.isNotBlank()) add(schoolName.trim())
            if (district.isNotBlank()) add("مركز $district")
            if (governorate.isNotBlank()) add(governorate)
        }.joinToString(" • ")

    fun toSchoolStorageString(): String = displaySummary
}

object EgyptLocations {
    val GOVERNORATES: List<EgyptianGovernorate> = listOf(
        EgyptianGovernorate(
            id = "cairo",
            nameAr = "القاهرة",
            districts = listOf(
                "مدينة نصر", "مصر الجديدة", "المعادي", "حلوان", "شبرا", "عين شمس",
                "المطرية", "المرج", "الزيتون", "حدائق القبة", "وسط البلد", "السيدة زينب",
                "مصر القديمة", "دار السلام", "البساتين", "التجمع الخامس", "الشروق", "بدر",
                "العاصمة الإدارية", "مدينة السلام", "النزهة", "الوايلي", "المقطم", "العباسية",
                "الخليفة", "بولاق أبو العلا", "الزاوية الحمراء", "الشرابية", "التبين", "15 مايو",
            ),
        ),
        EgyptianGovernorate(
            id = "giza",
            nameAr = "الجيزة",
            districts = listOf(
                "الدقي", "العجوزة", "المهندسين", "إمبابة", "الوراق", "بولاق الدكرور",
                "الهرم", "فيصل", "العمرانية", "الجيزة", "6 أكتوبر", "الشيخ زايد",
                "حدائق الأهرام", "البدرشين", "الحوامدية", "العياط", "الصف", "أطفيح",
                "أوسيم", "كرداسة", "منشأة القناطر", "الواحات البحرية", "أبو النمرس",
            ),
        ),
        EgyptianGovernorate(
            id = "alex",
            nameAr = "الإسكندرية",
            districts = listOf(
                "المنتزه أول", "المنتزه ثان", "شرق الإسكندرية", "وسط الإسكندرية", "غرب الإسكندرية",
                "الجمرك", "سيدي جابر", "سموحة", "العجمي", "العامرية أول", "العامرية ثان",
                "برج العرب", "مينا البصل", "كرموز", "محرم بك", "الرمل أول", "الرمل ثان",
                "الدخيلة", "باب شرقي", "اللبان",
            ),
        ),
        EgyptianGovernorate(
            id = "beni_suef",
            nameAr = "بني سويف",
            districts = listOf(
                "الواسطى", "بني سويف", "بني سويف الجديدة", "ناصر", "إهناسيا",
                "ببا", "سمسطا", "الفشن",
            ),
        ),
        EgyptianGovernorate(
            id = "qalyubia",
            nameAr = "القليوبية",
            districts = listOf(
                "بنها", "شبرا الخيمة", "قليوب", "القناطر الخيرية", "الخانكة",
                "شبين القناطر", "طوخ", "كفر شكر", "قها", "العبور", "الخصوص",
            ),
        ),
        EgyptianGovernorate(
            id = "dakahlia",
            nameAr = "الدقهلية",
            districts = listOf(
                "المنصورة", "طلخا", "ميت غمر", "السنبلاوين", "أجا", "دكرنس",
                "بلقاس", "شربين", "المنزلة", "المطرية", "الجمالية", "منية النصر",
                "نبروه", "تمي الأمديد", "بني عبيد", "ميت سلسيل", "الكردي", "جمصة",
            ),
        ),
        EgyptianGovernorate(
            id = "sharqia",
            nameAr = "الشرقية",
            districts = listOf(
                "الزقازيق", "العاشر من رمضان", "بلبيس", "منيا القمح", "فاقوس",
                "أبو حماد", "أبو كبير", "ههيا", "الحسينية", "ديرب نجم", "كفر صقر",
                "أولاد صقر", "الإبراهيمية", "مشتول السوق", "القنايات", "القرين",
                "صان الحجر", "الصالحية الجديدة",
            ),
        ),
        EgyptianGovernorate(
            id = "gharbia",
            nameAr = "الغربية",
            districts = listOf(
                "طنطا", "المحلة الكبرى", "كفر الزيات", "زفتى", "السنطة",
                "بسيون", "قطور", "سمنود",
            ),
        ),
        EgyptianGovernorate(
            id = "monufia",
            nameAr = "المنوفية",
            districts = listOf(
                "شبين الكوم", "منوف", "أشمون", "الباجور", "قويسنا",
                "بركة السبع", "تلا", "الشهداء", "السادات", "سرس الليان",
            ),
        ),
        EgyptianGovernorate(
            id = "beheira",
            nameAr = "البحيرة",
            districts = listOf(
                "دمنهور", "كفر الدوار", "إدكو", "رشيد", "أبو حمص", "أبو المطامير",
                "حوش عيسى", "الدلنجات", "كوم حمادة", "إيتاي البارود", "شبراخيت",
                "الرحمانية", "المحمودية", "وادي النطرون", "بدر", "النوبارية الجديدة",
            ),
        ),
        EgyptianGovernorate(
            id = "kafr_el_sheikh",
            nameAr = "كفر الشيخ",
            districts = listOf(
                "كفر الشيخ", "دسوق", "فوه", "مطوبس", "قلين", "سيدي سالم",
                "الحامول", "بيلا", "الرياض", "بلطيم",
            ),
        ),
        EgyptianGovernorate(
            id = "damietta",
            nameAr = "دمياط",
            districts = listOf(
                "دمياط", "دمياط الجديدة", "فارسكور", "الزرقا", "كفر سعد",
                "كفر البطيخ", "رأس البر", "عزبة البرج", "السرو", "ميت أبو غالب",
            ),
        ),
        EgyptianGovernorate(
            id = "port_said",
            nameAr = "بورسعيد",
            districts = listOf(
                "حي الشرق", "حي العرب", "حي المناخ", "حي الضواحي", "حي الزهور",
                "حي الجنوب", "حي الغرب", "بورفؤاد",
            ),
        ),
        EgyptianGovernorate(
            id = "ismailia",
            nameAr = "الإسماعيلية",
            districts = listOf(
                "الإسماعيلية", "القنطرة شرق", "القنطرة غرب", "التل الكبير",
                "أبو صوير", "القصاصين", "فايد",
            ),
        ),
        EgyptianGovernorate(
            id = "suez",
            nameAr = "السويس",
            districts = listOf(
                "السويس", "الأربعين", "فيصل", "عتاقة", "الجناين", "العين السخنة",
            ),
        ),
        EgyptianGovernorate(
            id = "faiyum",
            nameAr = "الفيوم",
            districts = listOf(
                "الفيوم", "الفيوم الجديدة", "سنورس", "طامية", "إطسا", "أبشواي", "يوسف الصديق",
            ),
        ),
        EgyptianGovernorate(
            id = "minya",
            nameAr = "المنيا",
            districts = listOf(
                "المنيا", "المنيا الجديدة", "مغاغة", "العدوة", "بني مزار",
                "مطاي", "سمالوط", "أبو قرقاص", "ملوي", "دير مواس",
            ),
        ),
        EgyptianGovernorate(
            id = "assiut",
            nameAr = "أسيوط",
            districts = listOf(
                "أسيوط", "أسيوط الجديدة", "ديروط", "القوصية", "منفلوط", "أبنوب",
                "الفتح", "أبو تيج", "الغنايم", "ساحل سليم", "البداري", "صدفا",
            ),
        ),
        EgyptianGovernorate(
            id = "sohag",
            nameAr = "سوهاج",
            districts = listOf(
                "سوهاج", "سوهاج الجديدة", "أخميم", "دار السلام", "المراغة",
                "طهطا", "طما", "جهينة", "ساقلتة", "جرجا", "المنشأة", "البلينا",
            ),
        ),
        EgyptianGovernorate(
            id = "qena",
            nameAr = "قنا",
            districts = listOf(
                "قنا", "قنا الجديدة", "أبو تشت", "فرشوط", "نجع حمادي",
                "الوقف", "دشنا", "قفط", "قوص", "نقادة",
            ),
        ),
        EgyptianGovernorate(
            id = "luxor",
            nameAr = "الأقصر",
            districts = listOf(
                "الأقصر", "طيبة الجديدة", "إسنا", "أرمنت", "القرنة", "الزينية", "الطود", "البياضية",
            ),
        ),
        EgyptianGovernorate(
            id = "aswan",
            nameAr = "أسوان",
            districts = listOf(
                "أسوان", "أسوان الجديدة", "دراو", "كوم أمبو", "نصر النوبة", "إدفو", "أبو سمبل",
            ),
        ),
        EgyptianGovernorate(
            id = "red_sea",
            nameAr = "البحر الأحمر",
            districts = listOf(
                "الغردقة", "رأس غارب", "سفاجا", "القصير", "مرسى علم", "شلاتين", "حلايب",
            ),
        ),
        EgyptianGovernorate(
            id = "new_valley",
            nameAr = "الوادي الجديد",
            districts = listOf(
                "الخارجة", "الداخلة", "الفرافرة", "باريس", "بلاط",
            ),
        ),
        EgyptianGovernorate(
            id = "matrouh",
            nameAr = "مطروح",
            districts = listOf(
                "مرسى مطروح", "الحمام", "العلمين", "الضبعة", "النجيلة",
                "سيدي براني", "السلوم", "سيوة",
            ),
        ),
        EgyptianGovernorate(
            id = "north_sinai",
            nameAr = "شمال سيناء",
            districts = listOf(
                "العريش", "الشيخ زويد", "رفح", "بئر العبد", "الحسنة", "نخل",
            ),
        ),
        EgyptianGovernorate(
            id = "south_sinai",
            nameAr = "جنوب سيناء",
            districts = listOf(
                "طور سيناء", "شرم الشيخ", "دهب", "نويبع", "طابا", "أبو رديس", "أبو زنيمة", "سانت كاترين", "رأس سدر",
            ),
        ),
    )

    fun governorateNames(): List<String> = GOVERNORATES.map { it.nameAr }

    fun governorateByName(name: String): EgyptianGovernorate? =
        GOVERNORATES.firstOrNull { it.nameAr == name.trim() }

    fun districtsFor(governorateName: String): List<String> =
        governorateByName(governorateName)?.districts.orEmpty()

    /**
     * Real notable secondary schools mapped by center/district name, plus smart defaults
     * for any center in Egypt so students can either pick their school in one tap or type it.
     */
    private val CURATED_SCHOOLS_BY_DISTRICT: Map<String, List<String>> = mapOf(
        // بني سويف — الواسطى وبقية المراكز
        "الواسطى" to listOf(
            "مدرسة الواسطى الثانوية بنين",
            "مدرسة الواسطى الثانوية بنات",
            "مدرسة التجريبية الرسمية للغات بالواسطى",
            "مدرسة زاوية المصلوب الثانوية المشتركة",
            "مدرسة ميدوم الثانوية المشتركة",
            "مدرسة أطواب الثانوية المشتركة",
            "مدرسة قمن العروس الثانوية",
            "مدرسة بني سليمان الثانوية المشتركة",
        ),
        "بني سويف" to listOf(
            "مدرسة بني سويف الثانوية العسكرية بنين",
            "مدرسة الشهيد نور الدين الثانوية بنات",
            "مدرسة النيل الثانوية بنات",
            "مدرسة المتفوقين STEM بني سويف",
            "مدرسة الحديثة الثانوية بنات",
        ),
        "بني سويف الجديدة" to listOf(
            "مدرسة بني سويف الجديدة الرسمية للغات",
            "مدرسة النيل المصرية بني سويف الجديدة",
            "مدرسة المتفوقين STEM بني سويف الجديدة",
        ),
        "ناصر" to listOf(
            "مدرسة ناصر الثانوية بنين",
            "مدرسة ناصر الثانوية بنات",
            "مدرسة أشمنت الثانوية المشتركة",
        ),
        "إهناسيا" to listOf("مدرسة إهناسيا الثانوية بنين", "مدرسة إهناسيا الثانوية بنات"),
        "ببا" to listOf("مدرسة ببا الثانوية بنين", "مدرسة ببا الثانوية بنات"),
        "سمسطا" to listOf("مدرسة سمسطا الثانوية بنين", "مدرسة سمسطا الثانوية بنات"),
        "الفشن" to listOf("مدرسة الفشن الثانوية بنين", "مدرسة الفشن الثانوية بنات"),
        // القاهرة
        "مدينة نصر" to listOf(
            "مدرسة السعدية الثانوية (مدينة نصر)",
            "مدرسة الشهيد رامي الجنجيهي الثانوية",
            "مدرسة المتفوقين بعين شمس",
            "مدرسة عباس العقاد الثانوية العسكرية",
        ),
        "مصر الجديدة" to listOf(
            "مدرسة الطبري الثانوية العسكرية",
            "مدرسة هليوبوليس الثانوية بنات",
            "مدرسة النصر الثانوية بمصر الجديدة",
        ),
        "المعادي" to listOf(
            "مدرسة المعادي الثانوية العسكرية",
            "مدرسة المعادي الثانوية بنات",
            "مدرسة المتفوقين STEM المعادي",
        ),
        "حلوان" to listOf(
            "مدرسة حلوان الثانوية العسكرية",
            "مدرسة حلوان الثانوية بنات",
            "مدرسة 15 مايو الثانوية المشتركة",
        ),
        "شبرا" to listOf("مدرسة شبرا الثانوية بنين", "مدرسة التوفيقية الثانوية", "مدرسة حافظ إبراهيم الثانوية"),
        "التجمع الخامس" to listOf("مدرسة القاهرة الجديدة الرسمية للغات", "مدرسة النيل المصرية التجمع الخامس"),
        // الجيزة
        "الدقي" to listOf("مدرسة الأورمان الثانوية العسكرية", "مدرسة السعيدية الثانوية", "مدرسة العجوزة الثانوية"),
        "الهرم" to listOf("مدرسة الهرم الثانوية بنين", "مدرسة الهرم الثانوية بنات", "مدرسة جمال عبد الناصر الثانوية"),
        "6 أكتوبر" to listOf("مدرسة المتفوقين STEM أكتوبر", "مدرسة 6 أكتوبر الثانوية بنين", "مدرسة الحي السادس الثانوية"),
        "الشيخ زايد" to listOf("مدرسة الشيخ زايد الثانوية المشتركة", "مدرسة النيل المصرية الشيخ زايد"),
        "إمبابة" to listOf("مدرسة إمبابة الثانوية العسكرية", "مدرسة المنيرة الثانوية بنات"),
        // الإسكندرية
        "سموحة" to listOf("مدرسة العباسية الثانوية العسكرية", "مدرسة سموحة الرسمية للغات"),
        "المنتزه أول" to listOf("مدرسة محمد كريم الثانوية", "مدرسة المنتزه الثانوية بنات"),
        "برج العرب" to listOf("مدرسة المتفوقين STEM الإسكندرية", "مدرسة برج العرب الثانوية المشتركة"),
        "سيدي جابر" to listOf("مدرسة سان مارك", "مدرسة ليسيه الحرية", "مدرسة الرمل الثانوية بنات"),
        // الدلتا والصعيد والقناة
        "المنصورة" to listOf("مدرسة الملك الكامل الثانوية", "مدرسة المنصورة الثانوية بنات", "مدرسة المتفوقين STEM الدقهلية"),
        "الزقازيق" to listOf("مدرسة الزقازيق الثانوية العسكرية", "مدرسة الزقازيق الثانوية بنات"),
        "طنطا" to listOf("مدرسة طنطا الثانوية العسكرية", "مدرسة المتفوقين STEM الغربية"),
        "شبين الكوم" to listOf("مدرسة المساعي المشكورة الثانوية", "مدرسة المتفوقين STEM المنوفية"),
        "بنها" to listOf("مدرسة بنها الثانوية العسكرية", "مدرسة بنها الثانوية بنات"),
        "دمنهور" to listOf("مدرسة دمنهور الثانوية العسكرية", "مدرسة دمنهور الثانوية بنات"),
        "كفر الشيخ" to listOf("مدرسة الشهيد حمدي إبراهيم الثانوية", "مدرسة المتفوقين STEM كفر الشيخ"),
        "دمياط" to listOf("مدرسة دمياط الثانوية العسكرية", "مدرسة اللوزي الثانوية بنات"),
        "الإسماعيلية" to listOf("مدرسة الإسماعيلية الثانوية بنات", "مدرسة المتفوقين STEM الإسماعيلية"),
        "السويس" to listOf("مدرسة السويس الثانوية العسكرية", "مدرسة السويس الثانوية بنات"),
        "حي الشرق" to listOf("مدرسة بورسعيد الثانوية العسكرية", "مدرسة بورسعيد الثانوية بنات"),
        "الفيوم" to listOf("مدرسة الفيوم الثانوية العسكرية", "مدرسة عزة زيدان الرسمية للغات"),
        "المنيا" to listOf("مدرسة المنيا الثانوية العسكرية", "مدرسة المتفوقين STEM المنيا"),
        "أسيوط" to listOf("مدرسة أسيوط الثانوية العسكرية", "مدرسة المتفوقين STEM أسيوط"),
        "سوهاج" to listOf("مدرسة سوهاج الثانوية العسكرية", "مدرسة المتفوقين STEM سوهاج"),
        "قنا" to listOf("مدرسة قنا الثانوية العسكرية", "مدرسة المتفوقين STEM قنا"),
        "الأقصر" to listOf("مدرسة الأقصر الثانوية العسكرية", "مدرسة المتفوقين STEM الأقصر"),
        "أسوان" to listOf("مدرسة العقاد الثانوية العسكرية", "مدرسة أسوان الثانوية بنات"),
        "الغردقة" to listOf("مدرسة الغردقة الثانوية العسكرية", "مدرسة المتفوقين STEM البحر الأحمر"),
    )

    fun schoolsFor(districtName: String): List<String> {
        val clean = districtName.trim()
        if (clean.isBlank()) return emptyList()
        return CURATED_SCHOOLS_BY_DISTRICT[clean] ?: listOf(
            "مدرسة $clean الثانوية بنين",
            "مدرسة $clean الثانوية بنات",
            "مدرسة $clean الثانوية المشتركة",
            "مدرسة $clean الرسمية للغات",
        )
    }

    private const val PREFS_NAME = "alqimma_student_locations_v1"

    private fun keyFor(accountKey: String): String =
        "loc_${accountKey.trim().ifBlank { "default" }.replace(Regex("[^A-Za-z0-9_-]"), "_")}"

    fun saveLocation(context: Context, accountKey: String, location: StudentLocation) {
        val obj = JSONObject().apply {
            put("gov", location.governorate.trim())
            put("dist", location.district.trim())
            put("school", location.schoolName.trim())
        }
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(keyFor(accountKey), obj.toString())
            .apply()
    }

    fun loadLocation(context: Context, accountKey: String): StudentLocation {
        val raw = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(keyFor(accountKey), null) ?: return StudentLocation()
        return runCatching {
            val obj = JSONObject(raw)
            StudentLocation(
                governorate = obj.optString("gov", ""),
                district = obj.optString("dist", ""),
                schoolName = obj.optString("school", ""),
            )
        }.getOrDefault(StudentLocation())
    }

    /**
     * Generates a deterministic, ASCII-only hex digest safe for Firestore document IDs
     * (`^[a-zA-Z0-9_]+$`) so every student in the same Egyptian center/school joins the
     * exact same shared cloud community!
     */
    private fun asciiHexHash(raw: String, length: Int = 8): String {
        val normalized = raw.trim()
            .lowercase()
            .replace(Regex("\\s+"), " ")
            .replace("أ", "ا")
            .replace("إ", "ا")
            .replace("آ", "ا")
            .replace("ة", "ه")
            .replace("ى", "ي")
        val bytes = java.security.MessageDigest.getInstance("SHA-256")
            .digest(normalized.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }.take(length)
    }

    fun govGroupId(governorateName: String): String {
        val govId = governorateByName(governorateName)?.id ?: asciiHexHash(governorateName, 8)
        return "loc_gov_$govId"
    }

    fun districtGroupId(governorateName: String, districtName: String): String {
        val govId = governorateByName(governorateName)?.id ?: asciiHexHash(governorateName, 6)
        return "loc_dist_${govId}_${asciiHexHash(districtName, 8)}"
    }

    fun schoolGroupId(governorateName: String, districtName: String, schoolName: String): String {
        val govId = governorateByName(governorateName)?.id ?: asciiHexHash(governorateName, 6)
        return "loc_school_${govId}_${asciiHexHash(districtName, 6)}_${asciiHexHash(schoolName, 8)}"
    }

    /**
     * Builds deterministic real community entries for the student's Governorate, District/Center,
     * and exact School — ALL starting with **0L honest members** so counts only reflect real joins.
     */
    fun buildLocalGroups(location: StudentLocation, userGrade: Grade): List<Community> {
        if (!location.isComplete) return emptyList()
        val gov = location.governorate.trim()
        val dist = location.district.trim()
        val school = location.schoolName.trim()

        return buildList {
            if (school.isNotBlank()) {
                add(
                    Community(
                        id = schoolGroupId(gov, dist, school),
                        name = "جروب مدرستي: $school",
                        description = "تجمع طلاب $school — مركز $dist، محافظة $gov. شارك ملخصاتك ومواعيد امتحانات المدرسة.",
                        communityType = CommunityType.GROUP.name,
                        grade = GradeScope.ALL.name,
                        subject = "مدرستي",
                        pinnedNotice = "مجموعة رسمية لطلاب $school ($dist - $gov). الالتزام بالاحترام والمحتوى الدراسي فقط.",
                        accessLevel = AccessLevel.FREE.name,
                        visibility = "PUBLIC",
                        memberCount = 0L,
                    )
                )
            }
            add(
                Community(
                    id = districtGroupId(gov, dist),
                    name = "طلاب مركز $dist — $gov",
                    description = "مناقشات وأهم أخبار المدرسين والمراجعات في مركز $dist، محافظة $gov.",
                    communityType = CommunityType.GROUP.name,
                    grade = userGrade.name,
                    subject = "مركزي",
                    pinnedNotice = "أهلاً بكل طلاب مركز $dist! اسأل عن مدرستك أو شارك مذكرة تفيد دفعتك.",
                    accessLevel = AccessLevel.FREE.name,
                    visibility = "PUBLIC",
                    memberCount = 0L,
                )
            )
            add(
                Community(
                    id = govGroupId(gov),
                    name = "تجمّع طلاب محافظة $gov",
                    description = "الملتقى الرسمي لطلاب الثانوية العامة والبكالوريا المصرية في محافظة $gov.",
                    communityType = CommunityType.GROUP.name,
                    grade = GradeScope.ALL.name,
                    subject = "محافظتي",
                    pinnedNotice = "مرحباً بطلاب $gov! تابعوا مسابقات وتحديات المحافظة أسبوعياً.",
                    accessLevel = AccessLevel.FREE.name,
                    visibility = "PUBLIC",
                    memberCount = 0L,
                )
            )
        }
    }

    /** Exact Arabic member counter helper with honest zero state. */
    fun formatArabicMembers(count: Long): String = when {
        count <= 0L -> "0 عضو • كن أول من ينضم"
        count == 1L -> "عضو واحد"
        count == 2L -> "عضوان"
        count in 3L..10L -> "$count أعضاء"
        else -> "$count عضو"
    }
}
