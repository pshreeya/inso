package com.example.inso.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class IngredientDetails(
    val name: String,
    val insCode: String = "N/A",
    val functionalClass: String = "N/A",
    val summary: String,
    val rating: SafetyRating = SafetyRating.CAUTION
)

@Serializable
enum class SafetyRating {
    @SerialName("safe") SAFE,
    @SerialName("limit") LIMIT,
    @SerialName("caution") CAUTION
}