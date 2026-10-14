package com.example.inso.ui.scan

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.inso.R
import com.example.inso.data.model.IngredientDetails
import com.example.inso.data.model.SafetyRating

class IngredientAdapter(
    private val onItemClick: (IngredientDetails) -> Unit
) : RecyclerView.Adapter<IngredientAdapter.ViewHolder>() {

    private val items = mutableListOf<IngredientDetails>()

    fun submitList(newItems: List<IngredientDetails>) {
        items.clear()
        // Sort items so Caution and Limit items appear first
        val sorted = newItems.sortedByDescending {
            when (it.rating) {
                SafetyRating.CAUTION -> 3
                SafetyRating.LIMIT -> 2
                SafetyRating.SAFE -> 1
            }
        }
        items.addAll(sorted)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_ingredient, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        holder.bind(item, onItemClick)
    }

    override fun getItemCount(): Int = items.size

    class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val statusDot: View = itemView.findViewById(R.id.statusDot)
        private val ingredientName: TextView = itemView.findViewById(R.id.ingredientName)
        private val ratingChip: TextView = itemView.findViewById(R.id.ratingChip)

        fun bind(item: IngredientDetails, onItemClick: (IngredientDetails) -> Unit) {
            ingredientName.text = item.name

            when (item.rating) {
                SafetyRating.SAFE -> {
                    statusDot.setBackgroundResource(R.drawable.circle_forest)
                    ratingChip.text = "Generally safe"
                    ratingChip.setBackgroundResource(R.drawable.safe_tag)
                }
                SafetyRating.LIMIT -> {
                    statusDot.setBackgroundResource(R.drawable.circle_forest)
                    ratingChip.text = "Limit intake"
                    ratingChip.setBackgroundResource(R.drawable.limit_tag)
                }
                SafetyRating.CAUTION -> {
                    statusDot.setBackgroundResource(R.drawable.circle_forest)
                    ratingChip.text = "Use caution"
                    ratingChip.setBackgroundResource(R.drawable.caution_tag)
                }
            }

            itemView.setOnClickListener { onItemClick(item) }
        }
    }
}