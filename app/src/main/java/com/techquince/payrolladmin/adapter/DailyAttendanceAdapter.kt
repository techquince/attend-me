package com.techquince.payrolladmin.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.techquince.payrolladmin.R
import com.techquince.payrolladmin.databinding.ItemDailyAttendanceCardBinding
import com.techquince.payrolladmin.model.DailyAttendanceModel
import java.util.Locale

class DailyAttendanceAdapter(
    private var items: List<DailyAttendanceModel>,
    private val canEditAttendance: Boolean,
    private val onEditClick: (DailyAttendanceModel) -> Unit
) : RecyclerView.Adapter<DailyAttendanceAdapter.AttViewHolder>() {

    inner class AttViewHolder(val binding: ItemDailyAttendanceCardBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AttViewHolder {
        val binding = ItemDailyAttendanceCardBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return AttViewHolder(binding)
    }

    override fun onBindViewHolder(holder: AttViewHolder, position: Int) {
        val item = items[position]
        val context = holder.itemView.context

        with(holder.binding) {
            tvAttEmpName.text = item.empName
            tvAttEmpMeta.text = "${item.empId} • ${item.department} • ${item.branchName}"
            tvAttPunchTimes.text = "Punch-In: ${item.punchInTime}  •  Punch-Out: ${item.punchOutTime}"

            when (item.status) {
                "PRESENT" -> {
                    tvAttStatusBadge.text = "Present"
                    tvAttStatusBadge.setTextColor(ContextCompat.getColor(context, R.color.status_present))
                }
                "LATE" -> {
                    tvAttStatusBadge.text = "Late (${item.lateMinutes}m)"
                    tvAttStatusBadge.setTextColor(0xFFD97706.toInt())
                }
                "HALF_DAY" -> {
                    tvAttStatusBadge.text = "Half-Day"
                    tvAttStatusBadge.setTextColor(0xFFD97706.toInt())
                }
                "ON_LEAVE" -> {
                    tvAttStatusBadge.text = "On Leave"
                    tvAttStatusBadge.setTextColor(ContextCompat.getColor(context, R.color.brand_primary))
                }
                else -> {
                    tvAttStatusBadge.text = "Absent"
                    tvAttStatusBadge.setTextColor(ContextCompat.getColor(context, R.color.status_absent))
                }
            }


            val distanceLabel = if (item.distanceMeters >= 1000) {
                String.format(Locale.ENGLISH, "%.1f km", item.distanceMeters / 1000.0)
            } else {
                "${item.distanceMeters}m"
            }

            if (item.status == "ABSENT") {
                if (item.distanceMeters > 0) {
                    tvAttVerificationBadge.text = "Punch Blocked • Outside Office ($distanceLabel away)"
                    tvAttVerificationBadge.setTextColor(ContextCompat.getColor(context, R.color.status_absent))
                } else {
                    tvAttVerificationBadge.text = "No Punch Recorded"
                    tvAttVerificationBadge.setTextColor(ContextCompat.getColor(context, R.color.text_secondary))
                }
            } else if (item.status == "ON_LEAVE") {
                tvAttVerificationBadge.text = "Approved Leave"
                tvAttVerificationBadge.setTextColor(ContextCompat.getColor(context, R.color.brand_primary))
            } else if (!item.isInsideGeofence) {
                tvAttVerificationBadge.text = "Field / Outside Office ($distanceLabel away)"
                tvAttVerificationBadge.setTextColor(0xFFD97706.toInt())
            } else {
                tvAttVerificationBadge.text = "Face Verified • Inside Office ($distanceLabel)"
                tvAttVerificationBadge.setTextColor(ContextCompat.getColor(context, R.color.status_present))
            }

            val showAudit = item.isManuallyEdited
            tvAttAuditTag.visibility = if (showAudit) View.VISIBLE else View.INVISIBLE
            if (showAudit) {
                tvAttAuditTag.text = item.editedByNote.ifEmpty { "Edited by Admin" }
            }

            btnAttEditPill.visibility = if (canEditAttendance) View.VISIBLE else View.GONE

            val showFooter = canEditAttendance || showAudit
            dividerAttBottom.visibility = if (showFooter) View.VISIBLE else View.GONE
            layoutAttFooterRow.visibility = if (showFooter) View.VISIBLE else View.GONE


            if (canEditAttendance) {
                btnAttEditPill.setOnClickListener { onEditClick(item) }
                root.setOnClickListener { onEditClick(item) }
            } else {
                btnAttEditPill.setOnClickListener(null)
                root.setOnClickListener(null)
                root.isClickable = false
            }
        }
    }

    override fun getItemCount(): Int = items.size

    fun updateList(newList: List<DailyAttendanceModel>) {
        items = newList
        notifyDataSetChanged()
    }
}