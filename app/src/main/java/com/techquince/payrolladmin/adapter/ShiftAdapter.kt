package com.techquince.payrolladmin.adapter

import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.techquince.payrolladmin.R
import com.techquince.payrolladmin.database.ShiftEntity
import com.techquince.payrolladmin.databinding.ItemShiftListBinding

class ShiftAdapter(
    private val onShiftClick: (ShiftEntity) -> Unit
) : RecyclerView.Adapter<ShiftAdapter.ShiftViewHolder>() {

    private var items: List<ShiftEntity> = emptyList()

    fun submitList(newList: List<ShiftEntity>) {
        items = newList
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ShiftViewHolder {
        val binding = ItemShiftListBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ShiftViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ShiftViewHolder, position: Int) {
        holder.bind(items[position], position, items.size)
    }

    override fun getItemCount(): Int = items.size

    inner class ShiftViewHolder(
        private val binding: ItemShiftListBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: ShiftEntity, position: Int, totalCount: Int) {
            val ctx = binding.root.context

            binding.tvShiftName.text = item.shiftName
            binding.tvShiftTiming.text = "${item.startTime} – ${item.endTime}"

            binding.tvShiftGraceLine.text = if (item.graceMinutes == 0) {
                "Grace Period: No Grace (0 mins)"
            } else {
                "Grace Period: ${item.graceMinutes} mins"
            }

            binding.tvShiftHoursLine.text =
                "Full Day: ${item.fullDayHours} hrs  •  Half Day: ${item.halfDayHours} hrs"

            val isFirst = (position == 0)
            val isLast = (position == totalCount - 1)


            val r = 12f * ctx.resources.displayMetrics.density
            val topRadius = if (isFirst) r else 0f
            val bottomRadius = if (isLast) r else 0f


            val bgDrawable = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                setColor(ContextCompat.getColor(ctx, R.color.bg_card))
                cornerRadii = floatArrayOf(
                    topRadius, topRadius,       // Top-Left
                    topRadius, topRadius,       // Top-Right
                    bottomRadius, bottomRadius, // Bottom-Right
                    bottomRadius, bottomRadius  // Bottom-Left
                )
            }
            binding.rootShiftItem.background = bgDrawable

            binding.dividerShift.visibility = if (!isLast) View.VISIBLE else View.GONE

            binding.ivShiftMore.setOnClickListener { onShiftClick(item) }
        }
    }
}