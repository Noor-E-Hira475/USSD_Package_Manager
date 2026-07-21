package com.example.ussdpackagemanager.base

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.viewbinding.ViewBinding
import com.example.ussdpackagemanager.R
import com.example.ussdpackagemanager.utils.color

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
        if (showUpButton) {
            toolbar.navigationIcon?.setTint(color(R.color.white))
        }
    }

    /**
     * Launch an activity cleanly with type safety and DSL-like configuration.
     */
    protected inline fun <reified T : Activity> launchActivity(noinline init: Intent.() -> Unit = {}) {
        val intent = Intent(this, T::class.java)
        intent.init()
        startActivity(intent)
    }

    override fun onDestroy() {
        super.onDestroy()
        _binding = null
    }
}
