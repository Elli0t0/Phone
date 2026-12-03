package io.github.elli0t0.phone.core.design

import androidx.compose.material3.Typography
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import io.github.elli0t0.phone.R
import io.github.elli0t0.phone.data.settings.model.FontStyle

// App typeface: Inter (OFL, see assets/inter/LICENSE.txt) for Latin
// text. Inter has no Arabic-script glyphs, so Persian text falls
// back to the system font automatically.
val PhoneFontFamily = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold)
)

/** Typeface for a [FontStyle]: Inter, or the system font. */
fun fontFamilyFor(fontStyle: FontStyle): FontFamily =
    if (fontStyle == FontStyle.INTER) PhoneFontFamily else FontFamily.Default

// Text direction is LTR everywhere (0.4.0): with Persian selected
// the screens look exactly like English — all text starts at the
// left, only the words are Persian. The layout itself is always LTR.
private fun TextStyle.ltr() = copy(textDirection = TextDirection.Ltr)

// App typographic scale, in the effective font.
fun phoneTypography(fontStyle: FontStyle): Typography {
    val family = fontFamilyFor(fontStyle)
    return Typography(
    displayLarge = TextStyle(
        fontFamily = family,
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.4).sp
    ),
    displayMedium = TextStyle(
        fontFamily = family,
        fontWeight = FontWeight.Normal,
        fontSize = 45.sp,
        lineHeight = 52.sp
    ),
    displaySmall = TextStyle(
        fontFamily = family,
        fontWeight = FontWeight.Normal,
        fontSize = 36.sp,
        lineHeight = 44.sp
    ),
    headlineLarge = TextStyle(
        fontFamily = family,
        fontWeight = FontWeight.Normal,
        fontSize = 32.sp,
        lineHeight = 40.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = family,
        fontWeight = FontWeight.SemiBold,
        fontSize = 28.sp,
        lineHeight = 34.sp
    ),
    titleLarge = TextStyle(
        fontFamily = family,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp
    ),
    titleMedium = TextStyle(
        fontFamily = family,
        fontWeight = FontWeight.Normal,
        fontSize = 17.sp,
        lineHeight = 22.sp
    ),
    titleSmall = TextStyle(
        fontFamily = family,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = family,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = family,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontFamily = family,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelLarge = TextStyle(
        fontFamily = family,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontFamily = family,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 16.sp
    )
    ).let { t ->
        // All 15 M3 styles, including headlineSmall and labelSmall
        // (which keep their M3 defaults above and only gain the
        // LTR direction here).
        t.copy(
            displayLarge = t.displayLarge.ltr(),
            displayMedium = t.displayMedium.ltr(),
            displaySmall = t.displaySmall.ltr(),
            headlineLarge = t.headlineLarge.ltr(),
            headlineMedium = t.headlineMedium.ltr(),
            headlineSmall = t.headlineSmall.ltr(),
            titleLarge = t.titleLarge.ltr(),
            titleMedium = t.titleMedium.ltr(),
            titleSmall = t.titleSmall.ltr(),
            bodyLarge = t.bodyLarge.ltr(),
            bodyMedium = t.bodyMedium.ltr(),
            bodySmall = t.bodySmall.ltr(),
            labelLarge = t.labelLarge.ltr(),
            labelMedium = t.labelMedium.ltr(),
            labelSmall = t.labelSmall.ltr()
        )
    }
}
