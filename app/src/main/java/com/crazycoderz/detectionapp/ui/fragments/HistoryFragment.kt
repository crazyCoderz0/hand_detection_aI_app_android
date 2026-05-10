package com.crazycoderz.detectionapp.ui.fragments

import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.crazycoderz.detectionapp.core.BaseFragment
import com.crazycoderz.detectionapp.databinding.FragmentHistoryBinding
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class HistoryFragment : BaseFragment<FragmentHistoryBinding>(FragmentHistoryBinding::inflate) {
    private val viewModel: HistoryViewModel by viewModels()
    private val adapter = HistoryAdapter { item ->
        findNavController().navigate(
            HistoryFragmentDirections.actionHistoryToDetail(item.sessionId)
        )
    }

    override fun setupUI() {
        binding.rvHistory.adapter = adapter
        binding.etSearch.doAfterTextChanged { viewModel.updateSearch(it?.toString().orEmpty()) }
    }

    override fun observeViewModel() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.sessions.collect { sessions ->
                    adapter.submitList(sessions)
                    binding.tvEmpty.visibility = if (sessions.isEmpty()) android.view.View.VISIBLE else android.view.View.GONE
                }
            }
        }
    }
}
