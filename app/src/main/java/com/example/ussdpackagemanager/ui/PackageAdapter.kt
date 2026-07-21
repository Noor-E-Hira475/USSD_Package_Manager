package com.example.ussdpackagemanager.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.ussdpackagemanager.R
import com.example.ussdpackagemanager.data.local.CategoryEntity
import com.example.ussdpackagemanager.data.local.PackageEntity
import com.example.ussdpackagemanager.databinding.ItemPackageBinding
import com.example.ussdpackagemanager.utils.colorStateList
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
                val context = itemView.context
                if (category != null) {
                    binding.textCategoryTagName.text = category.name
                    val colorRes = getCategoryColorRes(category.name)
                    binding.viewCategoryColor.backgroundTintList = context.colorStateList(colorRes)
                } else {
                    binding.textCategoryTagName.text = context.getString(R.string.category_unknown)
                    binding.viewCategoryColor.backgroundTintList = context.colorStateList(R.color.colorCategoryUnknown)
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
    private fun getCategoryColorRes(categoryName: String): Int {
        return when (categoryName.lowercase().trim()) {
            "monthly" -> R.color.colorCategoryMonthly
            "weekly" -> R.color.colorCategoryWeekly
            "daily" -> R.color.colorCategoryDaily
            else -> {
                val colors = listOf(
                    R.color.colorCategoryPurple,
                    R.color.colorCategoryTeal,
                    R.color.colorCategoryPink,
                    R.color.colorCategoryBrown,
                    R.color.colorCategoryDeepPurple
                )
                val hash = abs(categoryName.hashCode())
                colors[hash % colors.size]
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
