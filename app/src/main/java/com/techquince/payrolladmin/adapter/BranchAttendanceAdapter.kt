package com.techquince.payrolladmin.adapter

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.techquince.payrolladmin.R
import com.techquince.payrolladmin.databinding.ItemBranchAttendanceBinding
import com.techquince.payrolladmin.model.BranchAttendanceModel

class BranchAttendanceAdapter(
    private var list: List<BranchAttendanceModel>
) : RecyclerView.Adapter<BranchAttendanceAdapter.BranchViewHolder>() {

    inner class BranchViewHolder(val binding: ItemBranchAttendanceBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): BranchViewHolder {
        val binding = ItemBranchAttendanceBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return BranchViewHolder(binding)
    }

    override fun onBindViewHolder(holder: BranchViewHolder, position: Int) {
        val item = list[position]
        val context = holder.itemView.context

        holder.binding.tvBranchName.text = item.branchName
        holder.binding.tvStaffRatio.text = "${item.presentCount} / ${item.totalCount} Present"
        holder.binding.progressAttendance.progress = item.percentage
        holder.binding.tvAttendancePercent.text = "${item.percentage}%"

        val statusColor = when {
            item.percentage >= 85 -> ContextCompat.getColor(context, R.color.status_present)
            item.percentage >= 70 -> ContextCompat.getColor(context, R.color.status_late_arrival)
            else -> ContextCompat.getColor(context, R.color.status_absent)
        }
        holder.binding.tvAttendancePercent.setTextColor(statusColor)
        holder.binding.progressAttendance.progressTintList = ColorStateList.valueOf(statusColor)
    }

    override fun getItemCount(): Int = list.size

    fun updateData(newList: List<BranchAttendanceModel>) {
        list = newList
        notifyDataSetChanged()
    }
}