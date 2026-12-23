package com.styleuikit.liquidglass.kit

import android.content.Context
import android.os.Build
import android.view.Window
import android.view.WindowManager
import androidx.annotation.RequiresApi
import androidx.core.graphics.ColorUtils
import com.styleuikit.liquidglass.GlassFallback
import kotlin.math.min

/**
 * Glass for windows of their own: dialogs, the loading dialog and the bottom sheet.
 *
 * The in-app blur engine only sees the activity's own window, so a dialog cannot frost what is
 * behind it that way. From Android 12 the system can: the window's background is blurred by the
 * compositor (cross-window blur). When that is available the surface is left translucent over the
 * blur; when it is not (older Android, battery saver, or a device without it) the surface is made
 * opaque instead, so text never sits on an unblurred, busy backdrop - even a 4% leak showed a
 * saturated button behind the sheet as a ghost.
 */
internal object GlassWindow {

    /** False under [GlassFallback] too, so switching it on shows what an older device shows. */
    fun blurAvailable(context: Context): Boolean =
        !GlassFallback.enabled &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            context.getSystemService(WindowManager::class.java)?.isCrossWindowBlurEnabled == true

    fun surfaceColor(context: Context, blurred: Boolean): Int =
        ColorUtils.setAlphaComponent(Kit.solid(context), if (blurred) 0xC4 else 0xFF)

    /**
     * Floating window: rounded glass background, width capped at [maxWidthDp] (or wrapping its
     * content when [fillWidth] is false), the system blur behind it where available.
     */
    fun dressFloating(window: Window, context: Context, cornerDp: Float, maxWidthDp: Float, fillWidth: Boolean) {
        val blurred = blurAvailable(context)
        val radius = Kit.dp(context, cornerDp)
        window.setBackgroundDrawable(
            android.graphics.drawable.LayerDrawable(
                arrayOf(
                    Kit.rounded(surfaceColor(context, blurred), radius),
                    com.styleuikit.liquidglass.GlassRimDrawable(context, FloatArray(8) { radius }),
                ),
            ),
        )
        val screen = context.resources.displayMetrics.widthPixels
        val width = if (fillWidth) {
            min(screen - Kit.px(context, 48f), Kit.px(context, maxWidthDp))
        } else {
            WindowManager.LayoutParams.WRAP_CONTENT
        }
        window.setLayout(width, WindowManager.LayoutParams.WRAP_CONTENT)
        window.setDimAmount(if (blurred) 0.28f else 0.5f)
        if (blurred && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            blur(window, context, backgroundDp = 36f, behindDp = 10f)
        }
    }

    /** Full-screen window (the bottom sheet): blur and dim whatever is behind it. */
    fun dressFullScreen(window: Window, context: Context) {
        val blurred = blurAvailable(context)
        window.setDimAmount(if (blurred) 0.24f else 0.45f)
        if (blurred && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            blur(window, context, backgroundDp = 0f, behindDp = 14f)
        }
    }

    @RequiresApi(Build.VERSION_CODES.S)
    private fun blur(window: Window, context: Context, backgroundDp: Float, behindDp: Float) {
        if (backgroundDp > 0f) window.setBackgroundBlurRadius(Kit.px(context, backgroundDp))
        if (behindDp > 0f) {
            window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
            window.attributes = window.attributes.also { it.blurBehindRadius = Kit.px(context, behindDp) }
        }
    }
}
