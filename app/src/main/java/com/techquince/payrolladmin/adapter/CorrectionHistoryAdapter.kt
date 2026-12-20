package com.techquince.payrolladmin.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.techquince.payrolladmin.R
import com.techquince.payrolladmin.databinding.ItemCorrectionHistoryCardBinding
import com.techquince.payrolladmin.model.RegularisationRequestModel
import com.techquince.payrolladmin.utils.AttendanceRepository

class CorrectionHistoryAdapter(
    private var items: List<RegularisationRequestModel>,
    private val currentAdminRole: String,
    private val onApproveClick: (RegularisationRequestModel) -> Unit,
    private val onRejectClick: (RegularisationRequestModel) -> Unit
) : RecyclerView.Adapter<CorrectionHistoryAdapter.HistViewHolder>() {

    inner class HistViewHolder(val binding: ItemCorrectionHistoryCardBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): HistViewHolder {
        val binding = ItemCorrectionHistoryCardBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return HistViewHolder(binding)
    }

    override fun onBindViewHolder(holder: HistViewHolder, position: Int) {
        val item = items[position]
        val context = holder.itemView.context

        with(holder.binding) {
            tvHistEmpName.text = item.empName
            tvHistDateBadge.text = item.dateStr.take(6)
            tvHistMeta.text = "${item.requestType} • ${item.branchName}"
            tvHistTimeComparison.text = "${item.requestedTime} (Was ${item.originalTime})"
            tvHistReason.text = "Reason: ${item.reason}"

            when (item.status) {
                "APPROVED" -> {
                    layoutHistActionRow.visibility = View.GONE
                    layoutHistStatusFooter.visibility = View.VISIBLE
                    tvHistBottomStatus.text = "Approved"
                    tvHistBottomStatus.setTextColor(ContextCompat.getColor(context, R.color.status_present))
                    tvHistAuditFooter.text = item.actionByText.removePrefix("Approved ").trim()
                }
                "REJECTED" -> {
                    layoutHistActionRow.visibility = View.GONE
                    layoutHistStatusFooter.visibility = View.VISIBLE
                    tvHistBottomStatus.text = "Rejected"
                    tvHistBottomStatus.setTextColor(ContextCompat.getColor(context, R.color.status_absent))
                    tvHistAuditFooter.text = item.actionByText.removePrefix("Rejected ").trim()
                }
                else -> {
                    val canApprove = AttendanceRepository.canCurrentUserApprove(currentAdminRole, item)
                    if (canApprove) {
                        layoutHistActionRow.visibility = View.VISIBLE
                        layoutHistStatusFooter.visibility = View.GONE
                    } else {
                        layoutHistActionRow.visibility = View.GONE
                        layoutHistStatusFooter.visibility = View.VISIBLE
                        tvHistBottomStatus.text = "Pending"
                        tvHistBottomStatus.setTextColor(0xFFD97706.toInt())
                        tvHistAuditFooter.text = if (item.requesterRole == "HR_ADMIN") {
                            "Awaiting Owner Approval"
                        } else {
                            "Awaiting HR / Owner Approval"
                        }
                    }
                }
            }

            tvHistApprove.setOnClickListener { onApproveClick(item) }
            tvHistReject.setOnClickListener { onRejectClick(item) }
        }
    }

    override fun getItemCount(): Int = items.size

    fun updateList(newList: List<RegularisationRequestModel>) {
        items = newList
        notifyDataSetChanged()
    }
}