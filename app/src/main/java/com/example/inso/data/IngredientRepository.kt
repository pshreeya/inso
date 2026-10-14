package com.example.inso.data

import android.util.Log
import com.example.inso.data.model.IngredientDetails
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore

class IngredientRepository(
    private val analysis: IngredientAnalysis,
    private val firestore: FirebaseFirestore
) {
    suspend fun analyzeAndSave(ingredientBlock: String): List<IngredientDetails> {
        val ingredients = analysis.analyze(ingredientBlock)
        save(ingredients)
        return ingredients
    }

    private fun save(ingredients: List<IngredientDetails>) {
        val batch = firestore.batch()
        val collection = firestore.collection("ScannedIngredients")
        val now = FieldValue.serverTimestamp()

        ingredients.forEach { item ->
            batch.set(
                collection.document(),
                mapOf(
                    "name" to item.name,
                    "insCode" to item.insCode,
                    "functionalClass" to item.functionalClass,
                    "summary" to item.summary,
                    "rating" to item.rating.name,
                    "scannedAt" to now
                )
            )
        }

        // Fire-and-forget on purpose: see note below
        batch.commit()
            .addOnSuccessListener { Log.d(TAG, "Saved ${ingredients.size} ingredients") }
            .addOnFailureListener { e -> Log.e(TAG, "Batch commit failed", e) }
    }

    companion object {
        private const val TAG = "IngredientRepository"
    }
}