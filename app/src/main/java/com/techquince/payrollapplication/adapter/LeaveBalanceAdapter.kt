package com.techquince.payrollapplication.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.techquince.payrollapplication.R
import com.techquince.payrollapplication.model.LeaveBalanceItem
import java.util.Locale

class LeaveBalanceAdapter(
    private val items: List<LeaveBalanceItem>
) : RecyclerView.Adapter<LeaveBalanceAdapter.BalanceViewHolder>() {

    class BalanceViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvCode: TextView = view.findViewById(R.id.tvLeaveCodeBadge)
        val tvUsed: TextView = view.findViewById(R.id.tvLeaveUsed)
        val tvTotal: TextView = view.findViewById(R.id.tvLeaveTotal)
        val tvAvailable: TextView = view.findViewById(R.id.tvLeaveAvailable)
        val tvName: TextView = view.findViewById(R.id.tvLeaveTypeName)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): BalanceViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_leave_balance, parent, false)
        return BalanceViewHolder(view)
    }

    override fun onBindViewHolder(holder: BalanceViewHolder, position: Int) {
        val item = items[position]
        val context = holder.itemView.context

        holder.tvCode.text = item.code
        holder.tvCode.setTextColor(ContextCompat.getColor(context, item.colorResId))
        holder.tvAvailable.text = String.format(Locale.getDefault(), "%04.1f", item.available)
        holder.tvName.text = item.name
        if (item.total > 0) {
            val used = (item.total - item.available).coerceAtLeast(0.0)
            holder.tvTotal.text = "/ ${item.total.toInt()}"
            holder.tvUsed.text = String.format(Locale.getDefault(), "%.1f used", used)
        } else {
            holder.tvTotal.text = "days"
            holder.tvUsed.text = "Unpaid"
        }
    }

    override fun getItemCount(): Int = items.size
}