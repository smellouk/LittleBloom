package io.github.smellouk.littlebloom.android

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.os.Build
import android.view.View
import androidx.compose.ui.unit.DpSize
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.createBitmap
import io.github.smellouk.littlebloom.core.designsystem.resources.Res
import io.github.smellouk.littlebloom.core.designsystem.theme.widgetCover
import io.github.smellouk.littlebloom.core.domain.summary.WidgetDay
import io.github.smellouk.littlebloom.core.model.BabyTheme

/** The picture behind the widget and the colour it fades into. */
internal class DayWidgetCover(val art: Bitmap, val color: Int)

internal suspend fun loadCover(context: Context, day: WidgetDay?): DayWidgetCover =
    loadCover(context, day?.theme ?: BabyTheme(), day?.sleeping == true)

internal suspend fun loadCover(context: Context, theme: BabyTheme, sleeping: Boolean): DayWidgetCover {
    val night = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
    val cover =
        theme.widgetCover(
            sleeping = sleeping,
            systemDark = night == Configuration.UI_MODE_NIGHT_YES,
        )
    val bytes = Res.readBytes("drawable/${cover.art}.webp")
    return DayWidgetCover(BitmapFactory.decodeByteArray(bytes, 0, bytes.size), cover.color)
}

/**
 * The artwork at the end of the widget, fading into the colour behind the text and the buttons.
 * Drawn as one picture because widgets have no gradients with changing colours, and launchers
 * before Android 12 can't clip corners.
 */
internal fun DayWidgetCover.draw(
    context: Context,
    size: DpSize,
    cornerDp: Float? = null,
    shadeButtons: Boolean = true,
): Bitmap {
    val density = context.resources.displayMetrics.density
    val width = size.width.value * density
    val height = size.height.value * density
    val bitmap = createBitmap(width.toInt().coerceAtLeast(1), height.toInt().coerceAtLeast(1))
    val canvas = Canvas(bitmap)
    val rtl = context.resources.configuration.layoutDirection == View.LAYOUT_DIRECTION_RTL

    val side = height.coerceIn(width * MIN_ART_WIDTH, width)
    val left = if (rtl) 0f else width - side
    val top = (height - side) * ART_TOP
    val art = RectF(left, top, left + side, top + side)
    val fadeStart = if (rtl) art.right else art.left
    // Larger text reaches further over the picture, so the colour behind it does too.
    val fade =
        ART_FADE *
            context.resources.configuration.fontScale
                .coerceAtLeast(1f)
    val fadeEnd = fadeStart + side * fade * if (rtl) -1 else 1

    canvas.drawColor(color)
    canvas.drawBitmap(this.art, null, art, Paint(Paint.FILTER_BITMAP_FLAG))
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    // Eased, because a straight ramp shows as an edge where it starts.
    val shades = FADE_ALPHAS.map { ColorUtils.setAlphaComponent(color, it) }.toIntArray()
    paint.shader = LinearGradient(fadeStart, 0f, fadeEnd, 0f, shades, null, Shader.TileMode.CLAMP)
    canvas.drawRect(0f, 0f, width, height, paint)
    if (shadeButtons) {
        val clear = ColorUtils.setAlphaComponent(color, 0)
        val strong = ColorUtils.setAlphaComponent(color, BOTTOM_ALPHA)
        val buttonsTop = height - BUTTONS_DP * density
        paint.shader =
            LinearGradient(
                0f,
                buttonsTop - BUTTONS_FADE_DP * density,
                0f,
                buttonsTop,
                clear,
                strong,
                Shader.TileMode.CLAMP,
            )
        canvas.drawRect(0f, 0f, width, height, paint)
    }
    return rounded(bitmap, cornerDp?.let { it * density } ?: widgetRadius(context))
}

private fun rounded(source: Bitmap, radius: Float): Bitmap {
    val result = createBitmap(source.width, source.height)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    paint.shader = BitmapShader(source, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
    Canvas(result).drawRoundRect(0f, 0f, source.width.toFloat(), source.height.toFloat(), radius, radius, paint)
    return result
}

private fun widgetRadius(context: Context): Float =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        context.resources.getDimension(android.R.dimen.system_app_widget_background_radius)
    } else {
        RADIUS_DP * context.resources.displayMetrics.density
    }

private const val MIN_ART_WIDTH = 0.6f
private const val ART_TOP = 0.5f
private const val ART_FADE = 0.7f
private val FADE_ALPHAS = listOf(255, 245, 205, 128, 50, 10, 0)
private const val BOTTOM_ALPHA = 230
private const val BUTTONS_DP = 68f
private const val BUTTONS_FADE_DP = 40f
private const val RADIUS_DP = 28f
