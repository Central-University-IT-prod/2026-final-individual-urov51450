package com.example.lean.ui.credits

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.lean.R
import com.example.lean.domain.model.LoanType

class CreditsAdapter(
    items: List<LoanType>,
    private var favorites: Set<String>,
    private val onClick: (LoanType) -> Unit,
    private val onLongClick: (LoanType) -> Unit
) : RecyclerView.Adapter<CreditsAdapter.ViewHolder>() {

    private val items: MutableList<LoanType> = items.toMutableList()
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_credit, parent, false)
        return ViewHolder(view, onClick, onLongClick)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(items[position], favorites.contains(items[position].name))
    }

    override fun getItemCount(): Int = items.size

    fun updateFavorites(newFavorites: Set<String>) {
        favorites = newFavorites
        notifyDataSetChanged()
    }

    fun updateItems(newItems: List<LoanType>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }

    class ViewHolder(
        itemView: View,
        private val onClick: (LoanType) -> Unit,
        private val onLongClick: (LoanType) -> Unit
    ) : RecyclerView.ViewHolder(itemView) {
        private val title: TextView = itemView.findViewById(R.id.credit_title)
        private val icon: ImageView = itemView.findViewById(R.id.credit_icon)
        private val favorite: ImageView = itemView.findViewById(R.id.credit_favorite)

        fun bind(type: LoanType, isFavorite: Boolean) {
            title.setText(type.titleRes)
            icon.setImageResource(type.iconRes)
            favorite.visibility = if (isFavorite) View.VISIBLE else View.GONE
            itemView.setOnClickListener { onClick(type) }
            itemView.setOnLongClickListener {
                onLongClick(type)
                true
            }
        }
    }
}
