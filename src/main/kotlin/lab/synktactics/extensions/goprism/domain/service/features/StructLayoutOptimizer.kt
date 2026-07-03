package lab.synktactics.extensions.goprism.domain.service.features

import com.goide.psi.GoStructType
import com.goide.psi.impl.GoElementFactory
import com.intellij.openapi.command.WriteCommandAction
import com.intellij.openapi.project.Project
import lab.synktactics.extensions.goprism.config.flowLogger
import lab.synktactics.extensions.goprism.domain.core.lang.go.Golang
import lab.synktactics.extensions.goprism.domain.service.analyzers.ValidStructLayoutAnalysis
import lab.synktactics.extensions.goprism.domain.service.analyzers.layoutAnalysis
import lab.synktactics.extensions.goprism.stores.GoPrismMemo
import lab.synktactics.extensions.goprism.ux.UiElement

object StructLayoutOptimizer {

    fun optimize(fields: List<Golang.Field>): OptimalStructLayout {
        if (fields.isEmpty()) {
            return OptimalStructLayout(0, emptyList())
        }

        var bestSize = Int.MAX_VALUE
        var bestOrdering: List<Golang.Field> = emptyList()

        fun dfs(
            offset: Int,
            remaining: List<Golang.Field>,
            currentMaxAlign: Int,
            currentOrdering: List<Golang.Field>
        ) {
            if (remaining.isEmpty()) {
                val finalSize = Golang.Field.alignOffset(offset, currentMaxAlign)
                if (finalSize < bestSize) {
                    bestSize = finalSize
                    bestOrdering = currentOrdering
                }
                return
            }

            // pruning
            val optimistic = alignOptimistic(offset, remaining, currentMaxAlign)
            if (optimistic >= bestSize) return

            for (i in remaining.indices) {
                val f = remaining[i]

                val alignedOffset = Golang.Field.alignOffset(offset, f.align)
                val newOffset = alignedOffset + f.size
                val newMaxAlign = maxOf(currentMaxAlign, f.align)

                val nextRemaining = ArrayList(remaining)
                nextRemaining.removeAt(i)

                dfs(
                    newOffset,
                    nextRemaining,
                    newMaxAlign,
                    currentOrdering + f
                )
            }
        }

        dfs(
            offset = 0,
            remaining = fields.sortedByDescending { it.align }, // helps pruning
            currentMaxAlign = 1,
            currentOrdering = emptyList()
        )

        return OptimalStructLayout(
            size = bestSize,
            ordering = bestOrdering
        )
    }

    private fun alignOptimistic(
        offset: Int,
        remaining: List<Golang.Field>,
        currentMaxAlign: Int
    ): Int {
        val total = remaining.sumOf { it.size }

        val maxAlign = maxOf(
            currentMaxAlign,
            remaining.maxOfOrNull { it.align } ?: 1
        )

        return Golang.Field.alignOffset(offset + total, maxAlign)
    }
}

data class OptimalStructLayout(
    val size: Int,
    val ordering: List<Golang.Field>
)

fun applyOptimization(
    env: UiElement.Environment,
    type: GoStructType
) {
    flowLogger.log("applyOptimization start")

    val memo = GoPrismMemo(type)

    val analysis = memo.layoutAnalysis()

    flowLogger.log("analysis=${analysis::class.simpleName}")

    val valid = analysis as? ValidStructLayoutAnalysis ?: run {
        flowLogger.log("analysis invalid or undefined")
        return
    }

    val newStructText = buildOptimizedStructText(valid)

    flowLogger.log("new struct:\n$newStructText")

    replaceStructFields(env.project, type, newStructText)
}

fun buildOptimizedStructText(analysis: ValidStructLayoutAnalysis): String {
    val newFieldsText = analysis.optimal.ordering.joinToString("\n") { field ->
        val name = field.name ?: field.typeText
        "$name ${field.typeText}"
    }

    return "struct {\n$newFieldsText\n}"
}

fun replaceStructFields(
    project: Project,
    type: GoStructType,
    newStructText: String
) {
    flowLogger.log("replaceStructFields start")

    WriteCommandAction.runWriteCommandAction(project) {

        flowLogger.log("creating new struct")

        val newStruct = GoElementFactory
            .createType(project, newStructText, type) as? GoStructType

        if (newStruct == null) {
            flowLogger.log("newStruct is null")
            return@runWriteCommandAction
        }

        flowLogger.log("replacing struct")

        type.replace(newStruct)

        flowLogger.log("replace completed")
    }
}