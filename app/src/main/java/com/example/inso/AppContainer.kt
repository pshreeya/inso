package com.example.inso
import com.example.inso.data.IngredientAnalysis
import com.example.inso.data.IngredientRepository
import com.example.inso.data.TextRecognition
import com.example.inso.domain.ExtractIngredients
import com.google.firebase.firestore.FirebaseFirestore
class AppContainer {
    val textRecognition = TextRecognition()
    val extractIngredients = ExtractIngredients()
    val repository = IngredientRepository(
        IngredientAnalysis(),
        FirebaseFirestore.getInstance()
    )
}