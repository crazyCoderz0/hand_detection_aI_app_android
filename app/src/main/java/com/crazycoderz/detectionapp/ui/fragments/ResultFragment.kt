package com.crazycoderz.detectionapp.ui.fragments

import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import com.crazycoderz.detectionapp.R
import com.crazycoderz.detectionapp.core.BaseFragment
import com.crazycoderz.detectionapp.databinding.FragmentResultBinding
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

@AndroidEntryPoint
class ResultFragment : BaseFragment<FragmentResultBinding>(FragmentResultBinding::inflate) {

    private val viewModel: PalmDetectionViewModel by viewModels()
    private val args: ResultFragmentArgs by navArgs()
    private val resultAdapter = ResultAdapter()

    override fun setupUI() {
        binding.rvImages.adapter = resultAdapter
        binding.btnDone.setOnClickListener {
            findNavController().popBackStack()
        }
        binding.btnStartNewSession.setOnClickListener {
            findNavController().navigate(ResultFragmentDirections.actionResultToCamera())
        }
        
        viewModel.loadPalmRecord(args.palmId)
    }

    override fun observeViewModel() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.latestPalmRecord.collectLatest { record ->
                        record?.let {
                            binding.tvBlurScore.text = getString(R.string.blur_score_format, it.blurScore)
                            binding.tvBrightnessScore.text = getString(R.string.brightness_score_format, it.brightnessScore)
                            binding.tvDeviceInfo.text = getString(R.string.device_info_format, it.deviceId)
                            binding.tvFocusDistance.text = getString(R.string.focus_distance_format, it.focusDistance)
                            binding.tvCameraInfo.text = getString(
                                R.string.camera_info_format,
                                it.cameraId,
                                it.cameraType,
                                it.focalLength,
                                it.aperture
                            )
                            binding.tvLightingCondition.text = getString(R.string.lighting_condition_format, it.lightingCondition)
                            binding.tvDetails.text = buildString {
                                appendLine("Detection Details")
                                appendLine(it.address)
                                appendLine("GPS: ${it.latitude ?: "-"}, ${it.longitude ?: "-"}")
                            }
                        }
                    }
                }
                
                launch {
                    viewModel.capturedImages.collectLatest { images ->
                        resultAdapter.submitList(images)
                    }
                }
            }
        }
    }
}
