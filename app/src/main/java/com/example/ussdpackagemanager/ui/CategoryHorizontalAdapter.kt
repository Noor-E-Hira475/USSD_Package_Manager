package com.example.ussdpackagemanager.ui

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.ussdpackagemanager.R
import com.example.ussdpackagemanager.data.local.CategoryEntity
import com.example.ussdpackagemanager.databinding.ItemCategoryHorizontalBinding

/**
 * ListAdapter for horizontal categories tab items.
 * Highlights the active category and supports long-click actions.
 */
class CategoryHorizontalAdapter(
    private val onItemClick: (CategoryEntity) -> Unit,
    private val onItemLongClick: (CategoryEntity, View) -> Unit
) : ListAdapter<CategoryEntity, CategoryHorizontalAdapter.CategoryViewHolder>(CategoryDiffCallback()) {

    private var selectedPosition = 0

    fun getSelectedPosition(): Int = selectedPosition

    fun setSelectedPosition(position: Int) {
        val oldPos = selectedPosition
        selectedPosition = position
        notifyItemChanged(oldPos)
        notifyItemChanged(selectedPosition)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CategoryViewHolder {
        val binding = ItemCategoryHorizontalBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return CategoryViewHolder(binding)
    }

    override fun onBindViewHolder(holder: CategoryViewHolder, position: Int) {
        val item = getItem(position)
        holder.bind(item, position == selectedPosition)
    }

    inner class CategoryViewHolder(
        val binding: ItemCategoryHorizontalBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: CategoryEntity, isSelected: Boolean) {
            val context = itemView.context
            binding.textCategoryName.text = item.name

            if (isSelected) {
                // Highlighting active tab
                binding.cardCategory.setCardBackgroundColor(
                    ColorStateList.valueOf(ContextCompat.getColor(context, R.color.colorPrimary))
                )
                binding.cardCategory.strokeWidth = 0
                binding.textCategoryName.setTextColor(ContextCompat.getColor(context, R.color.white))
            } else {
                // Dimming inactive tab
                binding.cardCategory.setCardBackgroundColor(
                    ColorStateList.valueOf(ContextCompat.getColor(context, R.color.colorSurface))
                )
                binding.cardCategory.strokeWidth = 1
                binding.cardCategory.strokeColor = ContextCompat.getColor(context, R.color.colorCardBorder)
                binding.textCategoryName.setTextColor(ContextCompat.getColor(context, R.color.colorTextPrimary))
            }

            binding.cardCategory.setOnClickListener {
                val currentPos = bindingAdapterPosition
                if (currentPos != RecyclerView.NO_POSITION && currentPos != selectedPosition) {
                    val oldPos = selectedPosition
                    selectedPosition = currentPos
                    notifyItemChanged(oldPos)
                    notifyItemChanged(selectedPosition)
                    onItemClick(item)
                }
            }

            binding.cardCategory.setOnLongClickListener {
                val currentPos = bindingAdapterPosition
                if (currentPos != RecyclerView.NO_POSITION && item.id != -1L) {
                    onItemLongClick(item, binding.cardCategory)
                    true
                } else {
                    false
                }
            }
        }
    }

    class CategoryDiffCallback : DiffUtil.ItemCallback<CategoryEntity>() {
        override fun areItemsTheSame(oldItem: CategoryEntity, newItem: CategoryEntity): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: CategoryEntity, newItem: CategoryEntity): Boolean {
            return oldItem == newItem
        }
    }
}
