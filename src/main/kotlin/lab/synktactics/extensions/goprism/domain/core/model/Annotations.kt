package lab.synktactics.extensions.goprism.domain.core.model

data class LockStruct(
    val locked: Boolean = false,
    val reason: String? = null,
    val annotation: String? = null,
    val createdAt: Long? = null
)
