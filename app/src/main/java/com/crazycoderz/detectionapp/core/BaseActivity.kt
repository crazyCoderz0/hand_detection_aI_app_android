package com.crazycoderz.detectionapp.core

import android.content.pm.PackageManager
import android.os.Bundle
import android.view.LayoutInflater
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.viewbinding.ViewBinding
import com.google.android.material.snackbar.Snackbar
import timber.log.Timber

/**
 * Base Activity providing common functionality for all activities in the app.
 * Handles:
 * - ViewBinding initialization
 * - Runtime permissions
 * - Common UI states (Loading, Error)
 */
abstract class BaseActivity<VB : ViewBinding> : AppCompatActivity() {

    private var _binding: VB? = null
    protected val binding get() = _binding!!

    protected abstract fun inflateBinding(inflater: LayoutInflater): VB

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val allGranted = permissions.entries.all { it.value }
        onPermissionsResult(allGranted)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        _binding = inflateBinding(layoutInflater)
        setContentView(binding.root)
        
        setupUI()
        observeViewModel()
    }

    /**
     * Override to setup UI components
     */
    open fun setupUI() {}

    /**
     * Override to observe ViewModel state flows
     */
    open fun observeViewModel() {}

    /**
     * Request specified permissions at runtime
     */
    protected fun requestRuntimePermissions(permissions: Array<String>) {
        val missingPermissions = permissions.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }.toTypedArray()

        if (missingPermissions.isEmpty()) {
            onPermissionsResult(true)
        } else {
            permissionLauncher.launch(missingPermissions)
        }
    }

    /**
     * Callback for permission request result
     */
    open fun onPermissionsResult(allGranted: Boolean) {
        if (!allGranted) {
            showError("Required permissions were not granted.")
        }
    }

    protected fun showLoading() {
        // Implementation for global loading dialog or progress bar
    }

    protected fun hideLoading() {
        // Implementation to hide loading
    }

    protected fun showError(message: String) {
        Snackbar.make(binding.root, message, Snackbar.LENGTH_LONG).show()
        Timber.e(message)
    }

    override fun onDestroy() {
        super.onDestroy()
        _binding = null
    }
}
