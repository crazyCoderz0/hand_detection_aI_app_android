package com.crazycoderz.detectionapp.core

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.viewbinding.ViewBinding
import com.google.android.material.snackbar.Snackbar
import timber.log.Timber

/**
 * Enterprise-grade Base Fragment.
 * Uses constructor-based ViewBinding inflation to ensure KSP/Hilt compatibility and lifecycle safety.
 */
abstract class BaseFragment<VB : ViewBinding>(
    private val bindingInflater: (LayoutInflater, ViewGroup?, Boolean) -> VB
) : Fragment() {

    private var _binding: VB? = null
    
    /**
     * Access the binding class. 
     * Throws an [IllegalStateException] if accessed outside of fragment lifecycle.
     */
    protected val binding: VB
        get() = _binding ?: throw IllegalStateException("Binding accessed outside of fragment lifecycle")

    protected val isBindingAvailable: Boolean get() = _binding != null

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        onPermissionsResult(permissions.all { it.value })
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        _binding = bindingInflater(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupUI()
        observeViewModel()
    }

    protected open fun setupUI() {}
    protected open fun observeViewModel() {}

    protected fun requestRuntimePermissions(permissions: Array<String>) {
        requestPermissionLauncher.launch(permissions)
    }

    protected open fun onPermissionsResult(allGranted: Boolean) {}

    protected fun showError(message: String) {
        if (isBindingAvailable) {
            Snackbar.make(binding.root, message, Snackbar.LENGTH_LONG).show()
        }
        Timber.e(message)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
