package com.example.selectivesync.data.model

import com.google.gson.annotations.SerializedName

data class SyncthingFolder(
    @SerializedName("id") val id: String,
    @SerializedName("label") val label: String,
    @SerializedName("path") val path: String
)
