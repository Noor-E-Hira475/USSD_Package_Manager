package com.example.ussdpackagemanager.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.ussdpackagemanager.R
import com.example.ussdpackagemanager.data.local.NetworkEntity
import com.example.ussdpackagemanager.databinding.ItemNetworkBinding

/**
 * RecyclerView ListAdapter for displaying telecom networks in a grid.
 * Binds the first letter of the network to a square avatar and name below.
 */
class NetworkAdapter(
    private val onItemClick: (NetworkEntity) -> Unit,
    private val onEditClick: (NetworkEntity) -> Unit,
    private val onDeleteClick: (NetworkEntity) -> Unit
) : ListAdapter<NetworkEntity, NetworkAdapter.NetworkViewHolder>(NetworkDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): NetworkViewHolder {
        val binding = ItemNetworkBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return NetworkViewHolder(binding)
    }

    override fun onBindViewHolder(holder: NetworkViewHolder, position: Int) {
        val item = getItem(position)
        holder.bind(item)
    }

    inner class NetworkViewHolder(
        private val binding: ItemNetworkBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: NetworkEntity) {
            binding.textNetworkName.text = item.name

            // Set the first letter of the network name in the avatar
            binding.textAvatarLetter.text = if (item.name.trim().isNotEmpty()) {
                item.name.trim().substring(0, 1).uppercase()
            } else {
                itemView.context.getString(R.string.fallback_avatar_letter)
            }

            // Set up click listeners for action buttons
            binding.btnEdit.setOnClickListener { onEditClick(item) }
            binding.btnDelete.setOnClickListener { onDeleteClick(item) }
            binding.cardNetwork.setOnClickListener { onItemClick(item) }
        }
    }

    class NetworkDiffCallback : DiffUtil.ItemCallback<NetworkEntity>() {
        override fun areItemsTheSame(oldItem: NetworkEntity, newItem: NetworkEntity): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: NetworkEntity, newItem: NetworkEntity): Boolean {
            return oldItem == newItem
        }
    }
}
