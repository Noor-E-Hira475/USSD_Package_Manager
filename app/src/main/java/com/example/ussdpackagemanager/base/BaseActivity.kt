package com.example.ussdpackagemanager.base

import android.os.Bundle
import android.view.LayoutInflater
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.viewbinding.ViewBinding

/**
 * Reusable abstract BaseActivity providing view binding auto-inflation
 * and toolbar configuration helpers.
 */
abstract class BaseActivity<VB : ViewBinding>(
    private val inflate: (LayoutInflater) -> VB
) : AppCompatActivity() {

    private var _binding: VB? = null
    protected val binding get() = _binding!!

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        _binding = inflate(layoutInflater)
        setContentView(binding.root)

        initViews()
    }

    /**
     * Called inside onCreate to initialize UI views and listeners.
     */
    abstract fun initViews()

    /**
     * Configures the support action bar with the provided toolbar.
     */
    protected fun setupToolbar(toolbar: Toolbar, titleText: String, showUpButton: Boolean = false) {
        setSupportActionBar(toolbar)
        supportActionBar?.apply {
            title = titleText
            setDisplayHomeAsUpEnabled(showUpButton)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        _binding = null
    }
}
