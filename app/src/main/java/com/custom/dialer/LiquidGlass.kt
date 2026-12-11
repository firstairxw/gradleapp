package com.custom.dialer

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy

/**
 * True GPU Liquid Glass surface powered by Kyant0 Backdrop:
 * Captures the sibling backdrop layer (matte black + scrolling text/avatars) and applies
 * real vibrancy, Gaussian blur, SDF edge lens refraction, and chromatic aberration.
 */
fun Modifier.realLiquidGlass(
    backdrop: Backdrop,
    shape: Shape = RoundedCornerShape(28.dp),
    blurRadius: Dp = 14.dp,
    refractionHeight: Dp = 16.dp,
    refractionAmount: Dp = 30.dp,
    surfaceTint: Color = Color(0xCC18181A),
    chromaticAberration: Boolean = true,
    disableShadow: Boolean = false
): Modifier = if (disableShadow) {
    this.drawBackdrop(
        backdrop = backdrop,
        shape = { shape },
        shadow = null,
        effects = {
            vibrancy()
            blur(blurRadius.toPx())
            lens(refractionHeight.toPx(), refractionAmount.toPx(), chromaticAberration)
        },
        onDrawSurface = {
            drawRect(surfaceTint)
        }
    )
} else {
    this.drawBackdrop(
        backdrop = backdrop,
        shape = { shape },
        effects = {
            vibrancy()
            blur(blurRadius.toPx())
            lens(refractionHeight.toPx(), refractionAmount.toPx(), chromaticAberration)
        },
        onDrawSurface = {
            drawRect(surfaceTint)
        }
    )
}

fun Modifier.realLiquidGlassCircle(
    backdrop: Backdrop,
    blurRadius: Dp = 14.dp,
    refractionHeight: Dp = 16.dp,
    refractionAmount: Dp = 30.dp,
    surfaceTint: Color = Color(0xB318181A),
    disableShadow: Boolean = false
): Modifier = this.realLiquidGlass(
    backdrop = backdrop,
    shape = CircleShape,
    blurRadius = blurRadius,
    refractionHeight = refractionHeight,
    refractionAmount = refractionAmount,
    surfaceTint = surfaceTint,
    chromaticAberration = true,
    disableShadow = disableShadow
)
