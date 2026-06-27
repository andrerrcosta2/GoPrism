package lab.synktactics.extensions.goprism.helpers

import com.goide.psi.*

fun GoType?.isPointerLike(): Boolean = when {
    this == null -> false

    this is GoPointerType
            || this is GoMapType
            || this is GoChannelType
            || this is GoFunctionType
            || this is GoInterfaceType -> true

    this is GoArrayOrSliceType -> this.expression == null // slice only

    this is GoTypeReferenceExpression -> {
        if (text == "string") true // built-in string
        else (resolve() as? GoTypeSpec)?.specType?.type?.isPointerLike() ?: false
    }

    else -> false
}