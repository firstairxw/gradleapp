package com.custom.dialer

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy

fun Modifier.realLiquidGlass(
    backdrop: Backdrop,
    shape: Shape = RoundedCornerShape(28.dp),
    blurRadius: Dp = 16.dp,
    refractionHeight: Dp = 18.dp,
    refractionAmount: Dp = 34.dp,
    surfaceTint: Color = Color(0xC81C1C20),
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
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.08f),
                        surfaceTint,
                        Color.Black.copy(alpha = 0.25f)
                    )
                )
            )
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
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.08f),
                        surfaceTint,
                        Color.Black.copy(alpha = 0.25f)
                    )
                )
            )
        }
    )
}

fun Modifier.realLiquidGlassCircle(
    backdrop: Backdrop,
    blurRadius: Dp = 16.dp,
    refractionHeight: Dp = 18.dp,
    refractionAmount: Dp = 34.dp,
    surfaceTint: Color = Color(0xB81C1C20),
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
