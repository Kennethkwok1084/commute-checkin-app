package com.guajunyanm.commutecheckin.data.network

import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface CommuteApiService {
    @POST("api/auth/register")
    suspend fun register(@Body body: AuthRegisterRequest): ApiEnvelope<UserSummaryDto>

    @POST("api/auth/login")
    suspend fun login(@Body body: AuthLoginRequest): ApiEnvelope<AuthLoginDataDto>

    @GET("api/settings")
    suspend fun getSettings(@Header("Authorization") authorization: String): ApiEnvelope<CommuteSettingsDto>

    @GET("api/route/nodes")
    suspend fun listRouteNodes(
        @Header("Authorization") authorization: String,
        @Query("enabled") enabled: Boolean = true,
    ): ApiEnvelope<List<RouteNodeDto>>

    @POST("api/route/nodes")
    suspend fun createRouteNode(
        @Header("Authorization") authorization: String,
        @Body body: RouteNodeCreateRequest,
    ): ApiEnvelope<RouteNodeDto>

    @PUT("api/route/nodes/{nodeId}")
    suspend fun updateRouteNode(
        @Header("Authorization") authorization: String,
        @Path("nodeId") nodeId: Int,
        @Body body: RouteNodeUpdateRequest,
    ): ApiEnvelope<RouteNodeDto>

    @DELETE("api/route/nodes/{nodeId}")
    suspend fun deleteRouteNode(
        @Header("Authorization") authorization: String,
        @Path("nodeId") nodeId: Int,
    ): ApiEnvelope<RouteNodeDto>

    @GET("api/commutes/today")
    suspend fun getTodayCommute(@Header("Authorization") authorization: String): ApiEnvelope<CommuteDetailDto>

    @POST("api/commutes/start")
    suspend fun startCommute(
        @Header("Authorization") authorization: String,
        @Body body: CommuteStartRequest,
    ): ApiEnvelope<CommuteDetailDto>

    @POST("api/commutes/{commuteId}/complete-node")
    suspend fun completeCurrentNode(
        @Header("Authorization") authorization: String,
        @Path("commuteId") commuteId: Int,
        @Body body: CommuteNodeCompletionRequest,
    ): ApiEnvelope<CommuteDetailDto>

    @POST("api/commutes/{commuteId}/abnormal")
    suspend fun markAbnormal(
        @Header("Authorization") authorization: String,
        @Path("commuteId") commuteId: Int,
        @Body body: CommuteAbnormalRequest,
    ): ApiEnvelope<CommuteDetailDto>
}
