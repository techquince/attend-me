package com.techquince.payrollapplication.utils

import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import com.techquince.payrollapplication.databinding.DialogAlertBoxBinding

object AppCustomDialog {

    fun show(
        context: Context,
        title: String,
        message: String,
        positiveText: String = "OK",
        negativeText: String? = null,
        onPositiveClick: (() -> Unit)? = null,
        onNegativeClick: (() -> Unit)? = null
    ) {
        val dialog = Dialog(context)
        val binding = DialogAlertBoxBinding.inflate(LayoutInflater.from(context))
        dialog.setContentView(binding.root)
        dialog.setCancelable(true)

        dialog.window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setLayout(
                (context.resources.displayMetrics.widthPixels * 0.88).toInt(),
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }

        binding.tvDialogTitle.text = title
        binding.tvDialogMessage.text = message
        binding.btnDialogPositive.text = positiveText

        if (!negativeText.isNullOrBlank()) {
            binding.btnDialogNegative.visibility = View.VISIBLE
            binding.btnDialogNegative.text = negativeText
            binding.btnDialogNegative.setOnClickListener {
                dialog.dismiss()
                onNegativeClick?.invoke()
            }
        } else {
            binding.btnDialogNegative.visibility = View.GONE
        }

        binding.btnDialogPositive.setOnClickListener {
            dialog.dismiss()
            onPositiveClick?.invoke()
        }

        dialog.show()
    }
}