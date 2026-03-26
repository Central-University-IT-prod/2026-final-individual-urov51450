package com.example.lean.ui.common

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.content.res.use
import androidx.recyclerview.widget.RecyclerView
import com.example.lean.R

class TableRowAdapter : RecyclerView.Adapter<TableRowAdapter.ViewHolder>() {
    private val items = mutableListOf<TableRowItem>()

    fun submit(list: List<TableRowItem>) {
        items.clear()
        items.addAll(list)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_table_row, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val label: TextView = itemView.findViewById(R.id.table_label)
        private val value: TextView = itemView.findViewById(R.id.table_value)
        private val defaultValueColor: Int = resolveTextColor(itemView)

        fun bind(item: TableRowItem) {
            label.text = item.label
            value.text = item.value
            if (item.valueColorRes != null) {
                value.setTextColor(ContextCompat.getColor(itemView.context, item.valueColorRes))
            } else {
                value.setTextColor(defaultValueColor)
            }
        }

        private fun resolveTextColor(view: View): Int {
            val typedArray = view.context.obtainStyledAttributes(intArrayOf(com.google.android.material.R.attr.colorOnSurface))
            return typedArray.use { it.getColor(0, ContextCompat.getColor(view.context, android.R.color.black)) }
        }
    }
}
