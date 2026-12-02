package com.example.data.curriculum

import com.example.data.model.CefrLevel
import com.example.data.model.WritingMode

data class PlacementQuestion(
    val id: String,
    val cefrLevel: CefrLevel,
    val skillTagAr: String,
    val skillTagEn: String,
    val promptAr: String,
    val promptEn: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanationAr: String,
    val explanationEn: String
)

data class SpellingItem(
    val id: String,
    val word: String,
    val phoneticBreakdown: String,
    val ruleTitleAr: String,
    val ruleTitleEn: String,
    val ruleNoteAr: String,
    val ruleNoteEn: String,
    val meaningAr: String,
    val exampleSentence: String,
    val cefrLevel: CefrLevel
)

data class GrammarLesson(
    val id: String,
    val cefrLevel: CefrLevel,
    val stageOrder: Int,
    val titleAr: String,
    val titleEn: String,
    val ruleAr: String,
    val ruleEn: String,
    val exampleEn: String,
    val drillPromptAr: String,
    val drillPromptEn: String,
    val drillOptions: List<String>,
    val correctOption: Int,
    val writingPromptAr: String,
    val writingPromptEn: String,
    val targetKeywords: List<String>
)

data class CollocationUnit(
    val id: String,
    val cefrLevel: CefrLevel,
    val phrase: String,
    val meaningAr: String,
    val registerNoteAr: String,
    val registerNoteEn: String,
    val exampleSentence: String,
    val quizPromptEn: String,
    val quizOptions: List<String>,
    val correctOption: Int
)

data class BandComparisonSample(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val promptEn: String,
    val band5Text: String,
    val band8Text: String,
    val analysisPointsAr: List<String>,
    val analysisPointsEn: List<String>
)

data class KidsPhonicsCard(
    val letter: Char,
    val lowerCase: Char,
    val soundCue: String,
    val word: String,
    val wordMeaningAr: String,
    val storyLineEn: String,
    val storyLineAr: String
)

object CurriculumCatalog {
    val placementQuestions = listOf(
        PlacementQuestion(
            id = "pl_1",
            cefrLevel = CefrLevel.PRE_A1,
            skillTagAr = "صوتيات CVC",
            skillTagEn = "Phonics CVC",
            promptAr = "اختر التهجئة الصحيحة للكلمة التي تعني «سفينة» (بصوت /ʃ/):",
            promptEn = "Choose the accurate phonics spelling for /ʃɪp/:",
            options = listOf("sip", "ship", "chip", "shep"),
            correctIndex = 1,
            explanationAr = "التركيب sh يُنطق /ʃ/ كما في ship.",
            explanationEn = "The digraph 'sh' represents the /ʃ/ sound in 'ship'."
        ),
        PlacementQuestion(
            id = "pl_2",
            cefrLevel = CefrLevel.A1,
            skillTagAr = "قواعد الإملاء",
            skillTagEn = "Spelling Rules",
            promptAr = "اختر التهجئة الصحيحة للكلمة التي تعني «صديق»:",
            promptEn = "Choose the correct spelling:",
            options = listOf("freind", "friend", "frend", "friand"),
            correctIndex = 1,
            explanationAr = "في كلمة friend يأتي حرف i قبل e (fri-end).",
            explanationEn = "'friend' keeps 'i' before 'e' (fri-end)."
        ),
        PlacementQuestion(
            id = "pl_3",
            cefrLevel = CefrLevel.A1,
            skillTagAr = "ترتيب الجملة",
            skillTagEn = "Word Order",
            promptAr = "اختر الجملة السليمة في زمن المضارع البسيط:",
            promptEn = "Select the grammatically accurate sentence:",
            options = listOf("She write every day.", "She writes every day.", "Writes she every day.", "She writing every day."),
            correctIndex = 1,
            explanationAr = "مع الفاعل المفرد الغائب (She) نضيف -s للفعل في المضارع البسيط.",
            explanationEn = "Third-person singular subjects take '-s' on present simple verbs."
        ),
        PlacementQuestion(
            id = "pl_4",
            cefrLevel = CefrLevel.A2,
            skillTagAr = "بناء الجملة المركبة",
            skillTagEn = "Compound Clauses",
            promptAr = "أكمل الجملة بأداة الربط الأنسب: I wanted to write more, ___ my pen ran out of ink.",
            promptEn = "Complete: I wanted to write more, ___ my pen ran out of ink.",
            options = listOf("so", "because", "but", "although"),
            correctIndex = 2,
            explanationAr = "الرابط but يربط بين جملتين متناقضتين مع فاصلة قبله.",
            explanationEn = "'but' connects two contrasting independent clauses after a comma."
        ),
        PlacementQuestion(
            id = "pl_5",
            cefrLevel = CefrLevel.A2,
            skillTagAr = "جمع الكلمات",
            skillTagEn = "Suffix Spelling",
            promptAr = "ما التهجئة الصحيحة لجمع كلمة city؟",
            promptEn = "Select the correct plural spelling of 'city':",
            options = listOf("citys", "cities", "citties", "citeis"),
            correctIndex = 1,
            explanationAr = "إذا انتهت الكلمة بحرف ساكن + y، نبدل y إلى ies عند الجمع.",
            explanationEn = "Consonant + 'y' changes to '-ies' in plurals: cities."
        ),
        PlacementQuestion(
            id = "pl_6",
            cefrLevel = CefrLevel.B1,
            skillTagAr = "مورفولوجيا وتضعيف",
            skillTagEn = "Morphology & Doubling",
            promptAr = "عند إضافة اللاحقة -ing إلى الفعل begin تصبح:",
            promptEn = "Adding '-ing' to 'begin' yields:",
            options = listOf("begining", "beginning", "begginning", "begning"),
            correctIndex = 1,
            explanationAr = "نضاعف الحرف الساكن الأخير (n) لأن المقطع الأخير مشدّد وينتهي بـ CVC.",
            explanationEn = "Double final 'n' because the stressed final syllable ends in CVC."
        ),
        PlacementQuestion(
            id = "pl_7",
            cefrLevel = CefrLevel.B1,
            skillTagAr = "المبني للمجهول",
            skillTagEn = "Academic Passive",
            promptAr = "أكمل جملة وصف العملية (IELTS Task 1): First, the raw beans ___ under the sun.",
            promptEn = "IELTS Task 1 process: First, the raw beans ___ under the sun.",
            options = listOf("are dry", "are dried", "drying", "dried are"),
            correctIndex = 1,
            explanationAr = "المبني للمجهول يتكون من verb to be + التصريف الثالث (are dried).",
            explanationEn = "Process descriptions use passive voice: 'are' + past participle ('dried')."
        ),
        PlacementQuestion(
            id = "pl_8",
            cefrLevel = CefrLevel.B2,
            skillTagAr = "الترابط الأكاديمي",
            skillTagEn = "Academic Cohesion",
            promptAr = "اختر الرابط الأكاديمي الصحيح: ___ heavy investment, the project stalled.",
            promptEn = "Choose the accurate formal linker: ___ heavy investment, the project stalled.",
            options = listOf("Although", "Despite", "However", "Whereas"),
            correctIndex = 1,
            explanationAr = "Despite يتبعها اسم أو عبارة اسمية (heavy investment)، بينما Although يتبعها جملة كاملة.",
            explanationEn = "'Despite' takes a noun phrase; 'Although' requires a subject + verb clause."
        ),
        PlacementQuestion(
            id = "pl_9",
            cefrLevel = CefrLevel.B2,
            skillTagAr = "تلازم لفظي أكاديمي",
            skillTagEn = "Academic Collocation",
            promptAr = "اختر الفعل الأنسب أكاديميًا: Renewable policies can ___ the adverse effects of pollution.",
            promptEn = "Choose the natural collocation: Renewable policies can ___ the adverse effects of pollution.",
            options = listOf("do", "mitigate", "make small", "break"),
            correctIndex = 1,
            explanationAr = "التلازم الأكاديمي الدقيق هو mitigate the adverse effects (يخفف الآثار السلبية).",
            explanationEn = "'mitigate the adverse effects' is a precise C1/IELTS Band 8 collocation."
        ),
        PlacementQuestion(
            id = "pl_10",
            cefrLevel = CefrLevel.C1,
            skillTagAr = "القلب النحوي",
            skillTagEn = "Negative Inversion",
            promptAr = "اختر الصياغة الأكاديمية الأدق: Not only ___ the spelling, but she also refined the thesis.",
            promptEn = "Select the accurate inverted structure: Not only ___ the spelling, but she also refined the thesis.",
            options = listOf("she corrected", "did she correct", "she did correct", "corrected she"),
            correctIndex = 1,
            explanationAr = "عند البدء بـ Not only نطبق القلب النحوي: did + الفاعل + المصدر.",
            explanationEn = "Fronted negative adverbials trigger subject-auxiliary inversion: 'did she correct'."
        ),
        PlacementQuestion(
            id = "pl_11",
            cefrLevel = CefrLevel.C1,
            skillTagAr = "عبارات اسم الفاعل",
            skillTagEn = "Participle Clauses",
            promptAr = "اختر الجملة الخالية من الخطأ (Dangling Modifier):",
            promptEn = "Select the sentence free of a dangling modifier:",
            options = listOf(
                "Having reviewed the data, the report was finalized.",
                "Having reviewed the data, the committee finalized the report.",
                "Reviewing the data, the conclusion became obvious to the paper.",
                "Having finalized, the data showed improvement."
            ),
            correctIndex = 1,
            explanationAr = "يجب أن يكون فاعل الجملة الرئيسية هو نفسه من قام بفعل عبارة اسم الفاعل (the committee).",
            explanationEn = "The main clause subject ('the committee') must match the agent of 'Having reviewed'."
        ),
        PlacementQuestion(
            id = "pl_12",
            cefrLevel = CefrLevel.C2,
            skillTagAr = "أسلوب C2 البلاغي",
            skillTagEn = "C2 Rhetoric & Subjunctive",
            promptAr = "اختر الصياغة الرسمية الأدق: It is imperative that every researcher ___ primary sources meticulously.",
            promptEn = "Select the formal mandative subjunctive: It is imperative that every researcher ___ primary sources meticulously.",
            options = listOf("cites", "cite", "will cite", "cited"),
            correctIndex = 1,
            explanationAr = "بعد تعبيرات الإلزام الرسمية (It is imperative that) نستخدم صيغة المصدر المجرد (Subjunctive: cite).",
            explanationEn = "Formal mandative expressions require the bare subjunctive ('cite') regardless of singular subject."
        )
    )

    val spellingUnits: List<SpellingItem> get() = CurriculumContentExtended.allSpellingUnits
    val grammarUnits: List<GrammarLesson> get() = CurriculumContentExtended.allGrammarUnits
    val collocationUnits: List<CollocationUnit> get() = CurriculumKidsAndVocab.allCollocationUnits
    val modelComparisons: List<BandComparisonSample> get() = CurriculumContentExtended.allModelComparisons
    val kidsPhonicsDeck: List<KidsPhonicsCard> get() = CurriculumKidsAndVocab.allKidsPhonicsCards

    val writingPromptsByMode: Map<WritingMode, Pair<String, String>> = mapOf(
        WritingMode.JOURNAL to Pair(
            "صف تجربة تعلمت منها اليوم في 6 جمل مترابطة مع تنويع الأزمنة وعلامات الترقيم.",
            "Describe one meaningful lesson from today in 6 cohesive sentences with varied tenses."
        ),
        WritingMode.FORMAL_EMAIL to Pair(
            "اكتب رسالة رسمية أو إيميلًا مهذبًا لمدير القبول الجامعي تطلب فيه خطاب توصية وتمديد الموعد أسبوعًا.",
            "Write a formal email to an admissions director politely requesting a recommendation and a 1-week extension."
        ),
        WritingMode.DESCRIPTIVE_ESSAY to Pair(
            "صف مكتبة قديمة أو مدينة زرتها باستخدام الحواس الخمس (الصوت، الضوء، الرائحة) وتراكيب وصفية غنية.",
            "Write a vivid descriptive piece about an old library or city using sensory imagery and varied clauses."
        ),
        WritingMode.ACADEMIC_ESSAY to Pair(
            "هل يجب أن تُدرّس المهارات الرقمية على حساب الخط والإملاء اليدوي؟ ناقش الحجج والأدلة بأسلوب موضوعي.",
            "Should digital literacy replace traditional spelling and handwriting instruction? Present a balanced argument."
        ),
        WritingMode.REPORT_CV to Pair(
            "اكتب خطاب تقديم احترافي (Cover Letter) أو تقرير أداء موجز يبرز إنجازاتك بالأفعال القوية والأرقام.",
            "Write a concise Cover Letter or Executive Report highlighting measurable achievements with strong action verbs."
        ),
        WritingMode.ACADEMIC_RESEARCH to Pair(
            "اكتب فقرة مراجعة أدبية (Literature Review) تُلخص فيها دراستين مع توثيق مدمج (Smith, 2023) دون نسخ حرفي.",
            "Write an academic synthesis paragraph citing two perspectives (e.g., Smith, 2023) using strict paraphrasing."
        ),
        WritingMode.CREATIVE_STORY to Pair(
            "اكتب مشهدًا روائيًا متصاعد التوتر: بطل يعثر على رسالة غير مكتملة تُغيّر مسار رحلته.",
            "Craft a tense narrative scene: a protagonist uncovers an unfinished letter that alters their journey."
        ),
        WritingMode.IELTS_TASK1 to Pair(
            "لخّص الاتجاهات الرئيسية في رسم بياني يوضح ارتفاع التعلم الرقمي من 22% (2018) إلى 68% (2025) عبر ٣ فئات عمرية.",
            "Summarize key trends in a chart showing digital learning rising from 22% (2018) to 68% (2025) across 3 age groups."
        ),
        WritingMode.IELTS_TASK2 to Pair(
            "يرى البعض أن أدوات الذكاء الاصطناعي تضعف الكتابة المستقلة، بينما يراها آخرون مدربًا شخصيًا فعالًا. ناقش الرأيين.",
            "Some believe AI weakens independent writing, while others see it as an effective personal coach. Discuss both views."
        ),
        WritingMode.TOEFL_INTEGRATED to Pair(
            "يؤيد النص المكتوب التعلم الهجين، بينما يعترض المحاضر مشيرًا لتشتت الانتباه وضعف الانضباط. لخّص التباين بموضوعية.",
            "The reading endorses hybrid learning, while the lecture raises concerns over distraction and self-discipline. Summarize the contrast."
        ),
        WritingMode.TOEFL_DISCUSSION to Pair(
            "نقاش جامعي: هل يُفترض تقييم الكتابة عبر مسودات متدرجة (Process Writing) أم عبر اختبار نهائي واحد؟ شارك برأيك مع مبرر.",
            "Academic Discussion: Should courses grade multi-draft process writing or one timed final exam? Support your stance."
        )
    )
}
