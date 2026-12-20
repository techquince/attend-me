package com.techquince.payrolladmin.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.techquince.payrolladmin.R
import com.techquince.payrolladmin.databinding.ItemPayrollEmployeeBinding
import com.techquince.payrolladmin.model.PayrollRecordModel
import java.text.NumberFormat
import java.util.Locale

class PayrollAdapter(
    private var items: List<PayrollRecordModel>,
    private val onActionClick: (PayrollRecordModel) -> Unit
) : RecyclerView.Adapter<PayrollAdapter.PayrollViewHolder>() {

    private val currencyFormat = NumberFormat.getIntegerInstance(Locale("en", "IN"))
    private var currentTabFilter: String = "ALL"

    fun updateList(newList: List<PayrollRecordModel>, statusFilter: String = "ALL") {
        items = newList
        currentTabFilter = statusFilter
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PayrollViewHolder {
        val binding = ItemPayrollEmployeeBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return PayrollViewHolder(binding)
    }

    override fun onBindViewHolder(holder: PayrollViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    inner class PayrollViewHolder(
        private val binding: ItemPayrollEmployeeBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: PayrollRecordModel) {
            val ctx = binding.root.context
            binding.tvPayEmpName.text = item.empName
            binding.tvPayEmpMeta.text = "${item.empId} • ${item.branchName} • ${item.designation}"

            binding.tvPayGross.text = "₹${currencyFormat.format(item.grossSalary)}"
            val totalDed = item.lopDeduction + item.deductionAmount
            binding.tvPayDeduction.text = "-₹${currencyFormat.format(totalDed)}"
            binding.tvPayBonus.text = "+₹${currencyFormat.format(item.bonusAmount)}"

            binding.tvPayAttendanceInfo.text =
                "Present: ${item.presentDays}/${item.totalWorkingDays} days • Net Pay"
            binding.tvPayNetAmount.text = "₹${currencyFormat.format(item.netPayable)}"


            if (currentTabFilter == "ALL") {
                binding.tvPayStatusBadge.visibility = View.VISIBLE
                if (item.status == "PAID") {
                    binding.tvPayStatusBadge.text = "• PAID"
                    binding.tvPayStatusBadge.setTextColor(
                        ContextCompat.getColor(ctx, R.color.status_present)
                    )
                } else {
                    binding.tvPayStatusBadge.text = "• DRAFT"
                    binding.tvPayStatusBadge.setTextColor(
                        ContextCompat.getColor(ctx, R.color.brand_primary)
                    )
                }
            } else {
                binding.tvPayStatusBadge.visibility = View.GONE
            }


            if (item.status == "PAID") {
                binding.tvPayActionLabel.text = "View Payslip"
                binding.ivPayActionIcon.visibility = View.GONE
            } else {
                binding.tvPayActionLabel.text = "Adjust Salary"
                binding.ivPayActionIcon.visibility = View.VISIBLE
            }

            binding.btnPayActionRow.setOnClickListener { onActionClick(item) }
            binding.root.setOnClickListener { onActionClick(item) }
        }
    }
}