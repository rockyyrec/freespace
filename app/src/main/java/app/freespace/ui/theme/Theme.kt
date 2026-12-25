package app.freespace.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Design system freespace: modern & chill.
 *
 * Palet tenang berbasis slate gelap dengan aksen mint dan violet lembut,
 * sudut membulat besar, dan tipografi santai yang tetap terbaca.
 */
object FreespaceColors {
    val Mint = Color(0xFF5EEAD4)
    val MintDeep = Color(0xFF0F766E)
    val Violet = Color(0xFFA78BFA)
    val Lavender = Color(0xFF7C3AED)
    val MindfulGreen = Color(0xFF059669)
    val Sky = Color(0xFF7DD3FC)
    val Ink = Color(0xFF0B1220)
    val Slate = Color(0xFF111C2E)
    val SlateSoft = Color(0xFF1A2942)
    val Mist = Color(0xFFE6F2F0)
    val MistDim = Color(0xFF9FB3C8)
    val Cloud = Color(0xFFF4F8F7)
    val CloudCard = Color(0xFFFFFFFF)
    val InkText = Color(0xFF12212E)
    val InkDim = Color(0xFF5B7183)
}

private val DarkColors = darkColorScheme(
    primary = FreespaceColors.Mint,
    onPrimary = Color(0xFF04211C),
    primaryContainer = Color(0xFF134E4A),
    onPrimaryContainer = Color(0xFFCCFBF1),
    secondary = FreespaceColors.Violet,
    onSecondary = Color(0xFF2A1650),
    secondaryContainer = Color(0xFF3B2A63),
    onSecondaryContainer = Color(0xFFEDE9FE),
    tertiary = FreespaceColors.Sky,
    background = FreespaceColors.Ink,
    onBackground = FreespaceColors.Mist,
    surface = FreespaceColors.Slate,
    onSurface = FreespaceColors.Mist,
    surfaceVariant = FreespaceColors.SlateSoft,
    onSurfaceVariant = FreespaceColors.MistDim,
    outline = Color(0xFF2C3E57),
    outlineVariant = Color(0xFF22334D)
)

private val LightColors = lightColorScheme(
    primary = FreespaceColors.Lavender,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEDE9FE),
    onPrimaryContainer = Color(0xFF2A1650),
    secondary = FreespaceColors.MindfulGreen,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD1FAE5),
    onSecondaryContainer = Color(0xFF04211C),
    tertiary = Color(0xFF0284C7),
    background = Color(0xFFFAF5FF),
    onBackground = Color(0xFF0F172A),
    surface = FreespaceColors.CloudCard,
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFF3EFFF),
    onSurfaceVariant = Color(0xFF475569),
    outline = Color(0xFFD9CCF5),
    outlineVariant = Color(0xFFEFE7FC)
)

private val FreespaceShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

private val FreespaceTypography = Typography(
    headlineMedium = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.5).sp
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 21.sp,
        lineHeight = 27.sp
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 17.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
)

@Composable
fun FreespaceTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        shapes = FreespaceShapes,
        typography = FreespaceTypography,
        content = content
    )
}
