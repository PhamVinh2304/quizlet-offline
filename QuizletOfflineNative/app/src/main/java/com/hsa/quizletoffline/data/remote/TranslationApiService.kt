package com.hsa.quizletoffline.data.remote

import retrofit2.http.GET
import retrofit2.http.Query

interface TranslationApiService {
    @GET("get")
    suspend fun translate(
        @Query("q") text: String,
        @Query("langpair") langPair: String = "en|vi"
    ): MyMemoryResponse
}
