package com.techquince.payrolladmin.adapter

import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.techquince.payrolladmin.R
import com.techquince.payrolladmin.databinding.ItemCalendarDayBinding

data class CalendarDayCellModel(
    val dayNumber: Int,
    val dateKey: String,
    val dayType: DayCellType,
    val title: String,
    val subtitle: String
)

enum class DayCellType {
    EMPTY, WORKING, FESTIVAL_HOLIDAY, WEEKLY_OFF
}

class CalendarGridAdapter(
    private val onDayClick: (CalendarDayCellModel) -> Unit
) : RecyclerView.Adapter<CalendarGridAdapter.DayViewHolder>() {

    private var cells: List<CalendarDayCellModel> = emptyList()

    fun submitDays(newCells: List<CalendarDayCellModel>) {
        cells = newCells
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DayViewHolder {
        val binding = ItemCalendarDayBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return DayViewHolder(binding)
    }

    override fun onBindViewHolder(holder: DayViewHolder, position: Int) {
        holder.bind(cells[position])
    }

    override fun getItemCount(): Int = cells.size

    inner class DayViewHolder(
        private val binding: ItemCalendarDayBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(model: CalendarDayCellModel) {
            val ctx = binding.root.context
            val tv = binding.tvCalendarDayCell

            if (model.dayType == DayCellType.EMPTY) {
                tv.text = ""
                tv.background = null
                tv.alpha = 1f
                tv.setOnClickListener(null)
                return
            }

            tv.text = model.dayNumber.toString()

            val circleBg = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
            }

            when (model.dayType) {
                DayCellType.FESTIVAL_HOLIDAY -> {
                    circleBg.setColor(ContextCompat.getColor(ctx, R.color.brand_primary_light))
                    tv.background = circleBg
                    tv.setTextColor(ContextCompat.getColor(ctx, R.color.status_public_holiday))
                    tv.setTypeface(null, Typeface.BOLD)
                    tv.alpha = 1f
                }
                DayCellType.WEEKLY_OFF -> {
                    circleBg.setColor(ContextCompat.getColor(ctx, R.color.bg_input))
                    tv.background = circleBg
                    tv.setTextColor(ContextCompat.getColor(ctx, R.color.status_weekly_off))
                    tv.setTypeface(null, Typeface.NORMAL)
                    tv.alpha = 0.65f
                }
                else -> {
                    tv.background = null
                    tv.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary))
                    tv.setTypeface(null, Typeface.NORMAL)
                    tv.alpha = 1f
                }
            }

            tv.setOnClickListener { onDayClick(model) }
        }
    }
}