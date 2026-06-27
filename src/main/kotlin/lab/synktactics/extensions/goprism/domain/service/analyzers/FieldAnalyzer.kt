package lab.synktactics.extensions.goprism.domain.service.analyzers

import com.goide.psi.GoStructType
import lab.synktactics.extensions.goprism.helpers.isPointerLike
import lab.synktactics.extensions.goprism.stores.GoPrismMemo

object FieldAnalyzer {

    fun analyze(goType: GoStructType): FieldAnalysis {

        var pointerLike = 0
        var total = 0

        for (decl in goType.fieldDeclarationList) {

            val type = decl.type ?: continue
            val count = decl.fieldDefinitionList.size.coerceAtLeast(1)

            total += count

            if (type.isPointerLike()) {
                pointerLike += count
            }
        }

        return FieldAnalysis(pointerLike, total)
    }
}

data class FieldAnalysis(
    val pointerLikeFields: Int,
    val totalFields: Int
) : Analysis

fun GoPrismMemo.fieldAnalysis(): FieldAnalysis =
    getOrPut(FieldAnalyzer) { FieldAnalyzer.analyze(type) }