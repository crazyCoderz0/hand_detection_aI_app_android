package com.crazycoderz.detectionapp.ui.activity

import android.view.LayoutInflater
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.AppBarConfiguration
import androidx.navigation.ui.setupWithNavController
import com.crazycoderz.detectionapp.R
import com.crazycoderz.detectionapp.core.BaseActivity
import com.crazycoderz.detectionapp.databinding.ActivityMainBinding
import dagger.hilt.android.AndroidEntryPoint
import org.opencv.android.OpenCVLoader
import timber.log.Timber

@AndroidEntryPoint
class MainActivity : BaseActivity<ActivityMainBinding>() {

    override fun inflateBinding(inflater: LayoutInflater): ActivityMainBinding {
        return ActivityMainBinding.inflate(inflater)
    }

    override fun setupUI() {
        initOpenCV()
        setupNavigation()
    }

    private fun initOpenCV() {
        if (OpenCVLoader.initDebug()) {
            Timber.d("OpenCV initialized successfully")
        } else {
            Timber.e("OpenCV initialization failed")
        }
    }

    private fun setupNavigation() {
        val navHostFragment = supportFragmentManager
            .findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        val navController = navHostFragment.navController
        
        setSupportActionBar(binding.toolbar)
        val appBarConfiguration = AppBarConfiguration(navController.graph)
        binding.toolbar.setupWithNavController(navController, appBarConfiguration)
    }
}
