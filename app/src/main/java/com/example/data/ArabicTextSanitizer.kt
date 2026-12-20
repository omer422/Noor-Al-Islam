package com.example.data

/**
 * Cleans invisible Unicode directional controls and stray line breaks from live Arabic/Urdu
 * Quran and Hadith sources so text shaping never jumps, splits mid-word, or detaches punctuation.
 * Never alters any Arabic letter, vowel, or Uthmani mark.
 */
object ArabicTextSanitizer {

    // Strip LRM/RLM/ZWSP/BOM and bidi embedding/isolate controls while preserving ZWNJ (U+200C).
    private val invisibleControlsRegex = Regex("""[\u200B\u200E\u200F\u202A-\u202E\u2066-\u2069\uFEFF]""")
    private val spaceRunsRegex = Regex("""[ \t\u00A0]+""")
    private val lineBreaksRegex = Regex("""[\r\n]+""")
    private val spaceBeforePunctRegex = Regex("""\s+([:.,،؛؟!])""")
    private val emptySpaceInParensRegex = Regex("""\(\s+""")
    private val emptySpaceBeforeCloseParenRegex = Regex("""\s+\)""")
    private val duplicateLeadingNumberRegex = Regex("""^(\d+|[٠-٩]+)\s+\1\s*([-–.)\]:]\s+)""")

    fun sanitizeArabic(raw: String): String {
        if (raw.isEmpty()) return raw
        return raw
            .replace(invisibleControlsRegex, "")
            .replace(lineBreaksRegex, " ")
            .replace(spaceRunsRegex, " ")
            .replace(spaceBeforePunctRegex, "$1")
            .replace(emptySpaceInParensRegex, "(")
            .replace(emptySpaceBeforeCloseParenRegex, ")")
            .trim()
            .let { cleaned ->
                duplicateLeadingNumberRegex.replace(cleaned, "$1 $2")
            }
    }

    fun sanitizeUrdu(raw: String): String {
        if (raw.isEmpty()) return raw
        return raw
            .replace(invisibleControlsRegex, "")
            .replace(lineBreaksRegex, " ")
            .replace(spaceRunsRegex, " ")
            .trim()
    }
}
