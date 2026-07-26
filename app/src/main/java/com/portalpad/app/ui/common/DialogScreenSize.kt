package com.portalpad.app.ui.common

import android.content.Context
import android.util.DisplayMetrics
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.DpSize

/**
 * The REAL display size expressed in the CURRENT composition's dp — the size a
 * full-screen overlay must use INSIDE a [androidx.compose.ui.window.Dialog].
 *
 * WHY (Pixel 8 Pro, 2026-07-25):
 * The phone UI pins its own density (PinnedDensityActivity, TARGET_WIDTH_DP =
 * 411) so every device lays out 411dp wide. A Dialog gets its OWN window, and
 * that window is sized from the DISPLAY's configuration — which reflects the
 * user's Display-size setting, not our pinned override. When the two disagree,
 * `fillMaxSize()` inside the dialog fills a canvas of
 *     realPx * (deviceDpWidth / 411)
 * and anything centered or bottom-anchored in it lands off-screen.
 *
 * SH's Pixel: 1008x2244px, density override 306dpi → the system reports a
 * 527dp-wide screen while we render at 411dp → canvas 1.28x too wide, so the
 * radial wheels were pushed ~140px right and their lower half fell off the
 * bottom edge (screenshot pp-wheel.png). The S24 shows no symptom because its
 * device width (~360dp) is NARROWER than 411, so the error pulls content
 * inward instead of off-screen.
 *
 * This is deliberately NOT device-gated: any phone whose Display-size setting
 * yields a dp width above 411 hits it, Samsung included.
 *
 * Returns null when the metrics can't be read, so callers can fall back to
 * [androidx.compose.foundation.layout.fillMaxSize].
 */
/**
 * Navigation-bar height, asked of the WINDOW MANAGER rather than of inset
 * dispatch, in the CURRENT composition's dp.
 *
 * WHY (Pixel 8 Pro, 2026-07-26): the quick wheel's bottom chips sat UNDER the
 * 3-button navigation bar. Its DIAG-INSET line read
 * `dialog=0.0.dp fallback=0.0.dp applied=0.0.dp` — i.e. BOTH the dialog window
 * AND the activity reported no nav-bar inset, because the trackpad window is
 * fullscreen and the bar floats over it. With no inset to honour, content
 * bottom-anchors to the true screen edge and the system bar covers it — a
 * mis-tap hazard (Home instead of "Widget Overlay").
 *
 * `getInsetsIgnoringVisibility` returns the bar's height even when it is
 * hidden or overlaid, which is exactly the "how much room does the bar want"
 * question. Callers should take this as a FLOOR alongside any dispatched
 * inset, never as a replacement — on devices where dispatch works (S24) the
 * dispatched value already wins and nothing changes.
 *
 * Returns 0.dp below API 30 or if the query fails.
 */
@Composable
fun rememberNavigationBarBottomDp(): androidx.compose.ui.unit.Dp {
    val ctx = LocalContext.current
    val density = LocalDensity.current
    return remember(ctx, density.density) {
        val px = runCatching {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
                val wm = ctx.getSystemService(Context.WINDOW_SERVICE) as WindowManager
                wm.currentWindowMetrics.windowInsets
                    .getInsetsIgnoringVisibility(
                        android.view.WindowInsets.Type.navigationBars(),
                    ).bottom
            } else {
                0
            }
        }.getOrDefault(0)
        with(density) { px.coerceAtLeast(0).toDp() }
    }
}

@Composable
fun rememberRealScreenSizeDp(): DpSize? {
    val ctx = LocalContext.current
    val density = LocalDensity.current
    return remember(ctx, density.density) {
        val px = runCatching {
            val wm = ctx.getSystemService(Context.WINDOW_SERVICE) as WindowManager
            val m = DisplayMetrics()
            @Suppress("DEPRECATION") wm.defaultDisplay.getRealMetrics(m)
            m.widthPixels to m.heightPixels
        }.getOrNull()
        if (px == null || px.first <= 0 || px.second <= 0) {
            null
        } else {
            with(density) { DpSize(px.first.toDp(), px.second.toDp()) }
        }
    }
}
