package com.techquince.payrollapplication.adapter

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.techquince.payrollapplication.R
import com.techquince.payrollapplication.model.CalendarDayCell
import com.techquince.payrollapplication.model.DayStatus

class CalendarAdapter(
    private val items: List<CalendarDayCell>,
    private val selectedDay: Int,
    private val todayDay: Int,
    private val activeFilter: String?,
    private val onClick: (CalendarDayCell) -> Unit
) : RecyclerView.Adapter<CalendarAdapter.DayViewHolder>() {

    class DayViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val dayContainer: LinearLayout = view.findViewById(R.id.dayContainer)
        val tvDayNumber: TextView = view.findViewById(R.id.tvDayNumber)
        val viewDot: View = view.findViewById(R.id.viewStatusDot)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DayViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_calendar_day, parent, false)
        return DayViewHolder(view)
    }

    override fun onBindViewHolder(holder: DayViewHolder, position: Int) {
        val item = items[position]
        val context = holder.itemView.context

        if (item.day == 0) {
            holder.tvDayNumber.text = ""
            holder.viewDot.visibility = View.INVISIBLE
            holder.dayContainer.background = null
            holder.dayContainer.alpha = 1f
            holder.itemView.setOnClickListener(null)
            return
        }

        holder.tvDayNumber.text = item.day.toString()

        val matchesFilter = when (activeFilter) {
            "PRESENT" -> item.status == DayStatus.PRESENT || item.status == DayStatus.HOLIDAY_WORKING
            "ABSENT" -> item.status == DayStatus.ABSENT
            "LATE" -> item.status == DayStatus.LATE_ARRIVAL || item.status == DayStatus.EARLY_DEPARTURE
            "OVERTIME" -> item.hasOvertime
            else -> true
        }
        holder.dayContainer.alpha = if (matchesFilter) 1.0f else 0.30f

        val isToday = item.day == todayDay
        val isSelected = item.day == selectedDay

        when {
            isToday -> {
                holder.dayContainer.setBackgroundResource(R.drawable.bg_cal_today)
                holder.tvDayNumber.setTextColor(ContextCompat.getColor(context, R.color.white))
            }
            isSelected -> {
                holder.dayContainer.setBackgroundResource(R.drawable.bg_cal_selected)
                holder.tvDayNumber.setTextColor(ContextCompat.getColor(context, R.color.brand_primary))
            }
            else -> {
                holder.dayContainer.background = null
                val textColorRes = when (item.status) {
                    DayStatus.WEEKLY_OFF -> R.color.status_absent
                    DayStatus.UPCOMING -> R.color.text_secondary
                    else -> R.color.text_primary
                }
                holder.tvDayNumber.setTextColor(ContextCompat.getColor(context, textColorRes))
            }
        }

        if (item.status == DayStatus.UPCOMING) {
            holder.viewDot.visibility = View.INVISIBLE
        } else {
            holder.viewDot.visibility = View.VISIBLE
            val (_, colorResId) = AttendanceHistoryAdapter.getStatusLabelAndColorRes(item.status)
            val dotColor = if (isToday) {
                ContextCompat.getColor(context, R.color.white)
            } else {
                ContextCompat.getColor(context, colorResId)
            }
            holder.viewDot.backgroundTintList = ColorStateList.valueOf(dotColor)
        }

        holder.itemView.setOnClickListener(
            if (matchesFilter) View.OnClickListener { onClick(item) } else null
        )
    }

    override fun getItemCount(): Int = items.size
}