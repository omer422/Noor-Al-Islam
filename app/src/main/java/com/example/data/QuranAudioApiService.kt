package com.example.data

import com.squareup.moshi.JsonClass
import retrofit2.http.GET
import retrofit2.http.Path

@JsonClass(generateAdapter = true)
data class QuranComChapterRecitationResponse(
    val audio_file: QuranComAudioFileDto
)

@JsonClass(generateAdapter = true)
data class QuranComAudioFileDto(
    val chapter_id: Int,
    val audio_url: String,
    val timestamps: List<QuranComTimestampDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class QuranComTimestampDto(
    val verse_key: String,
    val timestamp_from: Long,
    val timestamp_to: Long
)

interface QuranAudioApiService {
    @GET("chapter_recitations/{reciterId}/{chapterNumber}?segments=true")
    suspend fun getChapterRecitation(
        @Path("reciterId") reciterId: Int,
        @Path("chapterNumber") chapterNumber: Int
    ): QuranComChapterRecitationResponse

    companion object {
        const val BASE_URL = "https://api.quran.com/api/v4/"
    }
}
