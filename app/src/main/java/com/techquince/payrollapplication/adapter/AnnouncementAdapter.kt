package com.techquince.payrollapplication.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.techquince.payrollapplication.R
import com.techquince.payrollapplication.databinding.ItemAnnouncementBinding
import com.techquince.payrollapplication.model.AnnouncementModel

class AnnouncementAdapter(
    private val items: List<AnnouncementModel>,
    private val onItemClick: (AnnouncementModel, Int) -> Unit
) : RecyclerView.Adapter<AnnouncementAdapter.AnnouncementViewHolder>() {

    inner class AnnouncementViewHolder(val binding: ItemAnnouncementBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AnnouncementViewHolder {
        val binding = ItemAnnouncementBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return AnnouncementViewHolder(binding)
    }

    override fun onBindViewHolder(holder: AnnouncementViewHolder, position: Int) {
        val item = items[position]
        val b = holder.binding
        val context = b.root.context

        b.tvCategory.text = item.category.uppercase()
        b.tvDate.text = item.dateText
        b.tvAnnouncementTitle.text = item.title
        b.tvAnnouncementSummary.text = item.summary
        b.viewDivider.visibility = if (position == items.lastIndex) View.GONE else View.VISIBLE

        val categoryColorRes = if (item.isRead) R.color.text_secondary else R.color.brand_primary
        b.tvCategory.setTextColor(ContextCompat.getColor(context, categoryColorRes))

        b.root.setOnClickListener {
            onItemClick(item, position)
        }
    }

    override fun getItemCount(): Int = items.size
}