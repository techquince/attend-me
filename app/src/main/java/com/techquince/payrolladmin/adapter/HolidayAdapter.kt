package com.techquince.payrolladmin.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.techquince.payrolladmin.database.HolidayEntity
import com.techquince.payrolladmin.databinding.ItemHolidayCardBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class HolidayAdapter : RecyclerView.Adapter<HolidayAdapter.HolidayViewHolder>() {

    private var items: List<HolidayEntity> = emptyList()
    private val monthYearFormat = SimpleDateFormat("MMMM yyyy", Locale.ENGLISH)

    fun submitList(newList: List<HolidayEntity>) {
        items = newList
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): HolidayViewHolder {
        val binding = ItemHolidayCardBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return HolidayViewHolder(binding)
    }

    override fun onBindViewHolder(holder: HolidayViewHolder, position: Int) {
        val item = items[position]
        val currentMonthHeader = monthYearFormat.format(Date(item.timestamp)).uppercase(Locale.ENGLISH)

        val showHeader = if (position == 0) {
            true
        } else {
            val prevMonthHeader = monthYearFormat.format(Date(items[position - 1].timestamp)).uppercase(Locale.ENGLISH)
            currentMonthHeader != prevMonthHeader
        }

        holder.bind(item, showHeader, currentMonthHeader)
    }

    override fun getItemCount(): Int = items.size

    inner class HolidayViewHolder(
        private val binding: ItemHolidayCardBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(holiday: HolidayEntity, showMonthHeader: Boolean, monthHeaderText: String) {
            if (showMonthHeader) {
                binding.tvMonthHeader.visibility = View.VISIBLE
                binding.tvMonthHeader.text = monthHeaderText
            } else {
                binding.tvMonthHeader.visibility = View.GONE
            }

            val parts = holiday.dateStr.split(" ")
            binding.tvHolidayDayNum.text = parts.getOrNull(0) ?: "01"
            binding.tvHolidayMonthShort.text = parts.getOrNull(1)?.uppercase() ?: "JAN"
            binding.tvHolidayTitle.text = holiday.title
            binding.tvHolidayDayOfWeek.text = holiday.dayOfWeek
        }
    }
}