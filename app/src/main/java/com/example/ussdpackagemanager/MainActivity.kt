package com.example.ussdpackagemanager

import android.view.LayoutInflater
import androidx.appcompat.app.AlertDialog
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import com.example.ussdpackagemanager.base.BaseActivity
import com.example.ussdpackagemanager.data.local.AppDatabase
import com.example.ussdpackagemanager.data.local.NetworkDao
import com.example.ussdpackagemanager.data.local.NetworkEntity
import com.example.ussdpackagemanager.databinding.ActivityMainBinding
import com.example.ussdpackagemanager.databinding.DialogAddNetworkBinding
import com.example.ussdpackagemanager.ui.PackageActivity
import com.example.ussdpackagemanager.ui.NetworkAdapter
import com.example.ussdpackagemanager.utils.showToast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Main Activity displaying a 2-column grid of telecom networks.
 * Inherits from BaseActivity for ViewBinding and Toolbar configuration.
 */
class MainActivity : BaseActivity<ActivityMainBinding>(ActivityMainBinding::inflate) {

    private lateinit var db: AppDatabase
    private lateinit var networkDao: NetworkDao
    private lateinit var adapter: NetworkAdapter

    override fun initViews() {
        // Set up the toolbar with gradient blue background
        setupToolbar(binding.toolbarLayout.toolbar, getString(R.string.app_name))

        // Initialize Room Database and DAO
        db = AppDatabase.getDatabase(this)
        networkDao = db.networkDao()

        setupRecyclerView()
        setupListeners()
        loadNetworks()
    }

    private fun setupRecyclerView() {
        adapter = NetworkAdapter(
            onItemClick = { network ->
                launchActivity<PackageActivity> {
                    putExtra(PackageActivity.EXTRA_NETWORK_ID, network.id)
                    putExtra(PackageActivity.EXTRA_NETWORK_NAME, network.name)
                }
            },
            onEditClick = { network ->
                showAddOrEditDialog(network)
            },
            onDeleteClick = { network ->
                showDeleteConfirmationDialog(network)
            }
        )

        binding.recyclerNetworks.apply {
            layoutManager = GridLayoutManager(this@MainActivity, 2)
            adapter = this@MainActivity.adapter
        }
    }

    private fun setupListeners() {
        binding.fabAddNetwork.setOnClickListener {
            showAddOrEditDialog(null)
        }
    }

    /**
     * Loads the networks list from the database.
     * Prepopulates with default networks (Zong, Telenor, Ufone, Jazz) if database is empty.
     */
    private fun loadNetworks() {
        lifecycleScope.launch(Dispatchers.IO) {
            var networksList = networkDao.getAllNetworks()
            if (networksList.isEmpty()) {
                val defaults = listOf(
                    NetworkEntity(name = getString(R.string.network_zong), isCustom = false),
                    NetworkEntity(name = getString(R.string.network_telenor), isCustom = false),
                    NetworkEntity(name = getString(R.string.network_ufone), isCustom = false),
                    NetworkEntity(name = getString(R.string.network_jazz), isCustom = false)
                )
                networkDao.insertNetworks(defaults)
                networksList = networkDao.getAllNetworks()
            }
            withContext(Dispatchers.Main) {
                adapter.submitList(networksList)
            }
        }
    }

    /**
     * Displays a custom dialog for adding a new network or editing an existing one.
     */
    private fun showAddOrEditDialog(networkToEdit: NetworkEntity?) {
        val dialogBinding = DialogAddNetworkBinding.inflate(LayoutInflater.from(this))
        val dialogBuilder = AlertDialog.Builder(this)
            .setView(dialogBinding.root)
            .setCancelable(true)

        val dialog = dialogBuilder.create()

        // Set transparent background to ensure CardView rounded corners are displayed cleanly
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        if (networkToEdit != null) {
            // Edit Mode Configuration
            dialogBinding.textDialogTitle.text = getString(R.string.edit_network)
            dialogBinding.editNetworkName.setText(networkToEdit.name)
            dialogBinding.btnAction.text = getString(R.string.save)
        } else {
            // Add Mode Configuration
            dialogBinding.textDialogTitle.text = getString(R.string.add_network)
            dialogBinding.btnAction.text = getString(R.string.add)
        }

        dialogBinding.btnCancel.setOnClickListener {
            dialog.dismiss()
        }

        dialogBinding.btnAction.setOnClickListener {
            val name = dialogBinding.editNetworkName.text.toString().trim()
            if (name.isEmpty()) {
                dialogBinding.inputLayoutNetworkName.error = getString(R.string.error_empty_name)
                return@setOnClickListener
            }

            lifecycleScope.launch(Dispatchers.IO) {
                if (networkToEdit != null) {
                    // Update existing network
                    val updatedNetwork = networkToEdit.copy(name = name)
                    networkDao.updateNetwork(updatedNetwork)
                } else {
                    // Create new custom network
                    val newNetwork = NetworkEntity(name = name, isCustom = true)
                    networkDao.insertNetwork(newNetwork)
                }
                // Reload list in background and refresh adapter on UI thread
                val updatedList = networkDao.getAllNetworks()
                withContext(Dispatchers.Main) {
                    adapter.submitList(updatedList)
                    dialog.dismiss()
                    val message = if (networkToEdit != null) {
                        getString(R.string.network_updated)
                    } else {
                        getString(R.string.network_added)
                    }
                    showToast(message)
                }
            }
        }

        dialog.show()
    }

    /**
     * Confirms deletion of a network via a standard AlertDialog.
     */
    private fun showDeleteConfirmationDialog(network: NetworkEntity) {
        AlertDialog.Builder(this)
            .setTitle(R.string.delete_confirm_title)
            .setMessage(getString(R.string.delete_confirm_msg, network.name))
            .setPositiveButton(R.string.delete) { dialog, _ ->
                lifecycleScope.launch(Dispatchers.IO) {
                    networkDao.deleteNetwork(network)
                    val updatedList = networkDao.getAllNetworks()
                    withContext(Dispatchers.Main) {
                        adapter.submitList(updatedList)
                        dialog.dismiss()
                        showToast(getString(R.string.network_deleted, network.name))
                    }
                }
            }
            .setNegativeButton(R.string.cancel) { dialog, _ ->
                dialog.dismiss()
            }
            .show()
    }
}