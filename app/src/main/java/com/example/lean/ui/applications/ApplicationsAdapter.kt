package com.example.lean.ui.applications

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.lean.R
import com.example.lean.domain.model.LoanApplication
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ApplicationsAdapter(
    private val onClick: (ApplicationsItem) -> Unit,
    private val onDelete: (ApplicationsItem) -> Unit
) : RecyclerView.Adapter<ApplicationsAdapter.ViewHolder>() {

    private val items = mutableListOf<ApplicationsItem>()
    private val formatter = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault())

    fun submit(list: List<ApplicationsItem>) {
        items.clear()
        items.addAll(list)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_application, parent, false)
        return ViewHolder(view, onClick, onDelete, formatter)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    class ViewHolder(
        itemView: View,
        private val onClick: (ApplicationsItem) -> Unit,
        private val onDelete: (ApplicationsItem) -> Unit,
        private val formatter: SimpleDateFormat
    ) : RecyclerView.ViewHolder(itemView) {
        private val title: TextView = itemView.findViewById(R.id.app_title)
        private val date: TextView = itemView.findViewById(R.id.app_date)
        private val icon: ImageView = itemView.findViewById(R.id.app_icon)
        private val delete: ImageButton = itemView.findViewById(R.id.app_delete)

        fun bind(item: ApplicationsItem) {
            when (item) {
                is ApplicationsItem.Saved -> bindSaved(item.application, item.isFavorite)
                is ApplicationsItem.Draft -> bindDraft(item.draft.application)
            }
            itemView.setOnClickListener { onClick(item) }
            delete.setOnClickListener { onDelete(item) }
        }

        private fun bindSaved(app: LoanApplication, isFavorite: Boolean) {
            val status = if (isFavorite) {
                itemView.context.getString(R.string.status_favorite_label)
            } else {
                itemView.context.getString(R.string.status_sent_label)
            }
            title.text = itemView.context.getString(app.type.titleRes) + " — " + status
            date.text = formatter.format(Date(app.updatedAt))
            icon.setImageResource(app.type.iconRes)
        }

        private fun bindDraft(app: LoanApplication) {
            title.text = itemView.context.getString(app.type.titleRes) + " — " + itemView.context.getString(R.string.status_draft_label)
            date.text = formatter.format(Date(app.updatedAt))
            icon.setImageResource(app.type.iconRes)
        }
    }
}
