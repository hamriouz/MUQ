package com.example.muq.ui.brewing

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.os.bundleOf
import androidx.fragment.app.viewModels
import com.example.muq.MuqApplication
import com.example.muq.R
import com.example.muq.core.base.BaseFragment
import com.example.muq.core.base.BaseViewModel
import com.example.muq.databinding.FragmentBrewingBinding
import com.example.muq.domain.model.MuqDevice
import kotlin.math.roundToInt

class BrewingFragment : BaseFragment<FragmentBrewingBinding>() {

    private val brewingViewModel: BrewingViewModel by viewModels {
        val container = MuqApplication.container(requireActivity().application)
        BrewingViewModelFactory(
            deviceName = requireArguments().getString(ARG_DEVICE_NAME).orEmpty(),
            observeBrewingStateUseCase = container.observeBrewingStateUseCase,
            setTargetTemperatureUseCase = container.setTargetTemperatureUseCase,
            startHeatingUseCase = container.startHeatingUseCase,
            stopHeatingUseCase = container.stopHeatingUseCase
        )
    }

    override val viewModel: BaseViewModel
        get() = brewingViewModel

    private var isUpdatingSliderFromState = false

    override fun inflateBinding(
        inflater: LayoutInflater,
        container: ViewGroup?
    ): FragmentBrewingBinding = FragmentBrewingBinding.inflate(inflater, container, false)

    override fun onViewReady() {
        binding.temperatureSlider.onTemperatureChanged = { celsius ->
            if (!isUpdatingSliderFromState) {
                brewingViewModel.onTargetTemperatureChanged(celsius)
            }
        }

        binding.heatingButton.setOnClickListener {
            brewingViewModel.onHeatingButtonClicked()
        }

        brewingViewModel.brewingState.observe(viewLifecycleOwner) { state ->
            binding.targetTemperature.text = getString(
                R.string.brewing_temperature_format,
                state.targetTemperatureC.roundToInt()
            )
            binding.measuredTemperature.text = getString(
                R.string.brewing_measured_format,
                state.measuredTemperatureC
            )

            isUpdatingSliderFromState = true
            binding.temperatureSlider.syncTemperature(state.targetTemperatureC)
            isUpdatingSliderFromState = false

            updateHeatingButton(state.isHeating)
        }
    }

    private fun updateHeatingButton(isHeating: Boolean) {
        if (isHeating) {
            binding.heatingButton.setText(R.string.brewing_stop_heating)
            binding.heatingButton.setBackgroundResource(R.drawable.bg_stop_heating_button)
            binding.heatingButton.setTextColor(
                ContextCompat.getColor(requireContext(), R.color.muq_white)
            )
        } else {
            binding.heatingButton.setText(R.string.brewing_start_heating)
            binding.heatingButton.setBackgroundResource(R.drawable.bg_connect_button)
            binding.heatingButton.setTextColor(
                ContextCompat.getColor(requireContext(), R.color.muq_connect_text)
            )
        }
    }

    companion object {
        private const val ARG_DEVICE_ID = "device_id"
        private const val ARG_DEVICE_NAME = "device_name"

        fun newInstance(device: MuqDevice): BrewingFragment = BrewingFragment().apply {
            arguments = bundleOf(
                ARG_DEVICE_ID to device.id,
                ARG_DEVICE_NAME to device.name
            )
        }
    }
}
