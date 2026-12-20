package com.techquince.payrollapplication.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.techquince.payrollapplication.R
import com.techquince.payrollapplication.databinding.ItemUpcomingRosterBinding
import com.techquince.payrollapplication.model.UpcomingRosterItem

class UpcomingRosterAdapter : RecyclerView.Adapter<UpcomingRosterAdapter.RosterViewHolder>() {

    private val items = mutableListOf<UpcomingRosterItem>()

    fun submitList(newItems: List<UpcomingRosterItem>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RosterViewHolder {
        val binding = ItemUpcomingRosterBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return RosterViewHolder(binding)
    }

    override fun onBindViewHolder(holder: RosterViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    class RosterViewHolder(
        private val binding: ItemUpcomingRosterBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: UpcomingRosterItem) {
            val context = binding.root.context
            binding.tvRosterDate.text = item.dateLabel
            binding.tvRosterDay.text = item.dayName
            binding.tvRosterShiftName.text = item.shiftName
            binding.tvRosterShiftTime.text = item.shiftTiming

            val badgeColor = when {
                item.isWeeklyOff -> R.color.leave_approved
                item.isModifiedShift -> R.color.leave_pending
                else -> R.color.brand_primary
            }
            binding.tvRosterShiftName.setTextColor(ContextCompat.getColor(context, badgeColor))
        }
    }
}