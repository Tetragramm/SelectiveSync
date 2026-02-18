package com.example.selectivesync.data.model

import com.google.gson.annotations.SerializedName

data class IgnorePatternsResponse(
    @SerializedName("ignore") val ignore: List<String>,
    @SerializedName("patterns") val patterns: List<String>
)

data class IgnorePatternsRequest(
    @SerializedName("ignore") val ignore: List<String>
)
