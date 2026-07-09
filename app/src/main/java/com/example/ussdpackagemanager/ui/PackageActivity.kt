package com.example.ussdpackagemanager.ui

import android.content.Intent
import android.net.Uri
import android.view.LayoutInflater
import android.view.MenuItem
import android.view.View
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.widget.PopupMenu
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.ussdpackagemanager.R
import com.example.ussdpackagemanager.base.BaseActivity
import com.example.ussdpackagemanager.data.local.AppDatabase
import com.example.ussdpackagemanager.data.local.CategoryDao
import com.example.ussdpackagemanager.data.local.CategoryEntity
import com.example.ussdpackagemanager.data.local.PackageDao
import com.example.ussdpackagemanager.data.local.PackageEntity
import com.example.ussdpackagemanager.databinding.ActivityPackageBinding
import com.example.ussdpackagemanager.databinding.DialogAddCategoryBinding
import com.example.ussdpackagemanager.databinding.DialogAddPackageBinding
import com.example.ussdpackagemanager.databinding.DialogEnterPhoneBinding
import com.example.ussdpackagemanager.databinding.DialogConfirmPurchaseBinding
import com.example.ussdpackagemanager.utils.showToast
import com.example.ussdpackagemanager.utils.gone
import com.example.ussdpackagemanager.utils.visible
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Activity for displaying and managing network-specific categories (in a horizontal layout)
 * and their associated packages (in a vertical list).
 * Generates USSD codes and redirects the user to the system dialer application.
 */
class PackageActivity : BaseActivity<ActivityPackageBinding>(ActivityPackageBinding::inflate) {

    private lateinit var db: AppDatabase
    private lateinit var categoryDao: CategoryDao
    private lateinit var packageDao: PackageDao

    private lateinit var categoryAdapter: CategoryHorizontalAdapter
    private lateinit var packageAdapter: PackageAdapter

    private var networkId: Long = -1L
    private var networkName: String = ""

    // The programmatic "All" category
    private val allCategory by lazy {
        CategoryEntity(
            id = -1L,
            networkId = networkId,
            name = "All",
            code = "",
            displayOrder = 0
        )
    }

    private var selectedCategory: CategoryEntity? = null
    private var dbCategories: List<CategoryEntity> = emptyList()

    companion object {
        const val EXTRA_NETWORK_ID = "extra_network_id"
        const val EXTRA_NETWORK_NAME = "extra_network_name"
    }

    override fun initViews() {
        // Retrieve intent extras
        networkId = intent.getLongExtra(EXTRA_NETWORK_ID, -1L)
        networkName = intent.getStringExtra(EXTRA_NETWORK_NAME) ?: ""

        if (networkId == -1L) {
            showToast("Invalid network selected")
            finish()
            return
        }

        // Set up the toolbar with back/up navigation enabled
        setupToolbar(binding.toolbarLayout.toolbar, getString(R.string.packages_title), showUpButton = true)

        // Initialize Room Database and DAOs
        db = AppDatabase.getDatabase(this)
        categoryDao = db.categoryDao()
        packageDao = db.packageDao()

        // Set default category to "All" initially
        selectedCategory = allCategory

        setupAdapters()
        setupListeners()
        loadCategoriesAndPackages()
    }

    private fun setupAdapters() {
        // Horizontal Categories Adapter
        categoryAdapter = CategoryHorizontalAdapter(
            onItemClick = { category ->
                selectedCategory = category
                updateAddPackageButtonVisibility()
                loadPackages()
            },
            onItemLongClick = { category, anchorView ->
                showCategoryPopupMenu(category, anchorView)
            }
        )
        binding.recyclerCategories.apply {
            layoutManager = LinearLayoutManager(this@PackageActivity, LinearLayoutManager.HORIZONTAL, false)
            adapter = categoryAdapter
        }

        // Vertical Packages Adapter
        packageAdapter = PackageAdapter(
            onItemClick = { pkg ->
                showEnterPhoneDialog(pkg)
            },
            onItemLongClick = { pkg, anchorView ->
                showPackagePopupMenu(pkg, anchorView)
            }
        )
        binding.recyclerPackages.apply {
            layoutManager = LinearLayoutManager(this@PackageActivity)
            adapter = packageAdapter
        }
    }

    private fun setupListeners() {
        binding.btnAddCategory.setOnClickListener {
            showCategoryAddOrEditDialog(null)
        }

        binding.fabAddPackage.setOnClickListener {
            val currentCat = selectedCategory
            if (currentCat == null || currentCat.id == -1L) {
                showToast("Please select a specific category to add a package")
            } else {
                showPackageAddOrEditDialog(null)
            }
        }
    }

    private fun updateAddPackageButtonVisibility() {
        if (selectedCategory?.id == -1L) {
            binding.fabAddPackage.gone()
        } else {
            binding.fabAddPackage.visible()
        }
    }

    /**
     * Loads the categories list, prepopulating with defaults if empty,
     * then refreshes the packages list.
     */
    private fun loadCategoriesAndPackages() {
        lifecycleScope.launch(Dispatchers.IO) {
            var categoryList = categoryDao.getCategoriesForNetwork(networkId)
            if (categoryList.isEmpty()) {
                val normalizedName = networkName.trim().lowercase()
                val defaults = when {
                    normalizedName.contains("zong") -> listOf(
                        CategoryEntity(networkId = networkId, name = "Monthly", code = "310", displayOrder = 1),
                        CategoryEntity(networkId = networkId, name = "Weekly", code = "240", displayOrder = 2)
                    )
                    normalizedName.contains("telenor") -> listOf(
                        CategoryEntity(networkId = networkId, name = "Monthly", code = "712", displayOrder = 1),
                        CategoryEntity(networkId = networkId, name = "Weekly", code = "345", displayOrder = 2)
                    )
                    normalizedName.contains("ufone") -> listOf(
                        CategoryEntity(networkId = networkId, name = "Monthly", code = "3", displayOrder = 1),
                        CategoryEntity(networkId = networkId, name = "Weekly", code = "4", displayOrder = 2)
                    )
                    normalizedName.contains("jazz") -> listOf(
                        CategoryEntity(networkId = networkId, name = "Monthly", code = "117", displayOrder = 1),
                        CategoryEntity(networkId = networkId, name = "Weekly", code = "223", displayOrder = 2)
                    )
                    else -> listOf(
                        CategoryEntity(networkId = networkId, name = "Monthly", code = "100", displayOrder = 1),
                        CategoryEntity(networkId = networkId, name = "Weekly", code = "200", displayOrder = 2)
                    )
                }
                categoryDao.insertCategories(defaults)
                categoryList = categoryDao.getCategoriesForNetwork(networkId)
            }

            dbCategories = categoryList

            // Build categories map for package adapter category badges
            val categoriesMap = categoryList.associateBy { it.id }

            // Prepend "All" dummy category to the adapter list
            val fullCategoryList = listOf(allCategory) + categoryList

            withContext(Dispatchers.Main) {
                packageAdapter.setCategoriesMap(categoriesMap)
                categoryAdapter.submitList(fullCategoryList) {
                    // Update index if category list changes
                    val currentIndex = fullCategoryList.indexOfFirst { it.id == selectedCategory?.id }
                    if (currentIndex != -1) {
                        categoryAdapter.setSelectedPosition(currentIndex)
                    } else {
                        selectedCategory = allCategory
                        categoryAdapter.setSelectedPosition(0)
                        updateAddPackageButtonVisibility()
                    }
                    loadPackages()
                }
            }
        }
    }

    /**
     * Loads packages for the currently selected category.
     */
    private fun loadPackages() {
        val currentCat = selectedCategory ?: return
        lifecycleScope.launch(Dispatchers.IO) {
            val packages = if (currentCat.id == -1L) {
                packageDao.getPackagesForNetwork(networkId)
            } else {
                packageDao.getPackagesForCategory(currentCat.id)
            }

            withContext(Dispatchers.Main) {
                packageAdapter.setAllCategorySelected(currentCat.id == -1L)
                packageAdapter.submitList(packages) {
                    if (packages.isEmpty()) {
                        binding.layoutEmptyState.visible()
                        binding.recyclerPackages.gone()
                    } else {
                        binding.layoutEmptyState.gone()
                        binding.recyclerPackages.visible()
                    }
                }
            }
        }
    }

    /**
     * Displays popup menu options (Edit, Delete) for a category.
     */
    private fun showCategoryPopupMenu(category: CategoryEntity, anchorView: View) {
        val popup = PopupMenu(this, anchorView)
        popup.menuInflater.inflate(R.menu.menu_item_actions, popup.menu)
        popup.setOnMenuItemClickListener { menuItem ->
            when (menuItem.itemId) {
                R.id.action_edit -> {
                    showCategoryAddOrEditDialog(category)
                    true
                }
                R.id.action_delete -> {
                    showCategoryDeleteConfirmationDialog(category)
                    true
                }
                else -> false
            }
        }
        popup.show()
    }

    /**
     * Confirms deletion of a category and cascades to packages, re-indexing remaining categories.
     */
    private fun showCategoryDeleteConfirmationDialog(category: CategoryEntity) {
        AlertDialog.Builder(this)
            .setTitle(R.string.delete_category_confirm_title)
            .setMessage(getString(R.string.delete_category_confirm_msg, category.name))
            .setPositiveButton(R.string.delete) { dialog, _ ->
                lifecycleScope.launch(Dispatchers.IO) {
                    // Re-index remaining categories order sequences to prevent gaps
                    val remaining = categoryDao.getCategoriesForNetwork(networkId).filter { it.id != category.id }
                    val reindexedList = remaining.mapIndexed { index, cat ->
                        cat.copy(displayOrder = index + 1)
                    }

                    // Delete the category (which cascade deletes associated packages in database)
                    categoryDao.deleteCategory(category)
                    categoryDao.insertCategories(reindexedList)

                    withContext(Dispatchers.Main) {
                        dialog.dismiss()
                        showToast(getString(R.string.category_deleted, category.name))
                        loadCategoriesAndPackages()
                    }
                }
            }
            .setNegativeButton(R.string.cancel) { dialog, _ ->
                dialog.dismiss()
            }
            .show()
    }

    /**
     * Dialog to Add or Edit a Category.
     */
    private fun showCategoryAddOrEditDialog(categoryToEdit: CategoryEntity?) {
        val dialogBinding = DialogAddCategoryBinding.inflate(LayoutInflater.from(this))
        val dialog = AlertDialog.Builder(this)
            .setView(dialogBinding.root)
            .setCancelable(true)
            .create()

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
                    val updated = categoryToEdit.copy(name = name, code = code)
                    categoryDao.updateCategory(updated)
                } else {
                    // Generate sequence displayOrder (e.g. 1, 2, 3...)
                    val nextOrder = dbCategories.size + 1
                    val newCategory = CategoryEntity(
                        networkId = networkId,
                        name = name,
                        code = code,
                        displayOrder = nextOrder
                    )
                    categoryDao.insertCategory(newCategory)
                }

                withContext(Dispatchers.Main) {
                    dialog.dismiss()
                    val message = if (categoryToEdit != null) {
                        getString(R.string.category_updated)
                    } else {
                        getString(R.string.category_added)
                    }
                    showToast(message)
                    loadCategoriesAndPackages()
                }
            }
        }
        dialog.show()
    }

    /**
     * Displays popup menu options (Edit, Delete) for a Package.
     */
    private fun showPackagePopupMenu(pkg: PackageEntity, anchorView: View) {
        val popup = PopupMenu(this, anchorView)
        popup.menuInflater.inflate(R.menu.menu_item_actions, popup.menu)
        popup.setOnMenuItemClickListener { menuItem ->
            when (menuItem.itemId) {
                R.id.action_edit -> {
                    showPackageAddOrEditDialog(pkg)
                    true
                }
                R.id.action_delete -> {
                    showPackageDeleteConfirmationDialog(pkg)
                    true
                }
                else -> false
            }
        }
        popup.show()
    }

    /**
     * Confirms deletion of a package, re-indexing remaining packages in that category.
     */
    private fun showPackageDeleteConfirmationDialog(pkg: PackageEntity) {
        AlertDialog.Builder(this)
            .setTitle(R.string.delete_package_confirm_title)
            .setMessage(R.string.delete_package_confirm_msg)
            .setPositiveButton(R.string.delete) { dialog, _ ->
                lifecycleScope.launch(Dispatchers.IO) {
                    // Re-index remaining packages displayOrder
                    val remaining = packageDao.getPackagesForCategory(pkg.categoryId).filter { it.id != pkg.id }
                    val reindexedList = remaining.mapIndexed { index, p ->
                        p.copy(displayOrder = index + 1)
                    }

                    packageDao.deletePackage(pkg)
                    packageDao.insertPackages(reindexedList)

                    withContext(Dispatchers.Main) {
                        dialog.dismiss()
                        showToast(R.string.package_deleted)
                        loadPackages()
                    }
                }
            }
            .setNegativeButton(R.string.cancel) { dialog, _ ->
                dialog.dismiss()
            }
            .show()
    }

    /**
     * Dialog to Add or Edit a Package.
     */
    private fun showPackageAddOrEditDialog(packageToEdit: PackageEntity?) {
        val dialogBinding = DialogAddPackageBinding.inflate(LayoutInflater.from(this))
        val dialog = AlertDialog.Builder(this)
            .setView(dialogBinding.root)
            .setCancelable(true)
            .create()

        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        if (packageToEdit != null) {
            dialogBinding.textDialogTitle.text = getString(R.string.edit_package)
            dialogBinding.editPackageName.setText(packageToEdit.name)
            dialogBinding.btnAction.text = getString(R.string.save)
        } else {
            dialogBinding.textDialogTitle.text = getString(R.string.add_package)
            dialogBinding.btnAction.text = getString(R.string.add)
        }

        dialogBinding.btnCancel.setOnClickListener {
            dialog.dismiss()
        }

        dialogBinding.btnAction.setOnClickListener {
            val name = dialogBinding.editPackageName.text.toString().trim()
            if (name.isEmpty()) {
                dialogBinding.inputLayoutPackageName.error = getString(R.string.error_empty_package_name)
                return@setOnClickListener
            } else {
                dialogBinding.inputLayoutPackageName.error = null
            }

            val catId = selectedCategory?.id ?: -1L
            if (catId == -1L) {
                showToast("Please select a specific category to add packages.")
                dialog.dismiss()
                return@setOnClickListener
            }

            lifecycleScope.launch(Dispatchers.IO) {
                if (packageToEdit != null) {
                    val updated = packageToEdit.copy(name = name)
                    packageDao.updatePackage(updated)
                } else {
                    val currentList = packageDao.getPackagesForCategory(catId)
                    val nextOrder = currentList.size + 1
                    val newPkg = PackageEntity(
                        categoryId = catId,
                        name = name,
                        displayOrder = nextOrder
                    )
                    packageDao.insertPackage(newPkg)
                }

                withContext(Dispatchers.Main) {
                    dialog.dismiss()
                    val message = if (packageToEdit != null) {
                        getString(R.string.package_updated)
                    } else {
                        getString(R.string.package_added)
                    }
                    showToast(message)
                    loadPackages()
                }
            }
        }
        dialog.show()
    }

    /**
     * step 1 of purchase flow: Dialog asking user to enter phone number.
     */
    private fun showEnterPhoneDialog(pkg: PackageEntity) {
        val dialogBinding = DialogEnterPhoneBinding.inflate(LayoutInflater.from(this))
        val dialog = AlertDialog.Builder(this)
            .setView(dialogBinding.root)
            .setCancelable(true)
            .create()

        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        dialogBinding.btnCancel.setOnClickListener {
            dialog.dismiss()
        }

        dialogBinding.btnNext.setOnClickListener {
            val phone = dialogBinding.editPhone.text.toString().trim()
            if (phone.isEmpty()) {
                dialogBinding.inputLayoutPhone.error = getString(R.string.error_empty_phone)
                return@setOnClickListener
            } else {
                dialogBinding.inputLayoutPhone.error = null
            }

            dialog.dismiss()
            // Proceed to Confirmation dialog
            showConfirmPurchaseDialog(pkg, phone)
        }

        dialog.show()
    }

    /**
     * step 2 of purchase flow: Dialog showing complete purchase details and generated USSD code.
     */
    private fun showConfirmPurchaseDialog(pkg: PackageEntity, phone: String) {
        val dialogBinding = DialogConfirmPurchaseBinding.inflate(LayoutInflater.from(this))
        val dialog = AlertDialog.Builder(this)
            .setView(dialogBinding.root)
            .setCancelable(true)
            .create()

        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        // Load details asynchronously
        lifecycleScope.launch(Dispatchers.IO) {
            val category = categoryDao.getCategoriesForNetwork(networkId).firstOrNull { it.id == pkg.categoryId }
            if (category == null) {
                withContext(Dispatchers.Main) {
                    showToast("Error retrieving category details")
                    dialog.dismiss()
                }
                return@launch
            }

            // Clean USSD prefix code (e.g. "310", not containing any surrounding * or #)
            val cleanCode = category.code.trim().replace("*", "").replace("#", "")
            val ussdCode = "*${cleanCode}*${category.displayOrder}*${pkg.displayOrder}*${phone}#"

            withContext(Dispatchers.Main) {
                dialogBinding.textConfirmNetwork.text = networkName
                dialogBinding.textConfirmCategory.text = category.name
                dialogBinding.textConfirmPackage.text = pkg.name
                dialogBinding.textConfirmPhone.text = phone
                dialogBinding.textConfirmUssd.text = ussdCode

                dialogBinding.btnCancel.setOnClickListener {
                    dialog.dismiss()
                }

                dialogBinding.btnConfirm.setOnClickListener {
                    dialog.dismiss()
                    launchDialer(ussdCode)
                }
            }
        }

        dialog.show()
    }

    /**
     * Prefills the generated USSD code in system dialer and sends user to dialer app.
     */
    private fun launchDialer(ussdCode: String) {
        try {
            // Encode the * and # characters so they populate correctly on the dialer
            val encodedUssd = Uri.encode(ussdCode)
            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$encodedUssd"))
            startActivity(intent)
        } catch (e: Exception) {
            showToast("Failed to open phone dialer")
        }
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            onBackPressedDispatcher.onBackPressed()
            return true
        }
        return super.onOptionsItemSelected(item)
    }
}
