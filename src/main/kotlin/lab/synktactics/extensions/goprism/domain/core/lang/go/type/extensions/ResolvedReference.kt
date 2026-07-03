package lab.synktactics.extensions.goprism.domain.core.lang.go.type.extensions

import com.goide.psi.GoType
import com.goide.psi.GoTypeReferenceExpression
import com.intellij.psi.PsiElement

fun GoType.resolvedReference(): PsiElement? {
    val ref =
        when (this) {
            is GoTypeReferenceExpression -> this
            else -> children
                .filterIsInstance<GoTypeReferenceExpression>()
                .firstOrNull()
        }

    return ref?.reference?.resolve()
}