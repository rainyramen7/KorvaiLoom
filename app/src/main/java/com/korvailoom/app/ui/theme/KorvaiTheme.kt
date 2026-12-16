package com.korvailoom.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.korvailoom.app.domain.model.SilkColor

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

fun Modifier.atelierParchmentBackground(): Modifier = this.drawBehind {
    drawRect(color = KorvaiColors.Parchment)
    val grainH = Color(0x0A3C230F)
    val grainV = Color(0x083C230F)
    val stepY = 4.dp.toPx().coerceAtLeast(3f)
    val stepX = 6.dp.toPx().coerceAtLeast(4f)
    var y = 0f
    while (y < size.height) {
        drawRect(color = grainH, topLeft = Offset(0f, y), size = Size(size.width, 1f))
        y += stepY
    }
    var x = 0f
    while (x < size.width) {
        drawRect(color = grainV, topLeft = Offset(x, 0f), size = Size(1f, size.height))
        x += stepX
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
