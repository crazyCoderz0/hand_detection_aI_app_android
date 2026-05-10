package com.crazycoderz.detectionapp.ui.fragments

import android.net.Uri
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import com.crazycoderz.detectionapp.core.BaseFragment
import com.crazycoderz.detectionapp.databinding.FragmentPreviewBinding
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class PreviewFragment : BaseFragment<FragmentPreviewBinding>(FragmentPreviewBinding::inflate) {
    private val viewModel: PalmDetectionViewModel by viewModels()
    private val args: PreviewFragmentArgs by navArgs()
    private val adapter = ResultAdapter()

    override fun setupUI() {
        binding.rvPreviewImages.adapter = adapter
        binding.btnContinue.setOnClickListener {
            findNavController().navigate(
                PreviewFragmentDirections.actionPreviewToResult(args.palmId)
            )
        }
        binding.btnScanAgain.setOnClickListener {
            findNavController().navigate(PreviewFragmentDirections.actionPreviewToCamera())
        }
        binding.btnBackToCamera.setOnClickListener {
            findNavController().navigate(PreviewFragmentDirections.actionPreviewToCamera())
        }
        viewModel.loadPalmRecord(args.palmId)
    }

    override fun observeViewModel() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.latestPalmRecord.collect { palm ->
                        palm ?: return@collect
                        binding.ivPalmPreview.setImageURI(Uri.parse(palm.imagePath))
                        binding.tvPreviewMeta.text = buildString {
                            appendLine("${palm.handType.name} hand")
                            appendLine("Blur ${"%.2f".format(palm.blurScore)} | Brightness ${"%.2f".format(palm.brightnessScore)}")
                            appendLine(palm.address)
                            appendLine("GPS ${palm.latitude ?: "-"}, ${palm.longitude ?: "-"}")
                        }
                    }
                }
                launch {
                    viewModel.capturedImages.collect { images ->
                        adapter.submitList(images)
                    }
                }
            }
        }
    }
}
