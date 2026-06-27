package lab.synktactics.extensions.goprism.domain.service.analyzers

import lab.synktactics.extensions.goprism.stores.GoPrismMemo

fun interface GoStructAnalyzer<T: Analysis> {
    fun analyze(ctx: GoPrismMemo): T
}