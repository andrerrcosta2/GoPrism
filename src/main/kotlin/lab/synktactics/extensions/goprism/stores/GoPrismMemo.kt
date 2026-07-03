package lab.synktactics.extensions.goprism.stores

import com.goide.psi.GoStructType
import com.intellij.openapi.util.Key
import com.intellij.psi.util.CachedValue
import com.intellij.psi.util.CachedValuesManager
import com.intellij.psi.util.CachedValueProvider
import lab.synktactics.extensions.goprism.domain.core.model.LayoutState
import lab.synktactics.extensions.goprism.domain.core.model.LockStruct
import lab.synktactics.extensions.goprism.domain.core.model.StructUxState
import lab.synktactics.extensions.goprism.domain.service.analyzers.AnnotationAnalyzer
import lab.synktactics.extensions.goprism.domain.service.analyzers.UndefinedLayoutAnalysis
import lab.synktactics.extensions.goprism.domain.service.analyzers.ValidStructLayoutAnalysis
import lab.synktactics.extensions.goprism.domain.service.analyzers.layoutAnalysis

class GoPrismMemo(val type: GoStructType) : MemoContext {

    companion object {
        private val KEY = Key.create<CachedValue<MutableMap<Any, Any?>>>("goprism.memo")
    }

    private fun cache(): MutableMap<Any, Any?> {

        val manager = CachedValuesManager.getManager(type.project)

        val cached = type.getUserData(KEY)
        if (cached != null) return cached.value

        val value = manager.createCachedValue {

            CachedValueProvider.Result.create(
                mutableMapOf<Any, Any?>(),
                type.containingFile
            )
        }

        type.putUserData(KEY, value)

        return value.value
    }

    override fun <T> getOrPut(key: Any, supplier: () -> T): T {

        val cache = cache()

        @Suppress("UNCHECKED_CAST")
        return cache.getOrPut(key) { supplier() } as T
    }
}



fun GoPrismMemo.uxState(): StructUxState =
    getOrPut("ux.state") {

        val annotation = AnnotationAnalyzer
                .analyze(type)

        val analysis = layoutAnalysis()

        StructUxState(
            lock =
                LockStruct(
                    locked = annotation.isLocked,
                    reason = annotation.reason
                ),
            layout = when (analysis) {
                is ValidStructLayoutAnalysis if analysis.size == analysis.optimal.size -> LayoutState.OPTIMIZED
                is UndefinedLayoutAnalysis -> LayoutState.UNDEFINED
                else -> LayoutState.SUBOPTIMIZED
            }

        )
    }