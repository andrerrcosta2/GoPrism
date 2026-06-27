package lab.synktactics.extensions.goprism.domain.service.analyzers

import com.goide.psi.GoStructType
import lab.synktactics.extensions.goprism.stores.GoPrismMemo

object ReferenceAnalyzer {

    fun analyze(goType: GoStructType): ReferenceAnalysis {
        val refs = mutableSetOf<ReferenceKind>()
        val fieldNames = mutableListOf<String>()

        for (decl in goType.fieldDeclarationList) {
            val typeText = decl.type?.text ?: continue

            // Determine the kind of reference
            val kind = when {
                typeText.startsWith("*") -> ReferenceKind.POINTER
                typeText.startsWith("[]") -> ReferenceKind.SLICE
                typeText.startsWith("map[") -> ReferenceKind.MAP
                typeText.startsWith("chan ") -> ReferenceKind.CHANNEL
                typeText.startsWith("func(") -> ReferenceKind.FUNCTION
                typeText == "interface{}" || typeText.startsWith("interface {") -> ReferenceKind.INTERFACE
                else -> null
            }

            if (kind != null) {
                refs += kind
                val names = decl.fieldDefinitionList.mapNotNull { it.name }

                if (names.isNotEmpty()) {
                    fieldNames.addAll(names)
                } else {
                    fieldNames.add(typeText)
                }
            }
        }

        return ReferenceAnalysis(refs, fieldNames)
    }
}

enum class ReferenceKind {
    POINTER,
    SLICE,
    MAP,
    CHANNEL,
    FUNCTION,
    INTERFACE
}

data class ReferenceAnalysis(
    val kinds: Set<ReferenceKind>,
    val fields: List<String>
) : Analysis

fun GoPrismMemo.referenceAnalysis(): ReferenceAnalysis =
    getOrPut(ReferenceAnalyzer) { ReferenceAnalyzer.analyze(type) }