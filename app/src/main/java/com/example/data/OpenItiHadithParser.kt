package com.example.data

data class OpenItiNarration(
    val volumeNumber: Int,
    val bookTitle: String,
    val chapterTitle: String,
    val referenceNumber: String?,
    val arabicText: String
)

/**
 * Streaming-friendly OpenITI mARkdown parser tailored for Twelver Shia classical hadith
 * compilations (Man La Yahduruhu al-Faqih, Tahdhib al-Ahkam, Al-Istibsar, Kitab al-Kafi).
 */
object OpenItiHadithParser {

    private val pageMilestoneRegex = Regex("""PageV(\d{2,3})P(\d{3,4}[AB]?)""")
    private val headerLineRegex = Regex("""^###\s*(\|+)(.*)$""")
    private val tokenStripRegex = Regex("""(?:PageV\d{2,3}P\d+[AB]?|ms\d+|@[A-Za-z0-9_]+@|#PARATEXT#|%~%|~~|~:)""")
    private val multiSpaceRegex = Regex("""[ \t]+""")
    private val hadithNumStartRegex = Regex("""^\s*(?:\[(\d+|[٠-٩]+)\]|\((\d+|[٠-٩]+)\)|(\d+|[٠-٩]+))\s*[-–.)\]:]\s+(.+)$""")
    private val duplicateLeadingNumRegex = Regex("""^\s*(\d+|[٠-٩]+)\s+\1\s*([-–.)\]:]\s+)""")
    private val pureFootnoteRegex = Regex("""^\s*(?:\(\d+\)|\[\d+\]|\([٠-٩]+\)|\[[٠-٩]+\])\s*(?:المصدر|نفسه|الكافي|التهذيب|الاستبصار|الفقيه|الوسائل|البحار|ج\s*\d+|ص\s*\d+).*$""")
    private val diacriticsRegex = Regex("""[\u064B-\u065F\u0670\u06D6-\u06ED]""")

    private data class TaggedLine(
        val text: String,
        val volumeNumber: Int
    )

    fun parse(rawText: String): List<OpenItiNarration> {
        val headerEndIdx = rawText.indexOf("#META#Header#End#")
        val body = if (headerEndIdx >= 0) {
            rawText.substring(headerEndIdx + "#META#Header#End#".length)
        } else {
            rawText
        }

        val rawLines = body.split('\n')
        // OpenITI places PageV##P### at the END of each page, so propagating upcoming volume
        // backwards assigns even the first lines of Volume 2..N to the correct volume.
        val upcomingVolume = IntArray(rawLines.size)
        var lastSeenVol = 1
        for (i in rawLines.indices.reversed()) {
            val match = pageMilestoneRegex.findAll(rawLines[i]).lastOrNull()
            if (match != null) {
                val vol = match.groupValues[1].toIntOrNull()?.coerceAtLeast(1) ?: lastSeenVol
                lastSeenVol = vol
            }
            upcomingVolume[i] = lastSeenVol
        }

        // Handle lines after the very last PageV## marker in the file
        var trailingVol = 1
        for (i in rawLines.indices) {
            val match = pageMilestoneRegex.findAll(rawLines[i]).lastOrNull()
            if (match != null) {
                trailingVol = match.groupValues[1].toIntOrNull()?.coerceAtLeast(1) ?: trailingVol
            }
        }
        val lastMilestoneIdx = rawLines.indexOfLast { pageMilestoneRegex.containsMatchIn(it) }
        if (lastMilestoneIdx >= 0) {
            for (i in (lastMilestoneIdx + 1) until rawLines.size) {
                upcomingVolume[i] = trailingVol
            }
        }

        // Reconstruct logical lines / paragraphs (joining `~~` continuation lines)
        val logicalLines = ArrayList<TaggedLine>(rawLines.size / 2)
        val buffer = StringBuilder()
        var bufferVol = 1

        fun flushBuffer() {
            if (buffer.isNotEmpty()) {
                val cleaned = buffer.toString().trim()
                if (cleaned.isNotEmpty()) {
                    logicalLines.add(TaggedLine(cleaned, bufferVol))
                }
                buffer.setLength(0)
            }
        }

        for (i in rawLines.indices) {
            val line = rawLines[i].trimEnd('\r')
            val trimmed = line.trim()
            if (trimmed.isEmpty()) {
                flushBuffer()
                continue
            }
            if (trimmed.startsWith("#META#") ||
                trimmed.startsWith("#\$#") ||
                trimmed.startsWith("# $") ||
                trimmed.startsWith("### $") ||
                trimmed.startsWith("### |EDITOR|") ||
                trimmed.startsWith("### |TITLE|") ||
                trimmed.startsWith("### |BIBLIOGRAPHY|")
            ) {
                continue
            }
            val lineVol = upcomingVolume[i]

            if (trimmed.startsWith("###")) {
                flushBuffer()
                logicalLines.add(TaggedLine(trimmed, lineVol))
            } else if (trimmed.startsWith("~~")) {
                val continuation = cleanInlineTokens(trimmed.removePrefix("~~"))
                if (continuation.isNotEmpty()) {
                    if (buffer.isEmpty()) {
                        bufferVol = lineVol
                    } else {
                        buffer.append(' ')
                    }
                    buffer.append(continuation)
                }
            } else if (trimmed.startsWith("#")) {
                flushBuffer()
                val content = cleanInlineTokens(trimmed.removePrefix("#"))
                if (content.isNotEmpty()) {
                    bufferVol = lineVol
                    buffer.append(content)
                }
            } else {
                val content = cleanInlineTokens(trimmed)
                if (content.isNotEmpty()) {
                    if (buffer.isEmpty()) {
                        bufferVol = lineVol
                    } else {
                        buffer.append(' ')
                    }
                    buffer.append(content)
                }
            }
        }
        flushBuffer()

        val result = ArrayList<OpenItiNarration>(4096)
        var currentBookTitle = ""
        var currentChapterTitle = ""

        for (entry in logicalLines) {
            val hMatch = headerLineRegex.matchEntire(entry.text)
            if (hMatch != null) {
                val depth = hMatch.groupValues[1].length
                val title = cleanInlineTokens(hMatch.groupValues[2]).trim()
                if (title.isEmpty()) continue

                val norm = normalizeArabic(title)
                val isVolumeMarker = norm.startsWith("الجزء") || norm.startsWith("المجلد") || norm.startsWith("ج ")
                val isZiyadat = norm.startsWith("ابواب الزيادات") || norm.startsWith("باب الزيادات")
                val isExplicitChapter = norm.startsWith("باب") || norm.startsWith("ابواب") || norm.startsWith("فصل")
                val isExplicitBook = !isZiyadat && !isExplicitChapter &&
                    (norm.startsWith("كتاب") || norm.contains(" كتاب "))

                when {
                    isExplicitBook || (depth == 1 && !isVolumeMarker && !isExplicitChapter && !isZiyadat) -> {
                        currentBookTitle = title
                        currentChapterTitle = title
                    }
                    isExplicitChapter || isZiyadat || depth >= 2 -> {
                        if (!isVolumeMarker) {
                            currentChapterTitle = title
                        }
                    }
                }
                continue
            }

            if (pureFootnoteRegex.matches(entry.text)) continue

            val sanitizedEntry = ArabicTextSanitizer.sanitizeArabic(entry.text)
            if (sanitizedEntry.isEmpty()) continue
            val numMatch = hadithNumStartRegex.matchEntire(sanitizedEntry)
            if (numMatch != null) {
                val rawNum = numMatch.groupValues[1].ifEmpty {
                    numMatch.groupValues[2].ifEmpty { numMatch.groupValues[3] }
                }
                result.add(
                    OpenItiNarration(
                        volumeNumber = entry.volumeNumber,
                        bookTitle = currentBookTitle,
                        chapterTitle = currentChapterTitle,
                        referenceNumber = convertArabicDigitsToAscii(rawNum),
                        arabicText = sanitizedEntry
                    )
                )
            } else if (sanitizedEntry.length >= 8) {
                result.add(
                    OpenItiNarration(
                        volumeNumber = entry.volumeNumber,
                        bookTitle = currentBookTitle,
                        chapterTitle = currentChapterTitle,
                        referenceNumber = null,
                        arabicText = sanitizedEntry
                    )
                )
            }
        }

        return result
    }

    private fun cleanInlineTokens(raw: String): String {
        val noTokens = tokenStripRegex.replace(raw, " ")
        val deduped = duplicateLeadingNumRegex.replace(noTokens.trimStart(), "$1 $2")
        return ArabicTextSanitizer.sanitizeArabic(deduped)
    }

    fun normalizeArabic(input: String): String {
        val noDiacritics = diacriticsRegex.replace(input, "")
        return noDiacritics
            .replace('\u0623', '\u0627') // أ -> ا
            .replace('\u0625', '\u0627') // إ -> ا
            .replace('\u0622', '\u0627') // آ -> ا
            .replace('\u0671', '\u0627') // ٱ -> ا
            .replace('\u0649', '\u064A') // ى -> ي
            .replace('\u0629', '\u0647') // ة -> ه
            .replace('\u0640', ' ')      // tatweel
            .replace(multiSpaceRegex, " ")
            .trim()
    }

    private fun convertArabicDigitsToAscii(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                in '\u0660'..'\u0669' -> sb.append(('0'.code + (ch.code - '\u0660'.code)).toChar())
                in '\u06F0'..'\u06F9' -> sb.append(('0'.code + (ch.code - '\u06F0'.code)).toChar())
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }
}
