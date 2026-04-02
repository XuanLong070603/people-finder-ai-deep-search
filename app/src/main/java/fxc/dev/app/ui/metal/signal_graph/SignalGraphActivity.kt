package fxc.dev.app.ui.metal.signal_graph

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import androidx.core.graphics.toColorInt
import androidx.core.view.isVisible
import androidx.lifecycle.asLiveData
import androidx.lifecycle.lifecycleScope
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import dagger.hilt.android.AndroidEntryPoint
import fxc.dev.app.R
import fxc.dev.app.databinding.ActivitySignalGraphBinding
import fxc.dev.app.extensions.safeClickListener
import fxc.dev.app.ui.base.BaseActivity
import fxc.dev.app.ui.metal.MetalState
import fxc.dev.app.ui.subscription.SubscriptionActivity
import fxc.dev.app.utils.NativeAdIdUtils
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.seconds

@AndroidEntryPoint
class SignalGraphActivity : BaseActivity<ActivitySignalGraphBinding, SignalGraphVM>() {

    private lateinit var dataSet: LineDataSet
    private var timeIndex = 0f
    private var samplingJob: Job? = null

    override val viewModel: SignalGraphVM by viewModels()

    override fun setupViewBinding(inflater: LayoutInflater) =
        ActivitySignalGraphBinding.inflate(inflater)

    override fun init(savedInstanceState: Bundle?) {
        initView()
        initListener()
        bindVM()
    }

    override fun onResume() {
        super.onResume()
        loadSingleNative(binding.viewNativeAd, NativeAdIdUtils.hasMediaId)
    }

    override fun onDestroy() {
        samplingJob?.cancel()
        super.onDestroy()
    }

    private fun initView() {
        setupChart(binding.emfChart)
    }

    private fun initListener() {
        binding.btnBack.setOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }

        binding.btnVolume.safeClickListener {
            viewModel.toggleSound()
        }

        binding.btnPremium.safeClickListener {
            startActivity(Intent(this, SubscriptionActivity::class.java))
        }

        binding.btnReset.setOnClickListener {
            resetChart()
        }

        binding.btnPause.setOnClickListener {
            viewModel.togglePause()
        }

        dataSet = createDataSet()
        val lineData = LineData(dataSet)
        binding.emfChart.data = lineData
        startChartSampling()
    }

    private fun bindVM() {
        MetalState.soundState.asLiveData().observe(this) {
            binding.btnVolume.setImageResource(
                if (it) R.drawable.ic_volume else R.drawable.ic_volume_slash
            )
        }

        MetalState.score.asLiveData().observe(this) {
            if (!viewModel.getPauseStateValue()) {
                binding.tvScore.text = it.toFloat().toString()
            }
        }

        MetalState.magnitude.asLiveData().observe(this) {
            if (!viewModel.getPauseStateValue()) {
                binding.tvTotalValue.text = getString(R.string.total_value_s_t, it.toString())
            }
        }

        MetalState.isMetalFound.asLiveData().observe(this) {
            if (!viewModel.getPauseStateValue()) {
                binding.tvDetected.text =
                    getString(if (it) R.string.metal_detected else R.string.no_metal_detected)
                binding.tvDetected.setTextColor(if (it) "#089D39".toColorInt() else "#D2212B".toColorInt())
            }
        }

        viewModel.pauseState.asLiveData().observe(this) {
            binding.btnPause.text =
                if (it) getString(R.string.resume) else getString(R.string.pause)
        }

        viewModel.hasPurchased.combine(
            viewModel.hasSensor
        ) { isSubscribed, hasSensor ->
            Pair(isSubscribed, hasSensor)
        }.asLiveData().observe(this) { (isSubscribed, hasSensor) ->
            binding.viewNativeAd.isVisible = !isSubscribed && !viewModel.isSubscribedAds
            binding.btnPremium.isVisible = !isSubscribed && hasSensor
        }
    }

    private fun setupChart(chart: LineChart) {
        chart.apply {
            description.isEnabled = false
            legend.isEnabled = false

            axisRight.isEnabled = false

            axisLeft.apply {
                axisMinimum = 0f
                axisMaximum = 210f
                textColor = Color.GRAY
                setDrawGridLines(true)
                enableGridDashedLine(8f, 8f, 0f)
            }

            xAxis.apply {
                position = XAxis.XAxisPosition.BOTTOM
                textColor = Color.GRAY
                setDrawGridLines(true)
                enableGridDashedLine(8f, 8f, 0f)
                granularity = 5f
            }
        }
    }

    private fun createDataSet(): LineDataSet {
        return LineDataSet(mutableListOf(), "EMF").apply {
            color = "#FAAF18".toColorInt()
            lineWidth = 3f
            setDrawCircles(false)
            setDrawValues(false)
            setDrawFilled(true)
            fillDrawable = ContextCompat.getDrawable(
                this@SignalGraphActivity,
                R.drawable.emf_chart_fill
            )
        }
    }

    private fun addMagnitudeToChart(value: Float) {
        val chart = binding.emfChart
        val data = chart.data ?: return

        dataSet.addEntry(Entry(timeIndex, value))
        timeIndex++

        if (dataSet.entryCount > 60) {
            dataSet.removeFirst()
        }

        data.notifyDataChanged()
        chart.notifyDataSetChanged()

        chart.setVisibleXRangeMaximum(60f)
        chart.moveViewToX(timeIndex)
    }

    private fun startChartSampling() {
        samplingJob?.cancel()

        samplingJob = lifecycleScope.launch {
            while (isActive) {
                if (!viewModel.getPauseStateValue()) {
                    val magnitude = MetalState.magnitude.value
                    addMagnitudeToChart(magnitude.toFloat())
                }
                delay(1.seconds)
            }
        }
    }

    private fun resetChart() {
        if (viewModel.getPauseStateValue()) {
            binding.tvScore.text = 0f.toString()

            binding.tvTotalValue.text = getString(R.string.total_value_s_t, 0f.toString())

            binding.tvDetected.text =
                getString(R.string.no_metal_detected)
            binding.tvDetected.setTextColor("#D2212B".toColorInt())
        }

        timeIndex = 0f

        dataSet = createDataSet()
        val newData = LineData(dataSet)

        binding.emfChart.apply {
            data = newData

            fitScreen()
            highlightValues(null)

            axisLeft.axisMinimum = 0f
            axisLeft.axisMaximum = 210f

            moveViewToX(0f)

            notifyDataSetChanged()
            invalidate()
        }
    }
}
