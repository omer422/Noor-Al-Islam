package com.example.data

/**
 * Canonical chapter metadata for Al-Kutub al-Arba'ah (Books 7-10):
 * 7. Kitab al-Kafi (Muhammad ibn Ya'qub al-Kulayni)
 * 8. Man La Yahduruhu al-Faqih (Shaykh al-Saduq)
 * 9. Tahdhib al-Ahkam (Shaykh al-Tusi)
 * 10. Al-Istibsar (Shaykh al-Tusi)
 *
 * Narrations are fetched live per chapter/volume from KutubArbaahRepository so zero dummy or
 * repeated placeholder narrations are stored in memory.
 */
object KutubArbaahChaptersCatalog {

    data class KafiBookMapping(
        val chapterNumber: Int,
        val volumeNumbers: List<Int>,
        val slotInVolume: Int,
        val keywords: List<String>
    ) {
        val primaryVolume: Int get() = volumeNumbers.first()
    }

    private data class ChapterSeed(
        val chapterNumber: Int,
        val titleEn: String,
        val titleAr: String,
        val hadithCount: Int
    )

    val kafiMappings: Map<Int, KafiBookMapping> = mapOf(
        // Usul al-Kafi (Volumes 1-2)
        1 to KafiBookMapping(1, listOf(1), 0, listOf("intellect", "intelligence", "ignorance", "aql", "العقل")),
        2 to KafiBookMapping(2, listOf(1), 1, listOf("knowledge", "virtue", "excellence", "ilm", "العلم")),
        3 to KafiBookMapping(3, listOf(1), 2, listOf("tawhid", "oneness", "unity", "التوحيد")),
        4 to KafiBookMapping(4, listOf(1), 3, listOf("hujjah", "proof", "guidance", "الحجة")),
        5 to KafiBookMapping(5, listOf(2), 0, listOf("belief", "unbelief", "disbelief", "iman", "kufr", "الإيمان")),
        6 to KafiBookMapping(6, listOf(2), 1, listOf("supplication", "dua", "du'a", "الدعاء")),
        7 to KafiBookMapping(7, listOf(2), 2, listOf("quran", "qur'an", "القرآن")),
        8 to KafiBookMapping(8, listOf(2), 3, listOf("social", "intercourse", "ethics", "ashrah", "العشرة")),
        // Furu' al-Kafi (Volumes 3-7)
        9 to KafiBookMapping(9, listOf(3), 0, listOf("purity", "cleanliness", "taharah", "الطهارة")),
        10 to KafiBookMapping(10, listOf(3), 1, listOf("menstruation", "hayd", "الحيض")),
        11 to KafiBookMapping(11, listOf(3), 2, listOf("funeral", "burial", "jana", "الجنائز")),
        12 to KafiBookMapping(12, listOf(3), 3, listOf("prayer", "salat", "salah", "الصلاة")),
        13 to KafiBookMapping(13, listOf(3, 4), 4, listOf("zakat", "charity", "zakah", "الزكاة")),
        14 to KafiBookMapping(14, listOf(4), 0, listOf("fasting", "siyam", "sawm", "الصيام")),
        15 to KafiBookMapping(15, listOf(4), 1, listOf("hajj", "pilgrimage", "الحج")),
        16 to KafiBookMapping(16, listOf(5), 0, listOf("jihad", "defense", "الجهاد")),
        17 to KafiBookMapping(17, listOf(5), 1, listOf("business", "livelihood", "earning", "trade", "commerce", "maishah", "ma'ishah", "المعيشة")),
        18 to KafiBookMapping(18, listOf(5), 2, listOf("marriage", "nikah", "النكاح")),
        19 to KafiBookMapping(19, listOf(6), 0, listOf("aqiqah", "new-born", "newborn", "sacrifice", "العقيقة")),
        20 to KafiBookMapping(20, listOf(6), 1, listOf("divorce", "talaq", "الطلاق")),
        21 to KafiBookMapping(21, listOf(6), 2, listOf("emancipation", "slave", "itq", "العتق")),
        22 to KafiBookMapping(22, listOf(6), 3, listOf("hunting", "sayd", "الصيد")),
        23 to KafiBookMapping(23, listOf(6), 4, listOf("slaughter", "dhaba", "الذبائح")),
        24 to KafiBookMapping(24, listOf(6), 5, listOf("food", "at'imah", "الأطعمة")),
        25 to KafiBookMapping(25, listOf(6), 6, listOf("drink", "ashribah", "الأشربة")),
        26 to KafiBookMapping(26, listOf(6), 7, listOf("dress", "garment", "clothing", "beautification", "etiquette", "الزي")),
        27 to KafiBookMapping(27, listOf(6, 7), 8, listOf("livestock", "domestic", "animals", "dawajin", "الدواجن")),
        28 to KafiBookMapping(28, listOf(7), 0, listOf("will", "testament", "wasaya", "الوصايا")),
        29 to KafiBookMapping(29, listOf(7), 1, listOf("inheritance", "mawarith", "المواريث")),
        30 to KafiBookMapping(30, listOf(7), 2, listOf("punishment", "penalt", "hudud", "الحدود")),
        31 to KafiBookMapping(31, listOf(7), 3, listOf("blood-money", "blood money", "diyat", "الديات")),
        32 to KafiBookMapping(32, listOf(7), 4, listOf("testimon", "witness", "shahadat", "الشهادات")),
        33 to KafiBookMapping(33, listOf(7), 5, listOf("judgment", "judicial", "qada", "القضاء")),
        34 to KafiBookMapping(34, listOf(7), 6, listOf("oath", "vow", "expiation", "ayman", "الأيمان")),
        // Rawdat al-Kafi (Volume 8)
        35 to KafiBookMapping(35, listOf(8), 0, listOf("rawdah", "rawdat", "miscellaneous", "الروضة", "روضة"))
    )

    val tahdhibKeywordMap: Map<Int, List<String>> = mapOf(
        1 to listOf("الطهارة"),
        2 to listOf("الصلاة"),
        3 to listOf("الزكاة", "الخمس"),
        4 to listOf("الصيام", "الصوم"),
        5 to listOf("الحج"),
        6 to listOf("المزار", "الزيارات"),
        7 to listOf("الجهاد"),
        8 to listOf("الديون", "الكفالات", "الحوالات", "الوكالة", "الصلح", "الشركة", "الوديعة"),
        9 to listOf("المكاسب", "التجارات", "البيوع", "الإجارات", "الرهون", "الشفعة"),
        10 to listOf("النكاح"),
        11 to listOf("الطلاق"),
        12 to listOf("العتق", "العتاق", "التدبير", "المكاتبة"),
        13 to listOf("الأيمان", "النذور", "الكفارات"),
        14 to listOf("الصيد", "الذبائح"),
        15 to listOf("الأطعمة", "الأشربة"),
        16 to listOf("الوصايا"),
        17 to listOf("الفرائض", "المواريث"),
        18 to listOf("القضاء", "الأحكام", "الشهادات"),
        19 to listOf("الحدود", "التعزيرات"),
        20 to listOf("الديات")
    )

    private fun buildBook(
        bookId: Int,
        title: String,
        author: String,
        outerChapterCount: Int,
        outerHadithCount: Int,
        seeds: List<ChapterSeed>
    ): HadithBookMeta {
        var runningStart = 1
        val chapters = seeds.map { seed ->
            val start = runningStart
            val end = start + seed.hadithCount - 1
            runningStart = end + 1
            HadithChapterMeta(
                id = bookId * 1000 + seed.chapterNumber,
                chapterNumber = seed.chapterNumber,
                titleEn = "${seed.chapterNumber}. ${seed.titleEn}",
                titleAr = seed.titleAr,
                hadithCount = seed.hadithCount,
                hadithRange = if (start == end) "$start" else "$start–$end",
                hadiths = emptyList()
            )
        }
        return HadithBookMeta(
            id = bookId,
            title = title,
            author = author,
            chapterCount = outerChapterCount,
            hadithCount = outerHadithCount,
            chapters = chapters
        )
    }

    fun createKafiBook(): HadithBookMeta = buildBook(
        bookId = 7,
        title = "Kitab al-Kafi",
        author = "Muhammad ibn Ya'qub al-Kulayni",
        outerChapterCount = 34,
        outerHadithCount = 16199,
        seeds = listOf(
            ChapterSeed(1, "The Book of Intellect and Ignorance", "كتاب العقل والجهل", 36),
            ChapterSeed(2, "The Book of Virtues of Knowledge", "كتاب فضل العلم", 176),
            ChapterSeed(3, "The Book of Divine Unity (Tawhid)", "كتاب التوحيد", 212),
            ChapterSeed(4, "The Book of Divine Proof (Al-Hujjah)", "كتاب الحجة", 1015),
            ChapterSeed(5, "The Book of Belief and Disbelief", "كتاب الإيمان والكفر", 1609),
            ChapterSeed(6, "The Book of Supplication (Al-Du'a)", "كتاب الدعاء", 408),
            ChapterSeed(7, "The Book of Virtues of the Qur'an", "كتاب فضل القرآن", 124),
            ChapterSeed(8, "The Book of Social Intercourse", "كتاب العشرة", 190),
            ChapterSeed(9, "The Book of Purity (Al-Taharah)", "كتاب الطهارة", 280),
            ChapterSeed(10, "The Book of Menstruation (Al-Hayd)", "كتاب الحيض", 90),
            ChapterSeed(11, "The Book of Funeral Rites (Al-Jana'iz)", "كتاب الجنائز", 340),
            ChapterSeed(12, "The Book of Prayer (Al-Salah)", "كتاب الصلاة", 1050),
            ChapterSeed(13, "The Book of Charity (Al-Zakah)", "كتاب الزكاة", 360),
            ChapterSeed(14, "The Book of Fasting (Al-Siyam)", "كتاب الصيام", 420),
            ChapterSeed(15, "The Book of Pilgrimage (Al-Hajj)", "كتاب الحج", 1320),
            ChapterSeed(16, "The Book of Jihad", "كتاب الجهاد", 220),
            ChapterSeed(17, "The Book of Livelihood and Commerce", "كتاب المعيشة", 940),
            ChapterSeed(18, "The Book of Marriage (Al-Nikah)", "كتاب النكاح", 1040),
            ChapterSeed(19, "The Book of Birth Sacrifice (Al-Aqiqah)", "كتاب العقيقة", 150),
            ChapterSeed(20, "The Book of Divorce (Al-Talaq)", "كتاب الطلاق", 480),
            ChapterSeed(21, "The Book of Emancipation of Slaves", "كتاب العتق والتدبير والمكاتبة", 250),
            ChapterSeed(22, "The Book of Hunting (Al-Sayd)", "كتاب الصيد", 180),
            ChapterSeed(23, "The Book of Animal Slaughtering", "كتاب الذبائح", 160),
            ChapterSeed(24, "The Book of Foods (Al-At'imah)", "كتاب الأطعمة", 520),
            ChapterSeed(25, "The Book of Drinks (Al-Ashribah)", "كتاب الأشربة", 240),
            ChapterSeed(26, "The Book of Dress, Adornment & Etiquette", "كتاب الزي والتجمل والمروءة", 380),
            ChapterSeed(27, "The Book of Livestock & Domestic Animals", "كتاب الدواجن", 120),
            ChapterSeed(28, "The Book of Wills (Al-Wasaya)", "كتاب الوصايا", 280),
            ChapterSeed(29, "The Book of Inheritance (Al-Mawarith)", "كتاب المواريث", 510),
            ChapterSeed(30, "The Book of Legal Punishments (Al-Hudud)", "كتاب الحدود", 780),
            ChapterSeed(31, "The Book of Blood Money (Al-Diyat)", "كتاب الديات", 610),
            ChapterSeed(32, "The Book of Testimonies (Al-Shahadat)", "كتاب الشهادات", 210),
            ChapterSeed(33, "The Book of Judgments & Judicial Rulings", "كتاب القضاء والأحكام", 190),
            ChapterSeed(34, "The Book of Oaths, Vows & Expiations", "كتاب الأيمان والنذور والكفارات", 440),
            ChapterSeed(35, "Al-Rawdah (The Garden of Al-Kafi)", "كتاب الروضة من الكافي", 597)
        )
    )

    fun createFaqihBook(): HadithBookMeta = buildBook(
        bookId = 8,
        title = "Man La Yahduruhu al-Faqih",
        author = "Shaykh al-Saduq (Ibn Babawayh)",
        outerChapterCount = 4,
        outerHadithCount = 5963,
        seeds = listOf(
            ChapterSeed(1, "Volume 1: Purity, Ritual Baths & Prayer", "المجلد الأول: كتاب الطهارة والصلاة", 1590),
            ChapterSeed(2, "Volume 2: Fasting, Zakat, Khums & Hajj", "المجلد الثاني: كتاب الصوم والزكاة والخمس والحج", 1610),
            ChapterSeed(3, "Volume 3: Judiciary, Trade, Marriage & Divorce", "المجلد الثالث: كتاب القضاء والتجارة والنكاح والطلاق", 1710),
            ChapterSeed(4, "Volume 4: Hudud, Diyat, Wills, Inheritance & Mashyakha", "المجلد الرابع: كتاب الحدود والديات والوصايا والفرائض والمشيخة", 1053)
        )
    )

    fun createTahdhibBook(): HadithBookMeta = buildBook(
        bookId = 9,
        title = "Tahdhib al-Ahkam",
        author = "Shaykh al-Tusi",
        outerChapterCount = 20,
        outerHadithCount = 13590,
        seeds = listOf(
            ChapterSeed(1, "The Book of Purification (Al-Taharah)", "كتاب الطهارة", 1320),
            ChapterSeed(2, "The Book of Prayer (Al-Salah)", "كتاب الصلاة", 2480),
            ChapterSeed(3, "The Book of Zakat & Khums", "كتاب الزكاة والخمس", 590),
            ChapterSeed(4, "The Book of Fasting (Al-Siyam)", "كتاب الصيام", 650),
            ChapterSeed(5, "The Book of Pilgrimage (Al-Hajj)", "كتاب الحج", 1650),
            ChapterSeed(6, "The Book of Visitation (Al-Mazar)", "كتاب المزار", 320),
            ChapterSeed(7, "The Book of Jihad", "كتاب الجهاد", 410),
            ChapterSeed(8, "The Book of Debts, Guarantees & Partnerships", "كتاب الديون والكفالات والشركة", 580),
            ChapterSeed(9, "The Book of Commerce & Leases (Al-Makasib)", "كتاب المكاسب والتجارات", 920),
            ChapterSeed(10, "The Book of Marriage (Al-Nikah)", "كتاب النكاح", 940),
            ChapterSeed(11, "The Book of Divorce (Al-Talaq)", "كتاب الطلاق", 450),
            ChapterSeed(12, "The Book of Emancipation of Slaves", "كتاب العتق والتدبير والمكاتبة", 260),
            ChapterSeed(13, "The Book of Oaths, Vows & Expiations", "كتاب الأيمان والنذور والكفارات", 320),
            ChapterSeed(14, "The Book of Hunting & Slaughtering", "كتاب الصيد والذبائح", 210),
            ChapterSeed(15, "The Book of Foods & Drinks", "كتاب الأطعمة والأشربة", 240),
            ChapterSeed(16, "The Book of Wills (Al-Wasaya)", "كتاب الوصايا", 280),
            ChapterSeed(17, "The Book of Inheritance (Al-Mawarith)", "كتاب الفرائض والمواريث", 490),
            ChapterSeed(18, "The Book of Judiciary & Testimonies", "كتاب القضاء والأحكام والشهادات", 460),
            ChapterSeed(19, "The Book of Legal Punishments (Al-Hudud)", "كتاب الحدود والتعزيرات", 530),
            ChapterSeed(20, "The Book of Blood Money (Al-Diyat)", "كتاب الديات", 490)
        )
    )

    fun createIstibsarBook(): HadithBookMeta = buildBook(
        bookId = 10,
        title = "Al-Istibsar",
        author = "Shaykh al-Tusi",
        outerChapterCount = 4,
        outerHadithCount = 5511,
        seeds = listOf(
            ChapterSeed(1, "Volume 1: Purity & Early Chapters of Prayer", "المجلد الأول: كتاب الطهارة وأوائل الصلاة", 1780),
            ChapterSeed(2, "Volume 2: Prayer (Cont.), Zakat, Fasting, Hajj & Jihad", "المجلد الثاني: بقية الصلاة والزكاة والصوم والحج والجهاد", 1310),
            ChapterSeed(3, "Volume 3: Marriage, Divorce, Trade & Inheritance", "المجلد الثالث: النكاح والطلاق والبيوع والفرائض", 1340),
            ChapterSeed(4, "Volume 4: Wills, Judiciary, Hudud & Blood Money", "المجلد الرابع: الوصايا والقضاء والحدود والديات", 1081)
        )
    )
}
