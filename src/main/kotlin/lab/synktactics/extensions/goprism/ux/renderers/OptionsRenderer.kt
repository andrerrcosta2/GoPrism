package lab.synktactics.extensions.goprism.ux.renderers

import lab.synktactics.extensions.goprism.domain.core.lang.go.Golang
import lab.synktactics.extensions.goprism.domain.core.lang.go.Golang.Struct.Valid.FieldLayout
import lab.synktactics.extensions.goprism.ux.toSuperscript
import kotlin.text.appendLine

object FieldRenderer {
    fun table(field: Golang.Field): String {
        val name = field.name ?: "<anon>"

        return buildString {
            if (field.padding > 0) {
                append("----padding [${field.offset - field.padding}..${field.offset})---- ")
                append("${field.padding} bytes")
                appendLine()
                append("    ") // indentação para o campo
            }

            append("$name ")
            append("${field.typeText} ")
            append("[${field.offset}..${field.end}) ")
            append("size=${field.size} ")
            append("align=${field.align}")
        }
    }

    fun range(field: Golang.Field): String {
        val name = field.name ?: "<anon>"
        return "$name ${field.typeText} ${field.offset}..${field.end}"
    }

    fun heat(field: Golang.Field, layout: FieldLayout?): String {
        if (layout == null) return "<invalid field layout>"
        val fieldBlocks =
            field.size.coerceAtMost(field.align)
        return buildString {
            append("${field.name} ")
            append("size:${field.typeText} ")
            repeat(fieldBlocks) { append('█') }
            repeat(layout.trailingPadding) { append('░') }
            append(field.size.toSuperscript())
        }
    }
}