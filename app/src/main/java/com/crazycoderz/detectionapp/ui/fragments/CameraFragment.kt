package com.crazycoderz.detectionapp.ui.fragments

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.view.View
import androidx.camera.core.ImageAnalysis
import androidx.core.content.ContextCompat
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.crazycoderz.detectionapp.R
import com.crazycoderz.detectionapp.camera.CameraManager
import com.crazycoderz.detectionapp.camera.CameraResetManager
import com.crazycoderz.detectionapp.core.BaseFragment
import com.crazycoderz.detectionapp.databinding.FragmentCameraBinding
import com.crazycoderz.detectionapp.detection.BlurAnalyzer
import com.crazycoderz.detectionapp.detection.HandDetectionManager
import com.crazycoderz.detectionapp.detection.LuminosityAnalyzer
import com.crazycoderz.detectionapp.matching.MatchingResult
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject

/**
 * Fragment responsible for camera preview and hand detection logic.
 */
@AndroidEntryPoint
class CameraFragment : BaseFragment<FragmentCameraBinding>(FragmentCameraBinding::inflate) {

    private val viewModel: PalmDetectionViewModel by viewModels()

    @Inject
    lateinit var cameraManager: CameraManager

    @Inject
    lateinit var cameraResetManager: CameraResetManager

    @Inject
    lateinit var handDetectionManager: HandDetectionManager

    private val analyzerBusy = AtomicBoolean(false)
    private var lastHandAnalysisAt = 0L

    override fun setupUI() {
        resetCameraUi()
        viewModel.clearSession()
        binding.btnHistory.setOnClickListener {
            findNavController().navigate(CameraFragmentDirections.actionCameraToHistory())
        }
        checkPermissions()
    }

    private fun checkPermissions() {
        val permissions = mutableListOf(Manifest.permission.CAMERA)
        permissions.add(Manifest.permission.ACCESS_COARSE_LOCATION)
        permissions.add(Manifest.permission.ACCESS_FINE_LOCATION)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissions.add(Manifest.permission.READ_MEDIA_IMAGES)
        } else {
            permissions.add(Manifest.permission.READ_EXTERNAL_STORAGE)
            if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
                permissions.add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            }
        }
        requestRuntimePermissions(permissions.toTypedArray())
    }

    override fun onPermissionsResult(allGranted: Boolean) {
        val cameraGranted = ContextCompat.checkSelfPermission(
            requireContext(),
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (cameraGranted) {
            restartCameraPipeline()
        } else {
            showError(getString(R.string.error_camera_permission))
        }
    }

    private fun restartCameraPipeline() {
        val analyzers = mutableListOf<ImageAnalysis.Analyzer>()

        // 1. Luminosity Analyzer for exposure control
        analyzers.add(LuminosityAnalyzer { luma ->
                viewModel.lastLuma = luma
                cameraManager.adjustForLuminosity(luma)
                updateLumaUi(luma)
        })

        // 2. Blur Analyzer
        analyzers.add(BlurAnalyzer { score ->
            viewModel.lastBlurScore = score
        })

        // 3. Hand Detection Analyzer
        analyzers.add(ImageAnalysis.Analyzer { imageProxy ->
            val now = System.currentTimeMillis()
            if (now - lastHandAnalysisAt < HAND_ANALYSIS_INTERVAL_MS) return@Analyzer
            if (!analyzerBusy.compareAndSet(false, true)) return@Analyzer
            lastHandAnalysisAt = now
            try {
                val result = handDetectionManager.detectHand(imageProxy)
                if (result != null) {
                    viewLifecycleOwner.lifecycleScope.launch {
                        if (isBindingAvailable) {
                            viewModel.onHandDetected(result)
                            binding.handOverlay.setResults(result.results)
                        }
                    }
                }
            } finally {
                analyzerBusy.set(false)
            }
        })

        cameraResetManager.restartCameraPipeline(
            lifecycleOwner = viewLifecycleOwner,
            previewView = binding.viewFinder,
            analyzers = analyzers
        )
    }

    private fun resetCameraUi() {
        analyzerBusy.set(false)
        lastHandAnalysisAt = 0L
        binding.handOverlay.clearResults()
        binding.tvFingerCount.text = getString(R.string.realtime_fingers_format, 0)
        binding.tvHandType.text = getString(R.string.hand_capture_label, getString(R.string.hand_unknown))
        binding.tvGesture.text = getString(R.string.gesture_detected_format, "No hand", 0)
        binding.tvStatus.text = getString(R.string.align_palm_guide)
        binding.indicatorReady.setBackgroundColor(android.graphics.Color.DKGRAY)
    }

    override fun observeViewModel() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    handleUiState(state)
                }
            }
        }
    }

    private fun handleUiState(state: DetectionUiState) {
        when (state) {
            is DetectionUiState.Idle -> {
                binding.tvStatus.text = getString(R.string.align_palm_guide)
                binding.handOverlay.visibility = View.VISIBLE
            }
            is DetectionUiState.LiveDetection -> {
                binding.tvStatus.text = state.message
                binding.tvFingerCount.text = getString(R.string.realtime_fingers_format, state.fingerCount)
                binding.tvHandType.text = getString(R.string.hand_capture_label, state.handType.name)
                binding.tvGesture.text = getString(
                    R.string.gesture_detected_format,
                    state.gestureName,
                    state.fingerCount
                )
                binding.indicatorReady.setBackgroundColor(
                    if (state.captureReady) android.graphics.Color.GREEN else android.graphics.Color.RED
                )
                binding.handOverlay.visibility = View.VISIBLE
            }
            is DetectionUiState.PalmDetected -> {
                if (state.isDorsal) {
                    binding.tvStatus.text = getString(R.string.dorsal_detected_palm)
                    binding.indicatorReady.setBackgroundColor(android.graphics.Color.RED)
                } else {
                    val handTypeRes = when (state.handType) {
                        com.crazycoderz.detectionapp.domain.models.HandType.LEFT -> R.string.hand_left
                        com.crazycoderz.detectionapp.domain.models.HandType.RIGHT -> R.string.hand_right
                        else -> R.string.hand_unknown
                    }
                    binding.tvStatus.text = getString(R.string.palm_detected_hold, getString(handTypeRes))
                    binding.indicatorReady.setBackgroundColor(android.graphics.Color.GREEN)
                    
                }
            }
            is DetectionUiState.FingerScanning -> {
                binding.tvStatus.text = getString(R.string.scan_finger_progress, state.currentFingerIndex, state.totalFingers)
                binding.tvFingerCount.text = getString(R.string.fingers_progress, state.currentFingerIndex, state.totalFingers)
                binding.tvHandType.text = getString(R.string.hand_capture_label, state.handType.name)
            }
            is DetectionUiState.FingerMatchResult -> {
                handleMatchResult(state.result)
            }
            is DetectionUiState.Error -> {
                showError(state.message)
                viewModel.resetError()
            }
            is DetectionUiState.AllFingersCompleted -> {
                val action = CameraFragmentDirections.actionCameraToPreview(state.palmId)
                findNavController().navigate(action)
            }
            else -> {}
        }
    }

    private fun handleMatchResult(result: MatchingResult) {
        val message = when (result) {
            is MatchingResult.Success -> getString(R.string.match_success)
            is MatchingResult.Failure -> getString(R.string.match_failed)
            is MatchingResult.IncorrectFinger -> getString(R.string.error_incorrect_finger)
            MatchingResult.MismatchedHand -> getString(R.string.error_mismatched_hand)
            MatchingResult.DorsalDetected -> getString(R.string.error_dorsal_finger)
        }
        showError(message)
        viewModel.continueFingerScanning()
    }

    private fun updateLumaUi(luma: Double) {
        activity?.runOnUiThread {
            if (view != null && isBindingAvailable) {
                binding.tvLuma.text = getString(R.string.luma_label, luma)
                val lightingRes = when {
                    luma < LuminosityAnalyzer.THRESHOLD_LOW_LIGHT -> R.string.lighting_low
                    luma > LuminosityAnalyzer.THRESHOLD_BRIGHT_LIGHT -> R.string.lighting_bright
                    else -> R.string.lighting_normal
                }
                binding.tvLighting.text = getString(R.string.lighting_label, getString(lightingRes))
            }
        }
    }

    override fun onDestroyView() {
        cameraResetManager.releaseCameraPipeline()
        analyzerBusy.set(false)
        super.onDestroyView()
    }

    companion object {
        private const val HAND_ANALYSIS_INTERVAL_MS = 120L
    }
}
