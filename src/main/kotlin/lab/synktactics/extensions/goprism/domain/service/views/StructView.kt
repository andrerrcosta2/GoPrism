package lab.synktactics.extensions.goprism.domain.service.views

import com.intellij.codeInsight.daemon.DaemonCodeAnalyzer
import com.intellij.codeInsight.daemon.impl.InlayHintsPassFactoryInternal
import com.intellij.openapi.project.Project
import lab.synktactics.extensions.goprism.config.Global
import lab.synktactics.extensions.goprism.config.ViewMode
import lab.synktactics.extensions.goprism.domain.core.lang.go.Golang
import lab.synktactics.extensions.goprism.domain.service.GoPrismSettings
import lab.synktactics.extensions.goprism.ux.renderers.FieldRenderer
import lab.synktactics.extensions.goprism.ux.toSuperscript

object StructView {

    object Applier {

        fun setMode(project: Project, mode: ViewMode) {
            Global.StructView = mode
            GoPrismSettings.instance().state.structView = mode
            refresh(project)
        }

        private fun refresh(project: Project) {

            InlayHintsPassFactoryInternal.forceHintsUpdateOnNextPass()

            DaemonCodeAnalyzer
                .getInstance(project)
                .restart()
        }

        fun showTableHints(project: Project) {
            setMode(project, ViewMode.OFFSET)
        }

        fun showRangeHints(project: Project) {
            setMode(project, ViewMode.RANGE)
        }

        fun showHeatmapHints(project: Project) {
            setMode(project, ViewMode.HEATMAP)
        }

        fun showRawHints(project: Project) {
            setMode(project, ViewMode.RAW)
        }
    }

    fun table(struct: Golang.Struct, default: Golang.Struct.Valid): String = buildString {
        val (target, header) = when (struct) {
            is Golang.Struct.Valid -> struct to ""
            is Golang.Struct.Undefined -> default to invalidHeader(struct.reason)
            is Golang.Struct.Invalid -> default to invalidHeader(struct.reason)
        }

        val structBody = structFormat(target.name) {
            target.fields.forEach { appendLine("    ${FieldRenderer.table(it)}") }

            // Adiciona o tail padding como uma linha separada no final
            if (target.tailPadding > 0 && target.fields.isNotEmpty()) {
                val lastField = target.fields.last()
                appendLine("    ----padding [${lastField.end}..${lastField.end + target.tailPadding})---- ${target.tailPadding} bytes")
            }
        }

        if (header.isNotEmpty()) {
            appendLine(header)
            appendLine()
        }
        append(structBody)
    }

    fun range(struct: Golang.Struct, default: Golang.Struct.Valid): String = buildString {
        val (target, header) = when (struct) {
            is Golang.Struct.Valid -> struct to ""
            is Golang.Struct.Undefined -> default to invalidHeader(struct.reason)
            is Golang.Struct.Invalid -> default to invalidHeader(struct.reason)
        }

        val structBody = structFormat(target.name) {
            target.fields.forEach { appendLine("    ${FieldRenderer.range(it)}") }
        }

        if (header.isNotEmpty()) {
            appendLine(header)
            appendLine()
        }
        append(structBody)

    }

    fun heatmap(struct: Golang.Struct, default: Golang.Struct.Valid): String {
        val (target, header) = when (struct) {
            is Golang.Struct.Valid -> struct to ""
            is Golang.Struct.Undefined -> default to invalidHeader(struct.reason)
            is Golang.Struct.Invalid -> default to invalidHeader(struct.reason)
        }

        val structBody = structFormat(target.name) {
            target.fields.forEachIndexed { index, field ->
                val layout = target.layoutForIndex(index)
                appendLine("    ${FieldRenderer.heat(field, layout)}")
            }
        }

        return buildString {
            if (header.isNotEmpty()) {
                appendLine(header)
                appendLine()
            }
            append(structBody)
        }
    }

    fun optimized(struct: Golang.Struct, default: Golang.Struct.Valid): String = buildString {
        val (target, header) = when (struct) {
            is Golang.Struct.Valid -> struct to ""
            is Golang.Struct.Undefined -> default to invalidHeader(struct.reason)
            is Golang.Struct.Invalid -> default to invalidHeader(struct.reason)
        }

        if (header.isNotEmpty()) {
            appendLine(header)
            appendLine()
        }

        val optimized = target.fields.sortedByDescending { it.align }

        appendLine("Suggested field order (by alignment):")
        appendLine()

        appendLine(structFormat(target.name) {
            optimized.forEach { appendLine("${it.name} ${it.typeText} (align=${it.align})") }
        })

        appendLine()
        appendLine("Note: Larger alignments first usually reduce padding.")
    }
}

private fun structFormat(name: String?, block: StringBuilder.() -> Unit): String {
    return buildString {
        appendLine("type ${name ?: "Unnamed"} struct {")
        block()
        appendLine("}")
    }
}

private fun invalidHeader(reason: String): String = """
// The struct being evaluated is invalid
// Reason: $reason
// This is a general example for visualization
""".trimIndent()

