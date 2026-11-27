package com.animarvle.app.ui.provider

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.GridLayoutManager
import com.animarvle.app.R
import com.animarvle.app.databinding.FragmentStreamingServicesBinding

class StreamingServicesFragment : Fragment() {

    private var _binding: FragmentStreamingServicesBinding? = null
    private val binding get() = _binding!!

    private lateinit var adapter: StreamingServicesAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentStreamingServicesBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Status bar insets handling
        val statusBarResId = resources.getIdentifier("status_bar_height", "dimen", "android")
        val fallbackTop = if (statusBarResId > 0) resources.getDimensionPixelSize(statusBarResId) else 0
        if (fallbackTop > 0) {
            binding.statusBarSpacer.layoutParams = binding.statusBarSpacer.layoutParams.apply {
                height = fallbackTop
            }
        }

        ViewCompat.setOnApplyWindowInsetsListener(binding.streamingServicesRoot) { _, insets ->
            val statusBarHeight = insets.getInsets(WindowInsetsCompat.Type.statusBars()).top
            binding.statusBarSpacer.layoutParams = binding.statusBarSpacer.layoutParams.apply {
                height = statusBarHeight
            }
            insets
        }

        binding.btnBack.setOnClickListener {
            findNavController().popBackStack()
        }

        adapter = StreamingServicesAdapter { service ->
            val bundle = Bundle().apply {
                putString("providerName", service.name)
                putString("providerId", service.tmdbProviderId)
                putString("providerRegion", service.region)
            }
            findNavController().navigate(R.id.providerCatalogFragment, bundle)
        }

        binding.rvStreamingServices.layoutManager = GridLayoutManager(requireContext(), 3)
        binding.rvStreamingServices.adapter = adapter
        adapter.submitList(StreamingServicesCatalog.items)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
