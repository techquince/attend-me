package com.techquince.payrolladmin.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.techquince.payrolladmin.R
import com.techquince.payrolladmin.databinding.ItemStaffMemberBinding
import com.techquince.payrolladmin.model.StaffMemberModel

class StaffAdapter(
    private var staffList: List<StaffMemberModel>,
    private val onStaffClick: (StaffMemberModel) -> Unit
) : RecyclerView.Adapter<StaffAdapter.StaffViewHolder>() {

    inner class StaffViewHolder(val binding: ItemStaffMemberBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): StaffViewHolder {
        val binding = ItemStaffMemberBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return StaffViewHolder(binding)
    }

    override fun onBindViewHolder(holder: StaffViewHolder, position: Int) {
        val item = staffList[position]
        val context = holder.itemView.context

        holder.binding.tvStaffName.text = item.name
        holder.binding.tvStaffRole.text = "${item.designation} • ${item.department}"
        holder.binding.tvEmpIdAndBranch.text = "${item.empId}  •  ${item.branchName}"

        if (item.isActive) {
            holder.binding.tvStaffStatus.text = "Active"
            holder.binding.tvStaffStatus.setTextColor(
                ContextCompat.getColor(context, R.color.status_present)
            )
        } else {
            holder.binding.tvStaffStatus.text = "Inactive"
            holder.binding.tvStaffStatus.setTextColor(
                ContextCompat.getColor(context, R.color.status_absent)
            )
        }

        val faceLabel = when (item.faceStatus) {
            "APPROVED" -> "Face: Approved"
            "PENDING" -> "Face: Pending Approval"
            else -> "Face: Not Registered"
        }
        val faceColor = when (item.faceStatus) {
            "APPROVED" -> R.color.status_present
            "PENDING" -> R.color.leave_pending
            else -> R.color.text_secondary
        }
        holder.binding.tvFaceStatus.text = faceLabel
        holder.binding.tvFaceStatus.setTextColor(ContextCompat.getColor(context, faceColor))

        val kycCount = (if (item.hasAadhaar) 1 else 0) + (if (item.hasPan) 1 else 0)
        holder.binding.tvKycStatus.text = if (kycCount == 2) "KYC: Done" else "KYC: $kycCount/2"
        holder.binding.tvKycStatus.setTextColor(
            ContextCompat.getColor(
                context,
                if (kycCount == 2) R.color.status_present else R.color.leave_pending
            )
        )

        holder.itemView.setOnClickListener {
            onStaffClick(item)
        }
    }

    override fun getItemCount(): Int = staffList.size

    fun updateList(newList: List<StaffMemberModel>) {
        staffList = newList
        notifyDataSetChanged()
    }
}