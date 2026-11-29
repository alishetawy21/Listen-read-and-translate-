package com.linguafloat.core.database.seed

import com.linguafloat.core.database.dao.DictionaryDao
import com.linguafloat.core.database.entity.DictionaryEntryEntity

object DictionarySeeder {

  suspend fun ensureSeeded(dao: DictionaryDao) {
    if (dao.count() > 0) return
    dao.insertAll(seedEntries())
  }

  fun seedEntries(): List<DictionaryEntryEntity> = listOf(
    entry("colour", "لون", "/ˈkʌl.ə/", "UK: colour (US: color)", "EVERYDAY", "British spelling retains -our in colour, flavour, honour.", "The colour of the cover is emerald.", "لون الغلاف زمردي."),
    entry("color", "لون", "/ˈkʌl.ə/", "UK: colour", "EVERYDAY", "Use 'colour' in British English writing.", "Please choose your favourite colour.", "يرجى اختيار لونك المفضل."),
    entry("flat", "شقة سكنية", "/flæt/", "UK: flat (US: apartment)", "EVERYDAY", "In British English, 'flat' commonly refers to an apartment.", "She rents a bright flat in London.", "تستأجر شقة مشرقة في لندن."),
    entry("lift", "مصعد / يرفع", "/lɪft/", "UK: lift (US: elevator)", "EVERYDAY", "Noun: elevator in UK English; Verb: raise upwards.", "Take the lift to the third floor.", "اصعد بالمصعد إلى الطابق الثالث."),
    entry("chemist", "صيدلي / صيدلية", "/ˈkem.ɪst/", "UK: chemist's (US: pharmacy)", "MEDICAL", "Used in Britain for both a pharmacist and a pharmacy shop.", "I bought cold medicine at the chemist's.", "اشتريت دواءً للزكام من الصيدلية."),
    entry("queue", "طابور / يصطف", "/kjuː/", "UK: queue (US: line)", "EVERYDAY", "Standard British word for waiting in line; pronounced like the letter Q.", "Please join the queue at the counter.", "يرجى الانضمام إلى الطابور عند المنضدة."),
    entry("timetable", "جدول زمني / جدول الحصص", "/ˈtaɪmˌteɪ.bəl/", "UK: timetable (US: schedule)", "ACADEMIC", "Used for train times and university lecture schedules in the UK.", "Check the university timetable before Monday.", "تحقق من جدول الجامعة قبل يوم الإثنين."),
    entry("holiday", "عطلة / إجازة", "/ˈhɒl.ɪ.deɪ/", "UK: holiday (US: vacation)", "EVERYDAY", "In the UK, 'go on holiday' means travel for rest.", "We are going on holiday to Edinburgh.", "نحن ذاهبون في إجازة إلى إدنبرة."),
    entry("biscuit", "بسكويت", "/ˈbɪs.kɪt/", "UK: biscuit (US: cookie)", "EVERYDAY", "Note the silent 'u' and short /ɪ/ sound in British pronunciation.", "Would you like a biscuit with your tea?", "هل ترغب في قطعة بسكويت مع الشاي؟"),
    entry("pavement", "رصيف المشاة", "/ˈpeɪv.mənt/", "UK: pavement (US: sidewalk)", "EVERYDAY", "Refers to the footpath beside a road in British English.", "Walk carefully along the wet pavement.", "امشِ بحذر على الرصيف المبلل."),
    entry("underground", "مترو الأنفاق", "/ˈʌn.də.ɡraʊnd/", "UK: the Underground / Tube (US: subway)", "EVERYDAY", "Londoners call their metro system 'the Tube' or 'the Underground'.", "Take the Underground to Oxford Circus.", "استقل مترو الأنفاق إلى أكسفورد سيركس."),
    entry("autumn", "فصل الخريف", "/ˈɔː.təm/", "UK: autumn (US: fall)", "EVERYDAY", "The 'n' at the end is silent in British English.", "Leaves turn golden in autumn.", "تتحول الأوراق إلى اللون الذهبي في الخريف."),
    entry("diagnosis", "تشخيص طبي", "/ˌdaɪ.əɡˈnəʊ.sɪs/", "Plural: diagnoses /ˌdaɪ.əɡˈnəʊ.siːz/", "MEDICAL", "Greek-origin medical noun; note /əʊ/ in British RP.", "An early diagnosis improves recovery.", "التشخيص المبكر يحسّن فرص التعافي."),
    entry("symptom", "عَرَض مرضي", "/ˈsɪmp.təm/", "UK medical usage", "MEDICAL", "A physical or mental sign of illness reported by the patient.", "Fever is a common symptom of infection.", "الحمى عرض شائع للعدوى."),
    entry("prescription", "وصفة طبية", "/prɪˈskrɪp.ʃən/", "UK NHS: repeat prescription", "MEDICAL", "Written order from a GP for medicine dispensed at the chemist's.", "Collect your prescription from the chemist.", "استلم وصفتك الطبية من الصيدلية."),
    entry("inflammation", "التهاب", "/ˌɪn.fləˈmeɪ.ʃən/", "Medical pathology term", "MEDICAL", "Suffix -tion is pronounced /ʃən/.", "Ice helps reduce joint inflammation.", "يساعد الثلج على تقليل التهاب المفاصل."),
    entry("cardiovascular", "قلبي وعائي", "/ˌkɑː.di.əʊˈvæs.kjʊ.lə/", "Non-rhotic ending /-lə/", "MEDICAL", "British English drops the final 'r' sound unless followed by a vowel.", "Regular walking supports cardiovascular health.", "المشي المنتظم يدعم صحة القلب والأوعية الدموية."),
    entry("hypothesis", "فرضية علمية", "/haɪˈpɒθ.ə.sɪs/", "Plural: hypotheses", "ACADEMIC", "Note the dental fricative /θ/ (ث) and short British /ɒ/.", "Test your hypothesis with controlled data.", "اختبر فرضيتك ببيانات مضبوطة."),
    entry("methodology", "منهجية البحث", "/ˌmeθ.əˈdɒl.ə.dʒi/", "Academic research term", "ACADEMIC", "Refers to the systematic framework of a study.", "Explain your methodology in Chapter Three.", "اشرح منهجية بحثك في الفصل الثالث."),
    entry("curriculum", "منهج دراسي", "/kəˈrɪk.jʊ.ləm/", "Plural: curricula", "ACADEMIC", "Used across UK schools and universities.", "The new curriculum emphasises critical reading.", "يركز المنهج الجديد على القراءة النقدية."),
    entry("dissertation", "أطروحة / رسالة علمية", "/ˌdɪs.əˈteɪ.ʃən/", "UK: undergraduate/master's thesis", "ACADEMIC", "In UK universities, a dissertation is often for Bachelor's/Master's.", "She submitted her dissertation on linguistics.", "قدّمت أطروحتها في علم اللغويات."),
    entry("furthermore", "علاوة على ذلك", "/ˌfɜː.ðəˈmɔː/", "Formal discourse marker", "ACADEMIC", "Formal transition introducing supporting evidence.", "Furthermore, the results remained consistent.", "علاوة على ذلك، بقيت النتائج متسقة."),
    entry("nevertheless", "ومع ذلك / رغم ذلك", "/ˌnev.ə.ðəˈles/", "Concessive connector", "ACADEMIC", "Stronger and more formal than 'however'.", "The task was challenging; nevertheless, he succeeded.", "كانت المهمة صعبة؛ ومع ذلك فقد نجح."),
    entry("comprehensive", "شامل / مستفيض", "/ˌkɒm.prɪˈhen.sɪv/", "UK: comprehensive school", "ACADEMIC", "Means thorough and covering all essential aspects.", "The report offers a comprehensive overview.", "يقدم التقرير نظرة عامة شاملة."),
    entry("break a leg", "حظاً موفقاً (تعبير مجازي)", "/breɪk ə leɡ/", "Idiom", "IDIOM", "Theatrical British idiom wishing someone good luck before a performance.", "Break a leg in your presentation today!", "بالتوفيق في عرضك التقديمي اليوم!"),
    entry("under the weather", "يشعر بتوعك خفيف", "/ˈʌn.də ðə ˈweð.ə/", "Idiom", "IDIOM", "Polite British idiom meaning feeling slightly unwell.", "I feel a bit under the weather this morning.", "أشعر ببعض التوعك هذا الصباح."),
    entry("piece of cake", "أمر سهل للغاية", "/piːs əv keɪk/", "Idiom", "IDIOM", "Informal idiom describing something effortless.", "After practice, the reading test was a piece of cake.", "بعد التدريب، كان اختبار القراءة سهلاً للغاية."),
    entry("hit the nail on the head", "أصاب كبد الحقيقة", "/hɪt ðə neɪl ɒn ðə hed/", "Idiom", "IDIOM", "Means describing exactly what is causing a situation.", "Your analysis hit the nail on the head.", "لقد أصاب تحليلك كبد الحقيقة."),
    entry("once in a blue moon", "نادراً جداً", "/wʌns ɪn ə bluː muːn/", "Idiom", "IDIOM", "Describes an event that happens very rarely.", "They meet once in a blue moon.", "يلتقون نادراً جداً."),
    entry("read", "يقرأ / قرأ", "/riːd/ (present) · /red/ (past)", "Irregular verb", "GRAMMAR", "Same spelling in present (/riːd/) and past (/red/), different vowel.", "I read British newspapers every morning.", "أقرأ الصحف البريطانية كل صباح."),
    entry("schedule", "جدول / يجدول", "/ˈʃed.juːl/", "UK: /ˈʃed.juːl/ (US: /ˈskedʒ.uːl/)", "ACADEMIC", "Traditional British pronunciation starts with 'sh' /ʃ/.", "Our train runs strictly on schedule.", "يسير قطارنا وفق الجدول بدقة."),
    entry("water", "ماء", "/ˈwɔː.tə/", "UK: /ˈwɔː.tə/ (non-rhotic)", "EVERYDAY", "British RP has a clean /t/ and rounded /ɔː/ without final 'r'.", "May I have a glass of water, please?", "هل يمكنني الحصول على كوب من الماء، من فضلك؟"),
    entry("pronunciation", "نطق / لفظ", "/prəˌnʌn.siˈeɪ.ʃən/", "Noun (note: pro-NUN-ci-ation)", "ACADEMIC", "Notice there is NO 'noun' sound inside pronunciation — it is /nʌn/.", "Daily shadowing improves British pronunciation.", "الترديد اليومي يحسن النطق البريطاني."),
    entry("thorough", "دقيق / شامل", "/ˈθʌr.ə/", "Silent 'gh'", "ACADEMIC", "Ends with schwa /ə/; do not confuse with 'through' (/θruː/).", "He carried out a thorough inspection.", "أجرى فحصاً دقيقاً."),
    entry("patient", "مريض / صبور", "/ˈpeɪ.ʃənt/", "Medical noun / adjective", "MEDICAL", "Starts with aspirated /p/, not /b/ — practise gentle breath release.", "The doctor listened carefully to the patient.", "استمع الطبيب بعناية إلى المريض."),
    entry("blood", "دم", "/blʌd/", "Short /ʌ/ vowel", "MEDICAL", "Pronounced like 'cup', not 'food'.", "The blood test results arrived today.", "وصلت نتائج فحص الدم اليوم."),
    entry("cough", "سعال / يسعل", "/kɒf/", "UK: /kɒf/", "MEDICAL", "Pronounced with /f/ at the end despite 'gh' spelling.", "A persistent cough needs medical advice.", "السعال المستمر يحتاج إلى استشارة طبية."),
    entry("theatre", "مسرح / غرفة عمليات", "/ˈθɪə.tə/", "UK: theatre (US: theater)", "MEDICAL", "In British hospitals, 'operating theatre' is the surgical room.", "The surgeon entered the operating theatre.", "دخل الجراح غرفة العمليات."),
    entry("analysis", "تحليل", "/əˈnæl.ə.sɪs/", "Plural: analyses", "ACADEMIC", "Stress falls on the second syllable: a-NAL-y-sis.", "Further analysis revealed a clear pattern.", "كشف التحليل الإضافي عن نمط واضح."),
    entry("evidence", "دليل / برهان", "/ˈev.ɪ.dəns/", "Uncountable in English", "ACADEMIC", "Never pluralise 'evidence' as 'evidences' in standard English.", "There is strong evidence supporting this method.", "هناك دليل قوي يدعم هذه الطريقة."),
    entry("library", "مكتبة", "/ˈlaɪ.brər.i/", "3 syllables in careful UK speech", "ACADEMIC", "Pronounce both 'r' sounds carefully in 'library'.", "I study in the university library.", "أدرس في مكتبة الجامعة."),
    entry("university", "جامعة", "/ˌjuː.nɪˈvɜː.sɪ.ti/", "UK higher education", "ACADEMIC", "Starts with /j/ glide ('yoo'), not /uː/.", "Oxford is a historic British university.", "أكسفورد جامعة بريطانية عريقة."),
    entry("learn", "يتعلم", "/lɜːn/", "Past: learnt / learned (UK prefers learnt)", "EVERYDAY", "British English frequently uses 'learnt' as past tense.", "Learners benefit from listening daily.", "يستفيد المتعلمون من الاستماع اليومي."),
    entry("speak", "يتحدث", "/spiːk/", "Past: spoke · Past Participle: spoken", "EVERYDAY", "Long vowel /iː/; keep 's' crisp without adding an initial vowel.", "Please speak slowly and clearly.", "يرجى التحدث ببطء ووضوح."),
    entry("listen", "يستمع", "/ˈlɪs.ən/", "Silent 't'", "EVERYDAY", "The letter 't' is completely silent in British English.", "Listen to the British narrator first.", "استمع إلى الراوي البريطاني أولاً."),
    entry("book", "كتاب / يحجز", "/bʊk/", "Short /ʊ/ vowel", "EVERYDAY", "Short relaxed /ʊ/, shorter than 'boot' (/buːt/).", "Open your PDF book to page one.", "افتح كتاب PDF على الصفحة الأولى."),
    entry("hello", "مرحباً", "/həˈləʊ/", "Greeting", "EVERYDAY", "Note British /əʊ/ diphthong on the second syllable.", "Hello, welcome to LinguaFloat AI.", "مرحباً بك في LinguaFloat AI."),
    entry("thank you", "شكراً لك", "/θæŋk juː/", "Voiceless 'th' /θ/", "EVERYDAY", "Place tongue lightly between teeth for /θ/.", "Thank you for practising with me.", "شكراً لك على التدرب معي."),
    entry("good morning", "صباح الخير", "/ɡʊd ˈmɔː.nɪŋ/", "Polite British greeting", "EVERYDAY", "Used before midday across the United Kingdom.", "Good morning! Ready to read?", "صباح الخير! هل أنت مستعد للقراءة؟"),
  )

  private fun entry(
    en: String,
    ar: String,
    ipa: String,
    ukAlt: String,
    reg: String,
    grammar: String,
    exEn: String,
    exAr: String,
  ) = DictionaryEntryEntity(
    englishWord = en,
    englishLower = en.lowercase(),
    arabicText = ar,
    ipa = ipa,
    ukAlternative = ukAlt,
    register = reg,
    grammarExplanation = grammar,
    exampleEnglish = exEn,
    exampleArabic = exAr,
  )
}
