package com.jigmnnaga.data.remote.api

import com.jigmnnaga.data.remote.dto.ApiResponse
import com.jigmnnaga.data.remote.dto.PlaceSearchResponseDto
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Query

interface PlaceSearchApi {

    /**
     * [type]은 `STATION`(지하철역) 또는 `PLACE`(상호·장소)다.
     * [latitude]와 [longitude]는 함께 보낼 때만 그 좌표에서 가까운 순으로 정렬된다(하나만 보내면 400). 보내지 않으면 null로 두어 생략한다.
     */
    @GET("api/v1/places/search")
    suspend fun search(
        @Header("Authorization") authorization: String?,
        @Query("query") query: String,
        @Query("type") type: String,
        @Query("page") page: Int,
        @Query("size") size: Int,
        @Query("latitude") latitude: Double?,
        @Query("longitude") longitude: Double?
    ): Response<ApiResponse<PlaceSearchResponseDto>>
}
