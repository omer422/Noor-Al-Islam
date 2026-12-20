package com.example.data

object HadithBooksCatalog {

    val allBooks: List<HadithBookMeta> by lazy {
        listOf(
            createSahihBukhariCompleteBook(),
            createMuslimBook(),
            createAbuDawudBook(),
            createTirmidhiBook(),
            createNasaiBook(),
            createIbnMajahBook(),
            createKafiBook(),
            createFaqihBook(),
            createTahdhibBook(),
            createIstibsarBook(),
            createMuwattaBook(),
            createMusnadAhmadBook(),
            createWasailBook(),
            createBiharBook(),
            createRiyadBook()
        )
    }

    private fun createSahihBukhariCompleteBook(): HadithBookMeta {
        val bukhariBookData = listOf(
            Triple("1. Revelation", "بدء الوحي", 7),
            Triple("2. Belief", "الإيمان", 51),
            Triple("3. Knowledge", "العلم", 76),
            Triple("4. Ablutions (Wudu')", "الوضوء", 115),
            Triple("5. Bathing (Ghusl)", "الغسل", 46),
            Triple("6. Menstrual Periods", "الحيض", 40),
            Triple("7. Rubbing Hands and Feet with Dust (Tayammum)", "التيمم", 15),
            Triple("8. Prayers (Salat)", "الصلاة", 175),
            Triple("9. Times of the Prayers", "مواقيت الصلاة", 82),
            Triple("10. Call to Prayers (Adhan)", "الأذان", 273),
            Triple("11. Friday Prayer", "الجمعة", 66),
            Triple("12. Fear Prayer", "صلاة الخوف", 6),
            Triple("13. The Two Festivals (Eids)", "العيدين", 42),
            Triple("14. Witr Prayer", "الوتر", 15),
            Triple("15. Invoking Allah for Rain (Istisqaa)", "الاستسقاء", 35),
            Triple("16. Eclipses", "الكسوف", 27),
            Triple("17. Prostration During Recital of Qur'an", "سجود القرآن", 13),
            Triple("18. Shortening the Prayers (At-Taqseer)", "تقصير الصلاة", 40),
            Triple("19. Prayer at Night (Tahajjud)", "التهجد", 79),
            Triple("20. Virtues of Prayer at Masjid Makkah and Madinah", "فضل الصلاة في مسجد مكة والمدينة", 10),
            Triple("21. Actions while Praying", "العمل في الصلاة", 26),
            Triple("22. Forgetfulness in Prayer", "السهو", 20),
            Triple("23. Funerals (Al-Janaa'iz)", "الجنائز", 160),
            Triple("24. Obligatory Charity Tax (Zakat)", "الزكاة", 128),
            Triple("25. Pilgrimage (Hajj)", "الحج", 268),
            Triple("26. Minor Pilgrimage ('Umrah)", "العمرة", 31),
            Triple("27. Pilgrims Prevented from Completing Pilgrimage", "المحصر", 16),
            Triple("28. Penalty of Hunting while on Pilgrimage", "جزاء الصيد", 46),
            Triple("29. Virtues of Madinah", "فضائل المدينة", 40),
            Triple("30. Fasting", "الصيام", 117),
            Triple("31. Praying at Night in Ramadaan (Taraweeh)", "صلاة التراويح", 6),
            Triple("32. Virtues of the Night of Qadr", "فضل ليلة القدر", 12),
            Triple("33. Seclusion in a Mosque (I'tikaf)", "الاعتكاف", 22),
            Triple("34. Sales and Trade", "البيوع", 205),
            Triple("35. Advance Payment (As-Salam)", "السلم", 18),
            Triple("36. Pre-emption (Shuf'ah)", "الشفعة", 2),
            Triple("37. Hiring (Ijarah)", "الإجارة", 25),
            Triple("38. Transferance of Debt (Al-Hawaala)", "الحوالات", 6),
            Triple("39. Guarantees (Kafalah)", "الكفالة", 10),
            Triple("40. Representation and Proxy (Al-Wakalah)", "الوكالة", 22),
            Triple("41. Agriculture", "المزارعة", 31),
            Triple("42. Distribution of Water", "المساقاة", 25),
            Triple("43. Loans and Bankruptcy", "الاستقراض", 35),
            Triple("44. Disputes (Khusoomaat)", "الخصومات", 15),
            Triple("45. Lost Things Picked Up (Luqatah)", "اللقطة", 22),
            Triple("46. Oppressions", "المظالم", 42),
            Triple("47. Partnership", "الشركة", 19),
            Triple("48. Mortgaging", "الرهن", 18),
            Triple("49. Manumission of Slaves", "العتق", 47),
            Triple("50. Contracts of Emancipation (Makaatib)", "المكاتب", 8),
            Triple("51. Gifts", "الهبة", 44),
            Triple("52. Witnesses", "الشهادات", 49),
            Triple("53. Peacemaking", "الصلح", 23),
            Triple("54. Conditions", "الشروط", 31),
            Triple("55. Wills and Testaments (Wasaayaa)", "الوصايا", 41),
            Triple("56. Fighting for the Cause of Allah (Jihaad)", "الجهاد والسير", 310),
            Triple("57. One-fifth of Booty (Khumus)", "فرض الخمس", 69),
            Triple("58. Jizyah and Mawaada'ah", "الجزية والموادعة", 33),
            Triple("59. Beginning of Creation", "بدء الخلق", 140),
            Triple("60. Prophets", "أحاديث الأنبياء", 162),
            Triple("61. Virtues and Merits of the Prophet (pbuh)", "المناقب", 160),
            Triple("62. Companions of the Prophet", "فضائل أصحاب النبي", 115),
            Triple("63. Merits of the Helpers in Madinah (Ansaar)", "مناقب الأنصار", 177),
            Triple("64. Military Expeditions (Al-Maghaazi)", "المغازي", 510),
            Triple("65. Commentary on the Qur'an (Tafseer)", "تفسير القرآن", 515),
            Triple("66. Virtues of the Qur'an", "فضائل القرآن", 88),
            Triple("67. Marriage (Nikaah)", "النكاح", 201),
            Triple("68. Divorce", "الطلاق", 100),
            Triple("69. Supporting the Family (Nafaqat)", "النفقات", 36),
            Triple("70. Food and Meals", "الأطعمة", 95),
            Triple("71. Sacrifice on Occasion of Birth ('Aqiqah)", "العقيقة", 8),
            Triple("72. Hunting and Slaughtering", "الذبائح والصيد", 53),
            Triple("73. Al-Adha Festival Sacrifice (Adaahi)", "الأضاحي", 45),
            Triple("74. Drinks", "الأشربة", 66),
            Triple("75. Patients", "المرضى", 49),
            Triple("76. Medicine", "الطب", 110),
            Triple("77. Dress", "اللباس", 187),
            Triple("78. Good Manners and Form (Al-Adab)", "الأدب", 257),
            Triple("79. Asking Permission", "الاستئذان", 54),
            Triple("80. Invocations (Dua)", "الدعوات", 115),
            Triple("81. Softening of the Hearts (Ar-Riqaq)", "الرقاق", 170),
            Triple("82. Divine Will (Al-Qadar)", "القدر", 34),
            Triple("83. Oaths and Vows", "الأيمان والنذور", 56),
            Triple("84. Expiation for Unfulfilled Oaths", "كفارات الأيمان", 18),
            Triple("85. Laws of Inheritance (Al-Faraa'id)", "الفرائض", 44),
            Triple("86. Limits and Punishments (Hudood)", "الحدود", 71),
            Triple("87. Blood Money (Ad-Diyat)", "الديات", 58),
            Triple("88. Apostates", "استتابة المرتدين", 21),
            Triple("89. Statements Made Under Coercion", "الإكراه", 15),
            Triple("90. Tricks", "الحيل", 20),
            Triple("91. Interpretation of Dreams", "التعبير", 63),
            Triple("92. Afflictions and End of the World (Al-Fitan)", "الفتن", 88),
            Triple("93. Judgments (Ahkaam)", "الأحكام", 89),
            Triple("94. Wishes", "التمني", 15),
            Triple("95. Accepting Information from a Truthful Person", "أخبار الآحاد", 14),
            Triple("96. Holding Fast to the Qur'an and Sunnah", "الاعتصام بالكتاب والسنة", 96),
            Triple("97. Oneness, Uniqueness of Allah (Tawheed)", "التوحيد", 193)
        )

        var runningStart = 1
        val chapters = bukhariBookData.mapIndexed { index, (enTitle, arTitle, specificHadithCount) ->
            val chNum = index + 1
            val start = runningStart
            val end = start + specificHadithCount - 1
            runningStart = end + 1
            HadithChapterMeta(
                id = 1000 + chNum,
                chapterNumber = chNum,
                titleEn = enTitle,
                titleAr = arTitle,
                hadithCount = specificHadithCount,
                hadithRange = if (start == end) "$start" else "$start–$end",
                hadiths = emptyList()
            )
        }

        val totalBukhariHadiths = chapters.sumOf { it.hadithCount }
        return HadithBookMeta(
            id = 1,
            title = "Sahih al-Bukhari",
            author = "Muhammad al-Bukhari",
            chapterCount = chapters.size,
            hadithCount = totalBukhariHadiths,
            chapters = chapters
        )
    }

    private fun createMuslimBook(): HadithBookMeta = SihahSittahChaptersCatalog.createMuslimBook()
    private fun createAbuDawudBook(): HadithBookMeta = SihahSittahChaptersCatalog.createAbuDawudBook()
    private fun createTirmidhiBook(): HadithBookMeta = SihahSittahChaptersCatalog.createTirmidhiBook()
    private fun createNasaiBook(): HadithBookMeta = SihahSittahChaptersCatalog.createNasaiBook()
    private fun createIbnMajahBook(): HadithBookMeta = SihahSittahChaptersCatalog.createIbnMajahBook()
    private fun createKafiBook(): HadithBookMeta = KutubArbaahChaptersCatalog.createKafiBook()
    private fun createFaqihBook(): HadithBookMeta = KutubArbaahChaptersCatalog.createFaqihBook()
    private fun createTahdhibBook(): HadithBookMeta = KutubArbaahChaptersCatalog.createTahdhibBook()
    private fun createIstibsarBook(): HadithBookMeta = KutubArbaahChaptersCatalog.createIstibsarBook()
    private fun createMuwattaBook(): HadithBookMeta = ExtendedHadithCatalog.createMuwattaBook()
    private fun createMusnadAhmadBook(): HadithBookMeta = ExtendedHadithCatalog.createMusnadAhmadBook()
    private fun createWasailBook(): HadithBookMeta = ExtendedHadithCatalog.createWasailBook()
    private fun createBiharBook(): HadithBookMeta = ExtendedHadithCatalog.createBiharBook()
    private fun createRiyadBook(): HadithBookMeta = ExtendedHadithCatalog.createRiyadBook()

    fun getBook(id: Int): HadithBookMeta {
        return allBooks.firstOrNull { id == it.id } ?: allBooks.first()
    }
}
