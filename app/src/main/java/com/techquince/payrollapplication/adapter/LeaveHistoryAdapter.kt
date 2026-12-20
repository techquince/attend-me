package com.techquince.payrollapplication.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.techquince.payrollapplication.R
import com.techquince.payrollapplication.model.LeaveApprovalStatus
import com.techquince.payrollapplication.model.LeaveRequestItem

class LeaveHistoryAdapter(
    private val items: List<LeaveRequestItem>,
    private val onCancelClick: (LeaveRequestItem) -> Unit
) : RecyclerView.Adapter<LeaveHistoryAdapter.LeaveViewHolder>() {

    class LeaveViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvType: TextView = view.findViewById(R.id.tvHistoryLeaveType)
        val tvStatus: TextView = view.findViewById(R.id.tvHistoryLeaveStatus)
        val tvDates: TextView = view.findViewById(R.id.tvHistoryLeaveDates)
        val tvReason: TextView = view.findViewById(R.id.tvHistoryLeaveReason)
        val tvAppliedOn: TextView = view.findViewById(R.id.tvHistoryAppliedOn)
        val btnCancel: TextView = view.findViewById(R.id.btnCancelLeave)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): LeaveViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_leave_history, parent, false)
        return LeaveViewHolder(view)
    }

    override fun onBindViewHolder(holder: LeaveViewHolder, position: Int) {
        val item = items[position]
        val context = holder.itemView.context

        holder.tvType.text = item.leaveType
        holder.tvDates.text = "${item.dateRange}  •  ${item.daysCountText}"
        holder.tvReason.text = item.reason
        holder.tvAppliedOn.text = "Applied on ${item.appliedOn}"

        val (statusLabel, colorResId) = when (item.status) {
            LeaveApprovalStatus.PENDING -> "Pending" to R.color.leave_pending
            LeaveApprovalStatus.APPROVED -> "Approved" to R.color.leave_approved
            LeaveApprovalStatus.REJECTED -> "Rejected" to R.color.leave_rejected
            LeaveApprovalStatus.CANCELLED -> "Cancelled" to R.color.leave_cancelled
        }

        holder.tvStatus.text = statusLabel
        holder.tvStatus.setTextColor(ContextCompat.getColor(context, colorResId))

        // Show Cancel Request button ONLY when status is PENDING (as per PRD)
        if (item.status == LeaveApprovalStatus.PENDING) {
            holder.btnCancel.visibility = View.VISIBLE
            holder.btnCancel.setOnClickListener { onCancelClick(item) }
        } else {
            holder.btnCancel.visibility = View.GONE
            holder.btnCancel.setOnClickListener(null)
        }
    }

    override fun getItemCount(): Int = items.size
}