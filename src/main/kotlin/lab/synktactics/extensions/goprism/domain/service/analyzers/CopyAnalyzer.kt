package lab.synktactics.extensions.goprism.domain.service.analyzers

import com.goide.psi.GoStructType
import lab.synktactics.extensions.goprism.stores.GoPrismMemo

object CopyAnalyzer {

    private val nonCopyableTypes = setOf(
        "sync.Mutex",
        "sync.RWMutex",
        "sync.WaitGroup",
        "sync.Cond",
        "sync.Once",
        "atomic.Value"
    )

    fun analyze(type: GoStructType): CopyAnalysis {

        val results = mutableListOf<String>()

        for (fieldDecl in type.fieldDeclarationList) {

            val typeText = fieldDecl.type?.text ?: continue

            if (typeText in nonCopyableTypes) {
                results += typeText
            }
        }

        return CopyAnalysis(results)
    }
}

data class CopyAnalysis(
    val nonCopyableTypes: List<String>
) : Analysis

fun GoPrismMemo.copyAnalysis(): CopyAnalysis = getOrPut(CopyAnalyzer) { CopyAnalyzer.analyze(type) }