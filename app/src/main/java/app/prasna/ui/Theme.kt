package app.prasna.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.prasna.core.Planet
import app.prasna.data.ThemeMode

val Maroon = Color(0xFF8E2450)
val Saffron = Color(0xFFF39C12)
val Cream = Color(0xFFFFF8F1)
val Good = Color(0xFF2E7D32)
val Bad = Color(0xFFC62828)
val Neutral = Color(0xFF6D6A75)

private val Light = lightColorScheme(
    primary = Maroon,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFD9E4),
    onPrimaryContainer = Color(0xFF3E0021),
    secondary = Color(0xFFB86E00),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFE0B2),
    onSecondaryContainer = Color(0xFF2E1500),
    tertiary = Color(0xFF00796B),
    tertiaryContainer = Color(0xFFB2DFDB),
    background = Cream,
    onBackground = Color(0xFF221A1D),
    surface = Cream,
    onSurface = Color(0xFF221A1D),
    surfaceVariant = Color(0xFFF2E4E6),
    onSurfaceVariant = Color(0xFF524347),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFFFCF8),
    surfaceContainer = Color(0xFFFBF0EA),
    surfaceContainerHigh = Color(0xFFF6E9E3),
    outline = Color(0xFF857377),
    outlineVariant = Color(0xFFD8C2C6),
    error = Bad,
)

private val Dark = darkColorScheme(
    primary = Color(0xFFFFB0CB),
    onPrimary = Color(0xFF5E1134),
    primaryContainer = Color(0xFF7A2C4B),
    onPrimaryContainer = Color(0xFFFFD9E4),
    secondary = Color(0xFFFFC870),
    onSecondary = Color(0xFF452B00),
    secondaryContainer = Color(0xFF633F00),
    onSecondaryContainer = Color(0xFFFFDDB3),
    tertiary = Color(0xFF80CBC4),
    background = Color(0xFF17121A),
    onBackground = Color(0xFFEDE0E3),
    surface = Color(0xFF17121A),
    onSurface = Color(0xFFEDE0E3),
    surfaceVariant = Color(0xFF3A2F34),
    onSurfaceVariant = Color(0xFFD8C2C6),
    surfaceContainerLowest = Color(0xFF120D14),
    surfaceContainerLow = Color(0xFF1F1922),
    surfaceContainer = Color(0xFF241D27),
    surfaceContainerHigh = Color(0xFF2E2731),
    outline = Color(0xFFA08C91),
    outlineVariant = Color(0xFF524347),
    error = Color(0xFFFF8A80),
)

@Composable
fun PrasnaTheme(mode: ThemeMode, content: @Composable () -> Unit) {
    val dark = when (mode) {
        ThemeMode.AUTO -> isSystemInDarkTheme()
        ThemeMode.DAY -> false
        ThemeMode.NIGHT -> true
    }
    MaterialTheme(
        colorScheme = if (dark) Dark else Light,
        shapes = Shapes(
            small = RoundedCornerShape(10.dp),
            medium = RoundedCornerShape(16.dp),
            large = RoundedCornerShape(24.dp),
        ),
    ) {
        // Surface sets the default content colour, so text is readable in night mode.
        Surface(color = MaterialTheme.colorScheme.background, contentColor = MaterialTheme.colorScheme.onBackground) { content() }
    }
}

/** Planet colours used in charts and chips. */
fun planetColor(p: Planet): Color = when (p) {
    Planet.SUN -> Color(0xFFE65100)
    Planet.MOON -> Color(0xFF5C6BC0)
    Planet.MARS -> Color(0xFFD32F2F)
    Planet.MERCURY -> Color(0xFF2E7D32)
    Planet.JUPITER -> Color(0xFFB8860B)
    Planet.VENUS -> Color(0xFFAD1457)
    Planet.SATURN -> Color(0xFF37474F)
    Planet.RAHU -> Color(0xFF6A1B9A)
    Planet.KETU -> Color(0xFF795548)
    else -> Color(0xFF607D8B)
}

fun weightColor(w: Int) = when {
    w > 0 -> Good
    w < 0 -> Bad
    else -> Neutral
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier = modifier.padding(top = 18.dp, bottom = 8.dp), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
}

@Composable
fun Pill(text: String, color: Color, modifier: Modifier = Modifier) {
    Surface(color = color.copy(alpha = 0.14f), contentColor = color, shape = RoundedCornerShape(50), modifier = modifier) {
        Box(Modifier.padding(PaddingValues(horizontal = 10.dp, vertical = 4.dp))) {
            Text(text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}
