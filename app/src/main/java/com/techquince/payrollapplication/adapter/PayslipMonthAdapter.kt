package com.techquince.payrollapplication.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.techquince.payrollapplication.databinding.ItemPayslipMonthBinding
import com.techquince.payrollapplication.model.PayslipModel
import java.text.NumberFormat
import java.util.Locale

class PayslipMonthAdapter(
    private val items: List<PayslipModel>,
    private val onItemClick: (PayslipModel) -> Unit
) : RecyclerView.Adapter<PayslipMonthAdapter.PayslipViewHolder>() {

    inner class PayslipViewHolder(val binding: ItemPayslipMonthBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PayslipViewHolder {
        val binding = ItemPayslipMonthBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return PayslipViewHolder(binding)
    }

    override fun onBindViewHolder(holder: PayslipViewHolder, position: Int) {
        val item = items[position]
        val b = holder.binding

        b.tvMonthLabel.text = item.monthLabel
        b.tvPayPeriod.text = item.payPeriod
        b.tvNetAmount.text = formatRupees(item.netSalary)
        b.viewDivider.visibility = if (position == items.lastIndex) View.GONE else View.VISIBLE

        b.root.setOnClickListener { onItemClick(item) }
    }

    override fun getItemCount(): Int = items.size

    private fun formatRupees(amount: Int): String {
        val formatter = NumberFormat.getNumberInstance(Locale("en", "IN"))
        return "₹${formatter.format(amount)}"
    }
}