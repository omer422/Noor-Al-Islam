package com.example.data

import com.squareup.moshi.JsonClass

data class QuranReciter(
    val id: Int,
    val name: String,
    val style: String,
    val arabicName: String,
    val islamicNetworkSlug: String? = null
)

object QuranReciterCatalog {
    val allReciters: List<QuranReciter> = listOf(
        QuranReciter(
            id = 7,
            name = "Mishary Rashid Alafasy",
            style = "Murattal",
            arabicName = "مشاري راشد العفاسي",
            islamicNetworkSlug = "ar.alafasy"
        ),
        QuranReciter(
            id = 2,
            name = "AbdulBaset AbdulSamad",
            style = "Murattal",
            arabicName = "عبد الباسط عبد الصمد",
            islamicNetworkSlug = "ar.abdulbasitmurattal"
        ),
        QuranReciter(
            id = 1,
            name = "AbdulBaset AbdulSamad",
            style = "Mujawwad",
            arabicName = "عبد الباسط · مجود"
        ),
        QuranReciter(
            id = 6,
            name = "Mahmoud Khalil Al-Husary",
            style = "Murattal",
            arabicName = "محمود خليل الحصري",
            islamicNetworkSlug = "ar.husary"
        ),
        QuranReciter(
            id = 9,
            name = "Mohamed Siddiq Al-Minshawi",
            style = "Murattal",
            arabicName = "محمد صديق المنشاوي",
            islamicNetworkSlug = "ar.minshawi"
        ),
        QuranReciter(
            id = 3,
            name = "Abdur-Rahman As-Sudais",
            style = "Murattal",
            arabicName = "عبد الرحمن السديس",
            islamicNetworkSlug = "ar.abdurrahmaansudais"
        ),
        QuranReciter(
            id = 10,
            name = "Sa'ud Ash-Shuraym",
            style = "Murattal",
            arabicName = "سعود الشريم"
        ),
        QuranReciter(
            id = 4,
            name = "Abu Bakr Al-Shatri",
            style = "Murattal",
            arabicName = "أبو بكر الشاطري",
            islamicNetworkSlug = "ar.shaatree"
        )
    )

    val defaultReciter: QuranReciter = allReciters.first()

    fun getById(id: Int): QuranReciter =
        allReciters.firstOrNull { it.id == id } ?: defaultReciter

    val speedOptions: List<Float> = listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
}

@JsonClass(generateAdapter = true)
data class AyahTimestamp(
    val ayahNumber: Int,
    val fromMs: Long,
    val toMs: Long
)

data class SurahAudioTrack(
    val surahNumber: Int,
    val reciterId: Int,
    val audioUri: String,
    val timestamps: List<AyahTimestamp>,
    val isLocalOffline: Boolean
)

sealed interface SurahDownloadState {
    data object NotDownloaded : SurahDownloadState
    data class Downloading(val progress: Float) : SurahDownloadState
    data class Downloaded(val sizeBytes: Long) : SurahDownloadState
    data class Failed(val message: String) : SurahDownloadState
}

fun findAyahAtPosition(timestamps: List<AyahTimestamp>, positionMs: Long): Int? {
    if (timestamps.isEmpty()) return null
    val clampedPos = positionMs.coerceAtLeast(0L)
    var low = 0
    var high = timestamps.lastIndex
    var matchIndex = 0
    while (low <= high) {
        val mid = (low + high) ushr 1
        val item = timestamps[mid]
        if (item.fromMs <= clampedPos) {
            matchIndex = mid
            low = mid + 1
        } else {
            high = mid - 1
        }
    }
    return timestamps[matchIndex].ayahNumber
}
