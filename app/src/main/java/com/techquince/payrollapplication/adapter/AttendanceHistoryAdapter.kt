package com.techquince.payrollapplication.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.techquince.payrollapplication.R
import com.techquince.payrollapplication.model.CalendarDayCell
import com.techquince.payrollapplication.model.DayStatus

class AttendanceHistoryAdapter(
    private val items: List<CalendarDayCell>,
    private val onItemClick: (CalendarDayCell) -> Unit
) : RecyclerView.Adapter<AttendanceHistoryAdapter.HistoryViewHolder>() {

    class HistoryViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        //val viewIndicator: View = view.findViewById(R.id.viewHistoryIndicator)
        val tvDate: TextView = view.findViewById(R.id.tvHistoryDate)
        val tvSummary: TextView = view.findViewById(R.id.tvHistoryPunchSummary)
        val tvBadge: TextView = view.findViewById(R.id.tvHistoryStatusBadge)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): HistoryViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_attendance_history, parent, false)
        return HistoryViewHolder(view)
    }

    override fun onBindViewHolder(holder: HistoryViewHolder, position: Int) {
        val item = items[position]
        val context = holder.itemView.context

        holder.tvDate.text = item.dateLabel
        holder.tvSummary.text = "In: ${item.punchIn}  •  Out: ${item.punchOut}  •  ${item.workingHrs}"

        val (label, colorResId) = getStatusLabelAndColorRes(item.status)
        val resolvedColor = ContextCompat.getColor(context, colorResId)

        holder.tvBadge.text = label
        holder.tvBadge.setTextColor(resolvedColor)
        //holder.viewIndicator.setBackgroundColor(resolvedColor)

        holder.itemView.setOnClickListener { onItemClick(item) }
    }

    override fun getItemCount(): Int = items.size

    companion object {
        fun getStatusLabelAndColorRes(status: DayStatus): Pair<String, Int> {
            return when (status) {
                DayStatus.PRESENT -> "Present" to R.color.status_present
                DayStatus.ABSENT -> "Absent" to R.color.status_absent
                DayStatus.HALF_DAY -> "Half Day" to R.color.status_half_day
                DayStatus.PAID_LEAVE -> "Paid Leave" to R.color.status_paid_leave
                DayStatus.UNPAID_LEAVE -> "Unpaid Leave" to R.color.status_unpaid_leave
                DayStatus.WEEKLY_OFF -> "Weekly Off" to R.color.status_weekly_off
                DayStatus.PUBLIC_HOLIDAY -> "Public Holiday" to R.color.status_public_holiday
                DayStatus.LATE_ARRIVAL -> "Late Arrival" to R.color.status_late_arrival
                DayStatus.EARLY_DEPARTURE -> "Early Exit" to R.color.status_early_departure
                DayStatus.PENDING_REGULARISATION -> "Pending Reg." to R.color.status_pending_reg
                DayStatus.HOLIDAY_WORKING -> "Holiday Work" to R.color.status_holiday_working
                else -> "Upcoming" to R.color.status_upcoming
            }
        }
    }
}