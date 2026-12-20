package com.example.data

import com.squareup.moshi.JsonClass
import retrofit2.http.GET
import retrofit2.http.Path

@JsonClass(generateAdapter = true)
data class QuranEditionsResponse(
    val code: Int,
    val status: String,
    val data: List<SurahEditionDto>
)

@JsonClass(generateAdapter = true)
data class SurahEditionDto(
    val number: Int,
    val ayahs: List<AyahDto>,
    val edition: EditionInfoDto
)

@JsonClass(generateAdapter = true)
data class EditionInfoDto(
    val identifier: String,
    val language: String
)

@JsonClass(generateAdapter = true)
data class AyahDto(
    val numberInSurah: Int,
    val text: String
)

interface QuranApiService {
    @GET("surah/{surahNumber}/editions/{editions}")
    suspend fun getSurahEditions(
        @Path("surahNumber") surahNumber: Int,
        @Path("editions") editions: String = ALL_EDITIONS
    ): QuranEditionsResponse

    companion object {
        const val BASE_URL = "https://api.alquran.cloud/v1/"
        const val ALL_EDITIONS =
            "quran-uthmani,en.sahih,ur.jalandhry,bn.bengali,zh.jian,hi.hindi,fr.hamidullah,de.bubenheim"
    }
}
