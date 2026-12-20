package com.techquince.payrolladmin.utils

import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import com.techquince.payrolladmin.R
import com.techquince.payrolladmin.databinding.DialogHrmsCustomBinding
import com.techquince.payrolladmin.databinding.ItemDialogOptionBinding

data class DialogOptionItem(
    val label: String,
    val isDestructive: Boolean = false
)

object HrmsDialogHelper {

    private fun createBaseDialog(context: Context): Pair<Dialog, DialogHrmsCustomBinding> {
        val dialog = Dialog(context)
        val binding = DialogHrmsCustomBinding.inflate(LayoutInflater.from(context))
        dialog.setContentView(binding.root)
        dialog.window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setLayout(
                (context.resources.displayMetrics.widthPixels * 0.90).toInt(),
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }
        return dialog to binding
    }

    // 1. Clean Option Selector Dialog (e.g. View / Pin / Delete, or Branch Picker)
    fun showOptionsDialog(
        context: Context,
        title: String,
        options: List<DialogOptionItem>,
        onOptionSelected: (Int) -> Unit
    ) {
        val (dialog, binding) = createBaseDialog(context)

        binding.tvDialogBadge.visibility = View.GONE
        binding.scrollDialogMessage.visibility = View.GONE
        binding.tvDialogTitle.text = title

        binding.containerDialogOptions.visibility = View.VISIBLE
        options.forEachIndexed { index, option ->
            val rowBinding = ItemDialogOptionBinding.inflate(
                LayoutInflater.from(context),
                binding.containerDialogOptions,
                false
            )
            rowBinding.tvOptionLabel.text = option.label
            if (option.isDestructive) {
                rowBinding.tvOptionLabel.setTextColor(
                    ContextCompat.getColor(context, R.color.status_absent)
                )
            }
            rowBinding.root.setOnClickListener {
                dialog.dismiss()
                onOptionSelected(index)
            }
            binding.containerDialogOptions.addView(rowBinding.root)
        }

        binding.btnDialogPositive.text = "Close"
        binding.btnDialogPositive.setOnClickListener { dialog.dismiss() }

        dialog.show()
    }

    // 2. Clean Reader / Info Dialog (e.g. Full Announcement Message)
    fun showInfoDialog(
        context: Context,
        title: String,
        message: String,
        badgeText: String? = null,
        buttonText: String = "Got It"
    ) {
        val (dialog, binding) = createBaseDialog(context)

        if (!badgeText.isNullOrEmpty()) {
            binding.tvDialogBadge.visibility = View.VISIBLE
            binding.tvDialogBadge.text = badgeText
        } else {
            binding.tvDialogBadge.visibility = View.GONE
        }

        binding.tvDialogTitle.text = title
        binding.scrollDialogMessage.visibility = View.VISIBLE
        binding.tvDialogMessage.text = message

        binding.btnDialogPositive.text = buttonText
        binding.btnDialogPositive.setOnClickListener { dialog.dismiss() }

        dialog.show()
    }

    // 3. Clean Confirmation Dialog (e.g. Delete Notice, Logout, Revoke Admin)
    fun showConfirmDialog(
        context: Context,
        title: String,
        message: String,
        confirmText: String = "Confirm",
        cancelText: String = "Cancel",
        isDestructive: Boolean = false,
        onConfirm: () -> Unit
    ) {
        val (dialog, binding) = createBaseDialog(context)

        binding.tvDialogBadge.visibility = View.GONE
        binding.tvDialogTitle.text = title
        binding.scrollDialogMessage.visibility = View.VISIBLE
        binding.tvDialogMessage.text = message

        binding.btnDialogNegative.visibility = View.VISIBLE
        binding.btnDialogNegative.text = cancelText
        binding.btnDialogNegative.setOnClickListener { dialog.dismiss() }

        binding.btnDialogPositive.text = confirmText
        if (isDestructive) {
            binding.btnDialogPositive.setTextColor(
                ContextCompat.getColor(context, R.color.status_absent)
            )
        }
        binding.btnDialogPositive.setOnClickListener {
            dialog.dismiss()
            onConfirm()
        }

        dialog.show()
    }
}