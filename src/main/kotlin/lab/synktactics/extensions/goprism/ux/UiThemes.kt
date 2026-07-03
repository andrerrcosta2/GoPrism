package lab.synktactics.extensions.goprism.ux

import com.intellij.ui.JBColor

object UiThemes {

    val COLORS_OPTIMAL =
        JBColor(
            0x2E7D32,
            0x81C784
        )

    val COLORS_SUBOPTIMAL =
        JBColor(
            0xC62828,
            0xEF5350
        )

    val COLORS_LOCKED =
        JBColor(
            0x1565C0,
            0x64B5F6
        )

    val COLORS_NEUTRAL =
        JBColor(
            0x1565C0,
            0x64B5F6
    )
}

private val superscripts = mapOf(
    '0' to '⁰',
    '1' to '¹',
    '2' to '²',
    '3' to '³',
    '4' to '⁴',
    '5' to '⁵',
    '6' to '⁶',
    '7' to '⁷',
    '8' to '⁸',
    '9' to '⁹'
)

fun Int.toSuperscript(): String =
    toString()
        .map { superscripts[it] ?: it }
        .joinToString("")