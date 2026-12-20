package com.example.data

import okhttp3.ResponseBody
import retrofit2.http.GET
import retrofit2.http.Url

interface KutubArbaahApiService {

    @GET
    suspend fun fetchRaw(@Url fullUrl: String): ResponseBody

    companion object {
        const val THAQALAYN_BASE_URL = "https://www.thaqalayn-api.net/"
        const val THAQALAYN_ALL_BOOKS_URL = "https://www.thaqalayn-api.net/api/v2/allbooks"

        fun thaqalaynBookUrl(bookIdSlug: String): String =
            "https://www.thaqalayn-api.net/api/v2/$bookIdSlug"

        fun thaqalaynV3PageUrl(bookIdSlug: String, page: Int, limit: Int = 500): String =
            "https://www.thaqalayn-api.net/api/v3/$bookIdSlug?page=$page&limit=$limit"

        const val THAQALAYN_DATA_KAFI_URL =
            "https://raw.githubusercontent.com/narmafraz/ThaqalaynData/master/books/complete/al-kafi.json"

        val kafiOpenItiUrls = listOf(
            "https://raw.githubusercontent.com/OpenITI/0350AH/master/data/0329IbnYacqubKulayni/0329IbnYacqubKulayni.Kafi/0329IbnYacqubKulayni.Kafi.Shia001122Vols-ara1.completed",
            "https://raw.githubusercontent.com/OpenITI/0350AH/master/data/0329IbnYacqubKulayni/0329IbnYacqubKulayni.Kafi/0329IbnYacqubKulayni.Kafi.Shia001122Vols-ara1.mARkdown",
            "https://raw.githubusercontent.com/OpenITI/RELEASE/master/data/0329IbnYacqubKulayni/0329IbnYacqubKulayni.Kafi/0329IbnYacqubKulayni.Kafi.Shia001122Vols-ara1",
            "https://raw.githubusercontent.com/OpenITI/RELEASE/master/data/0329IbnYacqubKulayni/0329IbnYacqubKulayni.Kafi/0329IbnYacqubKulayni.Kafi.Shia001122Vols-ara1.completed"
        )

        val faqihOpenItiUrls = listOf(
            "https://raw.githubusercontent.com/OpenITI/0400AH/master/data/0381IbnBabawayhSaduq/0381IbnBabawayhSaduq.ManLaYahduruhuFaqih/0381IbnBabawayhSaduq.ManLaYahduruhuFaqih.Shia001149Vols-ara1.completed",
            "https://raw.githubusercontent.com/OpenITI/0400AH/master/data/0381IbnBabawayhSaduq/0381IbnBabawayhSaduq.ManLaYahduruhuFaqih/0381IbnBabawayhSaduq.ManLaYahduruhuFaqih.Shia001149Vols-ara1.mARkdown",
            "https://raw.githubusercontent.com/OpenITI/0400AH/master/data/0381IbnBabawayhSaduq/0381IbnBabawayhSaduq.ManLaYahduruhuFaqih/0381IbnBabawayhSaduq.ManLaYahduruhuFaqih.Shia001149Vols-ara1.inProgress",
            "https://raw.githubusercontent.com/OpenITI/RELEASE/master/data/0381IbnBabawayhSaduq/0381IbnBabawayhSaduq.ManLaYahduruhuFaqih/0381IbnBabawayhSaduq.ManLaYahduruhuFaqih.Shia001149Vols-ara1",
            "https://raw.githubusercontent.com/OpenITI/RELEASE/master/data/0381IbnBabawayhSaduq/0381IbnBabawayhSaduq.ManLaYahduruhuFaqih/0381IbnBabawayhSaduq.ManLaYahduruhuFaqih.Shia001149Vols-ara1.completed"
        )

        val tahdhibOpenItiUrls = listOf(
            "https://raw.githubusercontent.com/OpenITI/0475AH/master/data/0460ShaykhTusi/0460ShaykhTusi.TahdhibAhkam/0460ShaykhTusi.TahdhibAhkam.Shia001161Vols-ara1.completed",
            "https://raw.githubusercontent.com/OpenITI/0475AH/master/data/0460ShaykhTusi/0460ShaykhTusi.TahdhibAhkam/0460ShaykhTusi.TahdhibAhkam.Shia001161Vols-ara1.mARkdown",
            "https://raw.githubusercontent.com/OpenITI/0475AH/master/data/0460ShaykhTusi/0460ShaykhTusi.TahdhibAhkam/0460ShaykhTusi.TahdhibAhkam.Shia001161Vols-ara1.inProgress",
            "https://raw.githubusercontent.com/OpenITI/RELEASE/master/data/0460ShaykhTusi/0460ShaykhTusi.TahdhibAhkam/0460ShaykhTusi.TahdhibAhkam.Shia001161Vols-ara1",
            "https://raw.githubusercontent.com/OpenITI/RELEASE/master/data/0460ShaykhTusi/0460ShaykhTusi.TahdhibAhkam/0460ShaykhTusi.TahdhibAhkam.Shia001161Vols-ara1.completed"
        )

        val istibsarOpenItiUrls = listOf(
            "https://raw.githubusercontent.com/OpenITI/0475AH/master/data/0460ShaykhTusi/0460ShaykhTusi.Istibsar/0460ShaykhTusi.Istibsar.Shia001157Vols-ara1.completed",
            "https://raw.githubusercontent.com/OpenITI/0475AH/master/data/0460ShaykhTusi/0460ShaykhTusi.Istibsar/0460ShaykhTusi.Istibsar.Shia001157Vols-ara1.mARkdown",
            "https://raw.githubusercontent.com/OpenITI/0475AH/master/data/0460ShaykhTusi/0460ShaykhTusi.Istibsar/0460ShaykhTusi.Istibsar.Shia001157Vols-ara1.inProgress",
            "https://raw.githubusercontent.com/OpenITI/RELEASE/master/data/0460ShaykhTusi/0460ShaykhTusi.Istibsar/0460ShaykhTusi.Istibsar.Shia001157Vols-ara1",
            "https://raw.githubusercontent.com/OpenITI/RELEASE/master/data/0460ShaykhTusi/0460ShaykhTusi.Istibsar/0460ShaykhTusi.Istibsar.Shia001157Vols-ara1.completed"
        )
    }
}
