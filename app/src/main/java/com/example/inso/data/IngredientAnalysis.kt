package com.example.inso.data

import android.util.Log
import com.example.inso.BuildConfig
import com.example.inso.data.model.IngredientDetails
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

class IngredientAnalysis(
    private val apiKey: String = BuildConfig.OPENROUTER_API_KEY,
    private val modelName: String = "google/gemma-4-26b-a4b-it:free",
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .build()
) {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun analyze(ingredientBlock: String): List<IngredientDetails> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            throw IOException("OpenRouter API key is missing. Set OPENROUTER_API_KEY in local.properties.")
        }

        val modelsToTry = listOf(
            modelName,
            "google/gemma-2-27b-it:free",
            "google/gemma-2-9b-it:free",
            "google/gemma-2-27b-it"
        ).distinct()

        var lastException: Exception? = null

        for (model in modelsToTry) {
            try {
                Log.d(TAG, "Attempting ingredient analysis using OpenRouter model: $model")
                return@withContext executeAnalysis(ingredientBlock, model)
            } catch (e: Exception) {
                Log.w(TAG, "Analysis failed with model $model: ${e.message}")
                lastException = e
            }
        }

        throw lastException ?: IOException("Failed to analyze ingredients with available OpenRouter models.")
    }

    private fun executeAnalysis(ingredientBlock: String, model: String): List<IngredientDetails> {
        val requestBody = OpenRouterRequest(
            model = model,
            messages = listOf(
                ChatMessage(
                    role = "system",
                    content = "You are an expert food scientist and food additive specialist. Analyze the ingredient OCR text and return ONLY a valid JSON list of objects. " +
                            "Identify every individual ingredient and food additive. For each item: " +
                            "- \"name\": corrected ingredient name (e.g. \"BHT (Butylated hydroxytoluene)\", \"Sodium Ascorbate\"). " +
                            "- \"insCode\": the official INS (International Numbering System) or E-number code if the ingredient is an additive/antioxidant/preservative/color/emulsifier/flavor enhancer/stabilizer (e.g., \"INS 321\" for BHT, \"INS 301\" for Sodium Ascorbate, \"INS 170\" for Calcium Carbonate, \"INS 322\" for Soy Lecithin, \"INS 150a\" for Caramel Color, \"INS 160b\" for Annatto Extract, \"INS 339\" for Trisodium Phosphate). If the ingredient is a whole food with no assigned INS code (like Wheat Flour, Sugar, Canola Oil), return \"N/A\". " +
                            "- \"functionalClass\": its functional class (e.g., \"Antioxidant\", \"Preservative\", \"Emulsifier\", \"Color\", \"Acidity Regulator\", \"Flour\"). " +
                            "- \"summary\": 2 concise sentences on health impacts based on FDA/EFSA standards. " +
                            "- \"rating\": one of \"safe\" (generally safe), \"limit\" (moderate consumption), or \"caution\" (flagged or potential health risk)."
                ),
                ChatMessage(
                    role = "user",
                    content = "Ingredient text: $ingredientBlock"
                )
            )
        )

        val request = Request.Builder()
            .url("https://openrouter.ai/api/v1/chat/completions")
            .addHeader("Authorization", "Bearer $apiKey")
            .addHeader("Content-Type", "application/json")
            .addHeader("HTTP-Referer", "https://github.com/inso")
            .addHeader("X-Title", "Inso Food Ingredient Analyzer")
            .post(json.encodeToString(requestBody).toRequestBody(jsonMediaType))
            .build()

        client.newCall(request).execute().use { response ->
            val responseString = response.body?.string() ?: ""
            if (!response.isSuccessful) {
                Log.e(TAG, "OpenRouter error ($model) HTTP ${response.code}: $responseString")
                val shortMsg = if (responseString.contains("\"message\":")) {
                    responseString.substringAfter("\"message\":\"").substringBefore("\"")
                } else responseString
                throw IOException("OpenRouter HTTP ${response.code} ($model): $shortMsg")
            }

            val openRouterResponse = json.decodeFromString<OpenRouterResponse>(responseString)
            val content = openRouterResponse.choices.firstOrNull()?.message?.content
                ?: throw IOException("Empty message content returned from model $model")

            val cleanJson = cleanJsonResponse(content)
            return parseIngredientsJson(cleanJson)
        }
    }

    private fun parseIngredientsJson(cleanJson: String): List<IngredientDetails> {
        val element = json.parseToJsonElement(cleanJson)
        return when (element) {
            is JsonArray -> json.decodeFromJsonElement(ListSerializer(IngredientDetails.serializer()), element)
            is JsonObject -> {
                val arrayElement = element.values.firstOrNull { it is JsonArray }
                    ?: throw IOException("No ingredient array found in JSON object: $cleanJson")
                json.decodeFromJsonElement(ListSerializer(IngredientDetails.serializer()), arrayElement)
            }
            else -> throw IOException("Unexpected JSON structure: $cleanJson")
        }
    }

    private fun cleanJsonResponse(content: String): String {
        var trimmed = content.trim()
        if (trimmed.contains("```json")) {
            trimmed = trimmed.substringAfter("```json").substringBefore("```")
        } else if (trimmed.contains("```")) {
            trimmed = trimmed.substringAfter("```").substringBefore("```")
        }
        val firstBracket = trimmed.indexOfFirst { it == '[' || it == '{' }
        val lastBracket = trimmed.indexOfLast { it == ']' || it == '}' }
        if (firstBracket != -1 && lastBracket != -1 && lastBracket > firstBracket) {
            trimmed = trimmed.substring(firstBracket, lastBracket + 1)
        }
        return trimmed.trim()
    }

    private companion object {
        private const val TAG = "IngredientAnalysis"
    }
}

@Serializable
private data class OpenRouterRequest(
    val model: String,
    val messages: List<ChatMessage>
)

@Serializable
private data class ChatMessage(
    val role: String,
    val content: String
)

@Serializable
private data class OpenRouterResponse(
    val choices: List<Choice> = emptyList()
)

@Serializable
private data class Choice(
    val message: ChatMessage
)
