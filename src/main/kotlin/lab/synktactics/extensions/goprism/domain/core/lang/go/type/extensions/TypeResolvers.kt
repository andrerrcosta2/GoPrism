package lab.synktactics.extensions.goprism.domain.core.lang.go.type.extensions

import com.goide.psi.*
import com.intellij.psi.PsiElement
import com.intellij.psi.util.PsiTreeUtil
import lab.synktactics.extensions.goprism.config.flowLogger
import lab.synktactics.extensions.goprism.domain.core.lang.go.Golang

sealed class TypeResolution {
    class Resolved(
        val psiType: PsiElement,        // tipo PSI original (para debug)
        val resolved: Golang.Type   // tipo Golang resolvido (com layout)
    ) : TypeResolution()

    class Unresolved(
        val psiType: PsiElement,        // tipo PSI que não pôde ser resolvido
        val reason: String          // motivo (genérico sem bound, tipo desconhecido, etc.)
    ) : TypeResolution()

    class Invalid(
        val psiType: PsiElement,        // tipo PSI inválido
        val reason: String          // motivo (ciclo, tipo malformado, etc.)
    ) : TypeResolution()
}

fun GoType.resolveType(visited: MutableSet<PsiElement> = mutableSetOf()): TypeResolution {
    //  Verifica ciclo
    if (!visited.add(this)) {
        return TypeResolution.Invalid(this, "[cycle_detected]: ${this.text}")
    }

    try {
        // Primitivos (mais barato)
        val primitiveLayout = resolvePrimitive(this.text)
        if (primitiveLayout is Golang.Layout.Info.Valid) {
            val primitive = mapPrimitive(this.text)
            if (primitive != null) {
                return TypeResolution.Resolved(this, primitive)
            }
        }

        // Tipos concretos do PSI
        return when (this) {
            is GoStructType -> resolveStruct(this, visited)
            is GoPointerType -> TypeResolution.Resolved(this, Golang.Type.Pointer)
            is GoInterfaceType -> TypeResolution.Resolved(this, Golang.Type.Interface)
            is GoMapType -> TypeResolution.Resolved(this, Golang.Type.Map)
            is GoChannelType -> TypeResolution.Resolved(this, Golang.Type.Channel)
            is GoFunctionType -> TypeResolution.Resolved(this, Golang.Type.Function)
            is GoArrayOrSliceType -> resolveArrayOrSlice(this, visited)
            is GoTypeReferenceExpression -> resolveTypeRef(this, visited)
            is GoSpecType -> this.type?.resolveType(visited)
                ?: TypeResolution.Invalid(this, "spec_type without inner type")

            is GoTypeParamDefinition -> resolveGenericParam(this, visited)
            else -> {
                val ref = PsiTreeUtil.getChildOfType(this, GoTypeReferenceExpression::class.java)
                if (ref != null) {
                    resolveTypeRef(ref, visited)
                } else {
                    TypeResolution.Unresolved(this, "unknown type: ${this.text}")
                }
            }
        }
    } finally {
        visited.remove(this)
    }
}

private fun mapPrimitive(text: String): Golang.Type.Primitive? = when (text.trim()) {
    "int8" -> Golang.Type.Primitive.Int8
    "int16" -> Golang.Type.Primitive.Int16
    "int32", "rune" -> Golang.Type.Primitive.Int32
    "int64" -> Golang.Type.Primitive.Int64
    "int" -> Golang.Type.Primitive.Int
    "uint8", "byte" -> Golang.Type.Primitive.Uint8
    "uint16" -> Golang.Type.Primitive.Uint16
    "uint32" -> Golang.Type.Primitive.Uint32
    "uint64" -> Golang.Type.Primitive.Uint64
    "uint" -> Golang.Type.Primitive.Uint
    "uintptr" -> Golang.Type.Primitive.Uintptr
    "float32" -> Golang.Type.Primitive.Float32
    "float64" -> Golang.Type.Primitive.Float64
    "bool" -> Golang.Type.Primitive.Bool
    "string" -> Golang.Type.Primitive.String
    "complex64" -> Golang.Type.Primitive.Complex64
    "complex128" -> Golang.Type.Primitive.Complex128
    "unsafe.Pointer" -> Golang.Type.Primitive.Int // Pointer? Não, o layout é WORD
    else -> null
}

private fun resolveStruct(goStruct: GoStructType, visited: MutableSet<PsiElement>): TypeResolution {
    val struct = Golang.Struct.from(goStruct, visited = visited) // Passa visited
    return when (struct) {
        is Golang.Struct.Valid -> TypeResolution.Resolved(goStruct, Golang.Type.Struct(struct))
        is Golang.Struct.Invalid -> TypeResolution.Invalid(goStruct, struct.reason)
        is Golang.Struct.Undefined -> TypeResolution.Unresolved(goStruct, struct.reason)
    }
}

private fun resolveArrayOrSlice(type: GoArrayOrSliceType, visited: MutableSet<PsiElement>): TypeResolution {
    val length = type.expression?.text?.toIntOrNull() ?: return TypeResolution.Resolved(type, Golang.Type.Slice)

    if (length < 0) {
        return TypeResolution.Invalid(type, "invalid array length: ${type.expression?.text}")
    }

    return when (val elementResolution = type.type.resolveType(visited)) {
        is TypeResolution.Resolved -> {
            TypeResolution.Resolved(
                type,
                Golang.Type.Array(length, elementResolution.resolved.layout)
            )
        }

        is TypeResolution.Unresolved -> elementResolution
        is TypeResolution.Invalid -> elementResolution
    }
}

private fun resolveTypeRef(ref: GoTypeReferenceExpression, visited: MutableSet<PsiElement>): TypeResolution {
    val target = ref.reference.resolve() ?: return TypeResolution.Unresolved(
        ref, "cannot resolve reference: ${ref.text}"
    )

    return when (target) {
        is GoTypeSpec -> target.specType.resolveType(visited)
        is GoTypeParamDefinition -> resolveGenericParam(target, visited)
        is GoType -> target.resolveType(visited)
        else -> TypeResolution.Unresolved(ref, "unknown reference target: ${target.javaClass.simpleName}")
    }
}

private fun resolveGenericParam(param: GoTypeParamDefinition, visited: MutableSet<PsiElement>): TypeResolution {
    val bound = param.findTypeBound()

    return if (bound != null) {
        // Se o bound for "any", é equivalente a não ter bound
        if (bound.text == "any") {
            return TypeResolution.Unresolved(
                param,
                "generic parameter without known constraint: ${param.text}"
            )
        }
        val unwrapped = unwrapApproximation(bound)
        if (unwrapped is GoType) {
            when (val boundResolution = unwrapped.resolveType(visited)) {
                is TypeResolution.Resolved -> TypeResolution.Resolved(
                    param,
                    Golang.Type.Generic.Bounded(param.text ?: "?", boundResolution.resolved)
                )

                is TypeResolution.Unresolved -> TypeResolution.Unresolved(
                    param, "generic bound not resolvable: ${param.text}"
                )

                is TypeResolution.Invalid -> TypeResolution.Invalid(
                    param, "generic bound invalid: ${param.text}"
                )
            }
        } else {
            TypeResolution.Unresolved(param, "generic bound not resolvable: ${param.text}")
        }
    } else {
        TypeResolution.Unresolved(
            param,
            "generic parameter without known constraint: ${param.text}"
        )
    }
}

fun GoType.isCompositeOrContainerType(): Boolean {
    return (this is GoStructType ||
            this is GoPointerType ||
            this is GoArrayOrSliceType ||
            this is GoMapType ||
            this is GoChannelType ||
            this is GoFunctionType ||
            this is GoInterfaceType
            )
}


internal fun GoTypeParamDefinition.findTypeBound(): GoType? {
    val parameterContainer = this.parent

    flowLogger.log("[FIND BOUND] param=${this.text}, parent=${this.parent?.text}")

    // Procura por GoConstraintElem
    val constraintElem = PsiTreeUtil.getChildOfType(parameterContainer, GoConstraintElem::class.java)
    if (constraintElem != null) {
        flowLogger.log("[FIND BOUND] found GoConstraintElem: ${constraintElem.text}")

        // Dentro do GoConstraintElem, procura pelo termo (GoConstraintTerm)
        val term = PsiTreeUtil.getChildOfType(constraintElem, GoConstraintTerm::class.java)
        if (term != null) {
            flowLogger.log("[FIND BOUND] found GoConstraintTerm: ${term.text} (${term.javaClass.simpleName})")

            // O termo pode ter uma referência que podemos resolver
            val ref = term.reference?.resolve()
            if (ref is GoTypeSpec) {
                flowLogger.log("[FIND BOUND] resolved to GoTypeSpec: ${ref.text}")
                return ref.specType
            }

            // Se não resolveu, tenta achar GoType dentro do termo
            val goType = PsiTreeUtil.getChildOfType(term, GoType::class.java)
            if (goType != null) {
                flowLogger.log("[FIND BOUND] found GoType in term: ${goType.text}")
                return goType
            }
        }

        // Fallback: procura diretamente por GoType no constraintElem
        val goType = PsiTreeUtil.getChildOfType(constraintElem, GoType::class.java)
        if (goType != null) {
            flowLogger.log("[FIND BOUND] found GoType in constraintElem: ${goType.text}")
            return goType
        }
    }

    // Fallback original
    return PsiTreeUtil.getChildOfType(parameterContainer, GoType::class.java)
}

/**
 * Remove o operador de aproximação (~), se existir, e tenta extrair o tipo ou expressão real.
 */
internal fun unwrapApproximation(bound: GoType): PsiElement {
    // Se o próprio bound for uma expressão unária (ex: o nó do '~')
    if (bound is GoUnaryExpr && bound.operator?.text == "~") {
        return bound.expression ?: bound
    }

    // Às vezes o GoType é um nó genérico cujo primeiro filho é a expressão unária
    val unaryChild = PsiTreeUtil.getChildOfType(bound, GoUnaryExpr::class.java)
    if (unaryChild != null && unaryChild.operator?.text == "~") {
        return unaryChild.expression ?: bound
    }

    return bound
}


internal fun resolveTypeSpecToUnderlyingType(spec: GoTypeSpec): GoType? {
    return when (val inner = spec.getGoTypeInner(null)) {
        is GoSpecType -> {
            val innerType = inner.type

            if (innerType == null) {
                inner
            } else if (innerType.isCompositeOrContainerType()) {
                // É um tipo concreto (struct, pointer, interface, etc.) - retorna o specType
                inner
            } else {
                // É um tipo "simples" (GoTypeImpl com referência)
                // Continua a resolução: extrai a referência e resolve
                val ref = PsiTreeUtil.findChildOfType(innerType, GoTypeReferenceExpression::class.java)
                if (ref != null) {
                    val resolvedRef = ref.reference.resolve()
                    if (resolvedRef is GoTypeSpec) {
                        // Recursivamente desembrulha até chegar no tipo concreto
                        resolveTypeSpecToUnderlyingType(resolvedRef)
                    } else {
                        innerType
                    }
                } else {
                    innerType
                }
            }
        }

        else -> inner
    }
}
