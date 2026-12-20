package com.example.data

data class ScholarGradeEntry(
    val scholar: String,
    val gradeText: String,
    val gradeEn: String = ""
)

data class ResolvedHadithGrade(
    val grade: HadithGrade,
    val attribution: String
)

/**
 * Classifies authentic, verified scholarly Hadith gradings fetched from online datasets
 * (fawazahmed0/hadith-api Sunni scholar evaluations & thaqalayn-api.net Shia Rijal verdicts)
 * into the four standard HadithGrade tiers without ever inventing or guessing ungraded entries.
 */
object HadithGradeResolver {

    private val sunniScholarPriority = listOf(
        "al-albani",
        "zubair ali zai",
        "shuaib al arnaut",
        "ahmad muhammad shakir",
        "salim al-hilali",
        "bashar awad maarouf",
        "abu ghuddah",
        "abdul hamid",
        "abd al-baqi",
        "darussalam"
    )

    private val shiaScholarPriority = listOf(
        "majlisi",
        "ghaffari",
        "behbudi",
        "muhsini",
        "mohseni"
    )

    fun resolveSunniGrades(
        bookId: Int,
        entries: List<ScholarGradeEntry>
    ): ResolvedHadithGrade? {
        val validEntries = entries
            .filter { it.gradeText.isNotBlank() && it.gradeText.trim() != "-" }
            .distinctBy { it.scholar.lowercase().trim() to it.gradeText.lowercase().trim() }

        val classified = validEntries.mapNotNull { entry ->
            classifySunniGrade(entry.gradeText)?.let { grade -> entry to grade }
        }

        if (classified.isNotEmpty()) {
            val prioritized = classified.sortedBy { (entry, _) ->
                val s = entry.scholar.lowercase()
                val idx = sunniScholarPriority.indexOfFirst { s.contains(it) }
                if (idx >= 0) idx else sunniScholarPriority.size
            }
            val (bestEntry, bestGrade) = prioritized.first()
            val attributionLines = prioritized.take(4).joinToString("\n") { (entry, _) ->
                if (entry.scholar.isNotBlank()) "${entry.scholar}: ${entry.gradeText}"
                else entry.gradeText
            }
            return ResolvedHadithGrade(
                grade = bestGrade,
                attribution = attributionLines.ifBlank { bestEntry.gradeText }
            )
        }

        // Sahih al-Bukhari (1) and Sahih Muslim (2) carry no per-hadith "grades" array in the JSON
        // because all connected narrations in the Sahihayn are Sahih by scholarly consensus (Ijma').
        if (bookId == 1) {
            return ResolvedHadithGrade(
                grade = HadithGrade.SAHIH,
                attribution = "Scholarly Consensus (Ijma'): Sahih al-Bukhari"
            )
        }
        if (bookId == 2) {
            return ResolvedHadithGrade(
                grade = HadithGrade.SAHIH,
                attribution = "Scholarly Consensus (Ijma'): Sahih Muslim"
            )
        }

        return null
    }

    fun classifySunniGrade(raw: String): HadithGrade? {
        val g = raw.lowercase().trim()
        if (g.isEmpty() || g == "-" || g == "n/a") return null

        // 1. Fabricated (Mawdu' / Batil)
        if (g.contains("mawdu") || g.contains("maudu") || g.contains("batil") || g.contains("fabricat")) {
            return HadithGrade.MAWDU
        }

        // 2. Weak / Disconnected / Irregular (Da'if, Munkar, Matruk, Malool, Shadh, Mursal)
        if (
            g.contains("daif") ||
            g.contains("dhaif") ||
            g.contains("weak") ||
            g.contains("munkar") ||
            g.contains("matruk") ||
            g.contains("malool") ||
            g.contains("ma'lul") ||
            g.contains("shadh") ||
            g.contains("mursal")
        ) {
            return HadithGrade.DAIF
        }

        // 3. Sahih (Authentic — includes "Hasan Sahih", "Sahih Lighairihi", "Isnaad Sahih", "Agreed Upon")
        if (g.contains("sahih") || g.contains("agreed upon")) {
            return HadithGrade.SAHIH
        }

        // 4. Hasan (Good / Fair — includes "Hasan", "Isnaad Hasan", "Hasan Lighairihi", "Mauquf Hasan")
        if (g.contains("hasan")) {
            return HadithGrade.HASAN
        }

        // Standalone "Mauquf" or "Maqtu" without strength grading -> do not guess
        return null
    }

    fun resolveShiaGrades(
        gradingsFull: List<ScholarGradeEntry>,
        majlisiGrading: String,
        behbudiGrading: String,
        mohseniGrading: String,
        previousGrade: ResolvedHadithGrade?
    ): ResolvedHadithGrade? {
        val candidates = ArrayList<ScholarGradeEntry>()
        if (majlisiGrading.isNotBlank()) {
            candidates.add(ScholarGradeEntry("Allamah al-Majlisi", majlisiGrading.trim()))
        }
        for (entry in gradingsFull) {
            val ar = entry.gradeText.trim()
            val en = entry.gradeEn.trim()
            if (ar.isEmpty() && en.isEmpty()) continue
            if (ar == "لم يخرجه" || en.equals("Not included", ignoreCase = true)) continue
            candidates.add(entry)
        }
        if (mohseniGrading.isNotBlank()) {
            candidates.add(ScholarGradeEntry("Ayatollah al-Muhsini", mohseniGrading.trim()))
        }
        if (behbudiGrading.isNotBlank() && behbudiGrading.trim() != "لم يخرجه") {
            candidates.add(ScholarGradeEntry("Shaykh Baqir al-Behbudi", behbudiGrading.trim()))
        }

        val deduped = candidates.distinctBy {
            it.scholar.lowercase().trim() to OpenItiHadithParser.normalizeArabic(it.gradeText)
        }

        val classified = ArrayList<Pair<ScholarGradeEntry, HadithGrade>>()
        var refersToPrevious: ScholarGradeEntry? = null

        for (entry in deduped) {
            if (isChainSameAsPrevious(entry.gradeText)) {
                if (refersToPrevious == null) refersToPrevious = entry
                continue
            }
            val grade = classifyShiaGrade(entry.gradeText, entry.gradeEn)
            if (grade != null) {
                classified.add(entry to grade)
            }
        }

        if (classified.isNotEmpty()) {
            val prioritized = classified.sortedBy { (entry, _) ->
                val s = entry.scholar.lowercase()
                val idx = shiaScholarPriority.indexOfFirst { s.contains(it) }
                if (idx >= 0) idx else shiaScholarPriority.size
            }
            val bestGrade = prioritized.first().second
            val attributionLines = prioritized.take(3).joinToString("\n") { (entry, _) ->
                val label = if (entry.gradeEn.isNotBlank() && entry.gradeText.isNotBlank()) {
                    "${entry.gradeText} (${entry.gradeEn})"
                } else {
                    entry.gradeText.ifBlank { entry.gradeEn }
                }
                if (entry.scholar.isNotBlank()) "${entry.scholar}: $label" else label
            }
            return ResolvedHadithGrade(grade = bestGrade, attribution = attributionLines)
        }

        if (refersToPrevious != null && previousGrade != null) {
            return ResolvedHadithGrade(
                grade = previousGrade.grade,
                attribution = "${refersToPrevious.scholar}: ${refersToPrevious.gradeText} (inherited from preceding chain)"
            )
        }

        return null
    }

    private fun isChainSameAsPrevious(rawAr: String): Boolean {
        val n = OpenItiHadithParser.normalizeArabic(rawAr)
        return n == "بالسند السابق" ||
            n == "السند كما مر" ||
            n == "سنده كما تقدم" ||
            n == "مثل السند السابق" ||
            n == "كالسابق" ||
            n.startsWith("كالسابق ايض")
    }

    fun classifyShiaGrade(rawAr: String, rawEn: String = ""): HadithGrade? {
        val n = OpenItiHadithParser.normalizeArabic(rawAr)
        if (
            n.isEmpty() ||
            n == "لم يخرجه" ||
            n == "سكت عنه" ||
            n == "سكت" ||
            n == "السند مشترك" ||
            n == "لم يحقق" ||
            n == "لم يحق ق" ||
            n == "لم يذكره" ||
            n.startsWith("لم يذكر عنده") ||
            n == "مختلف فيه" ||
            n == "مختلف في ه"
        ) {
            return null
        }

        // 1. Fabricated
        if (n.contains("موضوع") || n.contains("مكذوب") || n.contains("باطل")) {
            return HadithGrade.MAWDU
        }

        // 2. Explicit authentic override verdicts (e.g. "في قوة الصحيح", "الأول صحيح", "صحيح عندي")
        if (
            n.contains("الاول صحيح") ||
            n.contains("الول صحيح") ||
            n.contains("في قوه الصحيح") ||
            n.contains("لا يقصر عن الصحيح") ||
            n.contains("صحيح عندي") ||
            n.contains("الظاهر انه صحيح") ||
            n.contains("كالصحيح بل صحيح") ||
            n.contains("اعلي مراتب الصحه") ||
            n.contains("صحته ارجح") ||
            n.contains("صحته اقوي") ||
            n.contains("صحته اقو ي")
        ) {
            return HadithGrade.SAHIH
        }

        if (n.contains("اخره مرسل") || n.contains("آخره مرسل")) {
            return HadithGrade.DAIF
        }

        // 3. Sahih (when primary chain is explicitly Sahih)
        if (
            (n.startsWith("صحيح") && !n.contains("مرسل") && !n.contains("ضعيف")) ||
            n == "صحيح" ||
            n.contains("صحيح او موثق") ||
            n.contains("صحيح او حسن") ||
            n.contains("صحيح كالصحيح")
        ) {
            return HadithGrade.SAHIH
        }

        // 4. Hasan / Muwaththaq / Mu'tabar (Good / Fair / Reliable non-Imami chain)
        if (
            n.startsWith("حسن") ||
            n.startsWith("موثق") ||
            n.startsWith("معتبر") ||
            n.startsWith("قوي") ||
            n == "كالحسن" ||
            n == "كالموثق" ||
            n.startsWith("حسنه") ||
            n.contains("وحسن عندي") ||
            n.contains("معتبر عند") ||
            n.contains("كالموثق")
        ) {
            return HadithGrade.HASAN
        }

        if (n.contains("كالصحيح") && !n.contains("ضعيف")) {
            return HadithGrade.HASAN
        }

        // 5. Weak / Disconnected / Unknown
        if (
            n.contains("ضعيف") ||
            n.contains("ضعفه") ||
            n.contains("مجهول") ||
            n.contains("مرسل") ||
            n == "مسل" ||
            n.contains("مرفوع") ||
            n.contains("موقوف") ||
            n.contains("مقطوع") ||
            n.contains("ساقط") ||
            n.contains("شاذ")
        ) {
            return HadithGrade.DAIF
        }

        if (n.contains("صحيح") && !n.contains("غير صحيح")) {
            return HadithGrade.SAHIH
        }

        val el = rawEn.lowercase().trim()
        return when {
            el.contains("fabricat") || el.contains("mawdu") -> HadithGrade.MAWDU
            el.contains("sahih") || el.contains("authentic") || el.contains("ṣaḥīḥ") -> HadithGrade.SAHIH
            el.contains("good") || el.contains("reliable") || el.contains("hasan") -> HadithGrade.HASAN
            el.contains("weak") || el.contains("unknown") || el.contains("loosely") || el.contains("raised") -> HadithGrade.DAIF
            else -> null
        }
    }
}
