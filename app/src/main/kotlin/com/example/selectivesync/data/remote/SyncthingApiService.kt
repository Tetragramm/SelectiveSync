package com.example.selectivesync.data.remote

import com.example.selectivesync.data.model.IgnorePatternsRequest
import com.example.selectivesync.data.model.IgnorePatternsResponse
import com.example.selectivesync.data.model.SyncthingFolder
import com.google.gson.JsonArray
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query

interface SyncthingApiService {

    @GET("rest/config/folders")
    suspend fun getFolders(): List<SyncthingFolder>

    @GET("rest/db/ignores")
    suspend fun getIgnores(
        @Query("folder") folderId: String
    ): IgnorePatternsResponse

    @POST("rest/db/ignores")
    suspend fun setIgnores(
        @Query("folder") folderId: String,
        @Body body: IgnorePatternsRequest
    )

    // Returns a JsonArray of entries each with "name", "type", "size", "modTime".
    // global=true fetches the global index (includes books not yet downloaded locally).
    @GET("rest/db/browse")
    suspend fun browse(
        @Query("folder") folderId: String,
        @Query("levels") levels: Int = 1,
        @Query("global") global: Boolean = true
    ): JsonArray
}
