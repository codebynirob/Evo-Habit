package com.example.ui.performance

import android.app.Activity
import android.content.Context
import android.hardware.display.DisplayManager
import android.os.Build
import android.view.Display
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

@Immutable
data class DisplayPerformanceInfo(
    val currentRefreshRateHz: Int = 60,
    val peakRefreshRateHz: Int = 60,
    val supportedRatesHz: List<Int> = listOf(60),
    val isHighRefreshActive: Boolean = false
) {
    val refreshBadgeText: String
        get() = "${peakRefreshRateHz}Hz"
}

enum class DeviceWindowSizeClass {
    COMPACT_SMALL, // < 360.dp (compact/small phones)
    COMPACT,       // 360.dp .. 599.dp (standard & large portrait phones)
    MEDIUM,        // 600.dp .. 839.dp (foldables, phablets in landscape, small tablets)
    EXPANDED       // >= 840.dp (tablets, desktop/DeX, wide landscape)
}

@Immutable
data class AdaptiveDeviceSpec(
    val sizeClass: DeviceWindowSizeClass,
    val screenWidthDp: Dp,
    val screenHeightDp: Dp,
    val isLandscape: Boolean,
    val isCompactHeight: Boolean,
    val isTwoPaneLayout: Boolean,
    val leftPaneWeight: Float,
    val rightPaneWeight: Float,
    val horizontalPadding: Dp,
    val cardSpacing: Dp,
    val heroRingSize: Dp,
    val habitColumns: Int,
    val maxModalWidth: Dp,
    val bottomContentPadding: Dp
)

object DisplayRefreshRateOptimizer {

    /**
     * Negotiates the highest available hardware display refresh rate (e.g., 90Hz, 120Hz, 144Hz, 165Hz)
     * matching the native physical resolution of the smartphone's display panel.
     */
    fun enablePeakRefreshRate(activity: Activity): DisplayPerformanceInfo {
        val window = activity.window ?: return DisplayPerformanceInfo()
        val display = getActivityDisplay(activity) ?: return DisplayPerformanceInfo()

        return try {
            val supportedModes = display.supportedModes
            val currentMode = display.mode

            // Filter modes that keep the native physical resolution (or all modes if none match)
            val nativeResolutionModes = supportedModes.filter {
                it.physicalWidth == currentMode.physicalWidth &&
                    it.physicalHeight == currentMode.physicalHeight
            }.ifEmpty { supportedModes.toList() }

            val peakMode = nativeResolutionModes.maxByOrNull { it.refreshRate } ?: currentMode
            val peakHz = peakMode.refreshRate.roundToInt().coerceAtLeast(60)
            val currentHz = currentMode.refreshRate.roundToInt().coerceAtLeast(60)
            val allRates = supportedModes
                .map { it.refreshRate.roundToInt() }
                .distinct()
                .sorted()

            val layoutParams = window.attributes
            var paramsChanged = false

            if (layoutParams.preferredDisplayModeId != peakMode.modeId) {
                layoutParams.preferredDisplayModeId = peakMode.modeId
                paramsChanged = true
            }
            if (layoutParams.preferredRefreshRate != peakMode.refreshRate) {
                layoutParams.preferredRefreshRate = peakMode.refreshRate
                paramsChanged = true
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                // Ensure minimal post-processing latency when supported
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    try {
                        window.attributes.layoutInDisplayCutoutMode =
                            WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                    } catch (_: Exception) {
                    }
                }
            }

            if (paramsChanged) {
                window.attributes = layoutParams
            }

            DisplayPerformanceInfo(
                currentRefreshRateHz = maxOf(currentHz, peakHz),
                peakRefreshRateHz = peakHz,
                supportedRatesHz = allRates.ifEmpty { listOf(peakHz) },
                isHighRefreshActive = peakHz > 60
            )
        } catch (_: Exception) {
            val fallbackHz = try {
                display.refreshRate.roundToInt().coerceAtLeast(60)
            } catch (_: Exception) {
                60
            }
            DisplayPerformanceInfo(
                currentRefreshRateHz = fallbackHz,
                peakRefreshRateHz = fallbackHz,
                supportedRatesHz = listOf(fallbackHz),
                isHighRefreshActive = fallbackHz > 60
            )
        }
    }

    fun readDisplayPerformanceInfo(context: Context): DisplayPerformanceInfo {
        val displayManager = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
        val display = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)
            ?: return DisplayPerformanceInfo()

        return try {
            val modes = display.supportedModes
            val active = display.mode
            val peakHz = (modes.maxOfOrNull { it.refreshRate } ?: active.refreshRate)
                .roundToInt()
                .coerceAtLeast(60)
            val currentHz = active.refreshRate.roundToInt().coerceAtLeast(60)
            val rates = modes.map { it.refreshRate.roundToInt() }.distinct().sorted()
            DisplayPerformanceInfo(
                currentRefreshRateHz = maxOf(currentHz, peakHz),
                peakRefreshRateHz = peakHz,
                supportedRatesHz = rates.ifEmpty { listOf(peakHz) },
                isHighRefreshActive = peakHz > 60
            )
        } catch (_: Exception) {
            DisplayPerformanceInfo()
        }
    }

    private fun getActivityDisplay(activity: Activity): Display? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                activity.display
            } else {
                @Suppress("DEPRECATION")
                activity.windowManager.defaultDisplay
            }
        } catch (_: Exception) {
            null
        }
    }
}

@Composable
fun rememberDisplayPerformanceInfo(): DisplayPerformanceInfo {
    val context = LocalContext.current
    var info by remember {
        mutableStateOf(DisplayRefreshRateOptimizer.readDisplayPerformanceInfo(context))
    }

    DisposableEffect(context) {
        val displayManager = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
        val listener = object : DisplayManager.DisplayListener {
            override fun onDisplayAdded(displayId: Int) {}
            override fun onDisplayRemoved(displayId: Int) {}
            override fun onDisplayChanged(displayId: Int) {
                if (displayId == Display.DEFAULT_DISPLAY) {
                    (context as? Activity)?.let { act ->
                        info = DisplayRefreshRateOptimizer.enablePeakRefreshRate(act)
                    } ?: run {
                        info = DisplayRefreshRateOptimizer.readDisplayPerformanceInfo(context)
                    }
                }
            }
        }
        displayManager?.registerDisplayListener(listener, null)
        (context as? Activity)?.let { act ->
            info = DisplayRefreshRateOptimizer.enablePeakRefreshRate(act)
        }
        onDispose {
            displayManager?.unregisterDisplayListener(listener)
        }
    }

    return info
}

fun computeAdaptiveDeviceSpec(maxWidth: Dp, maxHeight: Dp): AdaptiveDeviceSpec {
    val isLandscape = maxWidth > maxHeight && maxWidth >= 540.dp
    val isCompactHeight = maxHeight < 500.dp
    val sizeClass = when {
        maxWidth < 360.dp -> DeviceWindowSizeClass.COMPACT_SMALL
        maxWidth < 600.dp -> DeviceWindowSizeClass.COMPACT
        maxWidth < 840.dp -> DeviceWindowSizeClass.MEDIUM
        else -> DeviceWindowSizeClass.EXPANDED
    }

    val isTwoPane = sizeClass == DeviceWindowSizeClass.MEDIUM ||
        sizeClass == DeviceWindowSizeClass.EXPANDED ||
        (isLandscape && maxWidth >= 560.dp)

    val horizontalPadding = when {
        maxWidth < 330.dp -> 10.dp
        sizeClass == DeviceWindowSizeClass.COMPACT_SMALL -> 12.dp
        sizeClass == DeviceWindowSizeClass.COMPACT -> 16.dp
        sizeClass == DeviceWindowSizeClass.MEDIUM -> 20.dp
        else -> 28.dp
    }

    val cardSpacing = when {
        isCompactHeight -> 10.dp
        sizeClass == DeviceWindowSizeClass.COMPACT_SMALL -> 11.dp
        sizeClass == DeviceWindowSizeClass.COMPACT -> 14.dp
        sizeClass == DeviceWindowSizeClass.MEDIUM -> 16.dp
        else -> 18.dp
    }

    val heroRingSize = when {
        maxWidth < 330.dp -> 78.dp
        isCompactHeight -> 84.dp
        sizeClass == DeviceWindowSizeClass.COMPACT_SMALL -> 86.dp
        sizeClass == DeviceWindowSizeClass.COMPACT -> 98.dp
        sizeClass == DeviceWindowSizeClass.MEDIUM -> 98.dp
        else -> 110.dp
    }

    val habitColumns = when {
        sizeClass == DeviceWindowSizeClass.EXPANDED && maxWidth >= 960.dp -> 2
        else -> 1
    }

    val leftWeight = when {
        sizeClass == DeviceWindowSizeClass.EXPANDED -> 0.42f
        isLandscape && isCompactHeight -> 0.44f
        else -> 0.46f
    }

    val maxModalWidth = when (sizeClass) {
        DeviceWindowSizeClass.COMPACT_SMALL -> 336.dp
        DeviceWindowSizeClass.COMPACT -> 430.dp
        DeviceWindowSizeClass.MEDIUM -> 500.dp
        DeviceWindowSizeClass.EXPANDED -> 540.dp
    }

    val bottomContentPadding = if (isCompactHeight) 104.dp else 124.dp

    return AdaptiveDeviceSpec(
        sizeClass = sizeClass,
        screenWidthDp = maxWidth,
        screenHeightDp = maxHeight,
        isLandscape = isLandscape,
        isCompactHeight = isCompactHeight,
        isTwoPaneLayout = isTwoPane,
        leftPaneWeight = leftWeight,
        rightPaneWeight = 1f - leftWeight,
        horizontalPadding = horizontalPadding,
        cardSpacing = cardSpacing,
        heroRingSize = heroRingSize,
        habitColumns = habitColumns,
        maxModalWidth = maxModalWidth,
        bottomContentPadding = bottomContentPadding
    )
}
