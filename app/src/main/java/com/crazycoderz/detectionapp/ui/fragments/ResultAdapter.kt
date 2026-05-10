package com.crazycoderz.detectionapp.ui.fragments

import android.net.Uri
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.crazycoderz.detectionapp.databinding.ItemCapturedImageBinding

data class CapturedImage(
    val uri: Uri,
    val label: String
)

class ResultAdapter : ListAdapter<CapturedImage, ResultAdapter.ViewHolder>(DiffCallback) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        return ViewHolder(
            ItemCapturedImageBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false
            )
        )
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class ViewHolder(private val binding: ItemCapturedImageBinding) :
        RecyclerView.ViewHolder(binding.root) {
        fun bind(item: CapturedImage) {
            binding.ivCaptured.setImageURI(item.uri)
            binding.tvLabel.text = item.label
        }
    }

    companion object DiffCallback : DiffUtil.ItemCallback<CapturedImage>() {
        override fun areItemsTheSame(oldItem: CapturedImage, newItem: CapturedImage): Boolean {
            return oldItem.uri == newItem.uri
        }

        override fun areContentsTheSame(oldItem: CapturedImage, newItem: CapturedImage): Boolean {
            return oldItem == newItem
        }
    }
}
