package com.techquince.payrollapplication.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.techquince.payrollapplication.R
import com.techquince.payrollapplication.databinding.ItemLanguageBinding
import com.techquince.payrollapplication.model.LanguageModel

class LanguageAdapter(
    private val languages: List<LanguageModel>,
    private var selectedCode: String,
    private val onLanguageSelected: (LanguageModel) -> Unit
) : RecyclerView.Adapter<LanguageAdapter.LanguageViewHolder>() {

    inner class LanguageViewHolder(val binding: ItemLanguageBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): LanguageViewHolder {
        val binding = ItemLanguageBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return LanguageViewHolder(binding)
    }

    override fun onBindViewHolder(holder: LanguageViewHolder, position: Int) {
        val item = languages[position]
        val isSelected = item.code == selectedCode

        holder.binding.apply {
            tvLangName.text = item.name

            rootLanguageItem.setBackgroundResource(
                if (isSelected) R.drawable.bg_lang_selected else R.drawable.bg_lang_unselected
            )

            rootLanguageItem.setOnClickListener {
                if (selectedCode != item.code) {
                    selectedCode = item.code
                    notifyDataSetChanged()
                    onLanguageSelected(item)
                }
            }
        }
    }

    override fun getItemCount(): Int = languages.size
}