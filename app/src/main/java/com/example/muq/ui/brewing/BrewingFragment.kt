package com.example.muq.ui.brewing

import android.animation.AnimatorSet
import android.animation.ValueAnimator
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.widget.LinearLayout
import androidx.core.content.ContextCompat
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.fragment.app.viewModels
import com.example.muq.MuqApplication
import com.example.muq.R
import com.example.muq.core.base.BaseFragment
import com.example.muq.core.base.BaseViewModel
import com.example.muq.databinding.FragmentBrewingBinding
import com.example.muq.domain.model.BrewingState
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
    private var isHeatingUiActive = false
    private var hasRenderedInitialState = false
    private var temperatureAnimator: AnimatorSet? = null

    override fun inflateBinding(
        inflater: LayoutInflater,
        container: ViewGroup?
    ): FragmentBrewingBinding = FragmentBrewingBinding.inflate(inflater, container, false)

    override fun onViewReady() {
        binding.backButton.setOnClickListener {
            parentFragmentManager.popBackStack()
        }

        binding.temperatureSlider.minTemperature = VerticalTemperatureSlider.MIN_TEMPERATURE

        binding.temperatureSlider.onTemperatureChanged = { celsius ->
            if (!isUpdatingSliderFromState) {
                brewingViewModel.onTargetTemperatureChanged(celsius)
            }
        }

        binding.heatingButton.setOnClickListener {
            brewingViewModel.onHeatingButtonClicked()
        }

        brewingViewModel.brewingState.observe(viewLifecycleOwner) { state ->
            renderState(state)
        }
    }

    private fun renderState(state: BrewingState) {
        binding.targetTemperature.text = getString(
            R.string.brewing_temperature_format,
            state.targetTemperatureC.roundToInt()
        )
        binding.measuredTemperature.text = getString(
            R.string.brewing_measured_format,
            state.measuredTemperatureC
        )

        if (!state.isHeating) {
            val floor = maxOf(
                VerticalTemperatureSlider.MIN_TEMPERATURE,
                state.measuredTemperatureC
            )
            binding.temperatureSlider.minTemperature = floor
            isUpdatingSliderFromState = true
            binding.temperatureSlider.syncTemperature(state.targetTemperatureC)
            isUpdatingSliderFromState = false
        }

        updateHeatingButton(state.isHeating)

        if (state.isHeating) {
            binding.heatingProgress.progress = calculateHeatingProgress(state)
        }

        if (!hasRenderedInitialState) {
            hasRenderedInitialState = true
            isHeatingUiActive = state.isHeating
            if (state.isHeating) {
                applyHeatingUiImmediately()
            }
            return
        }

        if (state.isHeating != isHeatingUiActive) {
            isHeatingUiActive = state.isHeating
            if (state.isHeating) {
                enterHeatingMode()
            } else {
                exitHeatingMode()
            }
        }
    }

    private fun applyHeatingUiImmediately() {
        reorderTemperatureGroups(heatingFocused = true)
        binding.targetTemperature.setTextSize(
            TypedValue.COMPLEX_UNIT_SP,
            TARGET_TEXT_SIZE_HEATING_SP
        )
        binding.measuredTemperature.setTextSize(
            TypedValue.COMPLEX_UNIT_SP,
            MEASURED_TEXT_SIZE_HEATING_SP
        )
        binding.sliderSection.isVisible = false
        binding.progressSection.isVisible = true
    }

    private fun calculateHeatingProgress(state: BrewingState): Float {
        val startTemp = state.heatingStartTemperatureC ?: state.measuredTemperatureC
        val range = state.targetTemperatureC - startTemp
        if (range <= 0f) return 1f
        return ((state.measuredTemperatureC - startTemp) / range).coerceIn(0f, 1f)
    }

    private fun enterHeatingMode() {
        reorderTemperatureGroups(heatingFocused = true)
        animateTemperatureTextSizes(
            targetFromSp = TARGET_TEXT_SIZE_IDLE_SP,
            targetToSp = TARGET_TEXT_SIZE_HEATING_SP,
            measuredFromSp = MEASURED_TEXT_SIZE_IDLE_SP,
            measuredToSp = MEASURED_TEXT_SIZE_HEATING_SP
        )
        crossfadeCardSections(showProgress = true)
    }

    private fun exitHeatingMode() {
        reorderTemperatureGroups(heatingFocused = false)
        animateTemperatureTextSizes(
            targetFromSp = TARGET_TEXT_SIZE_HEATING_SP,
            targetToSp = TARGET_TEXT_SIZE_IDLE_SP,
            measuredFromSp = MEASURED_TEXT_SIZE_HEATING_SP,
            measuredToSp = MEASURED_TEXT_SIZE_IDLE_SP
        )
        crossfadeCardSections(showProgress = false)
    }

    private fun reorderTemperatureGroups(heatingFocused: Boolean) {
        val container = binding.temperatureContainer
        val targetGroup = binding.targetGroup
        val measuredGroup = binding.measuredGroup
        val wrapContent = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        val gap = dpToPx(16)

        container.removeView(targetGroup)
        container.removeView(measuredGroup)

        if (heatingFocused) {
            container.addView(measuredGroup, wrapContent.withTopMargin(0))
            container.addView(targetGroup, wrapContent.withTopMargin(gap))
        } else {
            container.addView(targetGroup, wrapContent.withTopMargin(0))
            container.addView(measuredGroup, wrapContent.withTopMargin(gap))
        }
    }

    private fun LinearLayout.LayoutParams.withTopMargin(marginPx: Int): LinearLayout.LayoutParams {
        topMargin = marginPx
        return this
    }

    private fun animateTemperatureTextSizes(
        targetFromSp: Float,
        targetToSp: Float,
        measuredFromSp: Float,
        measuredToSp: Float
    ) {
        temperatureAnimator?.cancel()

        val targetAnimator = ValueAnimator.ofFloat(targetFromSp, targetToSp).apply {
            addUpdateListener { animator ->
                binding.targetTemperature.setTextSize(
                    TypedValue.COMPLEX_UNIT_SP,
                    animator.animatedValue as Float
                )
            }
        }

        val measuredAnimator = ValueAnimator.ofFloat(measuredFromSp, measuredToSp).apply {
            addUpdateListener { animator ->
                binding.measuredTemperature.setTextSize(
                    TypedValue.COMPLEX_UNIT_SP,
                    animator.animatedValue as Float
                )
            }
        }

        temperatureAnimator = AnimatorSet().apply {
            playTogether(targetAnimator, measuredAnimator)
            duration = TEMPERATURE_ANIMATION_DURATION_MS
            interpolator = DecelerateInterpolator()
            start()
        }
    }

    private fun crossfadeCardSections(showProgress: Boolean) {
        val fadeOutSection = if (showProgress) binding.sliderSection else binding.progressSection
        val fadeInSection = if (showProgress) binding.progressSection else binding.sliderSection

        fadeOutSection.animate()
            .alpha(0f)
            .setDuration(CARD_CROSSFADE_DURATION_MS)
            .withEndAction {
                fadeOutSection.isVisible = false
                fadeOutSection.alpha = 1f

                fadeInSection.alpha = 0f
                fadeInSection.isVisible = true
                fadeInSection.animate()
                    .alpha(1f)
                    .setDuration(CARD_CROSSFADE_DURATION_MS)
                    .start()
            }
            .start()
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

    private fun dpToPx(dp: Int): Int =
        (dp * resources.displayMetrics.density).roundToInt()

    override fun onDestroyView() {
        temperatureAnimator?.cancel()
        temperatureAnimator = null
        super.onDestroyView()
    }

    companion object {
        private const val ARG_DEVICE_ID = "device_id"
        private const val ARG_DEVICE_NAME = "device_name"

        private const val TARGET_TEXT_SIZE_IDLE_SP = 72f
        private const val TARGET_TEXT_SIZE_HEATING_SP = 22f
        private const val MEASURED_TEXT_SIZE_IDLE_SP = 22f
        private const val MEASURED_TEXT_SIZE_HEATING_SP = 72f
        private const val TEMPERATURE_ANIMATION_DURATION_MS = 450L
        private const val CARD_CROSSFADE_DURATION_MS = 250L

        fun newInstance(device: MuqDevice): BrewingFragment = BrewingFragment().apply {
            arguments = bundleOf(
                ARG_DEVICE_ID to device.id,
                ARG_DEVICE_NAME to device.name
            )
        }
    }
}
