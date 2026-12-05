package com.fitfind.app.api

import com.fitfind.app.models.*
import retrofit2.Response
import retrofit2.http.*

interface FitFindApi {

    // ── AUTH ──────────────────────────────────────────────────────────────────

    @POST("register")
    suspend fun register(@Body request: RegisterRequest): Response<RegisterResponse>

    @POST("login")
    suspend fun login(@Body request: LoginRequest): Response<LoginResponse>

    @GET("profile/{user_id}")
    suspend fun getProfile(@Path("user_id") userId: String): Response<ProfileResponse>

    // ── LOBBY ─────────────────────────────────────────────────────────────────

    @POST("create-lobby")
    suspend fun createLobby(@Body request: CreateLobbyRequest): Response<CreateLobbyResponse>

    @POST("find-lobbies")
    suspend fun findLobbies(@Body request: FindLobbyRequest): Response<FindLobbiesResponse>

    @GET("lobbies")
    suspend fun getAllLobbies(): Response<GetLobbiesResponse>

    @GET("lobby/{lobby_id}")
    suspend fun getLobby(@Path("lobby_id") lobbyId: String): Response<LobbyDetailResponse>

    @POST("find-match")
    suspend fun findMatch(@Body request: FindMatchRequest): Response<FindMatchResponse>

    @POST("join-lobby")
    suspend fun joinLobby(@Body request: JoinLobbyRequest): Response<GenericResponse>

    @POST("leave-lobby")
    suspend fun leaveLobby(@Body request: LeaveLobbyRequest): Response<GenericResponse>

    @POST("close-lobby")
    suspend fun closeLobby(@Body request: CloseLobbyRequest): Response<GenericResponse>

    // ── FACILITY ──────────────────────────────────────────────────────────────

    @POST("add-facility")
    suspend fun addFacility(@Body request: AddFacilityRequest): Response<GenericResponse>

    @GET("facilities")
    suspend fun getFacilities(): Response<FacilitiesResponse>

    @DELETE("delete-facility/{id}")
    suspend fun deleteFacility(@Path("id") facilityId: String): Response<GenericResponse>

    @PUT("edit-facility/{id}")
    suspend fun editFacility(
        @Path("id") facilityId: String,
        @Body request: EditFacilityRequest
    ): Response<GenericResponse>

    @POST("recommend-facilities")
    suspend fun recommendFacilities(@Body request: FacilityRecommenderRequest): Response<RecommendFacilitiesResponse>
}