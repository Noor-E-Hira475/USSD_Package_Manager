package com.example.ussdpackagemanager.ui

import android.view.LayoutInflater
import android.view.MenuItem
import androidx.appcompat.app.AlertDialog
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import com.example.ussdpackagemanager.R
import com.example.ussdpackagemanager.base.BaseActivity
import com.example.ussdpackagemanager.data.local.AppDatabase
import com.example.ussdpackagemanager.data.local.CategoryDao
import com.example.ussdpackagemanager.data.local.CategoryEntity
import com.example.ussdpackagemanager.databinding.ActivityCategoryBinding
import com.example.ussdpackagemanager.databinding.DialogAddCategoryBinding
import com.example.ussdpackagemanager.utils.showToast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Activity for displaying the 2-column grid of package categories for a selected network.
 */
class CategoryActivity : BaseActivity<ActivityCategoryBinding>(ActivityCategoryBinding::inflate) {

    private lateinit var db: AppDatabase
    private lateinit var categoryDao: CategoryDao
    private lateinit var adapter: CategoryAdapter
    private var networkId: Long = -1L
    private var networkName: String = ""

    companion object {
        const val EXTRA_NETWORK_ID = "extra_network_id"
        const val EXTRA_NETWORK_NAME = "extra_network_name"
    }

    override fun initViews() {
        // Retrieve intent extras
        networkId = intent.getLongExtra(EXTRA_NETWORK_ID, -1L)
        networkName = intent.getStringExtra(EXTRA_NETWORK_NAME) ?: ""

        // Set up the toolbar from BaseActivity, enabling the back navigation button
        setupToolbar(binding.toolbarLayout.toolbar, getString(R.string.category_title), showUpButton = true)

        // Initialize Room Database and DAO
        db = AppDatabase.getDatabase(this)
        categoryDao = db.categoryDao()

        setupRecyclerView()
        setupListeners()
        loadCategories()
    }

    private fun setupRecyclerView() {
        adapter = CategoryAdapter(
            onItemClick = { category ->
                // For now, show a toast. Later this opens the Packages Activity
                showToast("Clicked: ${category.name} (${category.code})")
            },
            onEditClick = { category ->
                showAddOrEditDialog(category)
            },
            onDeleteClick = { category ->
                showDeleteConfirmationDialog(category)
            }
        )

        binding.recyclerCategories.apply {
            layoutManager = GridLayoutManager(this@CategoryActivity, 2)
            adapter = this@CategoryActivity.adapter
        }
    }

    private fun setupListeners() {
        binding.fabAddCategory.setOnClickListener {
            showAddOrEditDialog(null)
        }
    }

    /**
     * Loads categories from the database for the current network.
     * Prepopulates with "Monthly" and "Weekly" defaults if none exist.
     */
    private fun loadCategories() {
        if (networkId == -1L) {
            showToast("Invalid network selected")
            finish()
            return
        }

        lifecycleScope.launch(Dispatchers.IO) {
            var categoryList = categoryDao.getCategoriesForNetwork(networkId)
            if (categoryList.isEmpty()) {
                val normalizedName = networkName.trim().lowercase()
                val defaults = when {
                    normalizedName.contains("zong") -> listOf(
                        CategoryEntity(networkId = networkId, name = "Monthly", code = "*310*", displayOrder = 1),
                        CategoryEntity(networkId = networkId, name = "Weekly", code = "*240*", displayOrder = 2)
                    )
                    normalizedName.contains("telenor") -> listOf(
                        CategoryEntity(networkId = networkId, name = "Monthly", code = "*712*", displayOrder = 1),
                        CategoryEntity(networkId = networkId, name = "Weekly", code = "*345*", displayOrder = 2)
                    )
                    normalizedName.contains("ufone") -> listOf(
                        CategoryEntity(networkId = networkId, name = "Monthly", code = "*3*", displayOrder = 1),
                        CategoryEntity(networkId = networkId, name = "Weekly", code = "*4*", displayOrder = 2)
                    )
                    normalizedName.contains("jazz") -> listOf(
                        CategoryEntity(networkId = networkId, name = "Monthly", code = "*117*", displayOrder = 1),
                        CategoryEntity(networkId = networkId, name = "Weekly", code = "*223*", displayOrder = 2)
                    )
                    else -> listOf(
                        CategoryEntity(networkId = networkId, name = "Monthly", code = "*100*", displayOrder = 1),
                        CategoryEntity(networkId = networkId, name = "Weekly", code = "*200*", displayOrder = 2)
                    )
                }
                categoryDao.insertCategories(defaults)
                categoryList = categoryDao.getCategoriesForNetwork(networkId)
            }
            withContext(Dispatchers.Main) {
                adapter.submitList(categoryList)
            }
        }
    }

    /**
     * Displays a dialog for adding a new category or editing an existing one.
     */
    private fun showAddOrEditDialog(categoryToEdit: CategoryEntity?) {
        val dialogBinding = DialogAddCategoryBinding.inflate(LayoutInflater.from(this))
        val dialogBuilder = AlertDialog.Builder(this)
            .setView(dialogBinding.root)
            .setCancelable(true)

        val dialog = dialogBuilder.create()
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        if (categoryToEdit != null) {
            dialogBinding.textDialogTitle.text = getString(R.string.edit_category)
            dialogBinding.editCategoryName.setText(categoryToEdit.name)
            dialogBinding.editCategoryCode.setText(categoryToEdit.code)
            dialogBinding.btnAction.text = getString(R.string.save)
        } else {
            dialogBinding.textDialogTitle.text = getString(R.string.add_category)
            dialogBinding.btnAction.text = getString(R.string.add)
        }

        dialogBinding.btnCancel.setOnClickListener {
            dialog.dismiss()
        }

        dialogBinding.btnAction.setOnClickListener {
            val name = dialogBinding.editCategoryName.text.toString().trim()
            val code = dialogBinding.editCategoryCode.text.toString().trim()

            if (name.isEmpty()) {
                dialogBinding.inputLayoutCategoryName.error = getString(R.string.error_empty_category_name)
                return@setOnClickListener
            } else {
                dialogBinding.inputLayoutCategoryName.error = null
            }

            if (code.isEmpty()) {
                dialogBinding.inputLayoutCategoryCode.error = getString(R.string.error_empty_code)
                return@setOnClickListener
            } else {
                dialogBinding.inputLayoutCategoryCode.error = null
            }

            lifecycleScope.launch(Dispatchers.IO) {
                if (categoryToEdit != null) {
                    val updatedCategory = categoryToEdit.copy(name = name, code = code)
                    categoryDao.updateCategory(updatedCategory)
                } else {
                    val currentList = categoryDao.getCategoriesForNetwork(networkId)
                    val nextOrder = currentList.size + 1
                    val newCategory = CategoryEntity(
                        networkId = networkId,
                        name = name,
                        code = code,
                        displayOrder = nextOrder
                    )
                    categoryDao.insertCategory(newCategory)
                }

                val updatedList = categoryDao.getCategoriesForNetwork(networkId)
                withContext(Dispatchers.Main) {
                    adapter.submitList(updatedList)
                    dialog.dismiss()
                    val message = if (categoryToEdit != null) {
                        getString(R.string.category_updated)
                    } else {
                        getString(R.string.category_added)
                    }
                    showToast(message)
                }
            }
        }

        dialog.show()
    }

    /**
     * Confirms deletion of a category and re-adjusts sequence numbers.
     */
    private fun showDeleteConfirmationDialog(category: CategoryEntity) {
        AlertDialog.Builder(this)
            .setTitle(R.string.delete_category_confirm_title)
            .setMessage(getString(R.string.delete_category_confirm_msg, category.name))
            .setPositiveButton(R.string.delete) { dialog, _ ->
                lifecycleScope.launch(Dispatchers.IO) {
                    // Re-index remaining categories displayOrder
                    val remaining = categoryDao.getCategoriesForNetwork(networkId).filter { it.id != category.id }
                    val reindexedList = remaining.mapIndexed { index, cat ->
                        cat.copy(displayOrder = index + 1)
                    }

                    // Delete the category and save the re-indexed list
                    categoryDao.deleteCategory(category)
                    categoryDao.insertCategories(reindexedList)

                    val updatedList = categoryDao.getCategoriesForNetwork(networkId)
                    withContext(Dispatchers.Main) {
                        adapter.submitList(updatedList)
                        dialog.dismiss()
                        showToast(getString(R.string.category_deleted, category.name))
                    }
                }
            }
            .setNegativeButton(R.string.cancel) { dialog, _ ->
                dialog.dismiss()
            }
            .show()
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            onBackPressedDispatcher.onBackPressed()
            return true
        }
        return super.onOptionsItemSelected(item)
    }
}
