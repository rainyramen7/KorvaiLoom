package com.korvailoom.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.korvailoom.app.domain.model.SilkColor
import kotlin.math.roundToInt

object KorvaiColors {
    val Parchment = Color(0xFFF5EFE3)
    val ParchmentDeep = Color(0xFFECE2D0)
    val CardSurface = Color(0xFFFBF7EF)
    val HairlineBorder = Color(0xFFDFD3BE)
    val PrimaryInk = Color(0xFF2B1A12)
    val MutedInk = Color(0xFF756153)
    val ZariAccent = Color(0xFFB8841B)
    val ZariBright = Color(0xFFF0C75E)
    val ZariSoft = Color(0x26B8841B)

    val RosewoodLight = Color(0xFF74442A)
    val RosewoodMid = Color(0xFF4A2616)
    val RosewoodDark = Color(0xFF2B140B)
    val LoomBed = Color(0xFF201510)
    val WarpGuide = Color(0x24EBC891)
    val KhadiPlaceholder = Color(0xFFE7DEC9)
}

fun SilkColor.baseColor(): Color = Color(baseHex)
fun SilkColor.highlightColor(): Color = Color(highlightHex)
fun SilkColor.shadowColor(): Color = Color(shadowHex)

private object ParchmentTileCache {
    private val GRAIN_H = Color(0x0A3C230F)
    private val GRAIN_V = Color(0x083C230F)
    private val lock = Any()
    private val brushes = HashMap<Int, ShaderBrush>(2)

    fun getBrush(stepX: Int, stepY: Int, density: Density): ShaderBrush {
        val key = (stepX shl 16) or (stepY and 0xFFFF)
        synchronized(lock) {
            brushes[key]?.let { return it }
            val tile = ImageBitmap(width = stepX, height = stepY)
            val canvas = Canvas(tile)
            val drawScope = CanvasDrawScope()
            val tileSize = Size(stepX.toFloat(), stepY.toFloat())
            drawScope.draw(
                density = density,
                layoutDirection = LayoutDirection.Ltr,
                canvas = canvas,
                size = tileSize
            ) {
                drawRect(color = KorvaiColors.Parchment)
                drawRect(color = GRAIN_H, topLeft = Offset.Zero, size = Size(tileSize.width, 1f))
                drawRect(color = GRAIN_V, topLeft = Offset.Zero, size = Size(1f, tileSize.height))
            }
            val brush = ShaderBrush(ImageShader(tile, TileMode.Repeated, TileMode.Repeated))
            if (brushes.size >= 4) brushes.clear()
            brushes[key] = brush
            return brush
        }
    }
}

fun Modifier.atelierParchmentBackground(): Modifier = this.drawWithCache {
    val stepY = 4.dp.toPx().coerceAtLeast(3f).roundToInt().coerceAtLeast(3)
    val stepX = 6.dp.toPx().coerceAtLeast(4f).roundToInt().coerceAtLeast(4)
    val parchmentBrush = ParchmentTileCache.getBrush(stepX = stepX, stepY = stepY, density = this)
    onDrawBehind {
        drawRect(brush = parchmentBrush)
    }
}

private val KorvaiColorScheme = lightColorScheme(
    primary = KorvaiColors.ZariAccent,
    onPrimary = Color(0xFFFFFBF2),
    secondary = KorvaiColors.RosewoodMid,
    onSecondary = Color(0xFFFFFBF2),
    background = KorvaiColors.Parchment,
    onBackground = KorvaiColors.PrimaryInk,
    surface = KorvaiColors.CardSurface,
    onSurface = KorvaiColors.PrimaryInk,
    surfaceVariant = KorvaiColors.ParchmentDeep,
    onSurfaceVariant = KorvaiColors.MutedInk,
    outline = KorvaiColors.HairlineBorder
)

private val KorvaiTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        color = KorvaiColors.PrimaryInk
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        color = KorvaiColors.PrimaryInk
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        color = KorvaiColors.PrimaryInk
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        color = KorvaiColors.ZariAccent
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        color = KorvaiColors.MutedInk
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        color = KorvaiColors.PrimaryInk
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        color = KorvaiColors.MutedInk
    )
)

@Composable
fun KorvaiTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = KorvaiColorScheme,
        typography = KorvaiTypography,
        content = content
    )
}
