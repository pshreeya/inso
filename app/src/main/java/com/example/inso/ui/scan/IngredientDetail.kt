package com.example.inso.ui.scan

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import com.example.inso.R
import com.example.inso.data.model.IngredientDetails
import com.example.inso.data.model.SafetyRating
import com.google.android.material.bottomsheet.BottomSheetDialogFragment

class IngredientDetail : BottomSheetDialogFragment() {

    private var ingredientName: String = ""
    private var insCode: String = "N/A"
    private var functionalClass: String = "N/A"
    private var summary: String = ""
    private var ratingName: String = SafetyRating.CAUTION.name

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        arguments?.let {
            ingredientName = it.getString(ARG_NAME, "")
            insCode = it.getString(ARG_INS, "N/A")
            functionalClass = it.getString(ARG_CLASS, "N/A")
            summary = it.getString(ARG_SUMMARY, "")
            ratingName = it.getString(ARG_RATING, SafetyRating.CAUTION.name)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.ingredient_detail, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val sheetIngredientName = view.findViewById<TextView>(R.id.sheetIngredientName)
        val sheetRatingChip = view.findViewById<TextView>(R.id.sheetRatingChip)
        val sheetMetadata = view.findViewById<TextView>(R.id.sheetMetadata)
        val sheetSummaryText = view.findViewById<TextView>(R.id.sheetSummaryText)
        val sheetDismissBtn = view.findViewById<Button>(R.id.sheetDismissBtn)

        sheetIngredientName.text = ingredientName
        sheetSummaryText.text = summary

        val insStr = if (insCode.isNotBlank() && insCode != "N/A") "INS: $insCode · " else ""
        val classStr = if (functionalClass.isNotBlank() && functionalClass != "N/A") "Class: $functionalClass" else ""
        val metaStr = "$insStr$classStr".ifBlank { "N/A" }
        sheetMetadata.text = metaStr

        val ratingEnum = try { SafetyRating.valueOf(ratingName) } catch (e: Exception) { SafetyRating.CAUTION }
        when (ratingEnum) {
            SafetyRating.SAFE -> {
                sheetRatingChip.text = "Generally safe"
                sheetRatingChip.setBackgroundResource(R.drawable.safe_tag)
            }
            SafetyRating.LIMIT -> {
                sheetRatingChip.text = "Limit intake"
                sheetRatingChip.setBackgroundResource(R.drawable.limit_tag)
            }
            SafetyRating.CAUTION -> {
                sheetRatingChip.text = "Use caution"
                sheetRatingChip.setBackgroundResource(R.drawable.caution_tag)
            }
        }

        sheetDismissBtn.setOnClickListener { dismiss() }
    }

    companion object {
        const val TAG = "IngredientDetail"
        private const val ARG_NAME = "arg_name"
        private const val ARG_INS = "arg_ins"
        private const val ARG_CLASS = "arg_class"
        private const val ARG_SUMMARY = "arg_summary"
        private const val ARG_RATING = "arg_rating"

        fun newInstance(item: IngredientDetails): IngredientDetail {
            return IngredientDetail().apply {
                arguments = Bundle().apply {
                    putString(ARG_NAME, item.name)
                    putString(ARG_INS, item.insCode)
                    putString(ARG_CLASS, item.functionalClass)
                    putString(ARG_SUMMARY, item.summary)
                    putString(ARG_RATING, item.rating.name)
                }
            }
        }
    }
}
