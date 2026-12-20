package com.techquince.payrolladmin.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.techquince.payrolladmin.databinding.ItemPendingCorrectionCardBinding
import com.techquince.payrolladmin.model.RegularisationRequestModel
import com.techquince.payrolladmin.utils.AttendanceRepository

class PendingCorrectionHorizontalAdapter(
    private var items: List<RegularisationRequestModel>,
    private val currentAdminRole: String,
    private val onCardClick: (RegularisationRequestModel) -> Unit,
    private val onApproveClick: (RegularisationRequestModel) -> Unit,
    private val onRejectClick: (RegularisationRequestModel) -> Unit
) : RecyclerView.Adapter<PendingCorrectionHorizontalAdapter.ReqViewHolder>() {

    inner class ReqViewHolder(val binding: ItemPendingCorrectionCardBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ReqViewHolder {
        val binding = ItemPendingCorrectionCardBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )

        val screenWidth = parent.context.resources.displayMetrics.widthPixels
        val layoutParams = RecyclerView.LayoutParams(
            (screenWidth * 0.82).toInt(),
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        layoutParams.marginEnd = (12 * parent.context.resources.displayMetrics.density).toInt()
        binding.root.layoutParams = layoutParams
        return ReqViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ReqViewHolder, position: Int) {
        val item = items[position]
        val context = holder.itemView.context
        val density = context.resources.displayMetrics.density
        val screenWidth = context.resources.displayMetrics.widthPixels

        val cardWidth = if (items.size == 1) {
            screenWidth - (32 * density).toInt()
        } else {
            (screenWidth * 0.82).toInt()
        }
        val params = RecyclerView.LayoutParams(cardWidth, ViewGroup.LayoutParams.WRAP_CONTENT)
        params.marginEnd = if (items.size == 1) 0 else (12 * density).toInt()
        holder.binding.root.layoutParams = params

        with(holder.binding) {
            tvReqEmpName.text = item.empName
            tvReqDateBadge.text = item.dateStr.take(6)
            tvReqSubInfo.text = "${item.requestType} • ${item.branchName}"
            tvReqRequestedTime.text = item.requestedTime
            tvReqReason.text = "Reason: ${item.reason}"

            val canApprove = AttendanceRepository.canCurrentUserApprove(currentAdminRole, item)
            if (canApprove) {
                layoutReqActionButtons.visibility = View.VISIBLE
                tvReqSelfApprovalLock.visibility = View.GONE
            } else {
                layoutReqActionButtons.visibility = View.GONE
                tvReqSelfApprovalLock.visibility = View.VISIBLE
                tvReqSelfApprovalLock.text = if (item.requesterRole == "HR_ADMIN") {
                    "Awaiting Owner Approval"
                } else {
                    "Awaiting HR / Owner Approval"
                }
            }

            root.setOnClickListener { onCardClick(item) }
            tvActionApprove.setOnClickListener { onApproveClick(item) }
            tvActionReject.setOnClickListener { onRejectClick(item) }
        }
    }
    override fun getItemCount(): Int = items.size

    fun updateList(newList: List<RegularisationRequestModel>) {
        items = newList
        notifyDataSetChanged()
    }
}