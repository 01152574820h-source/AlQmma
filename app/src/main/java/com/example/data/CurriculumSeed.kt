package com.example.data

object CurriculumSeed {
    fun sampleLessons(ownerUid: String): List<Pair<String, Map<String, Any?>>> = listOf(
        "lesson_phys_ohm" to mapOf(
            "title" to "قانون أوم للدائرة المغلقة وحساب المقاومة المكافئة",
            "subject" to "الفيزياء",
            "unitName" to "الفصل الأول: التيار الكهربي",
            "teacherName" to "أ. كريم حسن",
            "grade" to Grade.THIRD.name,
            "track" to Track.SCIENCE.name,
            "durationMinutes" to 48L,
            "videoUrl" to "https://www.youtube.com/results?search_query=قانون+اوم+للدائرة+المغلقة+تالتة+ثانوي",
            "summary" to "شرح تطبيقي لقانون أوم للدائرة المغلقة (I = VB / (R + r)) مع حالات قراءة الفولتميتر وتوصيل المقاومات على التوالي والتوازي وأفكار امتحانات الثانوية العامة.",
            "accessLevel" to AccessLevel.FREE.name,
            "visibility" to "PUBLISHED",
            "orderIndex" to 1L,
            "createdByUid" to ownerUid,
        ),
        "lesson_chem_trans" to mapOf(
            "title" to "العناصر الانتقالية والخواص المغناطيسية والألوان",
            "subject" to "الكيمياء",
            "unitName" to "الباب الأول: العناصر الانتقالية",
            "teacherName" to "أ. منى عبدالرحمن",
            "grade" to Grade.THIRD.name,
            "track" to Track.SCIENCE.name,
            "durationMinutes" to 42L,
            "videoUrl" to "https://www.youtube.com/results?search_query=العناصر+الانتقالية+كيمياء+تالتة+ثانوي",
            "summary" to "تفسير حالات التأكسد للسلسلة الانتقالية الأولى، التمييز بين المواد البارامغناطيسية والديامغناطيسية، وعلاقة الإلكترونات المفردة بلون الأيون.",
            "accessLevel" to AccessLevel.PRO.name,
            "visibility" to "PUBLISHED",
            "orderIndex" to 2L,
            "createdByUid" to ownerUid,
        ),
        "lesson_bio_support" to mapOf(
            "title" to "الدعامة التركيبية والفسيولوجية في النبات",
            "subject" to "الأحياء",
            "unitName" to "الفصل الأول: الدعامة والحركة",
            "teacherName" to "د. شريف عادل",
            "grade" to Grade.THIRD.name,
            "track" to Track.SCIENCE.name,
            "durationMinutes" to 38L,
            "videoUrl" to "https://www.youtube.com/results?search_query=الدعامة+في+النبات+احياء+تالتة+ثانوي",
            "summary" to "مقارنة شاملة بين الدعامة الفسيولوجية المؤقتة والدعامة التركيبية الدائمة مع دور السليلوز واللجنين والكيوتين والسوبرين.",
            "accessLevel" to AccessLevel.FREE.name,
            "visibility" to "PUBLISHED",
            "orderIndex" to 3L,
            "createdByUid" to ownerUid,
        ),
        "lesson_ar_nahw" to mapOf(
            "title" to "المشتقات وإعمال اسم الفاعل وصيغ المبالغة",
            "subject" to "اللغة العربية",
            "unitName" to "الوحدة الثانية: المشتقات",
            "teacherName" to "أ. طارق السيد",
            "grade" to Grade.THIRD.name,
            "track" to Track.GENERAL.name,
            "durationMinutes" to 35L,
            "videoUrl" to "https://www.youtube.com/results?search_query=اعمال+اسم+الفاعل+تالتة+ثانوي",
            "summary" to "شروط عمل اسم الفاعل وصيغ المبالغة عمل الفعل، وكيفية إعراب المعمول في أسئلة الاختيار من متعدد بالنظام الحديث.",
            "accessLevel" to AccessLevel.FREE.name,
            "visibility" to "PUBLISHED",
            "orderIndex" to 4L,
            "createdByUid" to ownerUid,
        ),
        "lesson_math_deriv" to mapOf(
            "title" to "اشتقاق الدوال المثلثية وتطبيقات المماس والعمودي",
            "subject" to "الرياضيات البحتة",
            "unitName" to "التفاضل والتكامل",
            "teacherName" to "م. يوسف إبراهيم",
            "grade" to Grade.THIRD.name,
            "track" to Track.MATH.name,
            "durationMinutes" to 52L,
            "videoUrl" to "https://www.youtube.com/results?search_query=اشتقاق+الدوال+المثلثية+تالتة+ثانوي",
            "summary" to "قواعد اشتقاق جا وجتا وظا وقا وقتا وظتا مع تطبيقات هندسية على معادلتي المماس والعمودي وأسئلة عليا.",
            "accessLevel" to AccessLevel.PRO.name,
            "visibility" to "PUBLISHED",
            "orderIndex" to 5L,
            "createdByUid" to ownerUid,
        ),
        "lesson_phys_second" to mapOf(
            "title" to "الحركة الاهتزازية والبندول البسيط",
            "subject" to "الفيزياء",
            "unitName" to "الفصل الأول: الموجات",
            "teacherName" to "أ. كريم حسن",
            "grade" to Grade.SECOND.name,
            "track" to Track.GENERAL.name,
            "durationMinutes" to 34L,
            "summary" to "مفاهيم سعة الاهتزازة والزمن الدوري والتردد وتحولات الطاقة أثناء حركة البندول البسيط.",
            "accessLevel" to AccessLevel.FREE.name,
            "visibility" to "PUBLISHED",
            "orderIndex" to 6L,
            "createdByUid" to ownerUid,
        ),
        "lesson_eng_first" to mapOf(
            "title" to "Past Simple vs Past Continuous in Narrative Context",
            "subject" to "اللغة الإنجليزية",
            "unitName" to "Unit 1: Getting Away",
            "teacherName" to "Ms. Salma Nabil",
            "grade" to Grade.FIRST.name,
            "track" to Track.GENERAL.name,
            "durationMinutes" to 28L,
            "summary" to "الفارق الدقيق بين الماضي البسيط والماضي المستمر مع أدوات الربط while / when / as وأشهر أفكار الامتحانات.",
            "accessLevel" to AccessLevel.FREE.name,
            "visibility" to "PUBLISHED",
            "orderIndex" to 7L,
            "createdByUid" to ownerUid,
        ),
    )

    fun sampleExams(ownerUid: String): List<Pair<String, Map<String, Any?>>> = listOf(
        "exam_phys_ch1" to mapOf(
            "title" to "اختبار سريع: التيار الكهربي وقانون أوم",
            "subject" to "الفيزياء",
            "grade" to Grade.THIRD.name,
            "track" to Track.SCIENCE.name,
            "durationMinutes" to 12L,
            "passPercent" to 60L,
            "accessLevel" to AccessLevel.FREE.name,
            "visibility" to "PUBLISHED",
            "questionCount" to 4L,
            "questions" to listOf(
                mapOf(
                    "text" to "عند زيادة طول سلك موصل إلى الضعف ونقصان نصف قطره إلى النصف، فإن مقاومته:",
                    "options" to listOf("تزداد 8 مرات", "تزداد 4 مرات", "تقل إلى النصف", "تبقى ثابتة"),
                    "correctIndex" to 0L,
                    "explanation" to "R = ρL/A، مضاعفة الطول (×2) ونقص نصف القطر للنصف يقلل المساحة للربع (×1/4)، فالمقاومة تصبح 2 ÷ (1/4) = 8 أمثال."
                ),
                mapOf(
                    "text" to "تكون قراءة الفولتميتر المتصل بين طرفي بطارية مساوية للقوة الدافعة الكهربية VB عندما:",
                    "options" to listOf("تكون الدائرة مغلقة وتيار كبير", "تكون الدائرة مفتوحة (I = 0)", "تكون المقاومة الخارجية صغيرة جداً", "يُضاف أميتر على التوازي"),
                    "correctIndex" to 1L,
                    "explanation" to "V = VB - Ir، فعندما تكون الدائرة مفتوحة فإن I = 0 وبالتالي V = VB."
                ),
                mapOf(
                    "text" to "وحدة قياس التوصيلية الكهربية σ في النظام الدولي هي:",
                    "options" to listOf("أوم . متر", "أوم⁻¹ . متر⁻¹", "فولت . أمبير", "كولوم / ثانية"),
                    "correctIndex" to 1L,
                    "explanation" to "التوصيلية الكهربية مقلوب المقاومة النوعية، ووحدتها Ω⁻¹·m⁻¹ أو سيمنز/متر."
                ),
                mapOf(
                    "text" to "ثلاث مقاومات متساوية قيمة كل منها 6Ω وصلت على التوازي، فتكون المقاومة المكافئة:",
                    "options" to listOf("18 Ω", "6 Ω", "2 Ω", "3 Ω"),
                    "correctIndex" to 2L,
                    "explanation" to "في التوازي للمقاومات المتساوية: R_eq = R / n = 6 / 3 = 2 Ω."
                ),
            ),
            "createdByUid" to ownerUid,
        ),
        "exam_chem_ch1" to mapOf(
            "title" to "اختبار العناصر الانتقالية (نظام حديث)",
            "subject" to "الكيمياء",
            "grade" to Grade.THIRD.name,
            "track" to Track.SCIENCE.name,
            "durationMinutes" to 15L,
            "passPercent" to 60L,
            "accessLevel" to AccessLevel.FREE.name,
            "visibility" to "PUBLISHED",
            "questionCount" to 3L,
            "questions" to listOf(
                mapOf(
                    "text" to "أي من الأيونات التالية يعتبر غير ملون وديامغناطيسي في محاليله المائية؟",
                    "options" to listOf("Fe²⁺", "Ti⁴⁺", "Cr³⁺", "Cu²⁺"),
                    "correctIndex" to 1L,
                    "explanation" to "أيون Ti⁴⁺ فارغ من الإلكترونات في المستوى الفرعي 3d (3d⁰)، لذلك فهو ديامغناطيسي وغير ملون."
                ),
                mapOf(
                    "text" to "أعلى حالة تأكسد لعناصر السلسلة الانتقالية الأولى توجد في عنصر:",
                    "options" to listOf("الكروم Cr", "المنجنيز Mn", "الحديد Fe", "الفاناديوم V"),
                    "correctIndex" to 1L,
                    "explanation" to "المنجنيز يصل إلى حالة تأكسد +7 بفقد إلكتروني 4s و5 إلكترونات من 3d."
                ),
                mapOf(
                    "text" to "يُستخدم عنصر الكوبالت-60 المشع بشكل رئيسي في:",
                    "options" to listOf("حفظ الأغذية والكشف عن الأورام", "طلاء السيارات", "صناعة الكابلات", "جلفنة الحديد"),
                    "correctIndex" to 0L,
                    "explanation" to "يُصدر الكوبالت-60 أشعة جاما التي تمتاز بقدرة عالية على النفاذ فتُستخدم في حفظ الأغذية وتشخيص وعلاج الأورام."
                ),
            ),
            "createdByUid" to ownerUid,
        ),
        "exam_ar_nahw" to mapOf(
            "title" to "تقييم النحو: المشتقات العاملة",
            "subject" to "اللغة العربية",
            "grade" to Grade.THIRD.name,
            "track" to Track.GENERAL.name,
            "durationMinutes" to 10L,
            "passPercent" to 65L,
            "accessLevel" to AccessLevel.FREE.name,
            "visibility" to "PUBLISHED",
            "questionCount" to 3L,
            "questions" to listOf(
                mapOf(
                    "text" to "في جملة: (أفاهمٌ أخوك الدرسَ؟)، يُعرب (الدرسَ):",
                    "options" to listOf("فاعلاً مرفوعاً", "مفعولاً به منصوباً", "مضافاً إليه مجروراً", "خبراً مرفوعاً"),
                    "correctIndex" to 1L,
                    "explanation" to "اسم الفاعل (فاهم) اعتمد على استفهام فهو عامل، وأخوك فاعل سد مسد الخبر، والدرس مفعول به منصوب."
                ),
                mapOf(
                    "text" to "أي من الصيغ التالية على وزن (فَعُول)؟",
                    "options" to listOf("غفّار", "شكور", "حذِر", "عليم"),
                    "correctIndex" to 1L,
                    "explanation" to "شكور على وزن فَعُول، وهي من أوزان صيغ المبالغة القياسية."
                ),
                mapOf(
                    "text" to "اسم المفعول من الفعل الثلاثي المعتل الأجوف (قال) هو:",
                    "options" to listOf("مقول", "مُقال", "قائل", "مقيل"),
                    "correctIndex" to 0L,
                    "explanation" to "المضارع (يقول) ونبدل حرف المضارعة ميماً مفتوحة فتصبح (مَقول)."
                ),
            ),
            "createdByUid" to ownerUid,
        ),
    )

    fun sampleCommunities(ownerUid: String): List<Pair<String, Map<String, Any?>>> = listOf(
        "ch_alqimma_official" to mapOf(
            "name" to "قناة القمة الرسمية",
            "description" to "إعلانات المالك، جداول البث المباشر، التحديثات الهامة وأكواد الخصم.",
            "communityType" to CommunityType.CHANNEL.name,
            "grade" to GradeScope.ALL.name,
            "subject" to "عام",
            "pinnedNotice" to "تابعوا مراجعة الفصل الأول في الفيزياء يوم الجمعة الساعة 8 مساءً.",
            "accessLevel" to AccessLevel.FREE.name,
            "visibility" to "PUBLIC",
            "memberCount" to 1240L,
            "createdByUid" to ownerUid,
        ),
        "grp_phys_3" to mapOf(
            "name" to "مجموعة الفيزياء — تالتة ثانوي",
            "description" to "اسأل في المسائل الصعبة، شارك ملخصاتك، وحل مع أبطال الجمهورية.",
            "communityType" to CommunityType.GROUP.name,
            "grade" to GradeScope.THIRD.name,
            "subject" to "الفيزياء",
            "pinnedNotice" to "يرجى إرفاق نص السؤال كاملاً مع تحديد الاختيار الذي وصلت له.",
            "accessLevel" to AccessLevel.FREE.name,
            "visibility" to "PUBLIC",
            "memberCount" to 486L,
            "createdByUid" to ownerUid,
        ),
        "grp_chem_3" to mapOf(
            "name" to "مجموعة الكيمياء والعضوية — دفعة التفوق",
            "description" to "مناقشة المعادلات وأسئلة كتاب الامتحان وبنك المعرفة.",
            "communityType" to CommunityType.GROUP.name,
            "grade" to GradeScope.THIRD.name,
            "subject" to "الكيمياء",
            "pinnedNotice" to "تحدي 10 أسئلة على العناصر الانتقالية يومياً الساعة 9 مساءً.",
            "accessLevel" to AccessLevel.FREE.name,
            "visibility" to "PUBLIC",
            "memberCount" to 312L,
            "createdByUid" to ownerUid,
        ),
        "ch_exams_vip" to mapOf(
            "name" to "قناة المراجعات النهائية ونماذج الوزارة",
            "description" to "بنوك أسئلة منتقاة وروابط مذكرات PDF مركزة لليالي الامتحان.",
            "communityType" to CommunityType.CHANNEL.name,
            "grade" to GradeScope.THIRD.name,
            "subject" to "مراجعات",
            "pinnedNotice" to "تنزل ملفات المراجعة بصيغة مرتبة أسبوعياً.",
            "accessLevel" to AccessLevel.PRO.name,
            "visibility" to "PUBLIC",
            "memberCount" to 695L,
            "createdByUid" to ownerUid,
        ),
    )

    fun sampleAnnouncements(ownerUid: String): List<Pair<String, Map<String, Any?>>> = listOf(
        "ann_live_phys" to mapOf(
            "title" to "بث مباشر: فرم الفصل الأول في الفيزياء",
            "body" to "حل أقوى 30 فكرة على قانون أوم وكيرشوف مع أ. كريم حسن وإجابة أسئلتكم مباشرة.",
            "category" to AnnouncementCategory.LIVE.name,
            "grade" to GradeScope.THIRD.name,
            "linkUrl" to "https://www.youtube.com/results?search_query=مراجعة+فيزياء+تالتة+ثانوي+بث+مباشر",
            "status" to "ACTIVE",
            "visibility" to "PUBLIC",
            "createdByUid" to ownerUid,
        ),
        "ann_welcome_term" to mapOf(
            "title" to "تفعيل أكواد الترم الجديد متاح الآن",
            "body" to "يمكنك استرداد كود الاشتراك الخاص بك من صفحة حسابي لفتح جميع الدروس والامتحانات والقنوات المميزة.",
            "category" to AnnouncementCategory.ANNOUNCEMENT.name,
            "grade" to GradeScope.ALL.name,
            "status" to "ACTIVE",
            "visibility" to "PUBLIC",
            "createdByUid" to ownerUid,
        ),
    )

    fun sampleLibraryItems(ownerUid: String): List<Pair<String, Map<String, Any?>>> = listOf(
        "lib_phys_ch1_pdf" to mapOf(
            "title" to "مذكرة الزيتونة في الفصل الأول فيزياء",
            "subject" to "الفيزياء",
            "grade" to GradeScope.THIRD.name,
            "teacherName" to "أ. كريم حسن",
            "description" to "ملخص شامل لقوانين التيار الكهربي والمقاومة المكافئة وقانون أوم للدائرة المغلقة وكيرشوف مع 45 مسألة محلولة بالخطوات وأفكار امتحانات الأعوام السابقة.",
            "pagesCount" to 42L,
            "pdfUrl" to "https://drive.google.com/",
            "accessLevel" to AccessLevel.FREE.name,
            "visibility" to "PUBLISHED",
            "createdByUid" to ownerUid,
        ),
        "lib_chem_trans_pdf" to mapOf(
            "title" to "ملخص معادلات الحديد والعناصر الانتقالية",
            "subject" to "الكيمياء",
            "grade" to GradeScope.THIRD.name,
            "teacherName" to "أ. منى عبدالرحمن",
            "description" to "خريطة ذهنية لجميع تفاعلات الحديد وأكاسيده والسبائك وحالات التأكسد والألوان والخواص المغناطيسية بصيغة منظمة للمراجعة السريعة.",
            "pagesCount" to 28L,
            "pdfUrl" to "https://drive.google.com/",
            "accessLevel" to AccessLevel.PRO.name,
            "visibility" to "PUBLISHED",
            "createdByUid" to ownerUid,
        ),
        "lib_ar_nahw_pdf" to mapOf(
            "title" to "بنك أسئلة النحو والبلاغة — نظام حديث",
            "subject" to "اللغة العربية",
            "grade" to GradeScope.ALL.name,
            "teacherName" to "أ. طارق السيد",
            "description" to "أكثر من 120 سؤال اختيار من متعدد على المشتقات والمصادر والتشبيه والاستعارة مع نموذج إجابة مشروح بالتفصيل.",
            "pagesCount" to 64L,
            "pdfUrl" to "https://drive.google.com/",
            "accessLevel" to AccessLevel.FREE.name,
            "visibility" to "PUBLISHED",
            "createdByUid" to ownerUid,
        ),
        "lib_math_calc_pdf" to mapOf(
            "title" to "قواعد التفاضل والتكامل في ورقتين",
            "subject" to "الرياضيات البحتة",
            "grade" to GradeScope.THIRD.name,
            "teacherName" to "م. يوسف إبراهيم",
            "description" to "تجميعة ذكية لجميع قوانين الاشتقاق والنهايات والمعدلات الزمنية المرتبطة والقيم العظمى والصغرى المحلية.",
            "pagesCount" to 18L,
            "pdfUrl" to "https://drive.google.com/",
            "accessLevel" to AccessLevel.PRO.name,
            "visibility" to "PUBLISHED",
            "createdByUid" to ownerUid,
        ),
    )

    fun sampleShorts(ownerUid: String): List<Pair<String, Map<String, Any?>>> = listOf(
        "short_phys_volt" to mapOf(
            "title" to "فكرة الفولتميتر في 60 ثانية!",
            "subject" to "الفيزياء",
            "grade" to GradeScope.THIRD.name,
            "teacherName" to "أ. كريم حسن",
            "durationSec" to 60L,
            "keyTakeaway" to "الفولتميتر المثالي مقاومته ما لا نهاية (لا يسحب تياراً). لو متصل بين طرفي بطارية: V = VB - Ir، ولو الدائرة مفتوحة I = 0 تبقى V = VB فوراً!",
            "youtubeUrl" to "https://www.youtube.com/results?search_query=فكرة+الفولتميتر+فيزياء+ثانوية+عامة",
            "likesCount" to 184L,
            "visibility" to "PUBLISHED",
            "createdByUid" to ownerUid,
        ),
        "short_chem_color" to mapOf(
            "title" to "إزاي تعرف الأيون ملون ولا لأ بسرعة؟",
            "subject" to "الكيمياء",
            "grade" to GradeScope.THIRD.name,
            "teacherName" to "أ. منى عبدالرحمن",
            "durationSec" to 45L,
            "keyTakeaway" to "لو المستوى الفرعي 3d فيه من 1 إلى 9 إلكترونات مفردة يبقى الأيون ملون وبارامغناطيسي. لو 3d⁰ (زي Sc³⁺, Ti⁴⁺) أو 3d¹⁰ (زي Zn²⁺, Cu⁺) يبقى غير ملون وديامغناطيسي!",
            "youtubeUrl" to "https://www.youtube.com/results?search_query=الايونات+الملونة+كيمياء+ثالثة+ثانوي",
            "likesCount" to 246L,
            "visibility" to "PUBLISHED",
            "createdByUid" to ownerUid,
        ),
        "short_ar_fael" to mapOf(
            "title" to "تركة إعمال اسم الفاعل في الامتحان",
            "subject" to "اللغة العربية",
            "grade" to GradeScope.ALL.name,
            "teacherName" to "أ. طارق السيد",
            "durationSec" to 55L,
            "keyTakeaway" to "لما تشوف اسم فاعل نكرة منوّن قبله استفهام أو نفي أو مبتدأ أو موصوف: حط مكانه الفعل المضارع وأعرب اللي بعده! مثال: (أفاهمٌ أخوك الدرسَ؟) -> (أيفهم أخوك الدرس).",
            "youtubeUrl" to "https://www.youtube.com/results?search_query=اعمال+اسم+الفاعل+في+دقيقة",
            "likesCount" to 152L,
            "visibility" to "PUBLISHED",
            "createdByUid" to ownerUid,
        ),
        "short_bio_turgor" to mapOf(
            "title" to "الفرق القاتل بين الدعامة الفسيولوجية والتركيبية",
            "subject" to "الأحياء",
            "grade" to GradeScope.THIRD.name,
            "teacherName" to "د. شريف عادل",
            "durationSec" to 50L,
            "keyTakeaway" to "الفسيولوجية مؤقتة وتعتمد على الماء بالخاصية الأسموزية في الفجوة العصارارية. أما التركيبية فدائمة وتعتمد على ترسيب السليلوز أو اللجنين أو الكيوتين أو السوبرين!",
            "youtubeUrl" to "https://www.youtube.com/results?search_query=الدعامة+الفسيولوجية+والتركيبية+احياء",
            "likesCount" to 219L,
            "visibility" to "PUBLISHED",
            "createdByUid" to ownerUid,
        ),
    )

    fun sampleCompetitions(ownerUid: String): List<Pair<String, Map<String, Any?>>> = listOf(
        "comp_phys_cup" to mapOf(
            "title" to "بطولة أبطال الفيزياء — تحدي الكهرباء",
            "subject" to "الفيزياء",
            "grade" to GradeScope.THIRD.name,
            "track" to Track.SCIENCE.name,
            "durationMinutes" to 6L,
            "prizeBadge" to "وسام عبقري الفيزياء ⚡ +250 XP",
            "status" to CompetitionStatus.ACTIVE.name,
            "participantCount" to 142L,
            "questionCount" to 5L,
            "visibility" to "PUBLISHED",
            "createdByUid" to ownerUid,
            "questions" to listOf(
                mapOf(
                    "text" to "إذا قلّت مقاومة الريوستات المتصل على التوالي مع بطارية لها مقاومة داخلية r، فإن قراءة الفولتميتر بين طرفي البطارية:",
                    "options" to listOf("تزداد", "تقل", "تبقى ثابتة", "تنعدم"),
                    "correctIndex" to 1L,
                    "explanation" to "نقص المقاومة الكلية يزيد التيار I، ومن العلاقة V = VB - Ir تقل V."
                ),
                mapOf(
                    "text" to "مقاومتان 12Ω و 4Ω على التوازي، ثم وصلت معهما مقاومة 7Ω على التوالي. المقاومة المكافئة الكلية:",
                    "options" to listOf("10 Ω", "16 Ω", "23 Ω", "11 Ω"),
                    "correctIndex" to 0L,
                    "explanation" to "(12×4)/(12+4) = 3Ω ثم نجمع 3 + 7 = 10Ω."
                ),
                mapOf(
                    "text" to "ميل الخط البياني للعلاقة بين (V) على المحور الرأسي و(I) على المحور الأفقي لدائرة مغلقة يساوي:",
                    "options" to listOf("+r", "-r", "VB", "1/r"),
                    "correctIndex" to 1L,
                    "explanation" to "من V = -rI + VB، فإن الميل هو -r."
                ),
                mapOf(
                    "text" to "النسبة بين شدة التيار المار في فرعين على التوازي تساوي:",
                    "options" to listOf("النسبة الطردية بين مقاومتيهما", "النسبة العكسية بين مقاومتيهما", "حاصل ضرب مقاومتيهما", "فرق الجهد بينهما"),
                    "correctIndex" to 1L,
                    "explanation" to "لأن فرق الجهد ثابت في التوازي (V=IR)، فإن I تتناسب عكسياً مع R."
                ),
                mapOf(
                    "text" to "تزداد المقاومة النوعية لموصل فلزي عند:",
                    "options" to listOf("زيادة طوله", "نقص مساحته", "رفع درجة حرارته", "زيادة شدة التيار"),
                    "correctIndex" to 2L,
                    "explanation" to "المقاومة النوعية صفة مميزة للمادة تتغير بنوع المادة ودرجة الحرارة فقط."
                ),
            ),
        ),
        "comp_chem_league" to mapOf(
            "title" to "دوري الكيمياء — ملوك العناصر الانتقالية",
            "subject" to "الكيمياء",
            "grade" to GradeScope.THIRD.name,
            "track" to Track.SCIENCE.name,
            "durationMinutes" to 5L,
            "prizeBadge" to "كأس الكيمياء الذهبي 🧪 +220 XP",
            "status" to CompetitionStatus.ACTIVE.name,
            "participantCount" to 118L,
            "questionCount" to 4L,
            "visibility" to "PUBLISHED",
            "createdByUid" to ownerUid,
            "questions" to listOf(
                mapOf(
                    "text" to "أكثر العناصر الانتقالية وجوداً في القشرة الأرضية هو:",
                    "options" to listOf("التيتانيوم", "الحديد", "المنجنيز", "السكانديوم"),
                    "correctIndex" to 1L,
                    "explanation" to "الحديد رابع أكثر العناصر وفرة في القشرة الأرضية وأكثر عناصر السلسلة الانتقالية الأولى."
                ),
                mapOf(
                    "text" to "أي الأيونات الآتية يكون عزمه المغناطيسي أكبر ما يمكن؟",
                    "options" to listOf("Fe²⁺", "Mn²⁺", "Cr³⁺", "Ni²⁺"),
                    "correctIndex" to 1L,
                    "explanation" to "Mn²⁺ توزيعه 3d⁵ يحتوي على 5 إلكترونات مفردة وهو أكبر عدد ممكن."
                ),
                mapOf(
                    "text" to "العنصر الذي يُضاف إلى الألمنيوم لصناعة طائرات الميج المقاتلة هو:",
                    "options" to listOf("السكانديوم", "الكوبالت", "الفاناديوم", "الزنك"),
                    "correctIndex" to 0L,
                    "explanation" to "سبيكة السكانديوم مع الألمنيوم تمتاز بخفتها وشدة صلابتها."
                ),
                mapOf(
                    "text" to "حالة التأكسد الشائعة لعنصر السكانديوم (Sc) هي:",
                    "options" to listOf("+2", "+3", "+4", "+5"),
                    "correctIndex" to 1L,
                    "explanation" to "السكانديوم له حالة تأكسد وحيدة هي +3 بفقد إلكتروني 4s وإلكترون 3d."
                ),
            ),
        ),
        "comp_ar_masters" to mapOf(
            "title" to "تحدي الفرسان — النحو والبلاغة",
            "subject" to "اللغة العربية",
            "grade" to GradeScope.ALL.name,
            "track" to Track.GENERAL.name,
            "durationMinutes" to 5L,
            "prizeBadge" to "درع الفصاحة 👑 +200 XP",
            "status" to CompetitionStatus.ACTIVE.name,
            "participantCount" to 205L,
            "questionCount" to 4L,
            "visibility" to "PUBLISHED",
            "createdByUid" to ownerUid,
            "questions" to listOf(
                mapOf(
                    "text" to "نوع الصورة البيانية في قوله تعالى: (واشتعل الرأس شيباً):",
                    "options" to listOf("تشبيه بليغ", "استعارة مكنية", "استعارة تصريحية", "مجاز مرسل"),
                    "correctIndex" to 1L,
                    "explanation" to "شُبّه الرأس بالوقود الذي يشتعل وحُذف المشبه به وأُتي بصفة من صفاته (اشتعل)."
                ),
                mapOf(
                    "text" to "في جملة: (الله غفورٌ ذنبَ التائب)، إعراب (ذنبَ):",
                    "options" to listOf("فاعل مرفوع", "مفعول به منصوب", "مضاف إليه", "تمييز منصوب"),
                    "correctIndex" to 1L,
                    "explanation" to "غفور صيغة مبالغة عاملة اعتمدت على مبتدأ، فمعولها (ذنب) مفعول به منصوب."
                ),
                mapOf(
                    "text" to "المصدر الصريح من الفعل (علّم) على وزن:",
                    "options" to listOf("إفعال", "تفعيل", "مفاعلة", "تفاعل"),
                    "correctIndex" to 1L,
                    "explanation" to "(علّم) رباعي مضعف الوسط ومصدره (تعليم) على وزن تفعيل."
                ),
                mapOf(
                    "text" to "كلمة (مُكرَم) في جملة (المجتهدُ مُكرَمٌ أبوه) نوعها:",
                    "options" to listOf("اسم فاعل", "اسم مفعول", "صيغة مبالغة", "مصدر ميمي"),
                    "correctIndex" to 1L,
                    "explanation" to "ميم مضمومة وفتح ما قبل الآخر، فهي اسم مفعول من غير الثلاثي (أُكرِم)."
                ),
            ),
        ),
    )
}
