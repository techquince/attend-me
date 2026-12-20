package com.techquince.payrollapplication.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.techquince.payrollapplication.databinding.ItemNotificationBinding
import com.techquince.payrollapplication.model.NotificationModel

class NotificationAdapter(
    private val items: List<NotificationModel>,
    private val onItemClick: (NotificationModel) -> Unit
) : RecyclerView.Adapter<NotificationAdapter.NotifViewHolder>() {

    inner class NotifViewHolder(val binding: ItemNotificationBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): NotifViewHolder {
        val binding = ItemNotificationBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return NotifViewHolder(binding)
    }

    override fun onBindViewHolder(holder: NotifViewHolder, position: Int) {
        val item = items[position]
        val b = holder.binding

        b.tvNotifTitle.text = item.title
        b.tvNotifMessage.text = item.message
        b.tvNotifTime.text = item.timeText
        b.viewUnreadDot.visibility = if (item.isRead) View.GONE else View.VISIBLE
        b.viewDivider.visibility = if (position == items.lastIndex) View.GONE else View.VISIBLE

        b.root.setOnClickListener { onItemClick(item) }
    }

    override fun getItemCount(): Int = items.size
}