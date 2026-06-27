package lab.synktactics.extensions.goprism.stores

interface MemoContext {
    fun <T> getOrPut(key: Any, supplier: () -> T): T
}
