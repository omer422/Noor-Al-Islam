package com.example.data

/**
 * Real chapter/volume catalogs for Hadith Books 11–15:
 * - Book 11: Al-Muwatta (Imam Malik) — synced live with fawazahmed0/hadith-api (malik, 61 books)
 * - Book 12: Musnad Ahmad ibn Hanbal — real chaptered Arabic + English from AhmedBaset/hadith-json (8 chapters, 1,374 narrations)
 * - Book 13: Wasa'il al-Shi'ah (al-Hurr al-Amili) — 20 volumes streamed from OpenITI/1125AH
 * - Book 14: Bihar al-Anwar (Allama al-Majlisi) — 107 volumes streamed from OpenITI/1125AH
 * - Book 15: Riyad as-Salihin (Imam al-Nawawi) — 20 books (Introduction + Books 1–19, 1,896 narrations)
 */
object ExtendedHadithCatalog {

    private val muwattaFallbackTitles: List<Pair<String, String>> = listOf(
        "The Times of Prayer" to "كتاب وقوت الصلاة",
        "Purity" to "كتاب الطهارة",
        "Prayer" to "كتاب الصلاة",
        "Forgetfulness in Prayer" to "كتاب السهو",
        "Jumu'a" to "كتاب الجمعة",
        "Prayer in Ramadan" to "كتاب الصلاة في رمضان",
        "Tahajjud" to "كتاب صلاة الليل",
        "Prayer in Congregation" to "كتاب صلاة الجماعة",
        "Shortening the Prayer" to "كتاب قصر الصلاة في السفر",
        "The Two 'Ids" to "كتاب العيدين",
        "The Fear Prayer" to "كتاب صلاة الخوف",
        "The Eclipse Prayer" to "كتاب صلاة الكسوف",
        "Asking for Rain" to "كتاب الاستسقاء",
        "The Qibla" to "كتاب القبلة",
        "The Qur'an" to "كتاب القرآن",
        "Burials" to "كتاب الجنائز",
        "Zakat" to "كتاب الزكاة",
        "Fasting" to "كتاب الصيام",
        "I'tikaf in Ramadan" to "كتاب الاعتكاف",
        "Hajj" to "كتاب الحج",
        "Jihad" to "كتاب الجهاد",
        "Vows and Oaths" to "كتاب النذور والأيمان",
        "Sacrificial Animals" to "كتاب الضحايا",
        "Slaughtering Animals" to "كتاب الذبائح",
        "Game" to "كتاب الصيد",
        "The 'Aqiqa" to "كتاب العقيقة",
        "Fara'id" to "كتاب الفرائض",
        "Marriage" to "كتاب النكاح",
        "Divorce" to "كتاب الطلاق",
        "Suckling" to "كتاب الرضاع",
        "Business Transactions" to "كتاب البيوع",
        "Qirad" to "كتاب القراض",
        "Sharecropping" to "كتاب المساقاة",
        "Renting Land" to "كتاب كراء الأرض",
        "Pre-emption in Property" to "كتاب الشفعة",
        "Judgements" to "كتاب الأقضية",
        "Wills and Testaments" to "كتاب الوصية",
        "Setting Free and Wala'" to "كتاب العتق والولاء",
        "The Mukatab" to "كتاب المكاتب",
        "The Mudabbar" to "كتاب المدبر",
        "Hudud" to "كتاب الحدود",
        "Drinks" to "كتاب الأشربة",
        "Blood-Money" to "كتاب العقول",
        "The Oath of Qasama" to "كتاب القسامة",
        "Madina" to "كتاب الجامع في المدينة",
        "The Decree" to "كتاب القدر",
        "Good Character" to "كتاب حسن الخلق",
        "Dress" to "كتاب اللباس",
        "The Description of the Prophet" to "كتاب صفة النبي",
        "The Evil Eye" to "كتاب العين",
        "Hair" to "كتاب الشعر",
        "Visions" to "كتاب الرؤيا",
        "Greetings" to "كتاب السلام",
        "General Subjects" to "كتاب الاستئذان",
        "The Oath of Allegiance" to "كتاب البيعة",
        "Speech" to "كتاب الكلام",
        "Jahannam" to "كتاب جهنم",
        "Sadaqa" to "كتاب الصدقة",
        "Knowledge" to "كتاب العلم",
        "The Supplication of the Unjustly Wronged" to "كتاب دعوة المظلوم",
        "The Names of the Prophet" to "كتاب أسماء النبي"
    )

    fun createMuwattaBook(): HadithBookMeta {
        val chapters = muwattaFallbackTitles.mapIndexed { idx, (en, ar) ->
            val chNum = idx + 1
            HadithChapterMeta(
                id = 11_000 + chNum,
                chapterNumber = chNum,
                titleEn = "$chNum. $en",
                titleAr = ar,
                hadithCount = 0,
                hadithRange = "",
                hadiths = emptyList()
            )
        }
        return HadithBookMeta(
            id = 11,
            title = "Al-Muwatta",
            author = "Malik ibn Anas",
            chapterCount = chapters.size,
            hadithCount = 1858,
            chapters = chapters
        )
    }

    data class RemoteJsonChapterSpec(
        val chapterNumber: Int,
        val fileName: String,
        val titleEn: String,
        val titleAr: String,
        val hadithCount: Int,
        val hadithStart: Int,
        val hadithEnd: Int
    )

    val musnadAhmadChapters: List<RemoteJsonChapterSpec> = listOf(
        RemoteJsonChapterSpec(1, "1.json", "1. Musnad Abu Bakr as-Siddiq (RA)", "مُسْنَدُ أَبِي بَكْرٍ الصِّدِّيقِ", 77, 1, 77),
        RemoteJsonChapterSpec(2, "2.json", "2. Musnad Umar ibn al-Khattab (RA)", "مُسْنَدُ عُمَرَ بْنِ الْخَطَّابِ", 291, 78, 368),
        RemoteJsonChapterSpec(3, "3.json", "3. Hadith of Saqifah", "حَدِيثُ السَّقِيفَةِ", 8, 369, 376),
        RemoteJsonChapterSpec(4, "4.json", "4. Musnad Uthman ibn Affan (RA)", "مُسْنَدُ عُثْمَانَ بْنِ عَفَّانَ", 152, 377, 528),
        RemoteJsonChapterSpec(5, "5.json", "5. Musnad Ali ibn Abi Talib (RA)", "مُسْنَدُ عَلِيِّ بْنِ أَبِي طَالِبٍ", 778, 529, 1306),
        RemoteJsonChapterSpec(6, "6.json", "6. Musnad Talhah ibn Ubaydullah (RA)", "مُسْنَدُ طَلْحَةَ بْنِ عُبَيْدِ اللَّهِ", 22, 1307, 1328),
        RemoteJsonChapterSpec(7, "7.json", "7. Musnad az-Zubayr ibn al-Awwam (RA)", "مُسْنَدُ الزُّبَيْرِ بْنِ الْعَوَّامِ", 31, 1329, 1359),
        RemoteJsonChapterSpec(31, "31.json", "8. Hadith of Abu Rimthah (RA)", "حَدِيثُ أَبِي رِمْثَةَ", 15, 1360, 1374)
    )

    fun createMusnadAhmadBook(): HadithBookMeta {
        val chapters = musnadAhmadChapters.map { spec ->
            HadithChapterMeta(
                id = 12_000 + spec.chapterNumber,
                chapterNumber = spec.chapterNumber,
                titleEn = spec.titleEn,
                titleAr = spec.titleAr,
                hadithCount = spec.hadithCount,
                hadithRange = "${spec.hadithStart}–${spec.hadithEnd}",
                hadiths = emptyList()
            )
        }
        return HadithBookMeta(
            id = 12,
            title = "Musnad Ahmad ibn Hanbal",
            author = "Ahmad ibn Hanbal",
            chapterCount = chapters.size,
            hadithCount = chapters.sumOf { it.hadithCount },
            chapters = chapters
        )
    }

    fun createWasailBook(): HadithBookMeta {
        val chapters = (1..20).map { vol ->
            HadithChapterMeta(
                id = 13_000 + vol,
                chapterNumber = vol,
                titleEn = "Volume $vol · Wasa'il al-Shi'ah",
                titleAr = "الجزء $vol · وسائل الشيعة",
                hadithCount = 0,
                hadithRange = "Vol. $vol",
                hadiths = emptyList()
            )
        }
        return HadithBookMeta(
            id = 13,
            title = "Wasa'il al-Shi'ah",
            author = "Shaykh al-Hurr al-Amili",
            chapterCount = chapters.size,
            hadithCount = 35_850,
            chapters = chapters
        )
    }

    fun createBiharBook(): HadithBookMeta {
        val chapters = (1..107).map { vol ->
            HadithChapterMeta(
                id = 14_000 + vol,
                chapterNumber = vol,
                titleEn = "Volume $vol · Bihar al-Anwar",
                titleAr = "الجزء $vol · بحار الأنوار",
                hadithCount = 0,
                hadithRange = "Vol. $vol",
                hadiths = emptyList()
            )
        }
        return HadithBookMeta(
            id = 14,
            title = "Bihar al-Anwar",
            author = "Allama Muhammad Baqir al-Majlisi",
            chapterCount = chapters.size,
            hadithCount = 0,
            chapters = chapters
        )
    }

    // Verified chapters from AhmedBaset/hadith-json (db/by_chapter/other_books/riyad_assalihin)
    val riyadChapters: List<RemoteJsonChapterSpec> = listOf(
        RemoteJsonChapterSpec(0, "introduction.json", "Introduction · The Book of Miscellany", "كتاب المقدمات", 679, 1, 679),
        RemoteJsonChapterSpec(1, "1.json", "1. The Book of Good Manners", "كتاب الأدب", 47, 680, 726),
        RemoteJsonChapterSpec(2, "2.json", "2. The Book of the Etiquette of Eating", "كتاب أدب الطعام", 51, 727, 777),
        RemoteJsonChapterSpec(3, "3.json", "3. The Book of Dress", "كتاب اللباس", 35, 778, 812),
        RemoteJsonChapterSpec(4, "4.json", "4. The Book of Sleeping, Lying & Sitting", "كتاب آداب النوم", 31, 813, 843),
        RemoteJsonChapterSpec(5, "5.json", "5. The Book of Greetings", "كتاب السلام", 50, 844, 893),
        RemoteJsonChapterSpec(6, "6.json", "6. The Book of Visiting the Sick", "كتاب عيادة المريض والجنائز", 62, 894, 955),
        RemoteJsonChapterSpec(7, "7.json", "7. The Book of the Etiquette of Traveling", "كتاب آداب السفر", 35, 956, 990),
        RemoteJsonChapterSpec(8, "8.json", "8. The Book of Virtues", "كتاب الفضائل", 277, 991, 1267),
        RemoteJsonChapterSpec(9, "9.json", "9. The Book of I'tikaf", "كتاب الاعتكاف", 3, 1268, 1270),
        RemoteJsonChapterSpec(10, "10.json", "10. The Book of Hajj", "كتاب الحج", 14, 1271, 1284),
        RemoteJsonChapterSpec(11, "11.json", "11. The Book of Jihad", "كتاب الجهاد", 91, 1285, 1375),
        RemoteJsonChapterSpec(12, "12.json", "12. The Book of Knowledge", "كتاب العلم", 17, 1376, 1392),
        RemoteJsonChapterSpec(13, "13.json", "13. The Book of Praise and Gratitude", "كتاب حمد الله تعالى وشكره", 4, 1393, 1396),
        RemoteJsonChapterSpec(14, "14.json", "14. Salutations upon the Prophet (ﷺ)", "كتاب الصلاة على رسول الله ﷺ", 11, 1397, 1407),
        RemoteJsonChapterSpec(15, "15.json", "15. The Book of Remembrance of Allah", "كتاب الأذكار", 57, 1408, 1464),
        RemoteJsonChapterSpec(16, "16.json", "16. The Book of Du'a (Supplications)", "كتاب الدعوات", 46, 1465, 1510),
        RemoteJsonChapterSpec(17, "17.json", "17. The Book of Prohibited Actions", "كتاب الأمور المنهي عنها", 297, 1511, 1807),
        RemoteJsonChapterSpec(18, "18.json", "18. Miscellaneous Hadiths of Great Value", "كتاب المنثورات والملح", 61, 1808, 1868),
        RemoteJsonChapterSpec(19, "19.json", "19. The Book of Forgiveness", "كتاب الاستغفار", 28, 1869, 1896)
    )

    fun createRiyadBook(): HadithBookMeta {
        val chapters = riyadChapters.map { spec ->
            HadithChapterMeta(
                id = 15_000 + spec.chapterNumber,
                chapterNumber = spec.chapterNumber,
                titleEn = spec.titleEn,
                titleAr = spec.titleAr,
                hadithCount = spec.hadithCount,
                hadithRange = "${spec.hadithStart}–${spec.hadithEnd}",
                hadiths = emptyList()
            )
        }
        return HadithBookMeta(
            id = 15,
            title = "Riyad as-Salihin",
            author = "Yahya ibn Sharaf al-Nawawi",
            chapterCount = chapters.size,
            hadithCount = chapters.sumOf { it.hadithCount },
            chapters = chapters
        )
    }
}
