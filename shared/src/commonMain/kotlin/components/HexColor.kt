package components

import androidx.compose.ui.graphics.Color

private val hexDigits = Regex("[0-9a-fA-F]{3}|[0-9a-fA-F]{6}")

/** Reads "#rgb" or "#rrggbb"; guide pages may contain any CSS color, so others give [fallback]. */
fun hexColor(css: String, fallback: Color = Color.Gray): Color {
    val digits = css.trim().removePrefix("#")
    if (!hexDigits.matches(digits)) return fallback
    val rrggbb = if (digits.length == 3) digits.map { "$it$it" }.joinToString("") else digits
    return Color(rrggbb.toLong(16) or 0xFF000000)
}
