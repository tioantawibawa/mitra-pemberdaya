package id.bri.mitrapemberdaya.core.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val MitraLightColors = lightColorScheme(
    primary = NavyPrimary,
    onPrimary = OnPrimary,
    secondary = BlueSecondary,
    onSecondary = OnPrimary,
    tertiary = OrangeAccent,
    onTertiary = OnPrimary,
    background = SurfaceWhite,
    onBackground = TextPrimary,
    surface = SurfaceWhite,
    onSurface = TextPrimary,
    surfaceVariant = CardBackground,
    onSurfaceVariant = TextSecondary,
    error = DangerRed,
    onError = OnPrimary,
)

// Dark mode = P1 (docs/01-prd F12).
private val MitraDarkColors = darkColorScheme(
    primary = NavyPrimaryDark,
    onPrimary = OnPrimaryDark,
    secondary = BlueSecondaryDark,
    onSecondary = OnPrimaryDark,
    tertiary = OrangeAccentDark,
    onTertiary = OnPrimaryDark,
    background = BackgroundDark,
    onBackground = TextPrimaryDark,
    surface = SurfaceDark,
    onSurface = TextPrimaryDark,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = TextSecondaryDark,
    error = DangerRedDark,
    onError = OnPrimaryDark,
)

@Composable
fun MitraTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) MitraDarkColors else MitraLightColors,
        typography = MitraTypography,
        content = content,
    )
}
