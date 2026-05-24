package com.example.muq.ui.home

import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.fragment.app.viewModels
import com.example.muq.MuqApplication
import com.example.muq.core.base.BaseFragment
import com.example.muq.core.base.BaseViewModel
import com.example.muq.core.common.Resource
import com.example.muq.databinding.FragmentHomeBinding

class HomeFragment : BaseFragment<FragmentHomeBinding>() {

    private val homeViewModel: HomeViewModel by viewModels {
        val container = MuqApplication.container(requireActivity().application)
        HomeViewModelFactory(container.getHomeContentUseCase)
    }

    override val viewModel: BaseViewModel
        get() = homeViewModel

    override fun inflateBinding(
        inflater: LayoutInflater,
        container: ViewGroup?
    ): FragmentHomeBinding = FragmentHomeBinding.inflate(inflater, container, false)

    override fun onViewReady() {
        homeViewModel.content.observe(viewLifecycleOwner) { resource ->
            when (resource) {
                is Resource.Loading -> Unit
                is Resource.Success -> binding.textHome.text = resource.data
                is Resource.Error -> binding.textHome.text = resource.message
            }
        }
    }
}
