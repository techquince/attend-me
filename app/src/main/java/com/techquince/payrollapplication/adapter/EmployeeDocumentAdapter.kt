package com.techquince.payrollapplication.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.techquince.payrollapplication.R
import com.techquince.payrollapplication.databinding.ItemEmployeeDocumentBinding
import com.techquince.payrollapplication.model.EmployeeDocumentItem

class EmployeeDocumentAdapter(
    private val onDocumentAction: (EmployeeDocumentItem) -> Unit
) : RecyclerView.Adapter<EmployeeDocumentAdapter.DocumentViewHolder>() {

    private val items = mutableListOf<EmployeeDocumentItem>()

    fun submitList(newItems: List<EmployeeDocumentItem>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DocumentViewHolder {
        val binding = ItemEmployeeDocumentBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return DocumentViewHolder(binding)
    }

    override fun onBindViewHolder(holder: DocumentViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    inner class DocumentViewHolder(
        private val binding: ItemEmployeeDocumentBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: EmployeeDocumentItem) {
            val context = binding.root.context
            binding.tvDocumentTitle.text = item.title
            binding.tvDocumentMeta.text = "${item.maskedReference}  •  ${item.fileMeta}"
            binding.tvDocumentStatus.text = item.status

            val statusColor = if (item.status.equals("Verified", ignoreCase = true)) {
                R.color.leave_approved
            } else {
                R.color.leave_pending
            }
            binding.tvDocumentStatus.setTextColor(ContextCompat.getColor(context, statusColor))

            binding.btnDownloadDocument.setOnClickListener {
                onDocumentAction(item)
            }
            binding.root.setOnClickListener {
                onDocumentAction(item)
            }
        }
    }
}