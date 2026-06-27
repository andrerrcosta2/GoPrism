package lab.synktactics.extensions.goprism.ux

import lab.synktactics.extensions.goprism.stores.GoPrismMemo
import lab.synktactics.extensions.goprism.stores.MemoContext

fun interface UxContributor<T: MemoContext> {
    fun contribute(context: T): List<UiElement>?
}

fun interface GoStructUxContributor: UxContributor<GoPrismMemo> {
    override fun contribute(context: GoPrismMemo): List<UiElement>?
}
