package com.example.ussdpackagemanager.ui

import android.content.res.ColorStateList
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.ussdpackagemanager.data.local.CategoryEntity
import com.example.ussdpackagemanager.data.local.PackageEntity
import com.example.ussdpackagemanager.databinding.ItemPackageBinding
import kotlin.math.abs

/**
 * ListAdapter for displaying packages.
 * Automatically displays a category tag with a colored circle when in the "All" view.
 */
class PackageAdapter(
    private val onItemClick: (PackageEntity) -> Unit,
    private val onItemLongClick: (PackageEntity, View) -> Unit
) : ListAdapter<PackageEntity, PackageAdapter.PackageViewHolder>(PackageDiffCallback()) {

    private var isAllCategorySelected = false
    private var categoriesMap = emptyMap<Long, CategoryEntity>()

    fun setAllCategorySelected(enabled: Boolean) {
        isAllCategorySelected = enabled
        notifyDataSetChanged()
    }

    fun setCategoriesMap(map: Map<Long, CategoryEntity>) {
        categoriesMap = map
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PackageViewHolder {
        val binding = ItemPackageBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return PackageViewHolder(binding)
    }

    override fun onBindViewHolder(holder: PackageViewHolder, position: Int) {
        val item = getItem(position)
        holder.bind(item)
    }

    inner class PackageViewHolder(
        private val binding: ItemPackageBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: PackageEntity) {
            // Displays: "1. 100 GB, 2000 minutes"
            binding.textPackageName.text = "${item.displayOrder}. ${item.name}"

            if (isAllCategorySelected) {
                binding.layoutCategoryBadge.visibility = View.VISIBLE
                val category = categoriesMap[item.categoryId]
                if (category != null) {
                    binding.textCategoryTagName.text = category.name
                    val color = getCategoryColor(category.name)
                    binding.viewCategoryColor.backgroundTintList = ColorStateList.valueOf(color)
                } else {
                    binding.textCategoryTagName.text = "Unknown"
                    binding.viewCategoryColor.backgroundTintList = ColorStateList.valueOf(Color.GRAY)
                }
            } else {
                binding.layoutCategoryBadge.visibility = View.GONE
            }

            binding.cardPackage.setOnClickListener { onItemClick(item) }

            binding.cardPackage.setOnLongClickListener {
                onItemLongClick(item, binding.cardPackage)
                true
            }
        }
    }

    /**
     * Determines color for category indicators.
     * Hardcoded defaults (Blue, Orange, Green) are mapped, and dynamic colors are generated for custom names.
     */
    private fun getCategoryColor(categoryName: String): Int {
        return when (categoryName.lowercase().trim()) {
            "monthly" -> Color.parseColor("#1E88E5") // Blue
            "weekly" -> Color.parseColor("#FF9800")  // Orange
            "daily" -> Color.parseColor("#4CAF50")   // Green
            else -> {
                val colors = listOf(
                    "#9C27B0", // Purple
                    "#009688", // Teal
                    "#E91E63", // Pink
                    "#795548", // Brown
                    "#673AB7"  // Deep Purple
                )
                val hash = abs(categoryName.hashCode())
                Color.parseColor(colors[hash % colors.size])
            }
        }
    }

    class PackageDiffCallback : DiffUtil.ItemCallback<PackageEntity>() {
        override fun areItemsTheSame(oldItem: PackageEntity, newItem: PackageEntity): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: PackageEntity, newItem: PackageEntity): Boolean {
            return oldItem == newItem
        }
    }
}
