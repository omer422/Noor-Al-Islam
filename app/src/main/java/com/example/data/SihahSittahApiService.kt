package com.example.data

import okhttp3.ResponseBody
import retrofit2.http.GET
import retrofit2.http.Path

data class HadithEntryRaw(
    val hadithnumber: String?,
    val text: String,
    val grades: List<ScholarGradeEntry> = emptyList()
)

interface SihahSittahApiService {
    @GET("editions/{edition}/sections/{section}.min.json")
    suspend fun getSectionMin(
        @Path("edition") edition: String,
        @Path("section") section: Int
    ): ResponseBody

    @GET("editions/{edition}/sections/{section}.json")
    suspend fun getSectionFull(
        @Path("edition") edition: String,
        @Path("section") section: Int
    ): ResponseBody

    @GET("info.min.json")
    suspend fun getInfoMin(): ResponseBody

    @GET("info.json")
    suspend fun getInfoFull(): ResponseBody

    companion object {
        const val BASE_URL = "https://cdn.jsdelivr.net/gh/fawazahmed0/hadith-api@1/"
    }
}
