package com.example.data

import android.icu.util.IslamicCalendar
import android.icu.util.ULocale
import java.util.Date

object CuratedContent {

    const val SPLASH_EMBLEM_URL =
        "https://lh3.googleusercontent.com/aida/ALJJyrAyVgakWs3xWBfeX6uXGxpaO-ub0564QW_BN8cywiqL5NslLtUB7PrrdphAlgaNwdD0svU7agcsWwwb64FA2-6snGHtQ-AiP_AyIqV2Qd0FK4yQ8DrYla9Mn5RtBILeOSiB3_aBU66ZXcJ3NzfluTjdQAhzhzcsycMybYjhn1WwpRNI9BT98ZsgC3to7Ohl6-qrU-FWuImbTjHLgLXPi_t6gJ5Cfe3nBhUlbbioxVfVCyOuPkdW9BmvaDiS"

    private val hijriMonths = listOf(
        "Muharram",
        "Safar",
        "Rabi al-Awwal",
        "Rabi al-Thani",
        "Jumada al-Ula",
        "Jumada al-Akhirah",
        "Rajab",
        "Sha'ban",
        "Ramadan",
        "Shawwal",
        "Dhu al-Qi'dah",
        "Dhu al-Hijjah"
    )

    fun getCurrentHijriDateString(): String {
        return try {
            val calendar = IslamicCalendar(ULocale("en@calendar=islamic-umalqura"))
            calendar.time = Date()
            val day = calendar.get(IslamicCalendar.DAY_OF_MONTH)
            val monthIndex = calendar.get(IslamicCalendar.MONTH)
            val year = calendar.get(IslamicCalendar.YEAR)
            val monthName = hijriMonths.getOrElse(monthIndex) { "Muharram" }
            "$day $monthName $year AH"
        } catch (_: Exception) {
            "29 Jumada al-Akhirah 1448 AH"
        }
    }

    val dailyAyahs = listOf(
        DailyAyah(
            reference = "Quran 6:51",
            arabic = "وَأَنذِرْ بِهِ الَّذِينَ يَخَافُونَ أَن يُحْشَرُوا إِلَىٰ رَبِّهِمْ ۙ لَيْسَ لَهُم مِّن دُونِهِ وَلِيٌّ وَلَا شَفِيعٌ لَّعَلَّهُمْ يَتَّقُونَ",
            translation = "And warn by it those who fear that they will be gathered before their Lord—for them besides Him will be no protector and no intercessor—that they might become righteous."
        ),
        DailyAyah(
            reference = "Quran 2:286",
            arabic = "لَا يُكَلِّفُ اللَّهُ نَفْسًا إِلَّا وُسْعَهَا",
            translation = "Allah does not burden a soul beyond that it can bear."
        ),
        DailyAyah(
            reference = "Quran 94:5",
            arabic = "فَإِنَّ مَعَ الْعُسْرِ يُسْرًا",
            translation = "For indeed, with hardship will be ease."
        ),
        DailyAyah(
            reference = "Quran 13:28",
            arabic = "أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ",
            translation = "Unquestionably, by the remembrance of Allah hearts are assured."
        ),
        DailyAyah(
            reference = "Quran 3:139",
            arabic = "وَلَا تَهِنُوا وَلَا تَحْزَنُوا وَأَنتُمُ الْأَعْلَوْنَ إِن كُنتُم مُّؤْمِنِينَ",
            translation = "So do not weaken and do not grieve, and you will be superior if you are true believers."
        ),
        DailyAyah(
            reference = "Quran 29:69",
            arabic = "وَالَّذِينَ جَاهَدُوا فِينَا لَنَهْدِيَنَّهُمْ سُبُلَنَا",
            translation = "And those who strive for Us—We will surely guide them to Our ways."
        ),
        DailyAyah(
            reference = "Quran 16:97",
            arabic = "مَنْ عَمِلَ صَالِحًا مِّن ذَكَرٍ أَوْ أُنثَىٰ وَهُوَ مُؤْمِنٌ فَلَنُحْيِيَنَّهُ حَيَاةً طَيِّبَةً",
            translation = "Whoever does righteousness, whether male or female, while being a believer—We will surely cause them to live a good life."
        )
    )

    val dailyHadiths = listOf(
        DailyHadith(
            reference = "Sahih Muslim 22",
            text = "The Messenger of Allah (peace and blessings be upon him) said: \"Religion is sincerity.\" We said: \"To whom?\" He said: \"To Allah, His Book, His Messenger, and to the leaders of the Muslims and their common folk.\""
        ),
        DailyHadith(
            reference = "Sahih al-Bukhari 1",
            text = "The Messenger of Allah (peace and blessings be upon him) said: \"Actions are judged by intentions, and every person will get the reward according to what they intended.\""
        ),
        DailyHadith(
            reference = "Sahih Muslim 2699",
            text = "The Messenger of Allah (peace and blessings be upon him) said: \"Whoever treads a path in search of knowledge, Allah will make easy for him the path to Paradise.\""
        ),
        DailyHadith(
            reference = "Sahih al-Bukhari 5027",
            text = "The Messenger of Allah (peace and blessings be upon him) said: \"The best among you are those who learn the Quran and teach it.\""
        ),
        DailyHadith(
            reference = "Sahih Muslim 2564",
            text = "The Messenger of Allah (peace and blessings be upon him) said: \"Allah does not look at your appearance or your wealth, rather He looks at your hearts and your deeds.\""
        ),
        DailyHadith(
            reference = "Sahih al-Bukhari 6018",
            text = "The Messenger of Allah (peace and blessings be upon him) said: \"Whoever believes in Allah and the Last Day should speak good or remain silent.\""
        ),
        DailyHadith(
            reference = "Sahih Muslim 2999",
            text = "The Messenger of Allah (peace and blessings be upon him) said: \"Wondrous is the affair of the believer, for there is good for him in every matter.\""
        )
    )

    fun getTodayAyah(): DailyAyah {
        val dayIndex = (System.currentTimeMillis() / 86_400_000L).toInt()
        return dailyAyahs[Math.floorMod(dayIndex, dailyAyahs.size)]
    }

    fun getTodayHadith(): DailyHadith {
        val dayIndex = (System.currentTimeMillis() / 86_400_000L).toInt()
        return dailyHadiths[Math.floorMod(dayIndex, dailyHadiths.size)]
    }

    val translationLanguages = listOf(
        TranslationLanguage(code = "en", edition = "en.sahih", label = "English", isRtl = false),
        TranslationLanguage(code = "ur", edition = "ur.jalandhry", label = "Urdu", isRtl = true),
        TranslationLanguage(code = "bn", edition = "bn.bengali", label = "Bengali", isRtl = false),
        TranslationLanguage(code = "zh", edition = "zh.jian", label = "Chinese", isRtl = false),
        TranslationLanguage(code = "hi", edition = "hi.hindi", label = "Hindi", isRtl = false),
        TranslationLanguage(code = "fr", edition = "fr.hamidullah", label = "French", isRtl = false),
        TranslationLanguage(code = "de", edition = "de.bubenheim", label = "German", isRtl = false)
    )

    val curatedAhadith = listOf(
        HadithItem(
            id = 1,
            collection = "Sahih al-Bukhari",
            reference = "Bukhari 1",
            narrator = "Umar ibn al-Khattab (RA)",
            arabic = "إِنَّمَا الأَعْمَالُ بِالنِّيَّاتِ، وَإِنَّمَا لِكُلِّ امْرِئٍ مَا نَوَى",
            text = "Actions are judged by intentions, and every person will get the reward according to what they intended.",
            topic = "Sincerity",
            grade = HadithGrade.SAHIH,
            gradeAttribution = "Scholarly Consensus (Ijma'): Sahih al-Bukhari"
        ),
        HadithItem(
            id = 2,
            collection = "Sahih Muslim",
            reference = "Muslim 22",
            narrator = "Tamim ad-Dari (RA)",
            arabic = "الدِّينُ النَّصِيحَةُ",
            text = "The Messenger of Allah (peace and blessings be upon him) said: \"Religion is sincerity.\" We said: \"To whom?\" He said: \"To Allah, His Book, His Messenger, and to the leaders of the Muslims and their common folk.\"",
            topic = "Sincerity",
            grade = HadithGrade.SAHIH,
            gradeAttribution = "Scholarly Consensus (Ijma'): Sahih Muslim"
        ),
        HadithItem(
            id = 3,
            collection = "Sahih Muslim",
            reference = "Muslim 2699",
            narrator = "Abu Hurairah (RA)",
            arabic = "مَنْ سَلَكَ طَرِيقًا يَلْتَمِسُ فِيهِ عِلْمًا، سَهَّلَ اللَّهُ لَهُ بِهِ طَرِيقًا إِلَى الْجَنَّةِ",
            text = "Whoever treads a path in search of knowledge, Allah will make easy for him the path to Paradise.",
            topic = "Knowledge",
            grade = HadithGrade.SAHIH,
            gradeAttribution = "Scholarly Consensus (Ijma'): Sahih Muslim"
        ),
        HadithItem(
            id = 4,
            collection = "Sahih al-Bukhari",
            reference = "Bukhari 5027",
            narrator = "Uthman ibn Affan (RA)",
            arabic = "خَيْرُكُمْ مَنْ تَعَلَّمَ الْقُرْآنَ وَعَلَّمَهُ",
            text = "The best among you are those who learn the Quran and teach it.",
            topic = "Knowledge",
            grade = HadithGrade.SAHIH,
            gradeAttribution = "Scholarly Consensus (Ijma'): Sahih al-Bukhari"
        ),
        HadithItem(
            id = 5,
            collection = "Sahih Muslim",
            reference = "Muslim 2564",
            narrator = "Abu Hurairah (RA)",
            arabic = "إِنَّ اللَّهَ لَا يَنْظُرُ إِلَى صُوَرِكُمْ وَأَمْوَالِكُمْ، وَلَكِنْ يَنْظُرُ إِلَى قُلُوبِكُمْ وَأَعْمَالِكُمْ",
            text = "Allah does not look at your appearance or your wealth, rather He looks at your hearts and your deeds.",
            topic = "Character",
            grade = HadithGrade.SAHIH,
            gradeAttribution = "Scholarly Consensus (Ijma'): Sahih Muslim"
        ),
        HadithItem(
            id = 6,
            collection = "Sahih al-Bukhari",
            reference = "Bukhari 6018",
            narrator = "Abu Hurairah (RA)",
            arabic = "مَنْ كَانَ يُؤْمِنُ بِاللَّهِ وَالْيَوْمِ الآخِرِ فَلْيَقُلْ خَيْرًا أَوْ لِيَصْمُتْ",
            text = "Whoever believes in Allah and the Last Day should speak good or remain silent.",
            topic = "Character",
            grade = HadithGrade.SAHIH,
            gradeAttribution = "Scholarly Consensus (Ijma'): Sahih al-Bukhari"
        ),
        HadithItem(
            id = 7,
            collection = "Sahih Muslim",
            reference = "Muslim 2999",
            narrator = "Suhaib ar-Rumi (RA)",
            arabic = "عَجَبًا لِأَمْرِ الْمُؤْمِنِ، إِنَّ أَمْرَهُ كُلَّهُ خَيْرٌ",
            text = "Wondrous is the affair of the believer, for there is good for him in every matter, and this is not the case for anyone except the believer.",
            topic = "Gratitude",
            grade = HadithGrade.SAHIH,
            gradeAttribution = "Scholarly Consensus (Ijma'): Sahih Muslim"
        ),
        HadithItem(
            id = 8,
            collection = "Sahih al-Bukhari",
            reference = "Bukhari 13",
            narrator = "Anas ibn Malik (RA)",
            arabic = "لَا يُؤْمِنُ أَحَدُكُمْ حَتَّى يُحِبَّ لِأَخِيهِ مَا يُحِبُّ لِنَفْسِهِ",
            text = "None of you truly believes until he loves for his brother what he loves for himself.",
            topic = "Brotherhood",
            grade = HadithGrade.SAHIH,
            gradeAttribution = "Scholarly Consensus (Ijma'): Sahih al-Bukhari"
        ),
        HadithItem(
            id = 9,
            collection = "Sahih al-Bukhari",
            reference = "Bukhari 6464",
            narrator = "Aisha (RA)",
            arabic = "أَحَبُّ الأَعْمَالِ إِلَى اللَّهِ أَدْوَمُهَا وَإِنْ قَلَّ",
            text = "The most beloved deeds to Allah are those that are most consistent, even if they are small.",
            topic = "Worship",
            grade = HadithGrade.SAHIH,
            gradeAttribution = "Scholarly Consensus (Ijma'): Sahih al-Bukhari"
        ),
        HadithItem(
            id = 10,
            collection = "Sahih Muslim",
            reference = "Muslim 2588",
            narrator = "Abu Hurairah (RA)",
            arabic = "مَا نَقَصَتْ صَدَقَةٌ مِنْ مَالٍ",
            text = "Charity does not decrease wealth, no one forgives except that Allah increases their honor, and no one humbles themselves for the sake of Allah except that Allah raises them.",
            topic = "Character",
            grade = HadithGrade.SAHIH,
            gradeAttribution = "Scholarly Consensus (Ijma'): Sahih Muslim"
        ),
        HadithItem(
            id = 11,
            collection = "Sahih al-Bukhari",
            reference = "Bukhari 6407",
            narrator = "Abu Musa al-Ash'ari (RA)",
            arabic = "مَثَلُ الَّذِي يَذْكُرُ رَبَّهُ وَالَّذِي لَا يَذْكُرُ رَبَّهُ مَثَلُ الْحَيِّ وَالْمَيِّتِ",
            text = "The parable of the one who remembers his Lord and the one who does not remember his Lord is that of the living and the dead.",
            topic = "Worship",
            grade = HadithGrade.SAHIH,
            gradeAttribution = "Scholarly Consensus (Ijma'): Sahih al-Bukhari"
        ),
        HadithItem(
            id = 12,
            collection = "Sahih Muslim",
            reference = "Muslim 2569",
            narrator = "Abu Hurairah (RA)",
            arabic = "مَنْ نَفَّسَ عَنْ مُؤْمِنٍ كُرْبَةً مِنْ كُرَبِ الدُّنْيَا نَفَّسَ اللَّهُ عَنْهُ كُرْبَةً مِنْ كُرَبِ يَوْمِ الْقِيَامَةِ",
            text = "Whoever relieves a believer of a hardship from the hardships of this world, Allah will relieve him of a hardship from the hardships of the Day of Resurrection.",
            topic = "Brotherhood",
            grade = HadithGrade.SAHIH,
            gradeAttribution = "Scholarly Consensus (Ijma'): Sahih Muslim"
        )
    )
}
