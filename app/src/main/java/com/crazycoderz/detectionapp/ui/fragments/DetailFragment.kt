package com.crazycoderz.detectionapp.ui.fragments

import android.content.Intent
import android.net.Uri
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import com.crazycoderz.detectionapp.core.BaseFragment
import com.crazycoderz.detectionapp.databinding.FragmentDetailBinding
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class DetailFragment : BaseFragment<FragmentDetailBinding>(FragmentDetailBinding::inflate) {
    private val viewModel: HistoryViewModel by viewModels()
    private val args: DetailFragmentArgs by navArgs()
    private var mapUri: Uri? = null

    override fun setupUI() {
        binding.btnStartNewSession.setOnClickListener {
            findNavController().navigate(DetailFragmentDirections.actionDetailToCamera())
        }
        binding.btnOpenMap.setOnClickListener {
            mapUri?.let { uri ->
                startActivity(Intent(Intent.ACTION_VIEW, uri))
            }
        }
        viewModel.loadDetail(args.sessionId)
    }

    override fun observeViewModel() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.detail.collect { detail ->
                    detail ?: return@collect
                    detail.palm?.let { palm ->
                        binding.ivCapture.setImageURI(Uri.parse(palm.imagePath))
                        binding.tvTitle.text = "${palm.handType.name} palm capture"
                        mapUri = if (palm.latitude != null && palm.longitude != null) {
                            Uri.parse("geo:${palm.latitude},${palm.longitude}?q=${palm.latitude},${palm.longitude}(${Uri.encode(palm.address)})")
                        } else {
                            null
                        }
                        binding.btnOpenMap.isEnabled = mapUri != null
                        binding.tvMetadata.text = buildString {
                            appendLine("Blur: ${"%.2f".format(palm.blurScore)}")
                            appendLine("Brightness: ${"%.2f".format(palm.brightnessScore)}")
                            appendLine("Dorsal: ${palm.dorsalDetected}")
                            appendLine("Confidence: ${"%.2f".format(palm.detectionConfidence)}")
                            appendLine("Address: ${palm.address}")
                            appendLine("GPS: ${palm.latitude ?: "-"}, ${palm.longitude ?: "-"}")
                            appendLine("City: ${palm.city}")
                            appendLine("State: ${palm.state}")
                            appendLine("Country: ${palm.country}")
                            appendLine("Postal Code: ${palm.postalCode}")
                            appendLine("Camera: ${palm.cameraId} (${palm.cameraType})")
                            appendLine("Focal length: ${palm.focalLength}")
                            appendLine("Aperture: ${palm.aperture}")
                            appendLine("Focus distance: ${palm.focusDistance}")
                            appendLine("Metadata JSON: ${palm.metadataJsonPath}")
                            appendLine("Finger captures: ${detail.fingers.size}")
                        }
                    }
                }
            }
        }
    }
}
