package com.example.bugsgame.data.remote

import okhttp3.ResponseBody
import retrofit2.http.GET
import retrofit2.http.Query

interface CbrMetalsApi {

    @GET("scripts/xml_metall.asp")
    suspend fun getMetalsXml(
        @Query("date_req1") dateFrom: String,
        @Query("date_req2") dateTo: String,
    ): ResponseBody

    companion object {
        const val BASE_URL = "https://www.cbr.ru/"
    }
}
