package lab.synktactics.extensions.goprism.domain.core.model

data class StructUxState(
    val lock: LockStruct,
    val layout: LayoutState
)

enum class LayoutState {
    OPTIMIZED,
    UNDEFINED,
    SUBOPTIMIZED,
}