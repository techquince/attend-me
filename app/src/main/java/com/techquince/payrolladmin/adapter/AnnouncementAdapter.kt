package com.techquince.payrolladmin.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.techquince.payrolladmin.R
import com.techquince.payrolladmin.database.AnnouncementEntity
import com.techquince.payrolladmin.databinding.ItemAnnouncementListBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AnnouncementAdapter(
    private val onItemClick: (AnnouncementEntity) -> Unit
) : RecyclerView.Adapter<AnnouncementAdapter.AnnouncementViewHolder>() {

    private var items: List<AnnouncementEntity> = emptyList()
    private val dateOnlyFormat = SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH)
    private val timeOnlyFormat = SimpleDateFormat("hh:mm a", Locale.ENGLISH)
    private val dateTimeFormat = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.ENGLISH)

    fun submitList(newList: List<AnnouncementEntity>) {
        items = newList
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AnnouncementViewHolder {
        val binding = ItemAnnouncementListBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return AnnouncementViewHolder(binding)
    }

    override fun onBindViewHolder(holder: AnnouncementViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    inner class AnnouncementViewHolder(
        private val binding: ItemAnnouncementListBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: AnnouncementEntity) {
            val ctx = binding.root.context

            binding.tvAnnCategory.text = item.category
            val catColor = when (item.category) {
                "URGENT" -> R.color.status_absent
                "POLICY" -> R.color.status_public_holiday
                else -> R.color.brand_primary
            }
            binding.tvAnnCategory.setTextColor(ContextCompat.getColor(ctx, catColor))

            binding.tvAnnDate.text = formatAnnouncementTimestamp(item.createdat, item.updatedAt)
            binding.tvAnnTitle.text = item.title
            binding.tvAnnMessage.text = item.message
            binding.tvAnnBranch.text = "For: ${item.targetBranch}"
            binding.tvAnnPostedBy.text = "By ${item.postedByName}"

            binding.root.setOnClickListener { onItemClick(item) }
        }

        private fun formatAnnouncementTimestamp(createdAt: Long, updatedAt: Long): String {
            if (updatedAt <= 0L) {
                return dateTimeFormat.format(Date(createdAt))
            }
            val createdDay = dateOnlyFormat.format(Date(createdAt))
            val updatedDay = dateOnlyFormat.format(Date(updatedAt))

            return if (createdDay == updatedDay) {
                "Updated • ${timeOnlyFormat.format(Date(updatedAt))}"
            } else {
                "Updated • ${dateTimeFormat.format(Date(updatedAt))}"
            }
        }
    }
}