package com.example.data

data class DailyAyah(
    val reference: String,
    val arabic: String,
    val translation: String
)

data class DailyHadith(
    val reference: String,
    val text: String
)

enum class HadithGrade(
    val labelEn: String,
    val labelAr: String,
    val meaning: String
) {
    SAHIH(
        labelEn = "Sahih",
        labelAr = "صَحِيح",
        meaning = "Authentic. Unbroken chain of reliable, accurate narrators with no hidden defects or contradictions."
    ),
    HASAN(
        labelEn = "Hasan",
        labelAr = "حَسَن",
        meaning = "Good / Fair. Meets all conditions of Sahih, except one or more narrators have slightly lighter memory precision. Accepted as valid evidence."
    ),
    DAIF(
        labelEn = "Da'if",
        labelAr = "ضَعِيف",
        meaning = "Weak. A break in the chain or a narrator with weak memory/reliability. Used cautiously or for general encouragement, not core rulings."
    ),
    MAWDU(
        labelEn = "Mawdu'",
        labelAr = "مَوْضُوع",
        meaning = "Fabricated. Proven to be falsely attributed to the Prophet (ﷺ). Must be avoided."
    )
}

data class HadithItem(
    val id: Int,
    val collection: String,
    val reference: String,
    val narrator: String,
    val arabic: String,
    val text: String,     // English
    val textUrdu: String = "", // Urdu
    val topic: String,
    val grade: HadithGrade? = null,
    val gradeAttribution: String = ""
)

data class HadithChapterMeta(
    val id: Int,
    val chapterNumber: Int,
    val titleEn: String,
    val titleAr: String,
    val hadithCount: Int,
    val hadithRange: String = "",
    val hadiths: List<HadithItem>
)

data class HadithBookMeta(
    val id: Int,
    val title: String,
    val author: String,
    val chapterCount: Int,
    val hadithCount: Int,
    val chapters: List<HadithChapterMeta>
)

data class SurahMeta(
    val number: Int,
    val arabicName: String,
    val englishName: String,
    val ayahCount: Int,
    val revelationType: String
)

data class TranslationLanguage(
    val code: String,
    val edition: String,
    val label: String,
    val isRtl: Boolean
)

@com.squareup.moshi.JsonClass(generateAdapter = true)
data class QuranVerse(
    val ayahNumber: Int,
    val arabic: String,
    val translations: Map<String, String>
)
