package lab.synktactics.extensions.goprism.domain.service.renderers

import com.goide.psi.GoStructType
import com.intellij.codeInsight.hints.FactoryInlayHintsCollector
import com.intellij.codeInsight.hints.InlayHintsSink
import lab.synktactics.extensions.goprism.domain.core.lang.go.Golang
import lab.synktactics.extensions.goprism.ux.toSuperscript
import kotlin.math.max

@Suppress("UnstableApiUsage")
fun FactoryInlayHintsCollector.renderOffset(
    struct: Golang.Struct.Valid,
    element: GoStructType,
    sink: InlayHintsSink
) {
    var index = 0
    var maxFieldLength = 0

    for (decl in element.fieldDeclarationList) {
        val visualLength = decl.text.replace("\t", "    ").length
        maxFieldLength = max(maxFieldLength, visualLength)
    }

    for (decl in element.fieldDeclarationList) {
        val count = if (decl.fieldDefinitionList.isEmpty()) 1 else decl.fieldDefinitionList.size

        repeat(count) {
            val field = struct.fields.getOrNull(index) ?: return@repeat
            val nextField = struct.fields.getOrNull(index + 1)
            val currentLength = decl.text.replace("\t", "    ").length
            val spacing = " ".repeat(maxFieldLength - currentLength)

            val inlineText = buildString {
                append("[")
                append(field.offset)
                append("..")
                append(field.end)
                append(")")
                append(" ")
                append("size=")
                append(field.size)
                append(" align=")
                append(field.align)
            }

            val inlinePresentation = factory.inset(
                factory.text("$spacing$inlineText"),
                left = 10,
                right = 0,
                top = 6,
                down = 0
            )

            sink.addInlineElement(
                decl.textRange.endOffset,
                true,
                inlinePresentation,
                false
            )

            if (nextField != null && nextField.padding > 0) {
                val paddingText = buildString {
                    append("   ---padding [")
                    append(field.end)
                    append("..")
                    append(nextField.offset)
                    append(") ")
                    append(nextField.padding)
                    append(" bytes---")
                }

                val paddingPresentation = factory.inset(
                    factory.text("$spacing$paddingText"),
                    left = 10,
                    right = 0,
                    top = 3,
                    down = 0
                )

                val nextDecl = element.fieldDeclarationList.getOrNull(index + 1)
                val offset = nextDecl?.textRange?.startOffset ?: decl.textRange.endOffset

                sink.addBlockElement(
                    offset,
                    false,
                    true,
                    0,
                    paddingPresentation
                )
            }

            index++
        }
    }

    if (struct.tailPadding > 0 && struct.fields.isNotEmpty()) {
        val lastField = struct.fields.last()
        val lastDecl = element.fieldDeclarationList.lastOrNull() ?: return

        val spacing = " ".repeat(maxFieldLength - lastDecl.text.replace("\t", "    ").length)

        val paddingText = buildString {
            append("   ---padding [")
            append(lastField.end)
            append("..")
            append(lastField.end + struct.tailPadding)
            append(") ")
            append(struct.tailPadding)
            append(" bytes---")
        }

        val paddingPresentation = factory.inset(
            factory.text("$spacing$paddingText"),
            left = 10,
            right = 0,
            top = 0,
            down = 0
        )

        sink.addBlockElement(
            element.textRange.endOffset - 1,
            false,
            true,
            0,
            paddingPresentation
        )
    }
}

@Suppress("UnstableApiUsage")
fun FactoryInlayHintsCollector.renderRange(
    struct: Golang.Struct.Valid,
    element: GoStructType,
    sink: InlayHintsSink
) {
    var index = 0

    for (decl in element.fieldDeclarationList) {
        val count = if (decl.fieldDefinitionList.isEmpty()) 1 else decl.fieldDefinitionList.size

        repeat(count) {
            val field = struct.fields.getOrNull(index++) ?: return@repeat

            val text = "[${field.offset}..${field.end})"

            val spacing = ""

            val presentation = factory.inset(
                factory.text("$spacing $text"),
                left = 4,
                right = 0,
                top = 6,
                down = 0
            )

            sink.addInlineElement(
                decl.textRange.endOffset,
                true,
                presentation,
                false
            )
        }
    }
}

@Suppress("UnstableApiUsage")
fun FactoryInlayHintsCollector.renderHeatmap(
    struct: Golang.Struct.Valid,
    element: GoStructType,
    sink: InlayHintsSink
) {
    var index = 0

    for (decl in element.fieldDeclarationList) {

        val count =
            if (decl.fieldDefinitionList.isEmpty()) 1
            else decl.fieldDefinitionList.size

        repeat(count) {

            val field = struct.fields.getOrNull(index)
                ?: return@repeat

            val layout = struct.layoutForIndex(index)
                ?: return@repeat

            index++

            val fieldBlocks =
                field.size.coerceAtMost(field.align)

            val paddingBlocks =
                layout.trailingPadding

            val heatmap = buildString {

                repeat(fieldBlocks) {
                    append('█')
                }

                repeat(paddingBlocks) {
                    append('░')
                }

                append(field.size.toSuperscript())
            }

            val presentation = factory.inset(
                factory.text(" $heatmap"),
                left = 4,
                right = 0,
                top = 6,
                down = 0
            )

            sink.addInlineElement(
                decl.textRange.endOffset,
                true,
                presentation,
                false
            )
        }
    }
}