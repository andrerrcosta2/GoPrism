package lab.synktactics.extensions.goprism.domain.core.lang.go.type.extensions

import com.goide.psi.GoType
import com.intellij.psi.PsiElement
import lab.synktactics.extensions.goprism.domain.core.lang.go.Golang


fun GoType.layoutInfo(): Golang.Layout.Info {
    return internalLayoutInfo(this, mutableSetOf())
}

internal fun internalLayoutInfo(type: GoType, visited: MutableSet<PsiElement>): Golang.Layout.Info {
    return when (val resolution = type.resolveType(visited)) {
        is TypeResolution.Resolved -> resolution.resolved.layout
        is TypeResolution.Unresolved -> Golang.Layout.Info.Unresolved(resolution.reason)
        is TypeResolution.Invalid -> Golang.Layout.Info.Invalid(resolution.reason)
    }
}

internal fun resolvePrimitive(typeText: String): Golang.Layout.Info = when (typeText.trim()) {
    "int", "uint", "uintptr" -> Golang.Layout.Info.INT
    "int64", "uint64", "float64" -> Golang.Layout.Info.INT64
    "int32", "uint32", "rune", "float32" -> Golang.Layout.Info.INT32
    "int16", "uint16" -> Golang.Layout.Info.INT16
    "int8", "uint8", "byte", "bool" -> Golang.Layout.Info.INT8
    "string" -> Golang.Layout.Info.STRING
    "complex64" -> Golang.Layout.Info.COMPLEX64
    "complex128" -> Golang.Layout.Info.COMPLEX128
    "unsafe.Pointer" -> Golang.Layout.Info.POINTER
    else -> Golang.Layout.Info.Unresolved("not a primitive type $typeText")
}