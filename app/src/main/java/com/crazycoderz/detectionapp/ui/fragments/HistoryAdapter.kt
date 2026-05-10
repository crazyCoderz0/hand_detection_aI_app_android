package com.crazycoderz.detectionapp.ui.fragments

import android.net.Uri
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.crazycoderz.detectionapp.databinding.ItemHistorySessionBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class HistoryAdapter(
    private val onClick: (HistoryCaptureItem) -> Unit
) : ListAdapter<HistoryCaptureItem, HistoryAdapter.ViewHolder>(DiffCallback) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        return ViewHolder(
            ItemHistorySessionBinding.inflate(LayoutInflater.from(parent.context), parent, false),
            onClick
        )
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class ViewHolder(
        private val binding: ItemHistorySessionBinding,
        private val onClick: (HistoryCaptureItem) -> Unit
    ) : RecyclerView.ViewHolder(binding.root) {
        private val formatter = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())

        fun bind(item: HistoryCaptureItem) {
            if (item.imagePath.isNotBlank()) {
                binding.ivThumbnail.setImageURI(Uri.parse(item.imagePath))
            } else {
                binding.ivThumbnail.setImageDrawable(null)
            }
            binding.tvTitle.text = "${item.handType.name} hand - ${item.matchStatus}"
            binding.tvSubtitle.text = item.address
            binding.tvMeta.text = buildString {
                append(formatter.format(Date(item.timestamp)))
                append("\nBlur ${"%.1f".format(item.blurScore)} | Brightness ${"%.1f".format(item.brightnessScore)}")
                append("\nGPS ${item.latitude ?: "-"}, ${item.longitude ?: "-"}")
            }
            binding.root.setOnClickListener { onClick(item) }
        }
    }

    companion object DiffCallback : DiffUtil.ItemCallback<HistoryCaptureItem>() {
        override fun areItemsTheSame(oldItem: HistoryCaptureItem, newItem: HistoryCaptureItem): Boolean {
            return oldItem.sessionId == newItem.sessionId
        }

        override fun areContentsTheSame(oldItem: HistoryCaptureItem, newItem: HistoryCaptureItem): Boolean {
            return oldItem == newItem
        }
    }
}
